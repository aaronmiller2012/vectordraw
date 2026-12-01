# VectorDraw 017 — Canvas usability, state isolation and release gates

This source candidate implements a focused engineering pass on the verified build 016 baseline. It does not introduce a new document schema or a new rendering engine. `.vdraw` remains version 7, `.vdbak` remains version 1, and existing drawing, construction, stencil, rich-vector and export features remain in place. See `RELEASE-HISTORY-016.md` and earlier history for the existing project/backup and drawing feature documentation.

## Build and verification

Install Java 17 or 21, Gradle 8.10.2, Android SDK platform 35 and build-tools 35.0.0, configure the SDK environment and then run:

```sh
sha256sum -c SHA256SUMS
bash TEST_CORE.sh
bash BUILD_ANDROID.sh
```

Expected debug candidate: `dist/VectorDraw-017-debug.apk`. The build gate requires the portable JVM suites, Gradle core check, debug and release lint, debug APK assembly and instrumentation APK assembly. `dist/BUILD-IDENTITY.txt` records the source revision, source-kit manifest hash when present, build time and toolchain. `dist/SHA256SUMS` covers the APK and build identity. A debug candidate is not a production-signed release.

With a device connected, run `bash TEST_ANDROID_DEVICE.sh` on Android 14 or newer. On API 29–33, run `VD_ALLOW_LEGACY=1 bash TEST_ANDROID_DEVICE.sh`; the test must explicitly report the native geometry skip. Do not interpret skipped Android 14-only operations as tested. `DEVICE-QUALIFICATION.md` specifies the manual acceptance cases. No Android SDK, Gradle or ADB is available in this environment; Android compilation, lint, emulator execution, physical-device performance and cutter interoperability are not claimed.

## 1. Canvas-first interaction

- Persistent mode strip identifies the active drawing or geometry tool and opens a direct mode chooser. The brush rail highlights active brushes and tools; the undo/redo buttons reflect history availability. The strip survives focus mode.
- Tool and layer docks can collapse independently. Initial widths below 420 dp hide the layer dock; the mode strip can reopen it. Width changes update the default until the user manually changes dock state. Full hides both docks or restores both; it intentionally leaves the mode and status controls accessible.
- A quick grid-snap switch is always available. A green square/crosshair appears when a supported drag is displaced by snapping. The existing intersection snap system remains separately configurable. Exact node coordinates are accessible directly from the mode chooser.
- During anchor/handle dragging, the node detail loupe displays the actual selected contour at 2.5x the current magnification, displaced toward the opposite corner, with a crosshair and millimetre coordinates. It is an independent vector detail view, not a bitmap screenshot of surrounding layers. Contours over 2,048 segments are excluded to bound per-frame work. Dragging retains the initial offset between the contact position and the selected node so the node does not jump to the touch point. Selecting a node on another visible layer activates that layer and names it in the status.
- Pencil long-press no longer implicitly fills closed artwork. Choose Fill explicitly. Existing trace-mode stamp gestures remain; committed edits can be undone. Direct mode changes away from an unfinished Bézier path and Back from a draft offer explicit discard/finish behavior. Not all older dialog entry points preserve uncommitted anchors; a draft is not part of the saved document. This is not a complete rewrite of the interaction model.
- New selection on clipped layers is limited to positions inside the clip, using the existing sampled winding test. Already-exposed handles on a selected contour may be edited outside its clip. Destructive touch tools (erasers, scissors, knife, region fill) require a visible, unlocked, nontransparent, unclipped active layer: release the mask first. This conservative restriction prevents touch edits to hidden geometry; it does not implement general clipping-aware Boolean edits or remove existing explicit numerical operations.
- On Android 11+ the root uses system-bar and display-cutout insets. API 29 retains a compatible inset path. Android 13+ registers a platform back callback, with the legacy callback on older systems. Back cancels a live gesture, prompts for an unfinished path, leaves a specialized tool, restores hidden docks, or checks the saved state before exiting. This implements back behavior, not predictive-back progress animation. Dialog behavior, cutouts, foldables, accessibility and navigation modes still require device tests.

## 2. Separation of responsibilities

| Component | Responsibility |
| --- | --- |
| `EditorModes` (core) | Tool labels, touch policy, clipping guard and Back decision ordering. |
| `SelectionState` (core) | Session-local contour/handle selection, validation against immutable revisions, handle coordinates and invalidation on replacement. |
| `EditorHistory` (core) | Immutable undo/redo snapshots; 40-step limit and shared reference-asset accounting (24 MiB budget). |
| `SerialAutosave` (core) | Single in-flight immutable document write, owner-thread completion, stale callback generation guard and ordered flush. |
| `EditorChrome` (Android) | Mode strip, dock state, adaptive visibility, brush-rail bindings and insets. |
| `BrushInspector` (Android) | Brush width, opacity, swatch palette and HSV/HEX wheel via value callbacks, independent of document editing. |
| `ViewportCache` (Android) | Bounded immutable-shape control bounds and mapped Android path cache. |
| `NodeLoupe` (Android) | Non-exported selected-contour detail drawing. |

