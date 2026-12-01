# VectorDraw 016 — Workspace reliability and production candidate

This build continues verified build 015. It completes the planned consolidated source development cycle but is not a production-qualified Android binary. Existing vector features and document codec version 7 are retained. Older `.vdraw` projects remain readable. The workspace archive is a separate format (v1, `.vdbak`), not a new drawing format.

## Build

Install Java 17 or 21, Gradle 8.10.2, Android SDK platform 35 and build-tools 35.0.0. Configure `ANDROID_HOME` or `ANDROID_SDK_ROOT`. On Debian:

```sh
sha256sum -c SHA256SUMS
bash TEST_CORE.sh
bash BUILD_ANDROID.sh
```

The build script requires core checks, Android lintDebug, debug assembly and Android test APK compilation before copying `dist/VectorDraw-016-debug.apk`. The GitHub workflow uses the same script. The `richDocumentGate` missing from build 015's Gradle task graph is now registered alongside the new workspace gate. The shell test runner already included it. No APK is supplied in this source kit.

## Workspace backup / recovery

Share → Back up workspace writes a versioned `.vdbak` archive through Android's Storage Access Framework. It contains the captured current drawing (including reference image and construction folders), every saved gallery project, and the shared stencil library. It does not contain application preferences, cached thumbnails, undo history, or historical recovery workspaces. The current drawing is captured before background serialization; later drawing changes are not included. Gallery and stencil writes are blocked while that operation runs. The package is staged locally before writing to the selected provider; provider copy is not atomic and failures may leave partial output.

Share → Restore workspace validates the entire archive in a newly allocated application-private directory before publishing it. It checks a versioned header, a bounded entry count, allowlisted paths, duplicate names, declared sizes, SHA-256 checksums over entry name and payload, and each native document or stencil library. Required active drawing and stencil entries must be present; trailing data is rejected. Limits are 32 saved gallery projects, 16 MiB per entry and 320 MiB total payload. A damaged or hostile archive cannot overwrite the currently selected workspace. Failed staging is discarded. Workspace selection changes via a separate Android `AtomicFile` pointer, and the previous workspace is kept. Restore aborts if the user edits the drawing while it is staging. The current drawing is saved before switching. Share → Recover previous workspace toggles back to the prior workspace and keeps the other one for recovery. Older generations remain on disk and are not automatically pruned; repeated restores consume additional private storage. Checksums detect corruption, not malicious authenticity. Archives are not encrypted. Only share with trusted recipients.

The file payloads are synced before activation, but power-loss durability of directory entries and provider storage has not been fault-injection tested. No claim of filesystem-wide transactional guarantees is made. If the workspace selection is damaged, the app disables local writes rather than guessing; use editable project export to preserve visible work and recover the files with a developer. A damaged autosave is copied to a uniquely named recovery file before permitting overwrite, or writes are disabled if that fails.

## Project gallery

Gallery supports text search, modification-time/name sorting, named copy save, rename, duplication, explicit replacement, deletion and preview rebuilding. Names remain limited to 1–60 letters, numbers, spaces, hyphens and underscores. Backup includes original project files, not previews. Use Rebuild gallery previews after restoring. Preview decode checks dimensions and ignores older thumbnails. Rename validates and writes the new copy before deleting the source: interruption can leave both copies rather than losing both. Saved copies remain independent of the active drawing. Restore of a complete workspace replaces the visible gallery but does not delete its previous version.

## Reliability and performance

- Local project saves write via AtomicFile, explicitly sync the output and verify SHA-256 of the committed bytes before reporting success. Failed saves retain dirty state and display an error. Autosave still debounces at 350 ms and flushes on pause; it remains synchronous, so this release does not claim improved autosave frame timing. Verification adds read I/O. Export large projects before destructive changes.
- External editable project loading, backup creation/staging, and gallery copy operations run on a worker. Stale external load and restore results are rejected using document identity and edit epoch. Android activity recreation during background operations still requires physical testing.
- Reference image history budget now includes redo as well as undo. Displayed image and detached thumbnail references are released for garbage collection; unpublished worker bitmaps can be recycled directly. Layer thumbnail views cache their rendered bitmap for unchanged dimensions and release it on detach. This is a local cache, not a new global render engine.
- Undo, redo and More tools icon buttons have explicit accessibility descriptions. Tool rail width scales within bounds with font scale. Full TalkBack, large-font, touch target and tablet usability audits remain outstanding.
- Existing stencil import, export, reuse, rename and duplication remain supported; backups include the complete shared stencil library. There is no new general-purpose asset catalog.

## Feature boundaries and release status

See RELEASE-HISTORY-015.md and earlier notes for the drawing, construction, rich-document and export implementations. Printable ASCII/single-line text creation and two-stop gradient UI remain as in build 015; organizational layer folders do not have independent compositing; masks affect visibility, not geometric hit testing; cutter export is conservative and native PDF may rasterize effects. No new front-buffer prediction, multi-script typography, group opacity, live mask editing or measured latency claim. The Android 14+ requirement for native Boolean and font-outline generation remains. Legacy devices render existing outlines. App is offline with no added runtime dependencies or network permissions.

Executed: all 16 JVM suites (764,569 checks/assertions, including 3,274 new backup checks); Java source syntax parsed. The new tests cover valid roundtrip, byte-preserved gallery payload, Unicode names, every truncation of a fixture archive, randomized payload corruptions, traversal, duplicate/invalid entries, missing mandatory entries, trailing data and size limits, and refusal to restore into an existing directory. Test assertions are not a count of independent test cases. No Android SDK, Gradle or ADB available in the implementation environment; Android compile, lint, instrumentation, native geometry, S Pen, accessibility, actual export and cutter import remain unverified. Do not distribute as a qualified production release yet.

See DEVICE-QUALIFICATION.md for the explicit exit gates. Android instrumentation exercises workspace activation and reactivation in a temporary directory, preserving actual user data. The full Android 14+ test includes prior native geometry and rich export checks. On older API levels, `VD_ALLOW_LEGACY=1 bash TEST_ANDROID_DEVICE.sh` permits the workspace-only smoke result and explicitly records native operations skipped. Default invocation requires full native success.
