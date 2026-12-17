#!/bin/bash
# Builds and installs the app, then runs every device test. Set UPDATE=1 to accept new expected results.
# RELEASE=1 tests an R8-minified build signed with keystore.properties, then puts the debug build back.
. "$(dirname "$0")/lib.sh"
cd "$ROOT_DIR" || exit 2

bash ./gradlew --console=plain ${GRADLE_ARGS:-} :app:assembleDebug :app:testDebugUnitTest ${RELEASE:+:app:assembleRelease} > "$OUT/build.log" 2>&1
if ! grep -q '^BUILD SUCCESSFUL' "$OUT/build.log"; then
	grep -E 'error:|FAILED|tests completed|Missing class' "$OUT/build.log" | cut -c1-160 | head -30
	echo "Build failed; nothing was tested."
	exit 1
fi

install_apk() { ad install -r -t --no-incremental "$1" 2>&1 | tail -1 | grep -q Success || { echo "Install failed: $1"; exit 1; }; }

sign_release() {
	[ -f "$ROOT_DIR/keystore.properties" ] || { echo "RELEASE=1 needs keystore.properties."; exit 2; }
	local sdk bt signer
	sdk="$(dirname "$(dirname "$ADB")")"
	bt=$(ls -d "$sdk"/build-tools/*/ | sort -V | tail -1)
	signer="$bt/apksigner"; [ -f "$signer.bat" ] && signer="$signer.bat"
	# Values stay in environment variables, so they never appear in a command line or log.
	local line key value
	while IFS= read -r line; do
		case "$line" in \#*|'') continue ;; esac
		key="${line%%=*}"; value="${line#*=}"
		export "KS_$key=$value"
	done < <(tr -d '\r' < "$ROOT_DIR/keystore.properties")
	"$bt/zipalign" -f 4 "$ROOT_DIR/app/build/outputs/apk/release/ApkToolHua.apk" "$OUT/release-aligned.apk" || return 1
	"$signer" sign --ks "$KS_storeFile" --ks-pass env:KS_storePassword --ks-key-alias "$KS_keyAlias" \
		--key-pass env:KS_keyPassword --out "$OUT/release-signed.apk" "$OUT/release-aligned.apk" || return 1
	unset KS_storePassword KS_keyPassword
}

if [ -n "$RELEASE" ]; then
	sign_release || { echo "Couldn't sign the release build."; exit 1; }
	install_apk "$OUT/release-signed.apk"
	echo "Testing the release build ($(wc -c < "$OUT/release-signed.apk") bytes)"
else
	install_apk "$APK_DEBUG"
fi

STATUS=0
for t in ${TESTS:-smoke http ui screens export split}; do
	bash "$TESTS_DIR/$t.sh" || STATUS=1
done
[ -n "$RELEASE" ] && install_apk "$APK_DEBUG"
[ "$STATUS" = 0 ] && echo "ALL PASSED" || echo "SOME TESTS FAILED"
exit $STATUS
