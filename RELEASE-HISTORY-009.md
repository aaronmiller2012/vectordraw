# VectorDraw 009 — Precision point picking and reusable stencils

Independent Android vector drawing application, version 0.9.0 (9). Same application ID, Android 10+, target SDK 35. Builds 001–008 features retained. No network service, account, or Adobe library required.

## New in this release

All new operations are optional and located under Shapes → Guides → Construction tools (also More tools → Construction).

### Pick alignment points on canvas
1. Select a visible, unlocked artwork layer with existing paths.
2. Choose Pick alignment points on canvas. Tap two source anchors (within 16 dp on the active layer), then two target positions. Target taps prefer nearby anchors in other visible artwork layers and visible construction guides; if none is found, the tapped position is used (or the enabled grid/intersection snap). Source points must be distinct.
3. Choose whether to permit uniform scaling and whether to duplicate rather than move the layer. Apply. With scaling disabled, unequal point-pair distances are rejected; choose matching anchors, enable scale, or use numerical alignment.
4. The selected points are marked on canvas. Pinch to navigate while picking. Switching layers, documents or tools invalidates the selection. No document mutation until Apply; undo restores the previous artwork.

### Intersection snapping
- Enable intersection snapping in Construction. Select a visible active outline and a visible saved construction outline, then calculate intersections using the existing command. Green markers indicate eligible candidates, orange markers indicate snapping is disabled or results are incomplete.
- Snap radius is 10 dp converted to document space. Eligible markers take precedence over grid/corner snapping. Available for pen/primitive/node positions and tracing (trace parameters are projected back onto the active guide); not applied continuously to freehand brush strokes. Recompute after guide or construction changes. Incomplete intersection results are display-only. Snapping is off by default and session-only.
- Corrected core intersection handling to include the implicit closing edge of closed paths. Candidate coordinates remain numerical estimates (0.001 mm working tolerance); this is not a certified topology solver, and tangencies or coincident spans can be ambiguous or missed.

### Tangent-continuous curve joining
- Join two open paths on the same layer with identical paint and width, selected by path number. Set a maximum endpoint gap and optionally enable Smooth tangent at join.
- Default corner join is unchanged. Smooth join adjusts only the two handles adjacent to the seam, after closing the small endpoint gap, preserving their lengths and producing G1 tangent continuity, not necessarily equal derivative magnitude (C1). Opposing or zero-length tangents are rejected rather than generating arbitrary geometry. The curve shape near the seam changes; use the corner option to retain its original tangent directions. Undo supported.

### Shared stencil library
- Choose Shared stencil library → Save active outline to library to name and save any active stencil, including your own custom shape. Activate an entry on the canvas in another project, or add a copy to the project's construction folders. Activation places the stencil at the current viewport center without changing its size or angle. Project folder copies retain the stored original coordinates.
- Up to 32 entries, each up to 512 curves. Geometry only; no images or brush styling. Separate private `shared-stencils.vdraw` file, with atomic writes. Corrupt data is reported rather than silently replaced. Deleting a shared entry does not delete its copies in projects. No cloud sync or separate library export yet. Keep an app-data backup if you need to retain this library across uninstallation.

## Compatibility and qualification
Document format stays at version 5. Build 008 projects remain readable, and the shared library uses the same bounded codec in a separate file. Existing automatic tessellation mode remains optional. Live layer outline references, Pathfinder operations and advanced fill/eraser are not part of this release.

Nine JVM suites passed (587,162 checks total; 26,022 new precision/library checks); Java syntax parsing passed for 27 files. See CORE-TEST-RESULTS.txt. Android SDK and Gradle are unavailable in the packaging environment: Android compilation, lint, emulator and physical S Pen tests are not run. No APK is included. The new UI paths are source-implemented but not device-qualified.

## Build
Install Java 17/21, Gradle 8.10.2 and Android SDK platform 35 + build-tools 35.0.0. Set ANDROID_HOME or local.properties if needed.

```bash
cd ~/Downloads
unzip -o VectorDraw-009-SourceKit.zip
cd VectorDraw-009
sha256sum -c SHA256SUMS
bash TEST_CORE.sh
bash BUILD_ANDROID.sh
```

APK after successful build: `dist/VectorDraw-009-debug.apk`. Preserve the existing signing key for upgrade installation. GitHub Actions runs the same script.

## Manual qualification checklist
- Open an existing 008 drawing; check layer visibility, blending, SVG and undo.
- Align two anchors on one layer to two on a second layer; test duplicate, unequal rigid distance rejection, optional scaling, cancellation and undo.
- Calculate crossings between a visible saved circle and active outline; enable snapping and trace to a green marker. Change guide placement and check old markers disappear. Incomplete results must not snap.
- Join two open curves in corner and smooth modes; verify the two adjacent handles and undo.
- Save a custom stencil, reopen the app, open another project, activate the stencil, add a project copy, delete the shared entry and verify the copy persists.
- Try stylus and finger picking, pinch zoom during alignment, and application pause/resume; verify no unintended drawing or partial transforms.

Next: live layer outline references, Pathfinder operations, curve cutting, multi-path region filling, canvas rotation and device/performance qualification.
