#!/usr/bin/env bash
# Installs debug and test APKs onto the connected device; preserves app data if signatures match.
set -euo pipefail
cd -- "$(dirname -- "$0")"
G=${GRADLE:-gradle}; if [[ -x ./gradlew && -f gradle/wrapper/gradle-wrapper.jar ]]; then G=./gradlew; fi
command -v "$G" >/dev/null; command -v adb >/dev/null
"$G" --no-daemon :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
result=$(adb shell am instrument -w com.vectordraw.app.test/com.vectordraw.app.PathfinderSmokeRunner)
printf '%s\n' "$result"
# Since 036 every API level runs native geometry (Android 10-13 through the flattened fallback).
grep -q 'PATHFINDER_SMOKE_PASS:' <<< "$result"
! grep -q 'PATHFINDER_SMOKE_FAIL:' <<< "$result"
