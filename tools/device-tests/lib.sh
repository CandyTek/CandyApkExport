#!/bin/bash
# Shared helpers for the device tests. Requires a rooted device, Node.js, and curl.
export MSYS_NO_PATHCONV=1 NO_PROXY='*'

# pwd -W gives real Windows paths in Git Bash, which native tools like adb.exe need.
real_pwd() { pwd -W 2>/dev/null || pwd; }
TESTS_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && real_pwd)"
ROOT_DIR="$(cd "$TESTS_DIR/../.." && real_pwd)"
OUT="${TEST_OUT:-$ROOT_DIR/build/device-tests}"
EXPECTED="$TESTS_DIR/expected"
PKG=com.lrqibazc.apkexport
PORT="${TEST_PORT:-18099}"
PF="/data/data/$PKG/shared_prefs/${PKG}_preferences.xml"
APK_DEBUG="$ROOT_DIR/app/build/outputs/apk/debug/ApkToolHua.apk"
mkdir -p "$OUT" "$EXPECTED"

if [ -z "$ADB" ]; then
	SDK="${ANDROID_HOME:-$(sed -n 's/^sdk.dir=//p' "$ROOT_DIR/local.properties" 2>/dev/null | tr -d '\r' | sed 's/\\:/:/; s/\\\\/\//g')}"
	ADB="$SDK/platform-tools/adb"
	[ -x "$ADB" ] || [ -x "$ADB.exe" ] || ADB=adb
fi

ad() { "$ADB" ${ANDROID_SERIAL:+-s "$ANDROID_SERIAL"} "$@"; }
pause() { ad shell sleep "${1:-1.5}"; }
root() { ad shell "su -c '$1'"; }
device_cat() { ad exec-out su -c "cat $1"; }

require_device() {
	[ "$(root id 2>/dev/null | grep -c 'uid=0')" = 1 ] || { echo "A rooted device is required. Set ANDROID_SERIAL if several are connected."; exit 2; }
	ad shell pm path "$PKG" >/dev/null 2>&1 || { echo "$PKG isn't installed."; exit 2; }
}

# Every file written by the app stays under this run's export folder.
# Keep preferences in private storage, never on shared storage or in test reports.
RUN_DIR=""; OWNED_DIR=""; EXPORT_DIR=""; PREF_BACKUP=""; PREF_TEMP=""
prefs_save() {
	ad shell am force-stop "$PKG" || exit 2
	local dir
	dir=$(ad shell 'mktemp -d /sdcard/Download/ApkToolHua-test.XXXXXXXXXX' | tr -d '\r')
	[[ "$dir" =~ ^/sdcard/Download/ApkToolHua-test\.[a-zA-Z0-9]{10}$ ]] || { echo 'Cannot reserve a test directory'; exit 2; }
	RUN_DIR="$dir"
	OWNED_DIR="$dir"
	PREF_TEMP="/data/local/tmp/${dir##*/}.xml"
	local copy
	copy=$(mktemp "$OUT/prefs.XXXXXXXX") || exit 2
	if ! device_cat "$PF" > "$copy" || ! grep -qE '</map>|<map[[:space:]]*/>' "$copy"; then
		rm -f "$copy"
		echo 'Open the app once before testing'
		exit 2
	fi
	PREF_BACKUP="$copy"
	prefs_reset
}
prefs_put() {
	local owner
	owner=$(root "stat -c %u:%g $PF" | tr -d '\r')
	[[ "$owner" =~ ^[0-9]+:[0-9]+$ ]] || return 1
	ad shell am force-stop "$PKG" || return 1
	ad push "$1" "$PREF_TEMP" >/dev/null || return 1
	root "cp $PREF_TEMP $PF && chown $owner $PF && chmod 660 $PF && rm $PREF_TEMP"
}
prefs_reset() { # optional export subfolder, upload switch, range switch
	local sub="${1:-export}"
	[[ "$sub" =~ ^[[:alnum:]_-]+$ && -n "$RUN_DIR" && -s "$PREF_BACKUP" ]] || exit 2
	EXPORT_DIR="$RUN_DIR/$sub"
	node "$TESTS_DIR/prefs.js" "$PREF_BACKUP" "$PREF_BACKUP.new" "${EXPORT_DIR#/sdcard}" "$PORT" "${2:-false}" "${3:-false}" || exit 2
	prefs_put "$PREF_BACKUP.new" || exit 2
}
exported_files() { ad shell "find $EXPORT_DIR -type f 2>/dev/null" | tr -d '\r'; }
test_cleanup() {
	local result=0
	trap - INT TERM HUP
	close_forward
	if [[ -n "$PREF_BACKUP" ]]; then
		rm -f "$PREF_BACKUP.new"
		if prefs_put "$PREF_BACKUP"; then
			rm -f "$PREF_BACKUP"
		else
			echo "Preferences could not be restored. Backup: $PREF_BACKUP" >&2
			result=1
		fi
	fi
	rotation_restore
	if [[ "$RUN_DIR" = "$OWNED_DIR" && "$RUN_DIR" =~ ^/sdcard/Download/ApkToolHua-test\.[a-zA-Z0-9]{10}$ ]]; then
		ad shell rm -r "$RUN_DIR" || result=1
		OWNED_DIR=""
	fi
	[ "$result" = 0 ] || exit 1
}

