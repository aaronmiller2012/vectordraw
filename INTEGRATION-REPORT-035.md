# VectorDraw 035 — Hermes reconciliation

## Inputs and method
- Uploaded `VectorDraw-023-Complete(3).zip` SHA-256 `e74e7a77d03ee89d0c2015ea6b9d6a59bf35cd7c1383a35d7cf318429354ee4d`: identical to the earlier `VectorDraw-023-Complete.zip`.
- Outer 023 SHA256SUMS verifies the included APK and BUILD-IDENTITY.txt. The APK hash is `224deb9ddaa0078b4b5a8316bbc740c720d7ad5c27c3bf7be4da19de002d2e79`. Signature and Android behavior were not reverified in this environment.
- Extracted the nested source and compared all 126 tracked files byte-for-byte against Git import `435067d`. Zero differences, zero missing files. Excluded build/cache files and machine-specific local.properties; no extra source was found.
- Cloned the 034 Git bundle (`b1bd693ba6845fea86cc8375d55cdd407ac00ef0`); all 168 tracked files match the 034 SourceKit exactly. Its manifest passes; its embedded TransferKit source ZIP is identical to the standalone SourceKit.
- Git baseline-to-034 diff: 67 files changed, 1,879 additions, 189 deletions. There is no independently changed Hermes branch in the supplied material. No cherry-picks or conflict resolutions were required.

## Reconciliation
Retain 034 wholesale: command registry, touch gesture handling, object selection and transform handles, right layer dock, slider controls, document capacity and viewport indexing. Preserve document codec v7, application ID and all prior gates. Do not bring in old build products, local.properties, or older versions of changed Java files. Hermes report explicitly states that only baseline qualification and release packaging were done; milestones B–L were not started. Its reported Android pass applies to 023 only.

## Release defects found and addressed
- 034 archive did not contain SOURCE-REVISION.txt although NAS_BUILD.sh attempted to read it. It could publish without meaningful committed-source metadata because the failed command substitution was inside printf. 035 generates a revision file and covers it in the SHA-256 manifest; verification requires it before build.
- CI tag verification expected SHA256SUMS in a Git checkout, although it is generated only for the SourceKit. 035 verifies the checkout identity instead and continues to verify archive manifests for extracted releases.
- Version inventory now checks diagnostic and version-name consistency as well as APK and CI names.

## Current qualification
- Portable regression: all 31 JVM suites passed on OpenJDK 21.0.12.1; inventory and independent source-provenance test passed. See CORE-REGRESSION-035.log.
- Android SDK and Gradle not available here: compile, lint, emulator matrix, physical device and actual APK signing/publishing pending. No new APK is supplied.
- No new drawing feature changes. 035 is the independent integration checkpoint. If Hermes has a newer branch, supply its actual Git bundle or source snapshot (with commit identity) for a three-way comparison against this checkpoint.
