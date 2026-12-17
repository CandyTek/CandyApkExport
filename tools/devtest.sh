#!/bin/sh
# Single-device entry point, compatible with CandyReader's DEVICE=... sh tools/devtest.sh [class].
set -eu
cd "$(dirname "$0")/.."
if command -v python3 >/dev/null 2>&1 && python3 -V >/dev/null 2>&1; then
    exec python3 tools/devtest.py "$@"
fi
exec python tools/devtest.py "$@"
