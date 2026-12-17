#!/bin/bash
# Drives the screens reached from an app's menu: APK contents, its drawer, file extraction, details, and activities.
. "$(dirname "$0")/lib.sh"
require_device
R="$OUT/screens.txt"; : > "$R"
FAILED=0

cleanup() {
	ad shell am force-stop "$PKG"
	test_cleanup
}
trap cleanup EXIT
trap 'exit 130' INT TERM HUP
step() {
	ui_snap "$1"
	echo "== $1" >> "$R"
	node "$TESTS_DIR/uiparse.js" "$OUT/ui/$1.xml" "$PKG" dump >> "$R"
}
tap() { ui_tap "$@" || { echo "  at step: $2"; FAILED=$((FAILED + 1)); }; }
# Opens this app's own menu, so the results don't depend on what else is installed.
open_own_menu() {
	prefs_reset; launch
	ui_snap own; tap "^search$" own; pause 1; ad shell input text "$PKG"; pause 2
	ui_snap own2; tap itemLinearLayoutShadows1 own2; pause 2
	ui_snap own3
}

wake
prefs_save
rotation_lock
mark_crashes

# APK contents
open_own_menu
tap btn_bottomsh_more01 own3; pause 2; ui_snap own4; tap "提取资源" own4; pause 4; step 20-zip-viewer
# The drawer opens by itself on the first visit, so close it to reach the list.
back
step 21-zip-list; cp "$OUT/ui/21-zip-list.xml" "$OUT/ui/z1.xml"
ui_hold tv_app_name z1 1; pause 2; step 22-zip-multi
tap browseapplistImageButton2 22-zip-multi; pause 5
step 23-zip-exported
EXTRACTED=$(exported_files | grep -c .)
echo "== zip extraction wrote files: $([ "$EXTRACTED" -gt 0 ] && echo yes)" >> "$R"
back; back

# App details
open_own_menu
tap "更多信息" own3; pause 3; step 30-app-detail
back

# Activity list
open_own_menu
tap btn_bottomsh_more01 own3; pause 2; ui_snap own4; tap "活动列表" own4; pause 3; step 31-activity-list
back

# Manifest viewer: saves the manifest and checks it belongs to the app that was opened.
check_manifest() { # package, step name
	prefs_reset "$2"; launch
	ui_snap own; tap "^search$" own; pause 1; ad shell input text "$1"; pause 2
	ui_snap own2; tap itemLinearLayoutShadows1 own2; pause 2
	ui_snap own3; tap btn_bottomsh_more01 own3; pause 2; ui_snap own4; tap "查看AM文件" own4; pause 4
	step "$2"
	tap save1 "$2"; pause 3
	local saved; saved=$(exported_files | grep -E 'xml$|txt$' | head -1)
	local declared=""
	[ -n "$saved" ] && declared=$(ad exec-out cat "$saved" | tr -d '\r' | grep -m1 -oE 'package="[^"]+"')
	echo "== manifest of $1 declares: $declared" >> "$R"
	back; back
}
check_manifest "$PKG" 32-own-manifest
check_manifest com.android.shell 33-other-manifest

CRASHES=$(crash_count)
echo "screens: $(grep -c '^== ' "$R") steps, $CRASHES crashes, $FAILED missing controls"
[ "$CRASHES" = 0 ] || crash_summary
[ "$FAILED" = 0 ] || { echo "screens: FAIL (controls missing; expectation not checked)"; exit 1; }
check_expected screens "$R" && [ "$CRASHES" = 0 ]
