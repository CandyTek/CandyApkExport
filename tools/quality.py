"""Summarize AGP reports. The comparison snapshot never suppresses lint findings."""
import argparse
from collections import Counter, defaultdict
from hashlib import sha256
import json
from pathlib import Path
import xml.etree.ElementTree as ET

REPORTS = Path("app/build/reports")
REFERENCE = Path(__file__).with_name("quality.json")


def findings():
	result = defaultdict(list)
	for issue in ET.parse(REPORTS / "lint-results-debug.xml").iter("issue"):
		path = issue.find("location").get("file").replace("\\", "/").split("/app/")[-1]
		key = [path, issue.get("message"), issue.get("errorLine1", "").strip()]
		result[issue.get("id")].append(sha256(json.dumps(key).encode()).hexdigest()[:16])
	return {rule: sorted(keys) for rule, keys in result.items()}


def branches():
	counts = defaultdict(Counter)
	report = ET.parse(REPORTS / "jacoco/coverageDebug/coverageDebug.xml")
	for package in report.iter("package"):
		name = package.get("name")
		group = "apk-parser" if name.startswith("com/jaredrummler/") else name.split("/")[3]
		for counter in package.findall("counter[@type='BRANCH']"):
			for key in ("covered", "missed"):
				counts[group][key] += int(counter.get(key))
	if set(counts) != {"apk-parser", "server", "transfer", "util", "sort", "ui"}:
		raise ValueError(f"Incomplete JaCoCo report: {list(counts)}")
	return counts


def main():
	parser = argparse.ArgumentParser()
	parser.add_argument("--record", action="store_true")
	args = parser.parse_args()
	current = {"branches": branches(), "lint": findings()}
	if args.record:
		REFERENCE.write_text(json.dumps(current, sort_keys=True, indent=2) + "\n", encoding="utf8")
	old = json.loads(REFERENCE.read_text(encoding="utf8"))
	print("| JVM branches | Covered | Missed | Coverage | Previous |")
	print("| --- | ---: | ---: | ---: | ---: |")
	for group, c in sorted(current["branches"].items()):
		def rate(count):
			return count["covered"] * 100 / sum(count.values())
		previous = old["branches"].get(group)
		baseline = f"{rate(previous):.2f}%" if previous else "-"
		print(f"| {group} | {c['covered']} | {c['missed']} | {rate(c):.2f}% | {baseline} |")
	print("\n| Lint rule | Current | Added | Removed |")
	print("| --- | ---: | ---: | ---: |")
	for rule in sorted(old["lint"].keys() | current["lint"].keys()):
		before, now = (Counter(s["lint"].get(rule, [])) for s in (old, current))
		print(f"| {rule} | {sum(now.values())} | {sum((now-before).values())} | {sum((before-now).values())} |")


if __name__ == "__main__":
	main()
