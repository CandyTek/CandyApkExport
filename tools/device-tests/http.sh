#!/bin/bash
# Only use the test directory and the loopback listener created for this run.
. "$(dirname "$0")/lib.sh"
require_device
trap test_cleanup EXIT
trap 'exit 130' INT TERM HUP
wake
prefs_save
open_forward
FAILED=0
AJAX='X-Requested-With: XMLHttpRequest'
UPLOAD="$OUT/upload.txt"
printf 'uploaded-body' > "$UPLOAD"

expect() {
	if [[ "$2" = "$3" ]]; then
		echo "ok   $1"
	else
		echo "FAIL $1"
		FAILED=$((FAILED + 1))
	fi
}
status() {
	local response
	response=$(curl -sS -m 15 -o "$OUT/status.bin" -w '%{http_code}' "$@") || return 1
	printf '%s' "$response"
}
start_share() {
	root "am start -n $PKG/.ui.share.ApkShareActivity --ei refresh1 1 --ez loopbackOnly true $1" >/dev/null || exit 1
	pause 3
}
paired() { pair_browser || { echo 'Browser pairing failed'; exit 1; }; }
upload() { curl -fsS -m 15 -b "$J" -H "$AJAX" -F "file=@$UPLOAD" "$U/upload"; }

prefs_reset http false true
D="$EXPORT_DIR/WebShare"
ad shell "mkdir -p $D/sub && printf abcdef > $D/sample.txt && printf equals > $D/a=b.txt && \
	: > $D/empty.bin && printf hidden > $EXPORT_DIR/private.txt && head -c 20000 /dev/urandom > $D/data.bin" || exit 2
ad exec-out cat "$D/data.bin" > "$OUT/orig.bin"
start_share '--ei fileType 0'
expect 'anonymous listing denied' "$(status "$U/getfiles?path=/")" 401
expect 'anonymous upload denied' "$(status -H "$AJAX" -F "file=@$UPLOAD" "$U/upload")" 401
expect 'missing request header denied' "$(status -d 'code=bad' "$U/dologin")" 403
expect 'wrong code rejected' "$(curl -fsS -H "$AJAX" -d 'code=bad' "$U/dologin" | grep -c '"status":1')" 1
paired
LIST=$(curl -fsS -m 15 -b "$J" "$U/getfiles?path=..")
expect 'listing shows shared file' "$(echo "$LIST" | grep -c 'sample.txt')" 1
expect 'parent is outside the share' "$(echo "$LIST" | grep -c 'private.txt')" 0
expect 'raw directory endpoint disabled' "$(status -b "$J" "$U/root/")" 404
expect 'file names cannot contain a slash' "$(token_for '../private.txt')" ''
expect 'empty file' "$(curl -fsS -m 15 -b "$J" -o "$OUT/empty.bin" -w '%{http_code} %{size_download}' "$U/download?path=$(token_for empty.bin)")" '200 0'
expect 'equals in file name' "$(curl -fsS -m 15 -b "$J" "$U/download?path=$(token_for a=b.txt)")" equals
expect 'disabled upload' "$(upload | grep -c '"status":1')" 1
T=$(token_for data.bin)
expect 'download requires cookie' "$(status "$U/download?path=$T")" 401
curl -fsS -m 15 -b "$J" "$U/download?path=$T" -o "$OUT/dl.bin" || exit 1
expect 'download is byte-exact' "$(cmp -s "$OUT/orig.bin" "$OUT/dl.bin" && echo yes)" yes
curl -fsS -m 15 -b "$J" -r 100-199 "$U/download?path=$T" -o "$OUT/r.bin" || exit 1
expect 'range is byte-exact' "$(dd if="$OUT/orig.bin" bs=1 skip=100 count=100 2>/dev/null | cmp -s - "$OUT/r.bin" && echo yes)" yes
expect 'unsatisfiable range' "$(status -b "$J" -r 30000- "$U/download?path=$T")" 416
expect 'logout' "$(status -H "$AJAX" -b "$J" -d '' "$U/logout")" 200
expect 'logout invalidates link' "$(status -b "$J" "$U/download?path=$T")" 401
paired
expect 'new browser cannot reuse link' "$(status -b "$J" "$U/download?path=$T")" 404

prefs_reset http true true
start_share '--ei fileType 0'
paired
expect 'explicitly enabled upload' "$(upload | grep -c '"status":0')" 1
expect 'uploaded bytes' "$(ad exec-out cat "$D/upload.txt")" uploaded-body
expect 'duplicate upload rejected' "$(upload | grep -c '"status":1')" 1

prefs_reset apks
OWN=$(ad shell pm path "$PKG" | tr -d '\r' | sed 's/^package://' | grep '/base.apk$' | head -1)
[[ -n "$OWN" ]] || exit 2
start_share "--ei fileType 1 --esal list1 $PKG --esal list2 AppA --esal list3 $OWN"
paired
expect 'APK mode blocks raw directory listing' "$(status -b "$J" "$U/root/")" 404
expect 'APK mode refuses unselected packages' "$(token_for 'Other (test.unselected)')" ''
T=$(token_for "AppA ($PKG)")
curl -fsS -m 30 -b "$J" "$U/download?path=$T" -o "$OUT/dl.apk" || exit 1
expect 'selected APK is byte-exact' "$(device_cat "$OWN" | cmp -s - "$OUT/dl.apk" && echo yes)" yes
[ "$FAILED" = 0 ] && echo 'http: PASS' || { echo "http: FAIL ($FAILED)"; exit 1; }
