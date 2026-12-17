import hashlib
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

from prepare_update import ASSET, index, version_from


class UpdateIndexTest(unittest.TestCase):
    header = "package: name='com.lrqibazc.apkexport' versionCode='14' versionName='2.0-rc.4'"
    metadata = ('A: android:name(0x01010003)="com.rc.updater.edition"\n'
                'A: android:value(0x01010024)="lite"\n'
                'A: android:name(0x01010003)="com.rc.updater.abi"\n'
                'A: android:value(0x01010024)="universal"')

    def test_index_matches_the_asset_and_tag(self):
        self.assertEqual(("2.0-rc.4", 14), version_from(self.header, self.metadata))
        with TemporaryDirectory() as folder:
            apk = Path(folder) / ASSET
            apk.write_bytes(b"example")
            doc = index(apk, "2.0-rc.4")
            self.assertEqual("v2.0-rc.4", doc["tag_name"])
            self.assertTrue(doc["prerelease"])
            self.assertFalse(index(apk, "2.0")["prerelease"])
            [asset] = doc["assets"]
            self.assertEqual("CandyApkExport.apk", asset["name"])
            self.assertEqual("https://github.com/CandyTek/CandyApkExport/releases/download/v2.0-rc.4/CandyApkExport.apk",
                             asset["browser_download_url"])
            self.assertEqual("sha256:" + hashlib.sha256(b"example").hexdigest(), asset["digest"])
            self.assertEqual(7, asset["size"])
            with self.assertRaises(ValueError):
                index(apk.rename(Path(folder) / "unrelated.apk"), "2.0")

    def test_rejects_incompatible_apks(self):
        for bad in [self.header + "\napplication-debuggable", self.header.replace("apkexport", "apkexport.p2test"),
                    self.header.replace("-rc.4", " RC4")]:
            with self.assertRaises(ValueError):
                version_from(bad, self.metadata)
        for bad in ["", self.metadata.replace("lite", "all"), self.metadata.replace("universal", "x86")]:
            with self.assertRaises(ValueError):
                version_from(self.header, bad)
