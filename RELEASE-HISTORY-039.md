# VectorDraw 039: flyout rail, symmetry and selection construction tools

Based on 038 (2dfdbe8), from the "VectorDraw 039 Development Handoff Package". The application ID is unchanged: `com.vectordraw.app`, version 0.39.0 (code 39). 039 is signed with the same debug certificate as 037 and 038, so it installs as an upgrade. There are no new permissions or dependencies. The codec is unchanged (reads every earlier file, writes v7). Symmetry settings and the last transform are session state and are not saved in drawings.

The 038 decision stands: no tessellation edge designer and no linked tessellation presets. Everything below works on ordinary drawings.

## What is new

### Left rail (handoff feature A)

- **Rail:** Brushes, Bézier, Select, Eraser and Fill are hold-to-choose buttons, marked by a small corner triangle. Text, Touch draws/pans and two scrubbers follow them.
- **Tap:** runs the tool.
  - Brushes opens the brush list.
  - Bézier activates Pen, and Select activates Select.
  - Eraser activates Trim; tapping it again opens the eraser options, as in 038.
  - Fill activates Fill; tapping it again lists the fill kinds.
- **Hold:** after 220 ms a pill of related tools opens beside the button. Slide onto a tool and lift to choose it. Each tool you slide over ticks with haptic feedback and is highlighted, with 28 dp of vertical slop.

  | Button | Flyout |
  |---|---|
  | Brushes | Tech pen, Round, Ink, Chisel, Taper, Settings |
  | Bézier | Bézier, Symmetry, Line, Rect, Ellipse, Stencils |
  | Select | Select, Nodes, Nudge, Array, Sample |
  | Eraser | Trim, Object, Filled, Scissors, Knife |
  | Fill | Fill, Region, Boundary |

- **Scrubbers:**
  - SIZE and ALPHA sit at the foot of the rail. Drag up or down to change the value live, with the same law as the context bar (120 dp doubles the size; 240 dp spans the opacity range). A tap opens the exact slider.
  - While size is scrubbed, a cyan ring of the real stroke diameter shows at the centre of the canvas.
- **Toolbars while drawing:** the top bar, rail, layer dock and bottom bar fade out (110 ms) once a stroke starts moving, and return (140 ms) when you lift or the stroke is cancelled. Layout does not change, so the canvas never moves. View > "Keep tools visible while drawing" turns this off; the choice is saved.

### Symmetry (feature B)

- Open it from Bézier > Symmetry (flyout or Options).
- **Settings:**
  - on or off;
  - 2–24 axes;
  - kaleidoscope (mirror across each axis);
  - centre X/Y, with "Centre on artboard";
  - lock the centre.
- **On the canvas:** the guide rays and a round centre hub show while symmetry is on. Drag the hub to move the centre (16 dp hit radius). It snaps when snapping is on.
- **Tools that repeat:** Brushes, Bézier paths, Line, Rect, Ellipse and the three erasers repeat around the centre, and their live previews show every copy.
- **Undo:** a stroke and all its copies are one document revision, so one Undo removes them all.

### Pinpoint movement and selection construction (feature C)

- **Pinpoint nudge** (Select flyout > Nudge; Object actions; Nodes options):
  - a logarithmic 0.001–10 mm step slider and four arrows;
  - tap an arrow for one step, or hold it to repeat;
  - a live readout of the selection's centre and size, or of the selected node or handle's coordinates.
  - Each nudge is one undo step.
- **Object drag loupe:** while one object is dragged in Select, a loupe in the upper corner away from the finger magnifies the object's anchor nearest to where it was grabbed, with its coordinates.
- **New entries in Object actions and in the group menu (several objects):** Mirror, 2-point align, Step & repeat, Repeat last transform and Pinpoint nudge.
  - **Mirror:**
    - flip horizontally or vertically about the selection's centre;
    - make a mirrored copy;
    - mirror across a line through two exact points.
  - **2-point align:**
    - pick two anchors on the selection, then two targets on the canvas;
    - or enter exact coordinates.
    - Options: uniform scale, and duplicate instead of move.
  - **Repeat last transform** applies the document's last transform to a copy of the selection and selects the copy, so repeating builds a series. These record the last transform:
    - the Transform and Duplicate with transform dialogs;
    - canvas moves and handle drags;
    - mirror and align.

    Nudges do not record it.

