#!/usr/bin/env bash
# Archive builds require a checked source revision and manifest; git builds use the checkout.
set -euo pipefail
cd -- "$(dirname -- "$0")"
if [[ -e SHA256SUMS || -e SOURCE-REVISION.txt ]]; then
    [[ -f SHA256SUMS && -f SOURCE-REVISION.txt ]] || { echo 'Source archive is missing its checksum manifest or revision' >&2; exit 1; }
    revision=$(cat SOURCE-REVISION.txt)
    [[ "$revision" =~ ^[0-9a-f]{40}$ ]] || { echo 'Invalid source revision' >&2; exit 1; }
    grep -Eq '^[0-9a-f]{64}  (\./)?SOURCE-REVISION\.txt$' SHA256SUMS || { echo 'Source revision not covered by manifest' >&2; exit 1; }
    sha256sum --strict -c SHA256SUMS >/dev/null
    echo "PASS source archive integrity: $revision"
else
    [[ -d .git || -f .git ]] && git rev-parse --verify HEAD >/dev/null || { echo 'No source archive manifest or git checkout' >&2; exit 1; }
    echo "Git checkout: $(git rev-parse HEAD)"
fi
