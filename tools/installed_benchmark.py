"""Install independent, permission-free benchmark APKs temporarily. Use dedicated test devices only."""
import argparse
from concurrent.futures import ThreadPoolExecutor
import ipaddress
import os
from pathlib import Path
import subprocess
import tempfile

from device import Device, ROOT, run_cli
from performance import measure


def build(folder, index):
    sdk = Path(os.environ["ANDROID_HOME"])
    tools = sdk / "build-tools/34.0.0"
    directory = folder / str(index)
    directory.mkdir()
    apk = directory / "fixture.apk"
    package = f"org.apktoolhua.bench.sample{index:03}"
    manifest = directory / "AndroidManifest.xml"
    manifest.write_text(f"""<manifest xmlns:android="http://schemas.android.com/apk/res/android"
            package="{package}" android:versionName="1" android:versionCode="1">
        <uses-sdk android:minSdkVersion="21" android:targetSdkVersion="29"/>
        <application android:hasCode="false" android:label="Benchmark {index:03}"/>
    </manifest>""", encoding="utf-8")
    subprocess.run([tools / ("aapt2.exe" if os.name == "nt" else "aapt2"), "link", "-I",
                    sdk / "platforms/android-35/android.jar", "--manifest", manifest, "-o", apk], check=True)
    subprocess.run(["java", "-jar", tools / "lib/apksigner.jar", "sign", "--ks",
                    Path.home() / ".android/debug.keystore", "--ks-pass", "pass:android",
                    "--ks-key-alias", "androiddebugkey", "--v4-signing-enabled", "false", apk], check=True)
    return package, apk


def benchmark(device, fixtures, runs):
    device.connect()
    if device.shell("pm", "list", "packages", "org.apktoolhua.bench."):
        raise RuntimeError("Benchmark namespace already in use")
    installed = []
    try:
        for package, apk in fixtures:
            if "Success" not in device.adb("install", "--no-incremental", str(apk), timeout=90):
                raise RuntimeError("Fixture installation failed")
            installed.append(package)
            if len(installed) % 50 == 0:
                print(device.api, "installed", len(installed), flush=True)
        summary = measure(device, runs, device.serial.split(":")[0],
                          output=ROOT / f"build/performance-api{device.api}.json")
        if summary["installedCount"] < len(fixtures):
            raise RuntimeError("Missing installed packages in benchmark")
    finally:
        failures = []
        for package in installed:
            try:
                if "Success" not in device.adb("uninstall", package, timeout=60):
                    failures.append(package)
            except RuntimeError:
                failures.append(package)
        if failures:
            raise RuntimeError("Inspect remaining benchmark packages: " + str(failures))
        print(device.api, "removed", len(installed), flush=True)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("devices", nargs="+", type=ipaddress.IPv4Address, help="test device IPv4 addresses")
    parser.add_argument("--runs", type=int, default=5)
    args = parser.parse_args()
    if len(set(args.devices)) != len(args.devices) or args.runs < 1:
        parser.error("Choose distinct devices and a positive number of runs")
    with tempfile.TemporaryDirectory(dir=ROOT / "build") as directory, ThreadPoolExecutor(4) as pool:
        fixtures = list(pool.map(lambda i: build(Path(directory), i), range(301)))
        results = [pool.submit(benchmark, Device(str(ip)), fixtures, args.runs) for ip in args.devices]
        for result in results:
            result.result()


if __name__ == "__main__":
    run_cli(main)