### Step & repeat (feature D)

- **Linear steps:** copies 1–100, with a move, rotation and scale per copy about a pivot. Each one is cumulative.
- **Radial ring:** 2–100 items in total, the original included, evenly spaced around a centre. Items can turn with the ring or keep their orientation.
- **Result:** the array is one undo step and becomes the selection.

### Region fill recolour (feature E)

Filling a region that already has an unstroked fill of the same region recolours that fill in place. It does not stack a duplicate. Refilling in the same colour changes nothing.

## Choices that differ from the handoff

- **Rail consolidation.** The 038 single buttons Nodes, Shapes and Stencils moved into the flyouts (Select > Nodes; Bézier > Line/Rect/Ellipse/Stencils). This keeps the rail and both scrubbers on screen in portrait on the SM-T510. Choose tool, Options and the drawers still list every tool.
- **Back gesture.** The first device build showed that sliding right from a held rail button started Android's edge back gesture. That left the tool, or exited the app.
  - Each flyout button now excludes its central 36 dp band from the system back gesture. Android honours at most 200 dp per edge, so whole 48 dp buttons (240 dp) would not all fit.
  - Lifting without sliding leaves the flyout open, so you can tap a choice instead. A touch elsewhere closes it.
  - Long-click (TalkBack) lists the same choices.
- **SIZE follows the tool.** With an eraser active the scrubber reads ERASER and sets the eraser diameter. This is the Adobe Draw behaviour.
- **Toolbars fade once the stroke moves, not at touch-down.** Taps such as Bézier anchors, fill and selection do not make the toolbars flicker. Only stroke tools fade them: brushes, erasers, line/rect/ellipse, trace and knife.
- **Symmetry state.**
  - The number of axes and the mirror choice are remembered between sessions. On/off is not, so the app never starts drawing symmetrically unexpectedly.
  - The centre resets to the artboard centre when another drawing opens.
  - Copies that coincide exactly with an earlier copy are dropped, for example a stroke drawn on a mirror line.
  - `Symmetry.commit` rebuilds the layer once, not once per copy.
- **Arrays keep the stroke width.** The handoff scaled the width with each step. 039 keeps it fixed, as Transform and Duplicate with transform do. Other array details:
  - selections may span layers;
  - each edit adds at most 2,000 objects;
  - copies keep the selection's paint order, copy by copy.
- **Guide crossings** now stay valid when only the last transform changes. Their validity check compares the guide folders rather than the whole construction record.
- **Unchanged.** The context bar still has its width and opacity scrubbers for brushes, and the layer-level Align & mirror tools in More layer tools are unchanged.

## Verification

- **Full build:** `GRADLE=…/gradle-8.10.2/bin/gradle bash BUILD_ANDROID.sh` passed on d8264d3. It covers:
  - VERIFY_SOURCE and TEST_CORE (CORE-REGRESSION-039.log): 38 JVM suites plus the release inventory and two source-integrity checks, 41 in all, the same way 038 counted 39;
  - `:core:check`, `lintDebug` and `lintRelease` (warnings only, of kinds already present in 038);
  - `assembleDebug` and `assembleDebugAndroidTest`.
- **Reproducibility:** two clean builds from d8264d3 gave the same APK (SHA-256 `f6cb3e97ad8e4d75955c10f9bec36c01b735607039125519d4d2adde2b414249`) and the same test APK (`92998e05316d77c37e954d18f466c03cd058f86bcc10da127ebe7b1d4b8ebcbf`). An incremental build gives a different hash. The release APK is the clean one.
- **New core gates:**
  - **SymmetryGate** (129 checks): off and identity; six-fold positions; the dihedral relation for mirrored copies; guide angles; dropping coincident copies; axis limits; sweep order matching shape order; one-revision commit above existing artwork; locked layers refused. Radial arrays with and without turning; linear steps with shift, cumulative rotation and scale at fixed width; limits; selections across two layers with paint order; the 2,000-object operation limit.
  - **SelectionToolsGate** (193 checks): object mirror (in place, copy, twice restores, diagonal line, guards); two-point alignment with and without scale; Repeat last series; the similarity used for Repeat last equals `ObjectEditing.transform`. Group mirror, align copy and repeat across layers. Region recolour: same region recoloured in place, same colour unchanged, a neighbour region added, a region with a hole, a brush-like fill not mistaken for the region. The 039 rail highlight policy; NUDGE and ARRAY availability.
  - **WorkspaceLayoutGate** now checks the 039 rail groups.
