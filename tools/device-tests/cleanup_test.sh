#!/bin/bash
# Host-only regression test. The mock deliberately exposes no adb or root operations.
ADB=disabled
. "$(dirname "$0")/lib.sh"
FAKE_RUN=/sdcard/Download/ApkToolHua-test.AbCd123456
TRACE=$(mktemp "$OUT/cleanup.XXXXXXXX") || exit 1
trap 'rm -f "$TRACE"' EXIT

ad() {
	case "$*" in
		"shell am force-stop $PKG") return 0 ;;
		"shell mktemp -d /sdcard/Download/ApkToolHua-test.XXXXXXXXXX") echo "$FAKE_RUN" ;;
		"shell rm -r $FAKE_RUN") echo cleanup >> "$TRACE" ;;
		*) echo "unexpected call: $*" >> "$TRACE"; return 1 ;;
	esac
}
root() { echo 'unexpected root call' >> "$TRACE"; return 1; }
device_cat() { printf '<map><string name="User_MainFolder">/Pictures</string></map>\n'; }
prefs_put() {
	if grep -q '/Pictures' "$1"; then
		echo restored >> "$TRACE"
	else
		grep -q '/Download/ApkToolHua-test.AbCd123456/export' "$1" || return 1
		echo redirected >> "$TRACE"
	fi
}

for scenario in normal failure interrupted changed; do
	: > "$TRACE"
	(
		trap test_cleanup EXIT
		trap 'exit 130' TERM
		prefs_save
		case "$scenario" in
			normal) exit 0 ;;
			failure) exit 1 ;;
			interrupted) kill -TERM "$BASHPID" ;;
			changed) RUN_DIR=/sdcard/Download/ApkToolHua-test.XyZ9876543 ;;
		esac
	)
	status=$?
	expected=$'redirected\nrestored\ncleanup'
	case "$scenario" in
		normal) [ "$status" = 0 ] || exit 1 ;;
		failure) [ "$status" = 1 ] || exit 1 ;;
		interrupted) [ "$status" = 130 ] || exit 1 ;;
		changed) expected=$'redirected\nrestored' ;;
	esac
	[[ "$(cat "$TRACE")" = "$expected" ]] || { cat "$TRACE"; exit 1; }
	echo "cleanup $scenario: PASS"
done
