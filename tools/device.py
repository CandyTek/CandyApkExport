"""Shared single-device operations for devtest, smoke and uidrive (Python 3.9+)."""
import contextlib
import ipaddress
import json
import os
from pathlib import Path
import re
import shlex
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]
APK_DIR = ROOT / "app/build/outputs/apk"
NS = "com.lrqibazc.apkexport"
PKG = NS + ".p2test"
TEST = PKG + ".test"
RUNNER = TEST + "/androidx.test.runner.AndroidJUnitRunner"
LAUNCHER = PKG + "/" + NS + ".activities.MainActivity"
SETTINGS = PKG + "/" + NS + ".ui.settings.SettingActivity"
ENV = dict(os.environ, MSYS_NO_PATHCONV="1", PYTHONUTF8="1")


def report_dir(prefix):
    parent = ROOT / "build/device-tests"
    parent.mkdir(parents=True, exist_ok=True)
    folder = Path(tempfile.mkdtemp(dir=parent, prefix=prefix + "-"))
    print("Reports:", folder, flush=True)
    return folder


def gradle(*tasks):
    wrapper = ["gradlew.bat"] if os.name == "nt" else ["bash", "gradlew"]
    if os.name == "nt":
        wrapper[0] = str(ROOT / wrapper[0])
    subprocess.run([*wrapper, "--console=plain", "-q", *tasks], env=ENV, cwd=ROOT, check=True)


def isolated_build(*tasks):
    gradle("-I", "tools/device-tests/isolated.gradle", *tasks)


def apk(variant, root=APK_DIR):
    folder = root / variant
    metadata = json.loads((folder / "output-metadata.json").read_text(encoding="utf-8"))
    expected = TEST if variant == "androidTest/debug" else PKG
    if metadata["applicationId"] != expected:
        raise RuntimeError(f"Refusing {variant}: expected isolated package {expected}")
    [element] = metadata["elements"]
    path = folder / element["outputFile"]
    if path.parent != folder or not path.is_file() or path.suffix != ".apk":
        raise RuntimeError(f"Invalid isolated build output: {path}")
    return path


def serial_for(value):
    serial = value or os.environ.get("DEVICE") or os.environ.get("ANDROID_SERIAL")
    if not serial or not re.fullmatch(r"[\w.:-]+", serial):
        raise ValueError("Specify one test device with --device SERIAL, DEVICE or ANDROID_SERIAL")
    try:
        return str(ipaddress.IPv4Address(serial)) + ":5555"
    except ipaddress.AddressValueError:
        return serial


class Device:
    def __init__(self, serial):
        self.serial = serial_for(serial)
        self.command = ["adb", "-s", self.serial]

    def adb(self, *args, timeout=30, binary=False, data=None):
        result = subprocess.run([*self.command, *args], env=ENV, capture_output=True, input=data, timeout=timeout)
        if result.returncode:
            raise RuntimeError((result.stderr or result.stdout).decode("utf-8", "replace").strip()
                               or f"adb {args[0]} failed ({result.returncode})")
        return result.stdout if binary else result.stdout.decode("utf-8", "replace").strip()

    def shell(self, *args, **kwargs):
        return self.adb("shell", shlex.join(args), **kwargs)

    def connect(self):
        if re.fullmatch(r"(?:\d+\.){3}\d+:\d+", self.serial):
            subprocess.run(["adb", "connect", self.serial], check=True, timeout=35, env=ENV)
        if self.adb("get-state") != "device":
            raise RuntimeError("Test device is offline")
        self.api = int(self.shell("getprop", "ro.build.version.sdk"))
        print(f"Connected to {self.serial}, API {self.api}", flush=True)

    def install(self, path, replace=False):
        flags = ["-t"]
        if self.api >= 23:
            flags.append("-g")
        if replace:
            flags.append("-r")
        if "Success" not in self.adb("install", *flags, str(path), timeout=180):
            raise RuntimeError(f"Installation failed for {path.name}")

    @contextlib.contextmanager
    def installed(self, app, runner=None, keep=False):
        # Do not take ownership of a previous installation, even on a test phone.
        packages = set(self.shell("pm", "list", "packages", PKG).splitlines())
        for name in (PKG, TEST):
            if "package:" + name in packages:
                raise RuntimeError(f"{name} already installed. Refusing to overwrite existing data.")
        with contextlib.ExitStack() as cleanup:
            for name, path in ((PKG, app), (TEST, runner)):
                if path:
                    self.install(path)
                    cleanup.callback(self.uninstall, name)
            yield
            if keep:
                self.shell("am", "force-stop", PKG)
                cleanup.pop_all()

    def uninstall(self, name):
        if name not in (PKG, TEST) or "Success" not in self.adb("uninstall", name, timeout=90):
            raise RuntimeError(f"Could not remove {name}")


def instrumentation_passed(output):
    # am instrument can exit 0 after a crash or with no matching tests.
    return bool(re.search(r"^OK \([1-9]\d* tests?\)\s*$", output, re.M)
                and not re.search(r"FAILURES!!!|INSTRUMENTATION_(?:FAILED|ABORTED)|Process crashed", output))


def run_cli(main):
    try:
        main()
    except (OSError, RuntimeError, ValueError, subprocess.SubprocessError) as error:
        raise SystemExit(str(error)) from None