- **SM-T510**, Android 13, touch only, portrait, upgrade install over 038. Evidence is in DEVICE-TEST-EVIDENCE-039/:
  - **Rail (01):** five flyout buttons, Text, Touch, SIZE and ALPHA.
  - **Bézier flyout (02):** hold and slide, with Symmetry highlighted under the finger. Releasing opened the Symmetry dialog (03).
  - **Symmetry on (04, 05):** a 6-axis kaleidoscope turned one stroke into 12 copies (Artwork 2 → 14 objects). Undo restored the original file byte for byte (sha 9052a3f9…). Redo restored the copies.
  - **Hub and fading toolbars:** a mid-stroke capture shows all toolbars faded with every copy previewed live (06). The hub was dragged to a new centre, and the toolbars came back after lifting (07).
  - **SIZE scrubber:** dragged from 0.65 to 1.911 mm, with the preview ring and "1.911 mm" on the canvas. The value was committed to the brush (08, 09).
  - **Symmetric trim erase (10):** cut all 12 copies in one gesture (26 → 38 objects). The scrubber read ERASER 3.00 mm.
  - **Pinned flyout (11):** a hold then lift left the flyout open; tapping Symmetry opened the dialog; symmetry was turned off (12).
  - **Object drag loupe (13):** shown in the upper corner, with the anchor's coordinates.
  - **Object actions (14):** list the new entries.
  - **Repeat last:** copied the rectangle, shifted by the last canvas drag (−9.725, −5.167 mm). A mirrored copy matched it, since the rectangle is symmetric (15, 16).
  - **Nudge (17):** two Right taps and one Up moved the centre by exactly (+2, −1) mm. Holding Right repeated nine 1 mm steps, with no extra step when the finger lifted.
  - **Radial ring (18):** 6 items around the artboard centre (Layer 2: 6 → 11 objects), selected as a group. One Undo restored the previous file byte for byte.
  - **Region fill through the Fill flyout:** added one fill. Refilling in red recoloured that fill in place: still 7 objects with 1 fill, colour `ff202020` → `ffd53b36` (19).
  - **2-point align by canvas picking (20):** moved the rectangle exactly onto its copy, from (20.109, 21.021) to (10.384, 15.854) mm, and left it selected.
  - **Brushes flyout (21):** chose Ink from the top button after the exclusion fix.
  - **Bézier path with 4-axis rotation, mirror off (22):** became 4 triangles (Artwork 38 → 42).
  - **On-device runner:** passed all 187 checks: the 180 from 038, plus 7 for a rail that mixes flyout buttons and scrubbers. No preference file was left behind. Path.approximate fallback on API 33.
  - **Logs:** no crash or ANR entries for the app.
  - **User data:** the pre-039 backup (`device-backups/SM-T510-20261218-2007-pre-039`) was restored, with all four checksums matching. 039 reopens the drawing (23). The installed base.apk matches the release APK hash.

## Limits

- Touch only: S Pen, pressure and tilt with symmetry are still untested on hardware.
- These were not run on the device:
  - landscape;
  - the rail placed beside the layers (flyouts then open to the left);
  - TalkBack's long-click chooser.
- The back-gesture exclusion covers each flyout button's central 36 dp. A touch at the very top or bottom edge of a button, at the screen edge, can still start Back. Lifting and tapping always works.
- Each nudge is its own undo step.
- Symmetry applies to brushes, Bézier, primitives and erasers. It does not apply to fill, trace, text or knife.
- Debug signing only.

## Continuation

- **Stable checkpoint:** branch `dev-039` (local, not pushed). The APK source is d8264d3; later commits are records only. Release folder: `dist/039/`.
- **Next:**
  1. Owner review of the rail, symmetry and object tools on the tablet.
  2. Push `dev-038` and `dev-039` for CI when the owner agrees.
  3. Landscape and TalkBack pass. S Pen when a stylus is available.
