# Contributing

## Building

1. Run `git submodule update --init --recursive` to check out the pinned updater. Use JDK 17, Android SDK 35 and Build Tools 34.0.0. Run `bash gradlew :app:assembleDebug` or use Android Studio.
2. Optional: to sign debug builds with your own key, copy `keystore.properties.example` to `keystore.properties`.
   Without it, debug builds use the standard Android debug key. Never commit that file or a keystore.

## Reproducing a clean build

Clone with `git clone --recurse-submodules https://github.com/CandyTek/CandyApkExport.git`. A plain `git archive` only records the parent tree and omits submodule contents. Keep local configuration out of the archive. Select a JDK 17 installation for both the wrapper and the IDE, then check `bash gradlew --version`. Install `platforms;android-35`, `build-tools;34.0.0` and `platform-tools` using SDK Manager.

```sh
bash gradlew --no-daemon :app:archiveApks :app:assembleDebugAndroidTest \
  :updater:testDebugUnitTest :updater:lintDebug :app:coverageDebug :app:testReleaseUnitTest :app:lintDebug \
  :icebox-sdk:assembleDebug :icebox-sdk:assembleRelease
python3 -m unittest discover -s tools -p 'test_*.py'
python3 tools/quality.py
```

- If `sdk.dir` points at an old machine, correct the ignored `local.properties` or omit it in the clean checkout and set `ANDROID_HOME`. Verify that `platforms/android-35/android.jar` exists in the selected SDK.
- If R8 reports missing Java or Android base classes, check the wrapper JVM, SDK, platform JAR and Gradle caches first. Stop old daemons with `bash gradlew --stop` and retry the clean build with `--no-daemon --stacktrace`. Inspect the release runtime classpath and the generated missing-rules report if it still fails. Avoid global warning suppressions. Use `--offline` only with a populated cache.
- Stable outputs for device scripts remain under `app/build/outputs/apk/{debug,release}/ApkToolHua.apk`. `:app:archiveApks` creates versioned copies in `app/build/archives`. Archive names describe Gradle signing configuration. Verify the actual signature before distribution.

## Signing and release records

Debug uses Android's generated key unless an existing optional debug keystore is configured. The isolated test build has a separate application ID and signs both variants with a debug key. The split fixture has its own disposable key. Keep production signing separate. The ordinary Release build is unsigned.

Use an access-controlled local signing environment or a protected CI job without command tracing. Mount the keystore outside the checkout. Supply `RELEASE_STORE`, `RELEASE_ALIAS`, `RELEASE_STORE_PASSWORD` and `RELEASE_KEY_PASSWORD` via the job's secret manager or a local protected session. Keep passwords out of command arguments and shell history. The example uses the RC4 filename.

```sh
bt="$ANDROID_HOME/build-tools/34.0.0"
unsigned=app/build/archives/ApkToolHua-2.0-rc.4-14-release-unsigned.apk
signed=build/release/CandyApkExport.apk
mkdir -p build/release
"$bt/zipalign" -c 4 "$unsigned" &&
"$bt/apksigner" sign --ks "$RELEASE_STORE" --ks-key-alias "$RELEASE_ALIAS" \
  --ks-pass env:RELEASE_STORE_PASSWORD --key-pass env:RELEASE_KEY_PASSWORD \
  --out "$signed" "$unsigned" &&
"$bt/apksigner" verify --verbose --print-certs "$signed" &&
"$bt/aapt" dump badging "$signed" | head -n 1
sha256sum "$signed"
git rev-parse HEAD
```

Compare the package ID and certificate SHA-256 against a trusted earlier APK. Check that the version code increases. On a dedicated test device, check an in-place upgrade with `adb -s SERIAL install -r "$signed"`, the existing launcher shortcut, hidden apps, preferences, export and sharing. Record the commit, version, APK SHA-256, certificate fingerprint and validation results. Keep the signed APK and matching R8 mapping in restricted storage. Do not archive keystores, passwords, session variables, signing configuration or raw test artifacts. Clear the signing environment when finished.

Before publishing an APK, review [third-party notices](THIRD_PARTY_NOTICES.md), [reporting guidance](SECURITY.md) and [upgrade and rollback notes](CHANGELOG.md). Confirm the signing certificate, version code, upgrade result and checksums for the exact build being distributed.

## GitHub update assets

