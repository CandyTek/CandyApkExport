"""Build and test ApkToolHua on ONE isolated device, following CandyReader's devtest workflow."""
import argparse
import json
import re
import subprocess
import sys
import unittest
from xml.etree import ElementTree

import performance
import smoke
from device import (Device, ENV, NS, PKG, ROOT, RUNNER, apk, gradle, instrumentation_passed,
                    isolated_build, report_dir, run_cli)

R8_TEST = NS + ".ui.share.ShareSmokeTest," + NS + ".ui.settings.UpdateEntryTest"
PROMPT_TEST = NS + ".ui.settings.StoragePromptTest"


def host():
    tests = unittest.TestLoader().discover(str(ROOT / "tools"), pattern="test_*.py")
    result = unittest.TextTestRunner().run(tests)
    if not result.wasSuccessful() or result.testsRun == len(result.skipped):
        raise RuntimeError("Host script tests failed or no tests ran")
    counts = {"python": result.testsRun - len(result.skipped)}
    gradle(":updater:testDebugUnitTest", ":updater:lintDebug", ":app:coverageDebug", ":app:testReleaseUnitTest", ":app:lintDebug")
    for variant in ("Debug", "Release"):
        path = ROOT / f"app/build/test-results/test{variant}UnitTest"
        count = sum(int(result.get("tests")) - int(result.get("skipped", 0))
                    for result in (ElementTree.parse(f).getroot() for f in path.glob("TEST-*.xml")))
        if count == 0:
            raise RuntimeError("No JVM tests for " + variant)
        counts[variant] = count
        print(f"{variant}: {count} JVM tests passed", flush=True)
    subprocess.run([sys.executable, "tools/quality.py"], cwd=ROOT, env=ENV, check=True)
    return counts


def instrument(device, output, classes):
    # Run opt-in benchmarks and paired transfers separately, outside the normal test count.
    args = ["-e", "class", classes] if classes else ["-e", "notClass", performance.CLASS + "#measure," +
            NS + ".transfer.PairedTransferTest#paired," + PROMPT_TEST]
    report = device.shell("am", "instrument", "-w", *args, RUNNER, timeout=300)
    output.write_text(report + "\n", encoding="utf-8")
    print(report, flush=True)
    return instrumentation_passed(report)


def storage_prompt(device, folder):
    # On a fresh CI device only. Do not interact with system windows on connected phones.
    if device.api < 29 or device.shell("getprop", "ro.kernel.qemu") != "1":
        raise ValueError("Storage dialog testing requires an API 29+ disposable emulator")
    for permission in smoke.STORAGE:
        device.shell("pm", "revoke", PKG, permission)
    output = device.shell("am", "instrument", "-w", "-e", "emulatorStoragePrompt", "true",
                          "-e", "class", PROMPT_TEST, RUNNER, timeout=90)
    (folder / "storage-prompt.txt").write_text(output + "\n", encoding="utf-8")
    print(output, flush=True)
    if not instrumentation_passed(output) or "OK (1 test)" not in output:
        raise RuntimeError("Storage permission prompt failed")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--device", help="serial or IPv4[:port], defaults to DEVICE or ANDROID_SERIAL")
    parser.add_argument("classes", nargs="?", help="fully qualified class[#method], comma-separated")
    parser.add_argument("--emulator-prompts", action="store_true", help="test storage dialogs on a disposable emulator")
    parser.add_argument("--r8", action="store_true", help="also test the optimized APK's share screen")
    parser.add_argument("--full", action="store_true", help="host, all instrumentation, R8, performance and smoke")
    parser.add_argument("--keep", action="store_true", help="leave the two isolated APKs for uidrive after success")
    modes = parser.add_mutually_exclusive_group()
    modes.add_argument("--host-only", action="store_true", help="Python, JVM, coverage and lint without adb")
    modes.add_argument("--build-only", action="store_true", help="prepare isolated APKs without adb")
    modes.add_argument("--prebuilt", action="store_true", help="use already built isolated APKs (CI)")
    args = parser.parse_args()
    if args.classes and (args.full or args.host_only or args.build_only or not re.fullmatch(
            r"[\w.$]+(?:#\w+)?(?:,[\w.$]+(?:#\w+)?)*", args.classes)):
        parser.error("Use a test class or class#method filter only with a device test run")
    if args.full and (args.keep or args.prebuilt or args.host_only):
        parser.error("--full needs fresh builds and automatic cleanup")
    if args.emulator_prompts and (args.keep or args.build_only or args.host_only or args.classes):
        parser.error("--emulator-prompts requires the isolated device suite with automatic cleanup")
    full_run = args.full and not args.build_only
    folder = report_dir("full") if full_run else None
    results = {"passed": False} if full_run else {}
    try:
        run(args, folder, results)
        if full_run:
            results["passed"] = True
    finally:
        if full_run:
            (folder / "results.json").write_text(json.dumps(results, indent=2), encoding="utf-8")
            print("Full report:", folder / "results.json", flush=True)


def run(args, folder, results):
    if args.host_only or args.full:
        results["host"] = host()
    if args.host_only:
        return
    r8 = args.r8 or args.full
    if not args.build_only:
        device = Device(args.device)
        device.connect()
        if args.full and device.api < 26:
            raise ValueError("Full smoke requires API 26 or later. Use --r8 on older devices.")
    if not args.prebuilt:
        if args.build_only and args.full:
            isolated_build("-PsmokeLeaks", ":app:assembleDebug")
            apk("debug")
        isolated_build("-PupdateFixture", ":app:stageUpdateFixture")
        # The test runner must not depend on desugared library methods removed from the R8 APK.
        isolated_build("-PisolatedRunnerOnly", ":app:assembleDebugAndroidTest")
        isolated_build(":app:assembleDebug", *([":app:assembleRelease"] if r8 else []))
    app, runner = apk("debug"), apk("androidTest/debug")
    release = apk("release") if r8 else None
    if args.build_only:
        return
    folder = folder or report_dir("instrumentation")
    with device.installed(app, runner, keep=args.keep):
        results["debug"] = instrument(device, folder / "debug.txt", args.classes)
        if args.emulator_prompts and results["debug"]:
            storage_prompt(device, folder)
            results["storage_prompt"] = True
        if args.full and results["debug"]:
            results["performance"] = performance.measure(device, 1)
        if release:
            device.install(release, replace=True)
            results["r8"] = instrument(device, folder / "r8.txt", R8_TEST)
        if not args.full:
            (folder / "results.json").write_text(json.dumps(results, indent=2), encoding="utf-8")
        if not results["debug"] or not results.get("r8", True):
            raise SystemExit("Instrumentation failed. See " + str(folder))
    if args.full:
        results["smoke"] = smoke.run_suite(device, folder / "smoke")
        if any(value is False for value in results["smoke"].values()):
            raise SystemExit("Smoke failed. See " + str(folder / "smoke"))


if __name__ == "__main__":
    run_cli(main)
