"""Measure only the isolated build. No package lists, file names or device addresses are logged."""
import argparse
import json
import re
import socket
import statistics
import threading
import time

from device import Device, LAUNCHER, NS, PKG, ROOT, RUNNER, TEST, instrumentation_passed, run_cli
from uidrive import UI

CLASS = NS + ".ui.main.ListDeviceTest"


def serve(listener, peer):
	with listener:
		listener.settimeout(45)
		client, address = listener.accept()
		with client:
			if address[0] == peer:
				client.settimeout(10)
				client.sendall(bytes(8 * 1024 * 1024))


def swipe_coordinates(size):
	# Preserve the original 1080x1920 gesture on other portrait displays.
	sizes = re.findall(r"(\d+)x(\d+)", size)
	if not sizes:
		raise RuntimeError("Cannot determine the display size")
	w, h = map(int, sizes[-1])
	return str(round(w * 510 / 1080)), round(h * 1500 / 1920), round(h * 420 / 1920)


def measurements(output):
	if not instrumentation_passed(output) or "OK (1 test)" not in output:
		raise RuntimeError("Benchmark instrumentation failed: " + output)
	sample = {k: int(v) for k, v in re.findall(r"INSTRUMENTATION_STATUS: (\w+)=(\d+)", output)
			  if k not in ("current", "numtests")}
	missing = {"oneRead", "threeReads", "detail", "search", "bind320", "export5", "apkBytes"} - sample.keys()
	if missing:
		raise RuntimeError("Missing benchmark metrics: " + ", ".join(sorted(missing)))
	return sample


def benchmark(device, peer):
	shell = device.shell
	ui = UI(device)
	args = ["am", "instrument", "-w", "-e", "benchmark", "true", "-e", "class", CLASS + "#measure"]
	if peer:
		with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as route:
			route.connect((peer, 5555))
			host = route.getsockname()[0]
		server = socket.socket()
		server.bind((host, 0))
		server.listen(1)
		args += ["-e", "host", host, "-e", "port", str(server.getsockname()[1])]
		threading.Thread(target=serve, args=(server, peer), daemon=True).start()
	sample = measurements(shell(*args, RUNNER, timeout=100))
	result = shell("am", "start", "-S", "-W", "-n", LAUNCHER)
	ui.wait_front("MainActivity")
	sample["coldMs"] = int(re.search(r"TotalTime:\s*(\d+)", result)[1])
	time.sleep(2)
	shell("dumpsys", "gfxinfo", PKG, "reset")
	pss = []
	x, bottom, top = swipe_coordinates(shell("wm", "size"))
	for y1, y2 in [(bottom, top), (top, bottom)] * 3:
		ui.input("swipe", x, str(y1), x, str(y2), "320")
		mem = shell("dumpsys", "meminfo", PKG)
		pss.append(int(re.search(r"TOTAL(?: PSS)?:?\s+(\d+)", mem)[1]))
	sample["peakSampledPssKiB"] = max(pss)
	gfx = shell("dumpsys", "gfxinfo", PKG)
	sample["frames"] = int(re.search(r"Total frames rendered: (\d+)", gfx)[1])
	sample["janky"] = int(re.search(r"Janky frames: (\d+)", gfx)[1])
	if not sample["frames"]:
		raise RuntimeError("No frames recorded. Check the screen and unlock the test device.")
	if "lan" in sample:
		sample["lanMiBps"] = round(8_000_000 / sample.pop("lan"), 2)
	return sample


def measure(device, runs, peer=None, output=None):
	for package in (PKG, TEST):
		if not device.shell("pm", "path", package).startswith("package:"):
			raise RuntimeError("Install the isolated app and instrumentation APKs first")
	samples = []
	for _ in range(runs):
		sample = benchmark(device, peer)
		print(json.dumps(sample), flush=True)
		samples.append(sample)
	summary = {key: statistics.median(s[key] for s in samples) for key in samples[0]}
	summary["peakSampledPssKiB"] = max(s["peakSampledPssKiB"] for s in samples)
	summary["api"] = device.api
	summary["runs"] = runs
	print(json.dumps(summary))
	out = output or ROOT / "build/performance.json"
	out.parent.mkdir(exist_ok=True)
	out.write_text(json.dumps(dict(samples=samples, summary=summary), indent=2), encoding="utf-8")
	return summary


def main():
	parser = argparse.ArgumentParser()
	parser.add_argument("--device", help="serial or IPv4[:port], defaults to DEVICE or ANDROID_SERIAL")
	parser.add_argument("--peer", help="IPv4 of the test phone, enables one 8 MiB LAN download per run")
	parser.add_argument("--runs", type=int, default=5)
	args = parser.parse_args()
	if args.runs < 1:
		parser.error("--runs must be positive")
	device = Device(args.device)
	device.connect()
	measure(device, args.runs, args.peer)


if __name__ == "__main__":
	run_cli(main)