The app checks public releases of `CandyTek/CandyApkExport`. Keep the production ID, signer and universal metadata (`lite`, `universal`). Increment `versionCode` for every upgrade. Use the exact `versionName` prefixed with `v` for the release tag. For example, mark `v2.0-rc.4` as a pre-release and use `v2.0` for a later stable release with a higher version code.

After signing and checking the certificate against a trusted previous build, run the following command locally.

```sh
python3 tools/prepare_update.py build/release/CandyApkExport.apk
```

The script checks the signature, package, build type, version and metadata. It writes `updates.json` beside the APK without publishing anything. It does not establish that the signing certificate belongs to the project. Attach the signed APK as `CandyApkExport.apk`. The updater expects its exact name, byte count and SHA-256 digest. Regenerate the index after any signing or APK change.

The optional fallback reads `updates.json` from the latest stable release only. Attach the stable index there. If preview updates must also work during API outages, publish a JSON array containing both verified entries in that same asset. Normal checks use the GitHub API.

## Project layout

| Module | Contents |
|---|---|
| `app` | The application |
| `updater` | RC Updater library from the pinned `github-rc-updater-android` submodule |
| `apk-parser` | Vendored APK and binary XML parser |
| `photoview` | Vendored zoomable image view |
| `icebox-sdk` | Standalone IceBox client SDK for future freeze support. CI builds it separately from the app. |

Packages in `app`, under `com.lrqibazc.apkexport`:

| Package | Contents |
|---|---|
| `common` | Constants and app-wide state |
| `data` | Local persistence |
| `model` | Plain data classes |
| `sort` | App list comparators |
| `provider` | Content providers |
| `server` | Embedded HTTP file server and its screens |
| `transfer` | Device-to-device file transfer and its screens |
| `ui.base` | Base activities |
| `ui.main` | Main app list |
| `ui.detail` | App details and related lists |
| `ui.viewer` | File, ZIP, source, image, and text viewers |
| `ui.settings` | Settings, appearance, and about screens |
| `ui.share` | APK and market link sharing |
| `ui.install` | Installing `.apks` bundles |
| `util` | Helpers with no better home |
| `view` | Custom views and preferences |

Put code in the feature it belongs to. Add to `util` only when it's used across features.

`MainActivity` delegates features to controller classes in `ui.main`, such as `SortDrawerController` and
`AppMenuSheets`. They reach the screen through a `host` reference. Add new main screen features as a controller, not to
the activity. Click handlers named in layout XML (`android:onClick`) must stay on the activity.

## Coding standards

**Language and dependencies**
- `app` is Java only. Tests can use whatever languages and tools suit them.
- `targetSdk` stays at 29 by design, for direct file access.

**Formatting** (set up in `.editorconfig`)
- Tabs for indentation, LF line endings, 120 columns.
- Keep reformatting in separate commits from logic changes.

**Naming**
- Classes use `UpperCamelCase`; packages are lowercase.
- Screens end in `Activity`, and names describe the feature. Avoid suffixes like `2` or `Test`.
- Constants use `UPPER_SNAKE_CASE`; other fields and methods use `lowerCamelCase`.

**Code**
- New screens use View Binding, not `findViewById`.
- User-visible text goes in `strings.xml`.
- Close streams with try-with-resources.
- Catch specific exceptions, and don't swallow them silently.
- Run background work on an executor rather than a new `Thread`.
- Delete unused code rather than commenting it out; Git keeps the history.

## Compatibility rules

These break existing users if changed:
- `applicationId` (`com.lrqibazc.apkexport`) and the signing key.
- The `.activities.MainActivity` launcher alias in `AndroidManifest.xml`, which keeps home screen icons working.
- Preference keys and the preferences file name.

## Before opening a pull request

Run `bash gradlew :app:assembleDebug :app:testDebugUnitTest :app:testReleaseUnitTest :app:lintDebug`, then
`bash gradlew :app:assembleRelease :icebox-sdk:assembleDebug`. Run `python3 tools/devtest.py --device SERIAL --full`
on an awake, unlocked test device (API 26+). Use `--r8` for the instrumentation subset on API 21–25.
See the [test guide](docs/TESTING.md) for isolation and cleanup. The [rooted suite](tools/device-tests/README.md) is optional.
Release builds use R8, so classes reached only through reflection may need a keep rule.
