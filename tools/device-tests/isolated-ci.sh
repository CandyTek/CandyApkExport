#!/bin/bash
# Only the fresh CI emulator. Resolve one serial before any installation.
set -euo pipefail
serial=$(adb get-serialno | tr -d '\r')
[[ $(adb -s "$serial" shell getprop ro.kernel.qemu | tr -d '\r') == 1 ]]
api=$(adb -s "$serial" shell getprop ro.build.version.sdk | tr -d '\r')
prompts=()
if (( api >= 29 )); then
    prompts+=(--emulator-prompts)
fi
python3 tools/devtest.py --device "$serial" --prebuilt --r8 "${prompts[@]}"
if (( api >= 26 )); then
    python3 tools/smoke.py --device "$serial" --deterministic
fi
