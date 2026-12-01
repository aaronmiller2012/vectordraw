#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "$0")"
# Every *Gate.java must be invoked both by the portable JVM runner and Gradle check.
while IFS= read -r -d '' file; do
    class=$(basename "$file" .java)
    grep -Fq "com.vectordraw.core.$class" TEST_CORE.sh || { echo "Missing core runner: $class" >&2; exit 1; }
    grep -Fq "com.vectordraw.core.$class" core/build.gradle || { echo "Missing Gradle gate: $class" >&2; exit 1; }
done < <(find core/src/test/java -name '*Gate.java' -print0)
if grep -R -nE '^[[:space:]]*import[[:space:]]+(android\.|androidx\.)' core/src/main/java; then
    echo 'Android dependency leaked into core' >&2; exit 1
fi
code=$(sed -nE 's/.*versionCode ([0-9]+);.*/\1/p' app/build.gradle)
[[ "$code" =~ ^[0-9]+$ ]]
printf -v build '%03d' "$code"
grep -Fq "VectorDraw-$build-debug.apk" BUILD_ANDROID.sh
grep -Fq "Build: $build" BUILD_ANDROID.sh
grep -Fq "VectorDraw-$build-debug" .github/workflows/android.yml
grep -Fq "build=$build" app/src/main/java/com/vectordraw/app/MainActivity.java
grep -Fq "versionName '0.$code.0'" app/build.gradle
if grep -Eq '<uses-permission([[:space:]>]|-sdk)' app/src/main/AndroidManifest.xml; then
    echo 'Unexpected Android permission in offline app' >&2; exit 1
fi
if grep -R -n 'TYPE_CLASS_NUMBER' app/src/main/java; then
    echo 'Scalar numeric keyboard field reintroduced; use NumericSlider' >&2; exit 1
fi
echo "PASS release inventory: build $build; core independent; gate runners aligned"
