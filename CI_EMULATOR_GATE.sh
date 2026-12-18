#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "$0")"
api=${1:?Expected API level}
actual=$(adb shell getprop ro.build.version.sdk | tr -d '\r')
[[ "$api" == "$actual" ]] || { echo "Unexpected API $actual (expected $api)" >&2; exit 1; }
{ printf 'Source revision: %s\n' "${GITHUB_SHA:-local}"; adb shell getprop ro.build.version.release; adb shell getprop ro.build.version.sdk; } | tee DEVICE-CI.txt
bash TEST_ANDROID_DEVICE.sh 2>&1 | tee -a DEVICE-CI.txt
grep -q 'PATHFINDER_SMOKE_PASS:' DEVICE-CI.txt
if grep -q 'NATIVE_GEOMETRY_SKIPPED:\|PATHFINDER_SMOKE_FAIL:' DEVICE-CI.txt; then echo 'Native geometry skipped or failed' >&2; exit 1; fi
# Android 14+ reads native results as exact cubics; Android 10-13 uses the flattened fallback.
if [[ "$api" -lt 34 ]]; then
    grep -q 'NATIVE_GEOMETRY: Path.approximate fallback' DEVICE-CI.txt
else
    grep -q 'NATIVE_GEOMETRY: PathIterator' DEVICE-CI.txt
fi
