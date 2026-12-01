#!/usr/bin/env bash
# Exercise the archive provenance guard without Gradle or the Android SDK.
set -euo pipefail
cd -- "$(dirname -- "$0")"
root=$(mktemp -d); trap 'rm -rf "$root"' EXIT
cp VERIFY_SOURCE.sh "$root/"
cd "$root"
reject(){ if bash VERIFY_SOURCE.sh >check.log 2>&1; then echo "Unexpected acceptance: $1" >&2; exit 1; fi; }
reject 'no provenance'
printf '%040d\n' 1 > SOURCE-REVISION.txt
reject 'missing manifest'
printf 'source data\n' > data.txt
sha256sum data.txt > SHA256SUMS
reject 'uncovered revision'
sha256sum SOURCE-REVISION.txt data.txt > SHA256SUMS
bash VERIFY_SOURCE.sh
printf 'modified data\n' > data.txt
reject 'changed source'
printf 'source data\n' > data.txt
rm SOURCE-REVISION.txt
reject 'missing revision'
printf 'not-a-revision\n' > SOURCE-REVISION.txt
sha256sum SOURCE-REVISION.txt data.txt > SHA256SUMS
reject 'invalid revision'
echo 'PASS source integrity: valid archive accepted; six invalid cases rejected'
