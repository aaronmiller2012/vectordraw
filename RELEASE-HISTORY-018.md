# VectorDraw 018 — Workflow ergonomics and recovery hardening

Incremental source candidate built from the manifest-verified build 017, in response to the attached *VectorDraw-016 Engineering & Product Report (Sections 4–6)*, pages 1–3. This is not a qualified Android release. The document format remains v7; project geometry and rendering algorithms are retained. No new external runtime dependencies or permissions.

## Build and verify

```sh
sha256sum -c SHA256SUMS
bash TEST_CORE.sh
bash BUILD_ANDROID.sh
```

Expected debug APK after successful Android compilation: `dist/VectorDraw-018-debug.apk`. Run `bash TEST_ANDROID_DEVICE.sh` with Android 14+ hardware attached. API 29–33: `VD_ALLOW_LEGACY=1 bash TEST_ANDROID_DEVICE.sh`; native-only tests must explicitly report the skip. No Android SDK, Gradle or ADB was available for this development session. See `DEVICE-QUALIFICATION.md` and the build 017 release history for the existing CI setup and acceptance protocol.

## Workflow changes

- New canvas menu includes 120 × 120 mm, A4 portrait/landscape, US Letter, linked tessellation, custom canvas and gallery access. Startup still resumes the existing autosave. A new project remains an undoable document replacement, not a guaranteed independent gallery save; save/export important work first.
- `ToolSettings` validates brush tip, width, grid spacing and eraser width, with bounded defaults for invalid numeric preferences. `EditorPreferences` stores the last tip, ARGB stroke/fill, width, eraser diameter, grid, grid visibility, grid snapping and intersection snapping; changes are persisted only when values differ. Existing pressure/tilt/smoothing, ruler, finger drawing and handedness settings remain. These are global last-used tool settings, not individual brush profiles. Intersection snap candidates must still be recomputed after a restart.
- First-use hints for Node, Bézier Pen, Trace, Region Fill, Scissors and Move Layer use the existing nonmodal toast mechanism. Hints are remembered per installation.
- The persistent status gives active layer name and hidden/locked/transparent flags, with warning text color for blocked layers. Layer rail accessibility descriptions identify active and locked states. Trace stamping and tracing now reject a fully transparent layer as well as locked or hidden layers. Destructive touch tools report the particular layer-state restriction rather than a generic warning.
- `Mode → Select contour by number` reveals path labels and permits exact path/contour selection in an editable, unclipped manual drawing layer, even for coincident paths. The selected contour's handles are exposed for editing. Repeat projects and clipped layers are intentionally excluded from numbered selection; existing touch selection is unchanged. The previous 14 dp node hit radius and offset loupe remain.
- New, Gallery and Share prompt before discarding a Bézier draft, and layer-rail switching refuses to discard one implicitly. Other older dialog entry points still need audit. Drafts are not persisted across process death. Freehand stroke, node drag and layer transformation atomic undo behavior from previous builds is retained.
- PNG options display current physical dimensions, calculated pixels and estimated raw RGBA memory while editing DPI; the original output limits remain. Other exporters retain existing preflight and SAF destination handling.

## Checkpoint and I/O safety

`RecoveryCheckpoint` stores one previous durable autosave per workspace in `previous-autosave.vdraw`. Before replacing the active autosave, the serialized writer reads the previous file, stages no more than 16 MiB, synchronizes the temporary file, decodes its project structure and atomically replaces the checkpoint. Malformed, truncated, oversized or unreadable data cannot overwrite a valid checkpoint. If checkpoint creation fails, log a warning and still attempt the existing atomic current save. Checkpoint recovery is available under Share → Recover previous autosave. It validates the captured checkpoint, checks the current document/interaction epoch, saves the current committed artwork, and opens the checkpoint as an undoable document edit. The checkpoint is best-effort, not a substitute for named gallery copies and external workspace backup. It is not included in portable workspace archives. Abrupt exits may leave an orphan staging file; a checkpoint is a previous durable save, not necessarily the previous gesture, and may represent a prior drawing or identical content. No power-loss or filesystem-provider atomicity guarantee. The lifecycle flush now avoids writing the same snapshot twice when its in-flight write succeeds.

Gallery and reference-image asynchronous opens now reject stale interaction epochs (including pause and unfinished gestures) in addition to document identity. Native path and font-outline bridges validate returned point-array lengths and finite coordinates; Pathfinder additionally rejects open inputs and more than 128 output contours before document construction. Reference-image decode failure handling includes allocation errors; obsolete reference bitmap references are dropped on the UI thread, and viewport caches are cleared at teardown. Existing reference assets, binary count and coordinate guards, scoped-storage document intents and permission-free manifest are retained. General external SVG import is not implemented; no claim of sanitizing arbitrary SVG documents. SAF export may fail after a provider has begun writing; portable destinations are not under the application's atomic-file control.

## Qualification and known limitations

18 JVM suites passed; 1,811 new workflow safety assertions (preference bounds, randomized numeric settings, explicit overlapping selection, previous-file validation, every truncation of a fixture, oversized input, injected read failure and duplicate-flush avoidance). The previous 17 suites also passed. Java syntax parsed for 64 files, not Android type checking. Instrumentation source adds actual autosave/checkpoint rotation; not executed. `MainActivity` still owns the drawing view and many gestures; full controller extraction, persistent drafts, per-brush presets, one-gesture snap bypass, richer contextual teaching, foldables, predictive-back animation, measured performance and export interoperability remain pending. Checkpoint I/O adds work to the serial autosave worker and lifecycle flush and needs real-device profiling. Do not publish before Android compilation, lint, emulator and physical S Pen acceptance.
