#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "$0")"
bash VERIFY_SOURCE.sh
if [[ -x ./gradlew && -f gradle/wrapper/gradle-wrapper.jar ]]; then G=./gradlew; else G=${GRADLE:-gradle}; fi
if ! command -v "$G" >/dev/null 2>&1; then echo 'Gradle 8.10.2 is required. Install it or set GRADLE=/path/to/gradle.' >&2; exit 2; fi
# Reject Debian's legacy system Gradle before running expensive regression gates.
version_output=$("$G" --version)
version=$(awk '$1 == "Gradle" {print $2; exit}' <<< "$version_output")
if [[ ! "$version" =~ ^8\.[0-9]+(\.[0-9]+)?$ ]] || [[ $(printf '%s\n' 8.10.2 "$version" | sort -V | head -n 1) != 8.10.2 ]]; then
    printf 'Unsupported Gradle %s; use Gradle 8.10.2 (or a compatible newer 8.x release).\n' "${version:-unknown}" >&2
    exit 2
fi
bash TEST_CORE.sh
"$G" --no-daemon :app:compileDebugJavaWithJavac
"$G" --no-daemon :core:check :app:lintDebug :app:lintRelease :app:assembleDebug :app:assembleDebugAndroidTest
mkdir -p dist
cp app/build/outputs/apk/debug/app-debug.apk dist/VectorDraw-039-debug.apk
{ printf 'Build: 039 (0.39.0)\n'; printf 'Source revision: '; if [[ -f SOURCE-REVISION.txt ]]; then cat SOURCE-REVISION.txt; else git rev-parse HEAD; fi; if [[ -f SHA256SUMS ]]; then printf 'Source-kit manifest: '; sha256sum SHA256SUMS; fi; printf 'Build UTC: '; date -u +%FT%TZ; java -version 2>&1; "$G" --version; } > dist/BUILD-IDENTITY.txt
(cd dist; sha256sum VectorDraw-039-debug.apk BUILD-IDENTITY.txt > SHA256SUMS)
echo 'APK: dist/VectorDraw-039-debug.apk'
