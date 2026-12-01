# VectorDraw 020 — Input, topology, tracing and qualification

Source candidate based on SHA-256-verified build 019. This release implements a bounded subset of the eight recommendations in the uploaded *VectorDraw-018 Engineering & Product Report (Sections 13–20)*. Project codec remains v7; no new runtime dependencies or permissions. Source syntax and JVM gates are verified; Android SDK/Gradle/ADB are absent, so Android compilation, lint, emulator execution and device performance are NOT qualified.

## Build

```sh
sha256sum -c SHA256SUMS
bash TEST_CORE.sh
bash BUILD_ANDROID.sh
```

Expected APK after successful Android compilation: `dist/VectorDraw-020-debug.apk`. Run `bash TEST_ANDROID_DEVICE.sh` on API 34+ (legacy smoke only with `VD_ALLOW_LEGACY=1`). See `DEVICE-QUALIFICATION.md` and `EXPORT-FIDELITY.md`. Existing documents remain readable. Source distribution is not a production APK.

## 13 — Touch and stylus

* Existing historical `MotionEvent` pressure/position/tilt acquisition, brush dynamics, optional finger drawing and platform cancellation handling retained.
* `GestureCoordinator` isolates screen-space initial touch point and sticky drag threshold. Node drags use 4 dp rather than 2 dp, independent of zoom, rotation and snapping; other drawing gestures use 2 dp. Pointer takeover/retention policy is also factored out for JVM tests. The gesture event loop itself remains inside Drawing. Physical stylus/finger and palm-rejection testing remains required; no new palm area heuristic, prediction or front-buffer rendering claimed.

## 14 — Snapping

* More tools > Precision settings: enable geometry snapping (off by default), configure line angle (0/45/90 degrees) and fixed length (0 disables; up to 5000 mm). Line readout displays distance and signed document-space angle; constraints take precedence over snap markers for the endpoint. Constraints are session-local. The geometry snap preference persists.
* For manual canvases, `SnapResolver` ranks anchors before available computed intersections, then cubic parameter midpoints, construction folder endpoints/midpoints, then grid. Nearest wins within one rank; first exact tie wins. Midpoints use t=0.5, not arc-length midpoint or general object centers. Geometry targets skip hidden, zero-opacity and clipped layers, and exclude the entire selected shape while moving a node. Existing computed intersection list uses its established guide provenance and validity rules. Existing repeat tile corner/grid behavior retained; full repeat geometry hierarchy and live guide path projection not implemented. Visible geometry search is bounded by document limits but not spatially indexed; profile large documents.
* Square, cross, triangle and circle markers distinguish target types (guide and grid share circle). Snap strip now toggles a session bypass of configured snapping, retaining preferences; if no snapping is configured it enables grid. Explicit alignment and measurement picking remain separate operations. Existing non-exporting construction folders retained.

## 15 — Topology

* `TopologySafety.sanitize` removes only exact point-only cubic segments from temporary Boolean operands. Nonconstant loops with identical endpoints remain intact; point-only contours and open operands are rejected, rather than silently closed or removed. Original objects and fill rule are unchanged. No automatic winding reversal of ambiguous paths.
* Pathfinder now runs through the existing background geometry worker. Pathfinder and offset show a fit-to-artboard non-destructive proposed-result dialog; commit only after confirming, with base document/layer/epoch rechecked; cancellation leaves geometry and history untouched. This is a confirmation preview, not a continuously updated slider or translucent overlay. Existing fill rule and reverse contour tools retained. Native tests extended for a redundant segment; not executed here.

## 16 — Tracing and stencils

* Reference image menu identifies embedded media and adds Original/Grayscale/High contrast grayscale, grid toggle and X-ray outline display. Existing positioning and opacity controls retained. These view-only controls never mutate source image or export; reset on removal of reference. X-ray draws contrast-backed outlines, respects layer clipping/compositing and is not an alternate eyedropper/export engine. There is no threshold vectorization or automatic tracing. Reference images are already embedded on import, with no external path link to break.
* Search shared stencil library by name (case-insensitive), retaining original index. Existing export/import, custom contour activation, scaling and project guide copies remain. Compound reusable stencil packs, tag metadata, custom origin anchors and multi-asset packaging are not added.

## 17 — State architecture

* `GestureCoordinator` handles initial drag classification; `DocumentCoordinator.Ticket` is an immutable base/layer/epoch guard for asynchronous geometry commits; `GeometryJobs` handles background execution and main-thread handoff. Existing history, selection and autosave modules retained. MainActivity still owns document, gesture dispatch, dialogs and media/export orchestration; complete controller decomposition, unified state loop, lifecycle-restored drafts/dialogs, and a full ExportImportCoordinator remain outstanding. No claim that activity size was reduced.

## 18 — Rendering and diagnostics

* `HardwareProfile` chooses LOW (<128 MiB heap), STANDARD (<256 MiB), FULL otherwise. Respective per-path cache caps 128/256/512 entries, 12500/25000/50000 segments; bounds cache 10000/20000/40000 segments. Undo depth 20/30/40, shared reference-image history budget 8/16/24 MiB. These are conservative uncalibrated policies, not device benchmark results. Geometry/export quality and antialiasing unchanged.
* `FrameStats` collects last 120 completed canvas onDraw CPU durations only in debug mode; local diagnostics includes sample count, p50/p95 microseconds and selected heap profile. It does not measure GPU completion, dropped frames, input-to-display latency, layout or tessellation separately. No telemetry. Existing document-relative path caching and culling retained. Dirty raster tile tiers and adaptive curve flattening are deliberately not implemented before compositing parity and actual GPU profiling.

## 19 — Regression

* 1200 deterministic codec fuzz inputs (random bytes, truncation, mutations), accepted streams required to normalize byte-identically; malformed inputs must raise IOException. No claim of exhaustive security proof. 30-step full undo/redo byte identity. 1000 randomized constraint cases plus targeted snap rank/exclusion, exact topology cleanup, pointer policy, revision guards, frame statistics, memory policy and search tests.
* New build018-v7 fixture and golden SVG generated by actual original build 018 Java sources. Both checked byte-for-byte. Provenance generator included in core/src/test/resources/provenance. General SVG import does not exist; SVG parser fuzz and captured Android bitmap goldens remain outstanding.

## 20 — Distribution

* Inventory checks all registered JVM gates, source permissions, build metadata; CI adds source checksum verification on tagged releases. Manifest remains permission-free. Existing v7 project/stencil payload and v1 workspace archive are portable; no new pack format. No signing or store release attempted.
* All original API and document compatibility constraints retained. See device checklist for all outstanding acceptance criteria. Do not treat JVM assertions or syntax parsing as Android build qualification.
