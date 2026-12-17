"""Drive the isolated ApkToolHua UI. Adapted from CandyReader tools/uidrive.py."""
import argparse
from dataclasses import dataclass
import os
from pathlib import Path
import re
import time
import uuid
import xml.etree.ElementTree as ET

from device import Device, LAUNCHER, PKG, SETTINGS, run_cli


@dataclass
class Node:
    rid: str
    text: str
    description: str
    x: int
    y: int
    checked: bool
    enabled: bool = False


def parse_nodes(xml):
    for element in ET.fromstring(xml).iter("node"):
        if element.get("package") != PKG:
            continue
        bounds = re.findall(r"-?\d+", element.get("bounds", ""))
        if len(bounds) != 4:
            continue
        left, top, right, bottom = map(int, bounds)
        if left < 0 or top < 0 or right <= left or bottom <= top:
            continue
        yield Node(element.get("resource-id", "").split("/")[-1], element.get("text", ""),
                   element.get("content-desc", ""), (left + right) // 2, (top + bottom) // 2,
                   element.get("checked") == "true", element.get("enabled") == "true")


class UI:
    def __init__(self, device):
        self.device = device
        self.shell = device.shell

    def front(self):
        for line in self.shell("dumpsys", "window").splitlines():
            if "mCurrentFocus=" in line:
                match = re.search(r"\s" + re.escape(PKG) + r"/([\w.]+)", line)
                return match[1].split(".")[-1] if match else ""
        return ""

    def wait_front(self, name=None, timeout=12):
        end = time.monotonic() + timeout
        while True:
            activity = self.front()
            if activity and (not name or activity == name):
                return
            if time.monotonic() >= end:
                raise RuntimeError(f"Expected {name or PKG} in foreground. Check screen and lock state.")
            time.sleep(0.4)

    def start(self, settings=False):
        output = self.shell("am", "start", "-W", "-n", SETTINGS if settings else LAUNCHER)
        if "Error:" in output:
            raise RuntimeError(output)
        self.wait_front("SettingActivity" if settings else "MainActivity")

    def nodes(self):
        # During a window transition some ROMs report success but produce no XML.
        # Only retry the read, with a fresh filename and another foreground check.
        for attempt in range(3):
            self.wait_front()
            path = "/data/local/tmp/aph-" + uuid.uuid4().hex + ".xml"
            try:
                output = self.shell("uiautomator", "dump", path)
                if "ERROR:" in output:
                    raise RuntimeError(output)
                return list(parse_nodes(self.shell("cat", path)))
            except (RuntimeError, ET.ParseError) as error:
                if attempt == 2:
                    raise RuntimeError("Cannot read the UI hierarchy: " + str(error)) from error
            finally:
                self.shell("rm", "-f", path)
            time.sleep(0.5)

    def find(self, value, timeout=15, *, exact_text=None, enabled=None):
        if not value:
            raise ValueError("An id, label or description is required")
        end = time.monotonic() + timeout
        while True:
            nodes = self.nodes()
            for node in nodes:
                if (value == node.rid and (exact_text is None or node.text == exact_text)
                        and (enabled is None or node.enabled == enabled)):
                    return node
            if exact_text is None and enabled is None:
                for node in nodes:
                    if value in node.text or value in node.description:
                        return node
            if time.monotonic() >= end:
                raise RuntimeError("UI target missing: " + value + (f" ({exact_text})" if exact_text else ""))
            time.sleep(0.4)

    def input(self, *args):
        self.wait_front()
        self.shell("input", *args)

    def tap(self, x, y, hold=False):
        x, y = str(x), str(y)
        if hold:
            self.input("swipe", x, y, x, y, "900")
        else:
            self.input("tap", x, y)
        time.sleep(0.5)

    def step(self, step):
        action, _, value = step.partition(":")
        if action in ("main", "settings"):
            self.start(action == "settings")
        elif action in ("tap", "long", "assert"):
            node = self.find(value)
            if action != "assert":
                self.tap(node.x, node.y, action == "long")
        elif action in ("xy", "longxy"):
            x, y = map(int, value.split(","))
            self.tap(x, y, action == "longxy")
        elif action == "text" and value.isascii():
            self.input("text", value.replace(" ", "%s"))
        elif action == "key":
            self.input("keyevent", value)
            time.sleep(0.4)
        elif action == "wait":
            time.sleep(float(value))
        elif action == "dump":
            for node in self.nodes():
                if value in node.rid or value in node.text or value in node.description:
                    print(node)
        elif action == "shot" and value:
            self.wait_front()
            Path(value + ".png").write_bytes(self.device.adb("exec-out", "screencap", "-p", binary=True))
        else:
            raise ValueError("Invalid UI step: " + step)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--device", default=os.getenv("UIDRIVE_DEVICE"))
    parser.add_argument("steps", nargs="+", help="main settings tap:id long:id assert:id text:ascii "
                        "xy:x,y longxy:x,y key:code wait:seconds dump[:filter] shot:name")
    args = parser.parse_args()
    target = Device(args.device)
    target.connect()
    ui = UI(target)
    for item in args.steps:
        ui.step(item)


if __name__ == "__main__":
    run_cli(main)
