# CandyApkExport

[简体中文](README.md)

Find installed Android apps, back up their APKs, inspect an archive or its AndroidManifest.xml, and share packages on a trusted local network.

**2.0 RC4 (14) is an unreleased candidate.** Android 5.0 (API 21) or later is required. After publication, get the signed APK from [GitHub Releases](https://github.com/CandyTek/CandyApkExport/releases) and compare its checksum with the release notes. Read the [upgrade and rollback notes](CHANGELOG.md) before updating. A build from source normally uses a different signing key. Keep the original installation if you need its private settings and database.

## Updates

Select **Settings → About → Check for updates now** to check GitHub Releases. Stable releases are the default. **Update frequency** offers daily or weekly checks on launch, or no automatic checks (the default). Intervals start with the last successful check on each channel. Pre-releases and the fallback index are independent opt-ins.

**Skip this release** silences automatic prompts for that release. **Don't remind me again** turns off automatic checks. Manual checks still work in both cases. **Update now** starts the download. You can pause, resume or return to it through **Check for updates now**. The installer becomes available after the app verifies the file digest, package name, signing certificate and version. Android asks for final confirmation. A locally built APK may use a different signing key and cannot then be updated in place from a published APK.

## Export an app

1. Review the first-run notice. Once you accept it, the app scans installed packages and caches their names locally. You can search with storage access denied. Before exporting, grant the requested access and select a writable directory in settings. Available directories depend on the Android version.
2. Search by name, pinyin or package name. Tap a result and choose **Export app**. If a shortcut runs immediately, switch back to the normal menu in settings. For a batch export, long-press a row, select more apps and tap the export button.
3. Check the export directory in the navigation drawer. The default folder is `备份ApkExport` in shared storage. Backups contain installation files only. Accounts, in-app settings and game saves stay on the original device.

<p>
  <img src="docs/images/settings.png" width="270" alt="The Customize section below Appearance on the main settings screen">
</p>

The screenshot shows the settings of the isolated test build on Android 13 in Chinese. The production application ID is `com.lrqibazc.apkexport`.

### Lists and filters

- In **Settings → Customize → List font**, choose a system font or import and preview a TTF, OTF or TTC file up to 64 MB. Each import replaces the previous local copy. You can restore the default at any time.
- SDK filters in the right drawer use the API levels of the device and installed apps. The minimum SDK filter is available on Android 7.0 and later.
- Long-press an activity to copy its class or component name, launch it, create a shortcut or open app settings. Names can still be copied when launching is restricted.

### File names and split APKs

The default pattern `?P-?C` produces `org.example.reader-12.apk` for a single APK with package name `org.example.reader` and version code 12. When the name already exists, the exporter tries suffixes such as `(1)` and `(2)`.

| Tokens | Values in order |
| --- | --- |
| `?N`, `?P` | App name, package name |
| `?V`, `?C`, `?A` | Version name, version code, batch index |
| `?Y`, `?M`, `?D` | Year, month, day |
| `?H`, `?I`, `?S` | Hour, minute, second |

A small green Android icon with stacked lines marks apps with splits. Each is exported as one `.apks` archive containing the base APK and its installed splits. Keep the archive intact. Open it in APK Exporter, review the entries and follow the system installation prompts. Splits may depend on the original device's architecture, language or display density. Install only files you trust.

## Share and receive

- **Android chooser** — Tap the app, choose **Share app** and select a destination. Press Back to cancel. The recipient gets read access to the shared file and can keep its own copy.
- **Direct transfer** — Use compatible RC4 builds on the same trusted LAN. On the receiver, open the receive screen from the drawer. On the sender, tap the app, choose **Send directly** and select the device. The receiver has 30 seconds to review the source, file names, size and destination and accept or reject the request. Tap Stop to cancel. Leave the receive screen to stop listening. Earlier protocols are incompatible.
- **Browser download** — Choose **QR code** for an app and start sharing. On the second device, scan the QR code or open the displayed URL, then enter the eight-digit pairing code. Download the file and sign out. Stop sharing on the sender and check that the notification disappears. Closing the browser tab leaves the server running.
- **Browser file transfer** — Open web file transfer from the drawer. File mode exposes only the `WebShare` subdirectory of the export directory. Put files there before downloading. Uploads are disabled by default and can be enabled in transfer settings. App mode exposes only selected packages.

Pairing codes expire after five minutes and change after login. Browser sessions last 30 minutes. Download links last five minutes and belong to the browser session that created them. Signing out revokes that session. Stopping sharing, changing the shared selection or removing all access credentials in settings invalidates previous sessions and links.

**Both LAN transfer modes use plaintext.** Discovery broadcasts the device name. Others on the network may observe traffic even when pairing and confirmation are enabled. Avoid transferring sensitive files on public networks. Market lookups and market pages send the selected package name to the corresponding site when you request them. See [permissions and data flows](docs/PRIVACY.md).

## Build and test

Use JDK 17, Android SDK 35 and Build Tools 34.0.0. The repository includes Gradle Wrapper 8.9. The minimum API is 21 and the target API is 29.

Clone with `git clone --recurse-submodules https://github.com/CandyTek/CandyApkExport.git`. GitHub source ZIPs omit the updater submodule.

```powershell
git submodule update --init --recursive
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
.\gradlew.bat :app:assembleRelease
```

On Linux and macOS, replace `.\gradlew.bat` with `bash gradlew`. Debug uses the Android debug key by default. Release produces an unsigned APK. See the [contribution guide](CONTRIBUTING.md) for signing and verification.

Use Python 3.9+ with Android SDK `platform-tools` on PATH. From the repository root, replace the example device ID with a test device's serial number or IP address.

```powershell
python tools/devtest.py --host-only
python tools/devtest.py --device emulator-5554 --full
python tools/smoke.py --list
```

Use an unlocked test device on API 26 or later for the full suite. It covers host scripts, Debug and Release unit tests, JaCoCo, Lint, AndroidX instrumentation, performance sampling, R8 sharing, UI stress and LeakCanary. Standalone instrumentation supports API 21 and later. Tests use a separate application ID and remove the test installation on exit by default. Read `build/device-tests/full-*/results.json` for the summary. See the [test guide](docs/TESTING.md) and [device test instructions](tools/device-tests/README.md) for individual scenarios.

## Feedback and licensing

Remove personal information before reporting a problem in [Issues](https://github.com/CandyTek/CandyApkExport/issues). Read [SECURITY.md](SECURITY.md) before reporting a security issue. Keep pairing codes, private APKs, complete logs and sensitive reproduction steps out of public reports. See the [code of conduct](CODE_OF_CONDUCT.md).

Freezing uses Brevent. The separate `icebox-sdk` module can be built with `bash gradlew :icebox-sdk:assembleDebug`. See the [GPLv3 license](LICENSE) and [third-party notices](THIRD_PARTY_NOTICES.md).
