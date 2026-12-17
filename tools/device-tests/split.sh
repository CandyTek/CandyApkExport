#!/bin/bash
# Tests split APK support end to end with a generated split app: export, browser download, bundle install, and launch.
. "$(dirname "$0")/lib.sh"
require_device
FIX_PKG=""
F=$(mktemp -d "$OUT/split-fixture.XXXXXXXX") || exit 2
FAILED=0

cleanup() {
	[ -z "$FIX_PKG" ] || ad shell pm uninstall "$FIX_PKG" >/dev/null 2>&1
	ad shell am force-stop "$PKG"
	test_cleanup
}
trap cleanup EXIT
trap 'exit 130' INT TERM HUP
expect() { if [ "$2" = "$3" ]; then echo "ok   $1"; else echo "FAIL $1: expected '$3', got '$2'"; FAILED=$((FAILED + 1)); fi; }
tap() { ui_tap "$@" || FAILED=$((FAILED + 1)); }
entries() { unzip -Z1 "$1" 2>/dev/null | sort | tr '\n' ' ' | sed 's/ $//'; }

build_fixture() {
	local sdk bt jar sep=":"
	# aapt2 separates split options with ; on Windows.
	case "$OS" in Windows*) sep=";" ;; esac
	sdk="$(dirname "$(dirname "$ADB")")"
	bt=$(ls -d "$sdk"/build-tools/*/ | sort -V | tail -1)
	jar=$(ls "$sdk"/platforms/android-*/android.jar | sort -V | tail -1)
	mkdir -p "$F/res/values" "$F/res/values-xhdpi" "$F/compiled"
	cat > "$F/AndroidManifest.xml" <<-EOF
		<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="$FIX_PKG" android:versionCode="1" android:versionName="1.0">
		  <uses-sdk android:minSdkVersion="21" android:targetSdkVersion="29"/>
		  <application android:label="@string/n" android:hasCode="false"/>
		</manifest>
	EOF
	echo '<resources><string name="n">AT Split Test</string><dimen name="d">1dp</dimen></resources>' > "$F/res/values/v.xml"
	echo '<resources><dimen name="d">2dp</dimen></resources>' > "$F/res/values-xhdpi/v.xml"
	"$bt/aapt2" compile --dir "$F/res" -o "$F/compiled/res.zip" 2>/dev/null
	"$bt/aapt2" link -I "$jar" --manifest "$F/AndroidManifest.xml" -o "$F/base.apk" --split "$F/split_config.xhdpi.apk$sep""xhdpi" "$F/compiled/res.zip" || return 1
	[ -f "$F/fixture.keystore" ] || "${JAVA_HOME:+$JAVA_HOME/bin/}keytool" -genkeypair -keystore "$F/fixture.keystore" -storepass fixture -keypass fixture -alias a -keyalg RSA -keysize 2048 -validity 3650 -dname CN=fixture >/dev/null 2>&1
	local signer="$bt/apksigner"; [ -f "$signer.bat" ] && signer="$signer.bat"
	for a in base split_config.xhdpi; do
		"$signer" sign --ks "$F/fixture.keystore" --ks-pass pass:fixture --min-sdk-version 21 --out "$F/$a.signed.apk" "$F/$a.apk" 2>/dev/null || return 1
		mv -f "$F/$a.signed.apk" "$F/$a.apk"; rm -f "$F/$a.signed.apk.idsig"
	done
}

wake
prefs_save
FIX_PKG="com.lrqibazc.apktest.split${RUN_DIR##*.}"
if ad shell pm path "$FIX_PKG" | grep -q package:; then FIX_PKG=""; exit 2; fi
rotation_lock
build_fixture || { echo "split: couldn't build the test app"; exit 1; }
ad install-multiple -t --no-incremental "$F/base.apk" "$F/split_config.xhdpi.apk" 2>&1 | tail -1 | grep -q Success || { echo "split: couldn't install the test app"; exit 1; }
expect "fixture installed as splits" "$(ad shell pm path $FIX_PKG | grep -c .)" 2
mark_crashes

# Export through the UI: find the app with search, open its menu, and export it.
launch 5
ui_snap s0; tap "^search$" s0; pause 1; ad shell input text "$FIX_PKG"; pause 2
ui_snap s1; tap itemLinearLayoutShadows1 s1; pause 2
ui_snap s2; tap clickMenuButtonBackup s2; pause 5
FILE=$(exported_files | grep -E '\.apks$' | head -1)
expect "split app exports as a bundle" "$([ -n "$FILE" ] && echo yes)" yes
if [ -n "$FILE" ]; then
	ad exec-out cat "$FILE" > "$OUT/export.apks"
	expect "bundle holds base and split" "$(entries "$OUT/export.apks")" "base.apk split_config.xhdpi.apk"
	mkdir -p "$F/x"; (cd "$F/x" && unzip -qo "$OUT/export.apks")
	BASE_DEV=$(ad shell pm path $FIX_PKG | tr -d '\r' | sed 's/package://' | grep base.apk)
	ad exec-out su -c "cat $BASE_DEV" > "$OUT/base.dev.apk"
	expect "bundled base is byte-exact" "$(cmp -s "$F/x/base.apk" "$OUT/base.dev.apk" && echo yes)" yes
fi
back; back