# Only remove a forward that this run installed. Test services bind to the device loopback interface.
FORWARDED=""
open_forward() {
	ad forward --no-rebind "tcp:$PORT" "tcp:$PORT" >/dev/null || exit 2
	FORWARDED="$PORT"
	U="http://127.0.0.1:$PORT"
	J=$(mktemp "$OUT/cookies.XXXXXXXX") || exit 2
}
close_forward() {
	if [[ -n "$FORWARDED" ]]; then
		ad forward --remove "tcp:$FORWARDED" >/dev/null 2>&1
		rm -f "$J"
		FORWARDED=""
	fi
}
pair_browser() {
	local code response
	ad shell uiautomator dump "$RUN_DIR/pair.xml" >/dev/null || return 1
	code=$(ad exec-out cat "$RUN_DIR/pair.xml" | sed -nE 's/.*text="(一次性码|One-time code|配对码|Pairing code) ([0-9]{8})".*/\2/p' | tr -d '\r\n')
	[[ "$code" =~ ^[0-9]{8}$ ]] || { echo 'No pairing code on the share screen'; return 1; }
	response=$(printf 'code=%s' "$code" | curl -fsS -m 15 -H 'X-Requested-With: XMLHttpRequest' \
		-c "$J" --data-binary @- "$U/dologin") || return 1
	[[ "$response" == *'"status":0'* ]] || return 1
}
token_for() {
	curl -fsS -m 15 -b "$J" -G --data-urlencode "filename=$1" "$U/createDownloadLink" |
		node -pe 'JSON.parse(require("fs").readFileSync(0, "utf8")).token || ""'
}

# --- Rotation ------------------------------------------------------------------------------------------------------
ROT_AUTO=""; ROT_USER=""
rotation_lock() {
	ROT_AUTO=$(ad shell settings get system accelerometer_rotation | tr -d '\r')
	ROT_USER=$(ad shell settings get system user_rotation | tr -d '\r')
	ad shell settings put system accelerometer_rotation 0
	ad shell settings put system user_rotation 0
}
rotation_restore() {
	[ -n "$ROT_AUTO" ] || return 0
	ad shell settings put system user_rotation "$ROT_USER"
	ad shell settings put system accelerometer_rotation "$ROT_AUTO"
}

# --- App and UI --------------------------------------------------------------------------------------------------------
launch() { ad shell am force-stop "$PKG"; ad shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; pause "${1:-4}"; }
wake() { ad shell input keyevent KEYCODE_WAKEUP; ad shell wm dismiss-keyguard; }
back() { ad shell input keyevent KEYCODE_BACK; pause 1; }
ui_snap() { # writes $OUT/ui/<name>.xml and .png
	mkdir -p "$OUT/ui"
	ad shell uiautomator dump "$RUN_DIR/ui.xml" >/dev/null 2>&1
	ad exec-out cat "$RUN_DIR/ui.xml" > "$OUT/ui/$1.xml"
	ad exec-out screencap -p > "$OUT/ui/$1.png"
}
# Finds a control by id, text, or description, so tests work at any screen size. Args: regex snapshot [package] [index]
ui_xy() { node "$TESTS_DIR/uiparse.js" "$OUT/ui/$2.xml" "${3:-$PKG}" find "$1" "${4:-0}"; }
ui_tap() {
	local xy; xy=$(ui_xy "$@")
	[ -n "$xy" ] || { echo "NOT FOUND: $1"; return 1; }
	ad shell input tap $xy
}
# Long-presses a control. Args: regex snapshot [index]
ui_hold() {
	local xy; xy=$(ui_xy "$1" "$2" "$PKG" "${3:-0}")
	[ -n "$xy" ] || { echo "NOT FOUND: $1"; return 1; }
	ad shell input swipe $xy $xy 900
}
# Taps the action bar's navigation button, which has no id of its own.
ui_tap_home() { ad shell input tap $(node "$TESTS_DIR/uiparse.js" "$OUT/ui/$1.xml" "$PKG" home); }
mark_crashes() { CRASH_START=$(ad shell "date +%m-%d\\ %H:%M:%S.000" | tr -d '\r'); }
crash_count() { ad logcat -d -b crash -T "$CRASH_START" | grep -c 'FATAL EXCEPTION'; }
crash_summary() { ad logcat -d -b crash -T "$CRASH_START" | tr -d '\r' | grep -E 'Caused by|AndroidRuntime.*(Exception|Error):' | head -6 | cut -c1-170; }

# --- Expected results --------------------------------------------------------------------------------------------------
# Compares a result with its checked-in expectation. Run with UPDATE=1 to accept the new result.
check_expected() {
	local name="$1" actual="$2" expected="$EXPECTED/$1.txt"
	if [ "$UPDATE" = 1 ]; then cp "$actual" "$expected"; echo "$name: expectation updated"; return 0; fi
	[ -f "$expected" ] || { echo "$name: no expectation yet; run with UPDATE=1"; return 1; }
	if diff "$expected" "$actual" > "$OUT/$name.diff"; then echo "$name: PASS"; return 0; fi
	echo "$name: FAIL ($(grep -c '^[<>]' "$OUT/$name.diff") differing lines, in $OUT/$name.diff)"
	head -30 "$OUT/$name.diff" | cut -c1-150
	return 1
}
