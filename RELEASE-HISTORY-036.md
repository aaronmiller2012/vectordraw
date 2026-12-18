# VectorDraw 036 — touch-first drawing, Android 13 shape operations, linked tile edges, multi-select

Based on build-036 (0da884e, the 035 line plus a marquee that only picked the topmost object). Application ID unchanged: `com.vectordraw.app`, version 0.36.0 (code 36), debug signing key unchanged from the installed 0.35.0. Codec v8 is written only when a tile has custom edges; every other document is still written as v7.

## Changes

| Area | Before (0da884e) | 036 |
|---|---|---|
| Finger drawing | Off by default, so on the SM-T510 (no stylus) a finger stroke with a brush panned the canvas | Defaults on when no stylus is present (`InputHardware`). A "Touch draws / Touch pans" toggle is on the tool rail, and the setting is remembered |
| Layer dock | Moved to the left when the brush rail was on the right; no per-row eye/lock buttons | Always on the right, open by default, 104 dp wide on tablets. Each row has an eye and a lock button. Collapsed tool/layer state persists |
| Shape operations on Android 10–13 | Pathfinder, text-to-outline, erase/split/offset fills disabled below API 34 | `Path.op` results are read through `Path.approximate` with 0.005 mm straight segments. The toast and release notes say so. Exact cubics remain on API 34+ |
| Geometry preview dialog | Preview filled the dialog and pushed Commit/Cancel off-screen on the tablet | Preview limited to 320 dp or a third of the screen height |
| Tessellation edges | Top/left edges were one bend each | Edges can be multi-node paths with fixed corners; the opposite edge is an exact translation. Edit any copy; tap to add a node; tap a node to remove or smooth it; reset to simple edges; "Add tile outline to layer" |
| Node loupe | Drawn in a far corner | Drawn just above the edited point, flipping below near the top; also used by the Edge tool |
| Select marquee | Picked only the topmost object ("using topmost") | Selects every editable object whose outline enters the box. The group can be dragged, scaled and rotated with the same handles, duplicated, deleted, transformed numerically, or aligned and distributed (8 modes). "Add objects to selection (tap)" toggles membership. Each edit is one undo step |
| Pathfinder operands | Numbered sliders only | Fills in A (back) and B (front) from a two-object selection |
| Stale notice | "VectorDraw 022" message at startup | Removed |
| Chained shape edits on Android 14+ | Offset, and any operation whose operand is an earlier native result, failed with "Distinct control points collapse at Pathfinder float precision". The result's float-rounded points met the next operand's exactly computed points | The guard rejects only collapses within one operand: a feature smaller than float precision. A point that coincides with the other operand's point is passed to Skia as one shared vertex. MathematicalCorrectnessGate reproduces the failure |
| Instrumentation cleanup | The brush-preset check deleted its temporary preferences file while `apply()` writes were still queued. The file reappeared in the app's data on the tablet | The check commits synchronously before deleting, then verifies the file is gone (180 runner checks) |

## Verification

- `bash BUILD_ANDROID.sh` (GRADLE = Gradle 8.10.2, JDK 21) passed. That covers VERIFY_SOURCE, TEST_CORE (33 suites, see CORE-REGRESSION-036.log), `:core:check`, `lintDebug`, `lintRelease`, `assembleDebug` and `assembleDebugAndroidTest`.
- Lint reports warnings only; none come from files added or changed in 036.
- New JVM gates:
  - **FlattenedPathGate** (17 checks): contour breaks, holes, tiny segments, limits.
  - **TessellationEdgeGate** (9,677 checks): 400 random multi-node tiles. Worst seam gap 1.1e-13 mm; the area always equals w·h. It also covers a 3×3 outline document and its SVG export.
  - **ObjectGroupGate** (64 checks): marquee hit rules, single-revision move, scale and rotate, duplicate, delete, align and distribute, identity expiry, repeat-cell offsets.
- The instrumentation runner (`TEST_ANDROID_DEVICE.sh`) now also covers Android 10–13:
  - Runs native geometry on every API and reports which engine was used.
  - Checks circle-arc points 0.02 mm either side of the boundary.
  - Checks PNG and PDF for holes, transparency and page size.
  - Checks that a repeat export paints every cell.
- GitHub Actions (public repository, commit 6853f4c):
  - core and build jobs passed.
  - The API 29 emulator passed all 179 runner checks through the Android 10–13 fallback.
  - The API 35 emulator found the chained-edit defect above; the fix is in the following commit.
- The CI workflow had never run before. Its SDK setup failed on the unpublished legacy `tools` package; it now installs platform-tools only. The emulator gate also checks which geometry engine each API level used.
- SM-T510, LineageOS 20 GSI, Android 13 (API 33), touch only, first 036 build:
  - Finger strokes draw.
  - A locked layer blocks drawing with a message.
  - The eye button hides a layer.
  - Pathfinder Subtract produced the expected curved result preview.
  - No crashes in logcat during these steps.
  - Screenshots are in DEVICE-TEST-EVIDENCE-036/.
- SM-T510, same device, build 40b1b05 (screenshots 07–29 in DEVICE-TEST-EVIDENCE-036/):
  - Instrumentation runner: 180 checks passed through the Path.approximate fallback on API 33.
  - Multi-select:
    - A marquee selected 4 objects on two layers and left out a line outside the box.
    - Group move, proportional scale about the centre and rotation each moved all four objects. One Undo reverted the whole rotation.
    - Align left edges moved the ellipse to the selection's left edge.
  - Edge tool:
    - Tapping an edge added a node, and the opposite edge gained the same node.
    - Dragging the node moved the linked edge exactly one tile height away, and the neighbouring tiles updated live.
    - The loupe showed the point and its coordinates during the drag.
    - Remove node and Make smooth worked from the node menu.
    - Dragging a handle on the linked copy moved the original edge.
    - Add tile outline to layer repeated seamlessly across the 3×3 grid.
  - No fatal exceptions or ANRs in logcat.

## Limits

- On API 29–33, shape-operation results and converted text are straight segments within 0.005 mm, not cubics.
- Not yet run on hardware:
  - S Pen pressure and tilt: the S22 Ultra was unavailable.
- The emulator could not be used: the host was memory-starved and the emulator crashed.
- No release signing configuration exists, so only the debug-signed APK is produced. The optimized release variant is built only for lint.
- PDF pages still round up to whole points.
