"""Isolated UI stress tests and LeakCanary checks, adapted from CandyReader tools/smoke.py."""
import argparse
from contextlib import contextmanager, ExitStack
import json
import queue
import threading
import re
import subprocess
import time
import uuid

from device import Device, ENV, NS, PKG, apk, isolated_build, report_dir, run_cli
from uidrive import UI

EXPORT_FOLDER = f"/Android/data/{PKG}/files/smoke"
STORAGE = ("android.permission.READ_EXTERNAL_STORAGE", "android.permission.WRITE_EXTERNAL_STORAGE")


def storage_fixed_at_install(report):
    # Some TV ROMs classify both permissions as install-time grants, even for target 29.
    install = report.partition("install permissions:")[2].partition("User ")[0]
    runtime = report.partition("runtime permissions:")[2]
    return all(permission + ": granted=true" in install and permission + ": granted=" not in runtime
               for permission in STORAGE)


def current_process(log):
    # force-stop between scenarios ends the lifetime of objects below the heap dump threshold.
    return log.rsplit("LeakCanary is running and ready", 1)[-1]


def heap_pending(log):
    # A marker can arrive between LeakCanary's result header and the leak count.
    process = current_process(log)
    if process.count("HEAP ANALYSIS RESULT") > len(re.findall(r"\d+ APPLICATION LEAKS", process)):
        return True
    tail = process.rsplit("HEAP ANALYSIS RESULT", 1)[-1].rsplit("All retained objects have been garbage collected", 1)[-1]
    return re.search(r"Found \d+ objects? retained|dumping heap now|Failed to dump heap|Analysis in progress", tail)


def leak_verdict(log):
    counts = [int(n) for n in re.findall(r"(\d+) APPLICATION LEAKS", log)]
    if any(counts):
        return f"application leaks found: {counts}"
    if "Failed to dump heap" in log:
        return "failed heap dump"
    if "HEAP ANALYSIS FAILED" in log or log.count("HEAP ANALYSIS RESULT") != len(counts):
        return "failed or incomplete heap analysis"
    # A stopped process can discard watched objects, but a dump it already started
    # still needs its own result. A later process cannot satisfy that check.
    for previous in log.split("LeakCanary is running and ready")[:-1]:
        tail = previous.rsplit("HEAP ANALYSIS RESULT", 1)[-1]
        if "dumping heap now" in tail or "Analysis in progress" in tail:
            return "process stopped during heap analysis"
    if "LeakCanary is currently disabled" in log:
        return "detection disabled"
    if "Watching instance of " + NS + ".ui." not in current_process(log):
        return "no app UI objects observed"
    if heap_pending(log):
        return "pending or failed heap dump"
    return None


def problems(log):
    package = re.escape(PKG) + r"(?=[:,\s\]]|$)"
    return [line for line in log.splitlines() if re.search(
        r"(?:Process: |ANR in |Fatal signal .*?\(|am_(?:crash|anr)\s*: \[[^]]*?,)" + package, line)]


class Log:
    """Use log markers instead of clearing the device's shared log buffers."""
    def __init__(self, device):
        self.device = device
        self.leaks = []
        self.pids = set()
        self.lines = queue.SimpleQueue()

    @contextmanager
    def stream(self):
        # A single WebView launch can overwrite a small device log buffer.
        # Drain the filtered stream live, never clear logs or change buffer sizes.
        args = [*self.device.command, "logcat", "-v", "threadtime", "-b", "main", "-b", "system",
                "-b", "events", "-b", "crash", "-s", "ApkToolHuaSmoke:I", "AndroidRuntime:E",
                "ActivityManager:I", "am_crash:I", "am_anr:I", "am_proc_start:I", "LeakCanary:V"]
        with subprocess.Popen(args, env=ENV, stdout=subprocess.PIPE, encoding="utf-8",
                              errors="replace") as process:
            def read_lines():
                try:
                    for line in process.stdout:
                        if PKG in line or any(tag in line for tag in ("ApkToolHuaSmoke", "am_proc_start", "LeakCanary")):
                            self.lines.put(line)
                finally:
                    self.lines.put(None)

            reader = threading.Thread(target=read_lines, daemon=True)
            reader.start()
            try:
                yield
            finally:
                if process.poll() is None:
                    process.terminate()
                reader.join(timeout=5)

    def until_marker(self):
        marker = uuid.uuid4().hex
        self.device.shell("log", "-t", "ApkToolHuaSmoke", marker)
        deadline = time.monotonic() + 15
        lines = []
        while True:
            try:
                line = self.lines.get(timeout=max(0, deadline - time.monotonic()))
            except queue.Empty as missing:
                raise RuntimeError("Lost logcat marker. Crash and leak checks are incomplete.") from missing
            if line is None:
                self.lines.put(None)
                raise RuntimeError("Logcat stream ended before the requested marker")
            if marker in line:
                return "".join(lines)
            lines.append(line)

    def mark(self):
        self.until_marker()  # Discard output preceding the current scenario.

    def collect(self):
        log = self.until_marker()
        for line in log.splitlines():
            proc = re.search(r"am_proc_start\s*: \[\d+,(\d+),\d+,([^,\]]+)", line)
            if proc:
                self.pids.discard(proc[1])
                if proc[2] == PKG:
                    self.pids.add(proc[1])
            leak = re.search(r"\s(\d+)\s+\d+\s+\w\s+LeakCanary\s*:\s?(.*)", line)
            if leak and leak[1] in self.pids:
                self.leaks.append(leak[2])
        return problems(log)