# Sharing offers the bundle, not the base APK alone.
launch 5
ui_snap s0; tap "^search$" s0; pause 1; ad shell input text "$FIX_PKG"; pause 2
ui_snap s1; tap itemLinearLayoutShadows1 s1; pause 2
ui_snap s2; tap clickMenuButtonShare s2; pause 4
ui_snap s2b
expect "share sheet offers the bundle" "$(grep -c '\.apks' "$OUT/ui/s2b.xml" | sed -E 's/^[1-9][0-9]*$/yes/')" yes
back; back; back

# Browser download through APK sharing
prefs_reset browser
open_forward
BASE_DEV=$(ad shell pm path $FIX_PKG | tr -d '\r' | sed 's/package://' | grep base.apk)
root "am start -n $PKG/.ui.share.ApkShareActivity --ei fileType 1 --ei refresh1 1 --ez loopbackOnly true --esal list1 $FIX_PKG --esal list2 Split --esal list3 $BASE_DEV" >/dev/null 2>&1; pause 3
pair_browser || exit 1
T=$(token_for "Split ($FIX_PKG)")
curl -fsS -m 30 -b "$J" -D "$OUT/h.txt" "$U/download?path=$T" -o "$OUT/dl.apks"
expect "browser gets a bundle" "$(entries "$OUT/dl.apks")" "base.apk split_config.xhdpi.apk"
expect "browser file name ends in .apks" "$(tr -d '\r' < "$OUT/h.txt" | grep -ic 'filename=.*\.apks')" 1
ad shell am force-stop "$PKG"; prefs_reset

# Reinstall from the bundle, going through the system's confirmation.
if [ -f "$OUT/export.apks" ]; then
	ad shell pm uninstall "$FIX_PKG" >/dev/null 2>&1
	expect "fixture removed before reinstall" "$(ad shell pm path $FIX_PKG 2>/dev/null | grep -c .)" 0
	ad push "$OUT/export.apks" $RUN_DIR/input.apks >/dev/null 2>&1
	root "am start -a android.intent.action.VIEW -d file://$RUN_DIR/input.apks -n $PKG/.ui.install.OpenBundleActivity" >/dev/null 2>&1; pause 2
	ui_snap cancel; tap bundleInstallCancel cancel; pause 2
	expect "cancel leaves fixture uninstalled" "$(ad shell pm path "$FIX_PKG" 2>/dev/null | grep -c .)" 0
	# Valid container with invalid APK bytes. It must never install the fixture.
	printf 'not apk' > "$F/invalid.apk"
	(cd "$F" && "${JAVA_HOME:+$JAVA_HOME/bin/}jar" cf invalid.apks invalid.apk)
	ad push "$F/invalid.apks" "$RUN_DIR/invalid.apks" >/dev/null 2>&1
	root "am start -a android.intent.action.VIEW -d file://$RUN_DIR/invalid.apks -n $PKG/.ui.install.OpenBundleActivity" >/dev/null 2>&1; pause 2
	ui_snap invalid; tap bundleInstallConfirm invalid; pause 5
	ui_snap rejected
	expect "invalid APK reports failure" "$(grep -Ec '安装失败|Install failed|Installation failed' "$OUT/ui/rejected.xml")" 1
	expect "failed install leaves fixture absent" "$(ad shell pm path "$FIX_PKG" 2>/dev/null | grep -c .)" 0
	back
	root "am start -a android.intent.action.VIEW -d file://$RUN_DIR/input.apks -n $PKG/.ui.install.OpenBundleActivity" >/dev/null 2>&1; pause 2
	ui_snap s3; tap bundleInstallConfirm s3; pause 4
	# Depending on the device, the system may ask to confirm; a rooted device's installer shows in another package.
	ui_snap s4
	for INSTALLER in com.android.packageinstaller com.google.android.packageinstaller; do
		XY=$(node "$TESTS_DIR/uiparse.js" "$OUT/ui/s4.xml" "$INSTALLER" find "button1|^安装$|^(Install|INSTALL)$")
		[ -n "$XY" ] && { ad shell input tap $XY; pause 4; break; }
	done
	pause 3
	expect "bundle reinstalls with both APKs" "$(ad shell pm path $FIX_PKG 2>/dev/null | grep -c .)" 2
	expect "installed package and splits" "$(ad shell pm path "$FIX_PKG" | tr -d '\r' | sed 's|.*/||' | sort | paste -sd ' ' -)" "base.apk split_config.xhdpi.apk"
	ui_snap s5
	expect "app reports success" "$(grep -Ec '安装完成|Installation complete' "$OUT/ui/s5.xml")" 1
fi

# A file that isn't a bundle must fail cleanly.
ad logcat -d -b crash | grep -q 'FATAL EXCEPTION' && crash_summary
printf 'not a zip' > "$OUT/bad.apks"; ad push "$OUT/bad.apks" $RUN_DIR/input.apks >/dev/null 2>&1
root "am force-stop $PKG; am start -a android.intent.action.VIEW -d file://$RUN_DIR/input.apks -n $PKG/.ui.install.OpenBundleActivity" >/dev/null 2>&1; pause 3
ui_snap s6
expect "bad bundle is rejected" "$(grep -Ec '没有可安装|No installable APKs' "$OUT/ui/s6.xml")" 1

expect "no crashes" "$(crash_count)" 0
[ "$FAILED" = 0 ] && echo "split: PASS" || { echo "split: FAIL ($FAILED)"; exit 1; }
