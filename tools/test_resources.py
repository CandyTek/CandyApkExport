"""Cross-check localized resources and the callbacks Android resolves by name."""
from pathlib import Path
import re
import unittest
import xml.etree.ElementTree as ET


MAIN = Path(__file__).resolve().parents[1] / "app/src/main"
RES = MAIN / "res"
ANDROID = "{http://schemas.android.com/apk/res/android}"
FORMAT = re.compile(r"%(?:\d+\$)?[.\d]*[dsfx]")


def resources(directory):
    return {
        elem.get("name"): elem
        for file in (RES / directory).glob("*.xml")
        for elem in ET.parse(file).getroot()
        if elem.tag in ("string", "string-array", "plurals")
    }


class ResourceTest(unittest.TestCase):
    def test_english_has_matching_keys_options_and_arguments(self):
        default = resources("values")
        english = resources("values-en")
        self.assertEqual(set(english), {k for k, v in default.items()
                                        if v.get("translatable") != "false"})
        for key, translation in english.items():
            with self.subTest(key=key):
                original = default[key]
                self.assertEqual(original.tag, translation.tag)
                if original.tag == "string-array":
                    self.assertEqual(len(original), len(translation))
                if original.tag == "plurals":
                    self.assertIn("other", {e.get("quantity") for e in translation})
                    original = next(e for e in original if e.get("quantity") == "other")
                    for item in translation:
                        self.assertEqual(FORMAT.findall(original.text), FORMAT.findall(item.text))
                else:
                    self.assertEqual(sorted(FORMAT.findall("".join(original.itertext()))),
                                     sorted(FORMAT.findall("".join(translation.itertext()))))

    def test_preference_labels_and_persisted_values(self):
        default = resources("values")
        for file in (RES / "xml").glob("pref*.xml"):
            for node in ET.parse(file).iter():
                with self.subTest(file=file.name, key=node.get(ANDROID + "key")):
                    for attr, value in node.attrib.items():
                        if value and attr.split("}")[-1] in {"title", "summary", "dialogTitle", "dialogMessage"}:
                            self.assertTrue(value.startswith(("@", "?")), value)
                    entries = node.get(ANDROID + "entries")
                    values = node.get(ANDROID + "entryValues")
                    if entries and values:
                        labels = default[entries.split("/")[1]]
                        ids = default[values.split("/")[1]]
                        self.assertEqual(len(labels), len(ids))
                        self.assertEqual("false", ids.get("translatable"))

    def test_xml_callbacks_have_public_view_handlers(self):
        methods = set()
        for file in (MAIN / "java").rglob("*.java"):
            methods.update(re.findall(r"\bpublic\s+void\s+(\w+)\s*\(\s*(?:final\s+)?View\s+\w+\s*\)",
                                      file.read_text(encoding="utf-8")))
        for file in RES.glob("layout*/*.xml"):
            for node in ET.parse(file).iter():
                action = node.get(ANDROID + "onClick")
                if action:
                    self.assertIn(action, methods, f"{file.name} calls {action}")


if __name__ == "__main__":
    unittest.main()