@contextmanager
def change_settings(device, *keys):
    with ExitStack() as restore:
        for group, key in keys:
            value = device.shell("settings", "get", group, key)
            if value == "null":
                restore.callback(device.shell, "settings", "delete", group, key)
            elif re.fullmatch(r"-?\d+(\.\d+)?", value):
                restore.callback(device.shell, "settings", "put", group, key, value)
            else:
                raise RuntimeError(f"Cannot save {key}")
        yield


def seed(device, *, first_run=False):
    accepted = "false" if first_run else "true"
    prefs = (f'<map><boolean name="UserAcceptPrivacy12" value="{accepted}"/>'
             '<boolean name="ZipFileSelOpenDrawer" value="false"/>'
             '<string name="font_apk">smoke</string>'
             f'<string name="User_MainFolder">{EXPORT_FOLDER}</string></map>')
    device.shell("run-as", PKG, "sh", "-c",
                 f"mkdir -p shared_prefs && echo '{prefs}' > shared_prefs/{PKG}_preferences.xml")


class Smoke:
    def __init__(self, device, folder):
        self.d = device
        self.shell = device.shell
        self.ui = UI(device)
        self.folder = folder
        self.log = Log(device)

    def start(self, *, notice=False):
        self.ui.start()
        self.log.pids.add(self.shell("pidof", "-s", PKG))
        self.ui.find("button1" if notice else "listviewApp")

    def storage_access(self, granted):
        # Only the newly installed isolated fixture is affected. Never tap a system permission dialog.
        action = "grant" if granted else "revoke"
        self.shell("am", "force-stop", PKG)
        for permission in STORAGE:
            self.shell("pm", action, PKG, permission)
        report = self.shell("dumpsys", "package", PKG)
        for permission in STORAGE:
            if not re.search(re.escape(permission) + r": granted=" + str(granted).lower() + r"\b", report):
                raise RuntimeError(f"Cannot verify {action} for {permission} on the isolated app")

    def first_run(self):
        """Decline and reopen the notice, accept it and load the application list."""
        self.ui.step("tap:button3")
        self.start(notice=True)
        self.ui.step("tap:button1")
        self.ui.step("tap:button1")
        self.ui.find("itemLinearLayoutShadows1")

    def permission_cycle(self):
        """Search with runtime storage access revoked, then restore access and search again."""
        report = self.shell("dumpsys", "package", PKG)
        if storage_fixed_at_install(report):
            return "The ROM grants both storage permissions at installation. No runtime revocation is available."
        try:
            self.storage_access(False)
            self.start()
            self.search()
        finally:
            self.storage_access(True)
        self.start()
        self.search()

    def sort_option(self, name):
        self.ui.step("tap:filter01")
        # The RadioGroup scrolls horizontally on compact screens.
        for _ in range(3):
            choices = [n for n in self.ui.nodes() if n.rid in {
                "sort_name", "sort_pkg", "sort_install_date", "sort_update_date", "sort_apk_size"}]
            for choice in choices:
                if choice.rid == name:
                    return choice
            if len(choices) < 2:
                break
            first, last = choices[0], choices[-1]
            self.ui.input("swipe", str(last.x), str(last.y), str(first.x), str(first.y), "250")
            time.sleep(0.6)
        return self.ui.find(name)

    def list_and_sort(self):
        """Open the sort drawer and select APK size."""
        option = self.sort_option("sort_apk_size")
        self.ui.tap(option.x, option.y)
        if not self.ui.find("sort_apk_size").checked:
            raise RuntimeError("Sort selection did not change")
        self.ui.step("key:4")
        self.ui.find("listviewApp")

    def search(self):
        """Search for the isolated app by package name."""
        self.ui.step("tap:search")
        self.ui.step("text:" + PKG)
        self.ui.find("search_src_text", exact_text=PKG)
        self.ui.find("itemLinearLayoutShadows1")

    def own_menu(self):
        self.search()
        self.ui.step("tap:itemLinearLayoutShadows1")
        self.ui.find("mainClickMenuSubTitle1", exact_text=PKG)

    def export_hash(self):
        # Android/data can be unreadable to shell even after the app wrote a valid APK.
        # Ask the isolated app to hash its own fixture. Never treat a denied query as absence.
        row = self.shell("content", "query", "--uri", f"content://{PKG}.smoke/export")
        match = re.fullmatch(r"Row: 0 sha256=(absent|[0-9a-f]{64})", row)
        if not match:
            raise RuntimeError("Cannot read the smoke export probe: " + row[:240])
        return match[1]

    def export_apk(self):
        """Export the running APK via its menu and compare the file with the installed APK."""
        source = self.shell("pm", "path", PKG)
        if not re.fullmatch(r"package:/[^\n]+\.apk", source):
            raise RuntimeError("Expected a single installed test APK")
        expected = self.shell("sha256sum", source.removeprefix("package:")).partition(" ")[0]
        if not re.fullmatch(r"[0-9a-f]{64}", expected):
            raise RuntimeError("Cannot hash the installed test APK")
        if self.export_hash() != "absent":
            raise RuntimeError("Test export already exists")
        self.own_menu()
        self.ui.step("tap:clickMenuButtonBackup")
        deadline = time.monotonic() + 20
        digest = "absent"
        while time.monotonic() < deadline:
            digest = self.export_hash()
            if digest == expected:
                return
            time.sleep(0.5)
        raise RuntimeError("Export missing" if digest == "absent" else "Export SHA-256 differs from installed APK")

    def inspect_apk(self):
        """Search the APK contents, open AndroidManifest.xml and return to the app list."""
        self.own_menu()
        self.ui.step("tap:btn_bottomsh_more01")
        self.ui.step("tap:clickMenuBtnParserApk")
        self.ui.wait_front("ZipViewerActivity")
        self.ui.step("tap:search")
        self.ui.step("text:AndroidManifest.xml")
        entry = self.ui.find("tv_app_name", exact_text="AndroidManifest.xml")
        self.ui.tap(entry.x, entry.y)
        self.ui.wait_front("SourceViewerActivity")
        # WebView accessibility nodes can omit their native resource ID. Export is only
        # enabled once the viewer has actually parsed XML. AndroidX checks the rendered DOM.
        self.ui.find("save1", enabled=True)
        self.ui.wait_front("SourceViewerActivity")
        self.ui.step("key:4")
        self.ui.wait_front("ZipViewerActivity")
        # Depending on the IME the first Back may just dismiss the keyboard.
        for _ in range(3):
            if self.ui.front() == "MainActivity":
                break
            self.ui.wait_front("ZipViewerActivity")
            self.ui.step("key:4")
        self.ui.wait_front("MainActivity")
        self.ui.find("itemLinearLayoutShadows1")

    def foreground_restart(self):
        """Stop the foreground process, relaunch and check the saved sort preference."""
        # Pick a different order even if another scenario already selected size.
        option = self.sort_option("sort_apk_size")
        target = "sort_update_date" if option.checked else "sort_apk_size"
        self.ui.step("tap:" + target)
        if not self.ui.find(target).checked:
            raise RuntimeError("Sort selection did not change before restart")
        self.ui.step("key:4")
        self.ui.find("itemLinearLayoutShadows1")
        old = self.shell("pidof", "-s", PKG)
        self.shell("am", "force-stop", PKG)
        self.start()
        if self.shell("pidof", "-s", PKG) == old or not self.sort_option(target).checked:
            raise RuntimeError("Relaunch did not restore the selected sort order in a new process")
        self.ui.step("key:4")
        self.ui.find("itemLinearLayoutShadows1")

    def multi_select(self):
        """Open an app menu, enter selection mode, check the count and exit."""
        self.ui.step("tap:itemLinearLayoutShadows1")
        self.ui.find("clickMenuButtonShare")
        self.ui.step("key:4")
        self.ui.step("long:itemLinearLayoutShadows1")
        if self.ui.find("selected_conv_count").text != "1":
            raise RuntimeError("Expected one selected app")
        self.ui.step("key:4")
        self.ui.find("filter01")

    def rotation_storm(self):
        """Repeated portrait and landscape changes with the list open."""
        with change_settings(self.d, ("system", "accelerometer_rotation"), ("system", "user_rotation")):
            self.shell("settings", "put", "system", "accelerometer_rotation", "0")
            for rotation in ("1", "0", "3", "0") * 3:
                self.shell("settings", "put", "system", "user_rotation", rotation)
                time.sleep(0.7)
                self.ui.wait_front("MainActivity")
            self.ui.find("listviewApp")

    def huge_and_tiny(self):
        """Exercise large and small fonts and densities and restore any original override."""
        density = self.shell("wm", "density")
        original = re.search(r"Override density:\s*(\d+)", density)
        physical = re.search(r"Physical density:\s*(\d+)", density)
        if not physical:
            raise RuntimeError("Cannot read display density")
        with change_settings(self.d, ("system", "font_scale")):
            try:
                for font, scale in (("1.5", 1.25), ("0.85", 0.8)):
                    self.shell("settings", "put", "system", "font_scale", font)
                    self.shell("wm", "density", str(round(int(physical[1]) * scale)))
                    time.sleep(2)
                    self.ui.find("listviewApp")
            finally:
                self.shell("wm", "density", original[1] if original else "reset")

    def dont_keep_activities(self):
        """Return from settings after Android destroys background activities."""
        with change_settings(self.d, ("global", "always_finish_activities")):
            self.shell("settings", "put", "global", "always_finish_activities", "1")
            self.ui.start(settings=True)
            self.ui.step("key:4")
            self.ui.wait_front("MainActivity")
            self.ui.find("listviewApp")

    def background_kill(self):
        """Kill the background process and verify a new process and a populated list."""
        old = self.shell("pidof", "-s", PKG)
        self.ui.input("keyevent", "3")
        time.sleep(2)
        self.shell("am", "kill", PKG)
        time.sleep(1)
        self.start()
        if self.shell("pidof", "-s", PKG) == old:
            raise RuntimeError("Background process survived; recovery was not exercised")
        self.ui.find("itemLinearLayoutShadows1")

    def marathon(self):
        """Repeatedly scroll the real app list in both directions and check rendering."""
        self.shell("dumpsys", "gfxinfo", PKG, "reset")
        node = self.ui.find("listviewApp")
        for _ in range(20):
            for dy in (120, -120):
                self.ui.input("swipe", str(node.x), str(node.y + dy), str(node.x), str(node.y - dy), "180")
        self.ui.find("itemLinearLayoutShadows1")
        gfx = self.shell("dumpsys", "gfxinfo", PKG)
        if not re.search(r"Total frames rendered:\s*[1-9]", gfx):
            raise RuntimeError("No rendered frames")

    def churn(self):
        """Open and close settings repeatedly while watching activity retention."""
        for _ in range(12):
            self.ui.start(settings=True)
            self.ui.step("key:4")
            self.ui.wait_front("MainActivity")

    def monkey(self, seed):
        if self.shell("getprop", "ro.kernel.qemu") != "1":
            raise RuntimeError("Random input is restricted to disposable emulators")
        events = 6000
        report = self.shell("monkey", "-p", PKG, "--pct-syskeys", "0", "--pct-appswitch", "0",
                            "--pct-flip", "0", "--ignore-security-exceptions", "--throttle", "25",
                            "-s", str(seed), str(events), timeout=900)
        (self.folder / f"monkey-{seed}.txt").write_text(report, encoding="utf-8")
        if "CRASH" in report or "NOT RESPONDING" in report or f"Events injected: {events}" not in report:
            raise RuntimeError(f"Monkey failed, seed {seed}")
        self.start()

    def monkey_main(self):
        """Emulator only. 6000 random events from the main list, seed 11."""
        self.monkey(11)

    def monkey_settings(self):
        """Emulator only. 6000 random events starting in settings, seed 23."""
        self.ui.start(settings=True)
        self.monkey(23)

    def leaks(self):
        """Destroy a settings activity, background the app, and await LeakCanary."""
        self.ui.start(settings=True)
        self.ui.step("key:4")
        self.ui.wait_front("MainActivity")
        self.ui.input("keyevent", "3")
        time.sleep(15)
        for _ in range(45):
            failures = self.log.collect()
            if failures:
                raise RuntimeError("\n".join(failures))
            if not heap_pending("\n".join(self.log.leaks)):
                break
            time.sleep(5)
        verdict = leak_verdict("\n".join(self.log.leaks))
        if verdict:
            raise RuntimeError("LeakCanary: " + verdict)

    def run(self, names):
        with self.log.stream():
            return self.run_scenarios(names)

    def run_scenarios(self, names):
        results = {}
        for name in [*names, "leaks"]:
            print(f"{name}: {getattr(self, name).__doc__}", flush=True)
            start = time.monotonic()
            errors = []
            skip = None
            self.shell("am", "force-stop", PKG)
            try:
                self.log.mark()
                self.start(notice=name == "first_run")
                skip = getattr(self, name)()
                if name != "leaks":
                    self.ui.wait_front("MainActivity")
            except (RuntimeError, ValueError, subprocess.TimeoutExpired) as error:
                errors.append(str(error))
            if name != "leaks" or errors:
                try:
                    errors.extend(self.log.collect())
                except (RuntimeError, subprocess.TimeoutExpired) as error:
                    if str(error) not in errors:
                        errors.append(str(error))
            if errors and self.ui.front():
                self.ui.step("shot:" + str(self.folder / name))
            results[name] = {"seconds": round(time.monotonic() - start, 1), "errors": errors}
            if skip:
                results[name]["skipped"] = skip
            (self.folder / "results.json").write_text(json.dumps(results, indent=2), encoding="utf-8")
            (self.folder / "leakcanary.txt").write_text("\n".join(self.log.leaks), encoding="utf-8")
            print("FAIL " + "\n".join(errors) if errors else ("SKIP " + skip if skip else "ok"), flush=True)
        return results


