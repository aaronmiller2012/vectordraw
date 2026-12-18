# VectorDraw 038: drawing first, one home per feature

Based on 037 (cf644f0). The application ID is unchanged: `com.vectordraw.app`, version 0.38.0 (code 38). 038 is signed with the same debug certificate as 037, so it installs as an upgrade. There are no new permissions or dependencies. The codec is unchanged: 038 still reads every earlier file and writes v7 drawings.

The owner asked for a drawing-first app without the built-in tessellation feature, and for unnecessary and duplicate features to be removed. That decision replaces the brief's tessellation requirements (§17; VD-26, VD-27, VD-28). They are now out of scope rather than failed. Manual construction tools stay: duplicate, mirror, two-point alignment, pivots and repeat last transform.

## Removed: built-in tessellation

| Removed | Notes |
|---|---|
| New project: "Linked tessellation (p1)" | The list is now Square, A4 portrait, A4 landscape, Letter and Custom canvas |
| Edge tool and Tile options | Includes linked edge editing, edge nodes and the edge loupe |
| Precision: Edit linked edges, Tile dimensions & repeat, Add tile outline, Show source tile / 3 × 3, Expand repeat | |
| Export: SVG with tile seams | |
| Snap & constraints: Show linked boundaries | |
| Repeat drawing, seam drawing and corner snapping in the canvas | |

**Older tessellation files.** They still open, from startup, the gallery, Open project file, workspace restore and recovery. Each one opens as an ordinary drawing that looks the same: every drawn copy becomes its own object (`RepeatEdits.asDrawing`).
- The next autosave writes the converted drawing back to that project.
- A tessellation that would exceed 10,000 objects or a 5,000 mm page is refused with a reason, and its file is left untouched.
- Construction guides saved inside an old tessellation are not carried over.

## Removed: duplicates

The complete before/after table is in FEATURE-PLACEMENT.md under "Build 038". In short:

- **Top bar:** Project, Edit, Precision, Export. The Draw tile repeated the left toolbar and the colour/opacity bar.
- **Left toolbar:** Pan is gone, because two-finger pan/zoom and the Touch draws/pans switch already do it. Text now has its own button, and all four text actions sit in one place.
- **Edit:** lists the path operations directly, plus Appearance. Select, Nodes, Selected object, Transform multiple paths and the text items were removed, because each has another home.
- **Stencils & guides:** one drawer instead of three overlapping ones (Stencils, Precision > Guide settings, and Saved guides & stencils).
- **Measurements:** only measure distance, measure angle and clear. Rulers are in View, and the construction guide is in Precision.
- **View:** no layer-dock toggle (the bottom Layers button does this) and no finger toggle (the toolbar switch does this).
- **Layers:**
  - The dock Hide button is gone; every layer has its own eye.
  - "Options" in the dock is now "Layer options", so it isn't confused with the bottom bar's Options.
  - Layer options no longer has show/hide and lock/unlock.
  - More layer tools no longer has Reference photo (the dock has Photo +).
- **Object actions:** Move/scale/rotate, Duplicate and Edit nodes are gone. They are on the context bar and the toolbar.
- **Project:**
  - New project now lives in the gallery's NEW PROJECT.
  - Local diagnostics moved into Backup & recovery.
- **Tool Options:**
  - For brushes, Options opens brush settings directly.
  - For shapes, Options opens the shape chooser.

## Verification

- Full build passed on 68c4a51, run as `GRADLE=…/gradle-8.10.2/bin/gradle bash BUILD_ANDROID.sh`. It covers VERIFY_SOURCE, TEST_CORE (CORE-REGRESSION-038.log: 39 suites pass), `:core:check`, `lintDebug`, `lintRelease`, `assembleDebug` and `assembleDebugAndroidTest`.
- The build is reproducible: building from the commit gives the same APK as the build installed on the tablet. SHA-256 `044c556c0f081b0d1ac975094377b2451b70d16460ae3c06f5f1acd0485dd0a3`.
- Core gates:
  - **RepeatEditsGate** (305 checks). New checks: an ordinary drawing opens unchanged; a saved tessellation read back through the codec opens with every drawn copy in place; it saves and reopens as an ordinary drawing; a tessellation over the object limit is refused with a reason.
  - **ContextToolsGate, EditorCommandsGate and WorkspaceLayoutGate** no longer include the Edge tool or Tile command.
- SM-T510, Android 13, touch only, upgrade install over 037 (evidence in DEVICE-TEST-EVIDENCE-038/):
  - The workspace shows the new top bar, toolbar and dock (01). The user's drawing opened byte-identical.
  - Each changed menu was opened, and its items read back from the accessibility tree (02–13). The New project list has no tessellation preset (13).
  - An old tessellation fixture (the 037 test tile, 4 objects, repeat on) opened from the gallery as a saved ordinary drawing with 71 objects (15). The gallery file and `current.vdraw` were byte-identical afterwards.
  - Erasing across one copy changed only that copy (16). Undo restored the exact bytes.
  - Pick alignment points with uniform scale moved the layer onto the picked targets (17, 18), and Undo reverted it. Without scaling, unequal picked distances were refused, as designed.
  - Object actions: the remaining entries opened the right dialogs (Arrange, Duplicate with transform) (19). Measure distance worked (20).
  - The on-device runner passed all 180 checks (Path.approximate fallback on API 33) and left no preference file.
  - No crash or ANR entries for the app.
  - The user's files were restored from the pre-038 backup with all four checksums matching. The app reopens the drawing (21).

## Limits

- S Pen is still untested on hardware.
- Debug signing only. PDF pages round up to whole points.
- RepeatEdits still routes erasers, fill and scissors (it is correct for ordinary drawings and gated). The core keeps `Tile` and `TileEdges` so the codec can read older files. Removing that internal code is a separate cleanup.
- Choose tool (the context action shown for Nodes with nothing selected) still lists the toolbar's tools, as the fallback when the toolbar is hidden.

## Continuation

- **Stable checkpoint:** branch `dev-038` (local, not pushed). The APK source is 68c4a51; later commits are records only. Release folder: `dist/038/`.
- **Next:**
  1. Owner review of the slimmer menus on the tablet.
  2. Push `dev-038` for CI when the owner agrees.
  3. Optional internal cleanup of the tessellation-only code in core (RepeatEdits instance mapping, region growth across copies).
