#!/bin/bash
# Launches every activity with no input and reports crashes. Screens must cope with a missing or bad intent.
. "$(dirname "$0")/lib.sh"
require_device
SDK_DIR="$(dirname "$(dirname "$(command -v "$ADB" || echo "$ADB")")")"
AAPT2=$(ls -d "$SDK_DIR"/build-tools/*/ 2>/dev/null | sort -V | tail -1)aapt2
[ -x "$AAPT2" ] || [ -x "$AAPT2.exe" ] || { echo "aapt2 not found under $SDK_DIR"; exit 2; }

COMPONENTS=$("$AAPT2" dump xmltree --file AndroidManifest.xml "$APK_DEBUG" | tr -d '\r' | awk '
	/E: activity/ { want = 1; next }
	want && /android:name\(/ { match($0, /="[^"]+"/); print substr($0, RSTART + 2, RLENGTH - 3); want = 0 }' | sort -u)

wake
trap test_cleanup EXIT
trap 'exit 130' INT TERM HUP
prefs_save
: > "$OUT/smoke.txt"
for c in $COMPONENTS; do
	mark_crashes
	ad shell am force-stop "$PKG"
	root "am start -W -n $PKG/$c" >/dev/null 2>&1
	pause 2
	if [ "$(crash_count)" != 0 ]; then
		echo "CRASH ${c#$PKG.}: $(crash_summary | grep -m1 'Caused by' | cut -c1-110)" | tee -a "$OUT/smoke.txt"
	else
		echo "ok ${c#$PKG.}" >> "$OUT/smoke.txt"
	fi
done
ad shell am force-stop "$PKG"
CRASHES=$(grep -c '^CRASH' "$OUT/smoke.txt")
echo "smoke: $(wc -l < "$OUT/smoke.txt") activities, $CRASHES crashed"
[ "$CRASHES" = 0 ]