SCENARIOS = ("first_run", "permission_cycle", "list_and_sort", "search", "export_apk", "inspect_apk", "multi_select", "rotation_storm",
             "huge_and_tiny", "dont_keep_activities", "foreground_restart", "background_kill", "marathon", "churn")
MONKEY = ("monkey_main", "monkey_settings")


def run_suite(device, folder, scenarios=(), *, prebuilt=False, deterministic=False):
    if device.api < 26:
        raise ValueError("Smoke requires API 26 or later. Use devtest for older devices.")
    random_events = not deterministic and device.shell("getprop", "ro.kernel.qemu") == "1"
    if not random_events and set(scenarios).intersection(MONKEY):
        raise ValueError("Monkey requires a disposable emulator without --deterministic")
    names = scenarios or SCENARIOS + (MONKEY if random_events else ())
    if not prebuilt:
        isolated_build("-PsmokeLeaks", ":app:assembleDebug")
    folder.mkdir(parents=True, exist_ok=True)
    with device.installed(apk("debug")):
        if "first_run" in names:
            names = ("first_run", *(name for name in names if name != "first_run"))
        seed(device, first_run=names[0] == "first_run")
        results = Smoke(device, folder).run(names)
    return {name: (None if result.get("skipped") and not result["errors"] else not result["errors"])
            for name, result in results.items()}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("scenarios", nargs="*")
    parser.add_argument("--list", action="store_true")
    parser.add_argument("--device")
    parser.add_argument("--deterministic", action="store_true", help="skip random Monkey events on emulators")
    parser.add_argument("--prebuilt", action="store_true", help="requires the isolated -PsmokeLeaks Debug APK")
    args = parser.parse_args()
    if args.list:
        for name in SCENARIOS + MONKEY:
            print(f"{name:22} {getattr(Smoke, name).__doc__}")
        return
    unknown = set(args.scenarios) - set(SCENARIOS + MONKEY)
    if unknown:
        parser.error("Unknown scenarios: " + ", ".join(sorted(unknown)))
    d = Device(args.device)
    d.connect()
    results = run_suite(d, report_dir("smoke"), args.scenarios, prebuilt=args.prebuilt,
                        deterministic=args.deterministic)
    if any(value is False for value in results.values()) or (args.scenarios and None in results.values()):
        raise SystemExit(1)


if __name__ == "__main__":
    run_cli(main)
