#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "$0")"
api=${1:?Expected API level}
actual=$(adb shell getprop ro.build.version.sdk | tr -d '\r')
[[ "$api" == "$actual" ]] || { echo "Unexpected API $actual (expected $api)" >&2; exit 1; }
{ printf 'Source revision: %s\n' "${GITHUB_SHA:-local}"; adb shell getprop ro.build.version.release; adb shell getprop ro.build.version.sdk; } | tee DEVICE-CI.txt
if [[ "$api" -lt 34 ]]; then
    VD_ALLOW_LEGACY=1 bash TEST_ANDROID_DEVICE.sh 2>&1 | tee -a DEVICE-CI.txt
    grep -q 'WORKSPACE_SMOKE_PASS:' DEVICE-CI.txt
    grep -q 'NATIVE_GEOMETRY_SKIPPED:' DEVICE-CI.txt
else
    bash TEST_ANDROID_DEVICE.sh 2>&1 | tee -a DEVICE-CI.txt
    grep -q 'PATHFINDER_SMOKE_PASS:' DEVICE-CI.txt
    ! grep -q 'NATIVE_GEOMETRY_SKIPPED:' DEVICE-CI.txt
fi
