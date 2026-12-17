# Rooted device tests

For normal development use [the isolated non-root suite](../../docs/TESTING.md).
The Bash scripts below predate that suite and replace the installed application.

End-to-end checks that run against a real device. They caught problems during refactoring that compiling couldn't.

## Requirements

- A rooted device with the app opened at least once. Controls are found by id, so screen size doesn't matter.
- Bash, Node.js, and curl on your computer. On Windows, use Git Bash.
- `ANDROID_SERIAL` set if several devices are connected.

## Running

```bash
bash tools/device-tests/run_all.sh                # build, install, run everything
TESTS="http ui" bash tools/device-tests/run_all.sh  # run only some tests
bash tools/device-tests/http.sh              # run one test against the installed app
UPDATE=1 bash tools/device-tests/ui.sh     # accept new results as the expectation
RELEASE=1 bash tools/device-tests/run_all.sh      # test an R8-minified release build
```

| Test | Checks |
|---|---|
| `smoke.sh` | Every activity opens with no input without crashing |
| `http.sh` | One-time pairing, scoped listing, download grants, Range, uploads and APK selection |
| `ui.sh` | Main screen: drawers, app menu, share, search, multi-select |
| `screens.sh` | App contents and file extraction, details, activity list, manifest viewer |
| `export.sh` | Real APK and icon exports |
| `split.sh` | Generated split APKs, export, sharing, browser download, cancellation, rejection, successful installation and exact installed split names |

`http.sh` checks responses directly. `ui.sh` and `screens.sh` compare against files in `expected/`. When behaviour changes on purpose, update them with
`UPDATE=1` and review the diff in the same commit.

## What they touch on the device

The rooted suite installs over the app with the same package name and force-stops it. Use a test device.
The suite changes screen rotation during UI tests and temporarily replaces the app's preference XML.
It restores the original XML and rotation on exit. If restoration fails, the error names the saved backup.

Each invocation creates a random directory under `/sdcard/Download/ApkToolHua-test.*`, directs exports there
and removes that directory only if its path still matches the one reserved for the run. The HTTP tests bind
to the device loopback interface and reserve their own ADB forward. The split test installs a randomly named
fixture app and removes it afterwards. The suite reads the crash log without clearing it.

Run `bash tools/device-tests/cleanup_test.sh` on the host to check the cleanup guards with a mock device.
Run `python3 tools/devtest.py --device SERIAL` on an awake test device for the AndroidX tests without root.
They exercise URI grants, the share screen and loopback HTTP with private fixtures.

Results and screenshots go to `build/device-tests/`. Keep that folder private.