The core remains JVM-only and deterministic for geometry and persistence. SerialAutosave is an infrastructure class with an injected writer/owner dispatcher. MainActivity still contains the original inner Drawing view, most gesture orchestration, specialized dialogs and media commands. It is about 146 KB even after the extraction because new UI and lifecycle behavior offsets the reduction. This is an incremental responsibility refactor, not completion of the proposed Activity decomposition. Further extraction of Drawing and command/dialog controllers should be performed against a compiled, device-qualified baseline.

### Rendering cache

The canvas reuses control bounds for immutable shapes (up to 2,048 entries / 40,000 segments) across viewport changes and Android Paths for identical shape identity, repeat offset and exact screen-space mapping (up to 512 entries / 50,000 segments). Shapes over 4,096 segments bypass these caches. Paths are invalidated when scale or translation changes, retaining the original double-to-float conversion instead of introducing accumulated float-transform drift. Rotation at a fixed mapping can reuse paths. Ephemeral brush previews bypass the path cache; low-memory callbacks clear caches. The artistic exporter/thumbnail renderer retains the same uncached path behavior and paint semantics; cache parity is included in the Android smoke source. Pan and zoom still rebuild mapped paths, layer display lists are not cached, and no frame-time or latency improvement has been measured. Cache budgets count segments, not actual native memory usage.

### Autosave and lifecycle

The 350 ms debounce is unchanged. Ordinary writes now use a dedicated single-worker queue and an immutable captured snapshot. At most one write is active, with no unbounded backlog; a newer committed revision is submitted after the earlier completion. Only a success for the current revision clears dirty state. Failed writes retain dirty state and show an error. Workspace activation and onPause are ordered barriers: drain the outstanding write, synchronously write the latest committed document, then allow the lifecycle or workspace transition. This avoids a late stale write replacing a newer snapshot in the same autosave file. Provisional gesture geometry is rolled back before lifecycle flush. Pending geometry results become stale on pause; they cannot silently commit after returning. Explicit flush may block for I/O, which requires device profiling. Force-stop before the debounce or durable write can still lose recent edits; no claim of immunity to abrupt process kill, filesystem power loss or SAF provider failure. Existing AtomicFile and checksum verification from 016 are retained. Workspace archive activation is unchanged.

## 3. Release hygiene

`TEST_RELEASE_INVENTORY.sh` verifies that all `*Gate.java` suites are named by both portable and Gradle runners, that core does not import Android/AndroidX, and that version metadata agrees with APK and workflow names. Core compilation without Android libraries provides an additional independence check. The GitHub Actions workflow has separate core, Android build/lint, and API 29/API 35 emulator jobs on push and pull request. CI archives the source commit identifier with test/build logs and instrumentation output. Emulator setup uses ReactiveCircus Android Emulator Runner v2 (https://github.com/ReactiveCircus/android-emulator-runner); no new application runtime dependencies. The workflow is configured but not executed locally or remotely in this session. A candidate APK artifact can exist before emulator tests pass; require all CI jobs for merge/release and complete physical S Pen tests before distribution.

The new `EditorReliabilityGate` includes undo/redo saturation and branching, back and tool policy, degenerate/zero-length and collinear geometry, self-intersection region filling, hidden/locked/clipped layer selection, rejection of open compound contours, selection revision retention/invalidation, legacy v5/v6 fixtures, 120 randomized v7 binary/SVG round trips, exact emitted cubic reconstruction, and serialized autosave completion/failure/flush behavior with a controlled dispatcher. SVG reconstruction is a test-only M/C/Z parser for the application's emitted grammar, not a general SVG importer; arbitrary external SVG import remains unimplemented. Existing test gates also exercise v1–v4 migration.

Executed result: 17 JVM suites, 769,167 assertions, including 4,598 new editor reliability assertions. These are assertions, not independent test cases. Java parse-only validation covers 60 sources, but does not type-check Android APIs. Android smoke source now tests the independent docks and renderer cache identity/invalidation/pixel parity in addition to existing workspace, rich-vector and native geometry coverage. See `CORE-TEST-RESULTS.txt` for actual executed output.

## Remaining release-blocking work

- Android compile and lint, API 29/35 emulator execution, S22 Ultra S Pen and large-screen/accessibility qualification, interrupted-save and workspace switch stress, export verification and signing.
- Full gesture/controller and dialog decomposition; richer adaptive inspectors, predictive-back animation and draft restoration through process recreation.
- Measured rendering/latency optimization, especially pan/zoom path generation, long contours and native effects. Full Unicode typography, independent folder compositing, multi-stop gradient UI, general SVG import and clipping-aware destructive editing are still outstanding from earlier builds. They are not silently represented as complete in this candidate.
