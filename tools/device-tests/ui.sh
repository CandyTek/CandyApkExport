#!/bin/bash
# Drives the main screen: drawers, menus, sharing, search, and multi-select.
# Records visible text and view ids per step. Avoids buttons that change anything on the device.
. "$(dirname "$0")/lib.sh"
require_device
R="$OUT/ui.txt"; : > "$R"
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
tap() { ui_tap "$@" || FAILED=$((FAILED + 1)); }
hold() { ui_hold "$@" || FAILED=$((FAILED + 1)); }

wake
prefs_save
rotation_lock
mark_crashes

launch; step 01-main

ui_tap_home 01-main; pause; step 02-nav-drawer
back

tap filter01 01-main; pause; step 03-sort-drawer
tap "Apk大小" 03-sort-drawer; pause 1; step 04-sort-changed
back

prefs_reset; launch
tap itemLinearLayoutShadows1 01-main; pause 2; step 05-app-menu
tap clickMenuButtonShare 05-app-menu; pause 3
ui_snap 06-share-chooser
echo "== 06-share-chooser opened: $(grep -c 'package="android"' "$OUT/ui/06-share-chooser.xml" | sed -E 's/^[1-9][0-9]*$/yes/')" >> "$R"
back; back

prefs_reset; launch
tap "^search$" 01-main; pause 1; ad shell input text com.lrq; pause 2; step 07-search
back; back

prefs_reset; launch
hold itemLinearLayoutShadows1 01-main 1; pause 2; step 08-multi-select
tap itemLinearLayoutShadows1 08-multi-select "$PKG" 2; pause 1; step 09-multi-two
tap btnBottomBarMore 09-multi-two; pause 2; step 10-multi-more
back; back

CRASHES=$(crash_count)
echo "ui: $(grep -c '^== ' "$R") steps, $CRASHES crashes, $FAILED missing controls"
[ "$CRASHES" = 0 ] || crash_summary
[ "$FAILED" = 0 ] || { echo "ui: FAIL (controls missing; expectation not checked)"; exit 1; }
check_expected ui "$R" && [ "$CRASHES" = 0 ]
