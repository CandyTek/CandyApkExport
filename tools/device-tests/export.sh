#!/bin/bash
# Runs real exports through the UI and checks the files they write. Removes only the files it created.
. "$(dirname "$0")/lib.sh"
require_device

FAILED=0

cleanup() {
	ad shell am force-stop "$PKG"
	test_cleanup
}
trap cleanup EXIT
trap 'exit 130' INT TERM HUP
tap() { ui_tap "$@" || FAILED=$((FAILED + 1)); }
expect() { if [ "$2" = "$3" ]; then echo "ok   $1"; else echo "FAIL $1: expected $3, got $2"; FAILED=$((FAILED + 1)); fi; }

wake
prefs_save
rotation_lock
mark_crashes

# One APK from the app menu
launch
ui_snap e0; tap itemLinearLayoutShadows1 e0; pause 2; ui_snap e1; tap clickMenuButtonBackup e1; pause 8
FILE=$(exported_files | grep -E '\.(apk|apks)$' | head -1)
expect "APK export writes a file" "$([ -n "$FILE" ] && echo yes)" yes
if [ -n "$FILE" ]; then
	ad exec-out cat "$FILE" > "$OUT/export.apk"
	expect "export is a valid archive" "$(unzip -l "$OUT/export.apk" 2>/dev/null | grep -cE 'AndroidManifest.xml|base.apk' | sed -E 's/^[1-9][0-9]*$/yes/')" yes
fi

# One icon through multi-select
launch
ui_snap e0; ui_hold itemLinearLayoutShadows1 e0 1; pause 2; ui_snap e2; tap btnBottomBarMore e2; pause 2
ui_snap e3; tap "导出图标" e3; pause 2; ui_snap e4; tap "系统默认的图标" e4; pause 6
expect "icon export writes one image" "$(exported_files | grep -cE '\.(png|jpg|webp)$')" 1

expect "no crashes" "$(crash_count)" 0
[ "$(crash_count)" = 0 ] || crash_summary
[ "$FAILED" = 0 ]
