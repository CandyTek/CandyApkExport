"""Generate the optional fallback index next to the final signed APK. Does not upload anything."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess

REPOSITORY = "CandyTek/CandyApkExport"
ASSET = "CandyApkExport.apk"
PACKAGE = "com.lrqibazc.apkexport"
VERSION = re.compile(r"[0-9]{1,9}(?:\.[0-9]{1,9}){1,3}(?:-(?:alpha|beta|rc)(?:[.-]?[0-9]{1,9})?)?")


def version_from(badging, manifest):
    header = re.match(r"package: name='([^']+)' versionCode='(\d+)' versionName='([^']+)'", badging)
    if not header or header[1] != PACKAGE or "application-debuggable" in badging:
        raise ValueError("Expected the non-debuggable production package")
    if not VERSION.fullmatch(header[3]):
        raise ValueError("The APK versionName is not a supported release version")
    metadata = dict(re.findall(r'android:name\([^)]+\)="(com\.rc\.updater\.\w+)"[^\n]*\n'
                               r'[^\n]+android:value\([^)]+\)="(\w+)"', manifest))
    if metadata.get("com.rc.updater.edition") != "lite" or metadata.get("com.rc.updater.abi") != "universal":
        raise ValueError("Expected RC Updater metadata for the universal APK")
    return header[3], int(header[2])


def index(apk, version):
    size = apk.stat().st_size
    if apk.name != ASSET or not 0 < size <= 2_147_483_648:
        raise ValueError(f"Expected {ASSET} with a valid size")
    digest = hashlib.sha256()
    with apk.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    tag = "v" + version
    return {"tag_name": tag, "prerelease": "-" in version, "assets": [{
        "name": ASSET, "size": size, "digest": "sha256:" + digest.hexdigest(),
        "browser_download_url": f"https://github.com/{REPOSITORY}/releases/download/{tag}/{ASSET}",
    }]}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path, help=f"path to the signed {ASSET}")
    parser.add_argument("--build-tools", type=Path,
                        default=Path(os.environ.get("ANDROID_HOME", "")) / "build-tools/34.0.0")
    args = parser.parse_args()
    apk = args.apk
    tools = args.build_tools
    aapt = tools / ("aapt2.exe" if os.name == "nt" else "aapt2")
    try:
        subprocess.run(["java", "-jar", tools / "lib/apksigner.jar", "verify", apk], check=True)
        badging = subprocess.check_output([aapt, "dump", "badging", apk]).decode("utf-8", "replace")
        manifest = subprocess.check_output([aapt, "dump", "xmltree", apk, "--file", "AndroidManifest.xml"])
        version, code = version_from(badging, manifest.decode("utf-8", "replace"))
        doc = index(apk, version)
        output = apk.with_name("updates.json")
        output.write_text(json.dumps(doc, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        print(f"{doc['tag_name']} (versionCode {code})  {doc['assets'][0]['digest']}  {output}")
    except (OSError, ValueError, subprocess.CalledProcessError) as error:
        parser.error(str(error))


if __name__ == "__main__":
    main()
