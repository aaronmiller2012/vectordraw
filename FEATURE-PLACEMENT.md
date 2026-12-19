# VectorDraw feature placement — navigation specification (024, current table 039)

Baseline: uploaded VectorDraw 023 SourceKit (SHA-256 d78fe01941e78b03fd65ffbacb117591409b34cb0fefed421e676dbf63cfd5cd). The navigation patch is applied in daytime source release 024; no new APK has been built. Do not overwrite Hermes's concurrent UI work. Apply only if compatible; otherwise merge the intent method-by-method. Existing core, codec, exporters, preferences and geometry algorithms remain unchanged.

## Primary feature homes (current: build 039)

Build 038 gave each feature one home; build 039 groups the toolbar into hold-to-choose flyouts. The table below replaces the 024 table; the build sections further down keep the history.

| Home | Contents |
|---|---|
| Project | Gallery (NEW PROJECT, open, rename, duplicate, delete), open/save project file, canvas size, backup & recovery (including local diagnostics) |
| Left toolbar | Brushes, Bézier, Select, Eraser, Fill (tap: the tool; hold and slide, or hold and lift then tap: its flyout), Text, Touch draws/pans, SIZE and ALPHA scrubbers |
| Toolbar flyouts | Brushes: Tech pen, Round, Ink, Chisel, Taper, Settings · Bézier: Bézier, Symmetry, Line, Rect, Ellipse, Stencils · Select: Select, Nodes, Nudge, Array, Sample · Eraser: Trim, Object, Filled, Scissors, Knife · Fill: Fill, Region, Boundary |
| Toolbar > Bézier > Symmetry | On/off, 2–24 axes, kaleidoscope mirror, centre X/Y, centre on artboard, lock centre; drag the hub on the canvas |
| Toolbar > Text | Add text, text on path, edit text, text to outlines |
| Toolbar > Stencils & guides | Choose stencil, trace/stamp settings, save active guide, capture layer outlines, saved project guides, guide appearance, shared stencil library |
| Context bar (above Undo) | The active tool's direct controls: width, colour, opacity; Bézier finish; object Transform, Duplicate, Object actions, Deselect; eraser size and type; measurement clear |
| Context bar > Object actions (one object or a group) | Duplicate with transform, Mirror, 2-point align, Step & repeat, Repeat last transform, Pinpoint nudge, move/copy to layer, delete, arrange, add to selection; groups also Align & distribute |
| Edit | Combine shapes (Pathfinder), scissors, exact scissors, knife, join, offset, compound path, Appearance (gradients, remove stroke) |
| Precision | Snap & constraints, measurements, reference outlines, construction guide, guide crossings, intersection snapping |
| Export | SVG, PNG (transparent or white), PDF, cutter SVG, layer separation |
| Right dock | + Layer, layer stack with eye and lock per layer, Photo +, Layer options |
| Layer options | Opacity, blend, rename, duplicate, move up/down, transform/flip, move on canvas, merge down, clear, delete, More layer tools |
| More layer tools | Merge visible, Align & mirror layers (point picking, exact alignment, mirror, pivot, repeat last transform), groups, clipping masks, live outline |
| Bottom bar | Undo, Redo, Options (active tool settings not on the context bar), Layers (dock), Snap, View |
| View | Fit, zoom, rotate, hide tools, hide both docks, grid, rulers, path numbers, hide/keep tools while drawing, toolbar side |

## Merge instructions

1. Commit/checkpoint current Hermes work. Do not reset, checkout old 023, or force-apply to a changed Activity.
2. From the repository root run `git apply --check /path/to/VectorDraw-FeaturePlacement-023.patch`.
3. If clean, `git apply /path/to/VectorDraw-FeaturePlacement-023.patch`. If not clean, inspect patch and transfer the routes into current components. In particular preserve Hermes's newer layout, brush controls and any added feature handlers.
4. Run `bash TEST_CORE.sh` and the current Android compile, lint, unit and instrumentation gates. Do not bypass gates or change release number just to merge.
5. Test the following on phone or emulator before packaging. Use device screenshots and TalkBack; no purely static verification is a substitute.

## Acceptance checks

- From canvas, tap Layers; layer actions open. Hold is optional shortcut to toggle the dock; View includes a visible alternative. Test when both docks visible, both hidden, and only one hidden.
- View toggles grid, rulers, path numbers, rotation and dock visibility without changing artwork. Finger drawing setting persists; changing snap settings cannot silently alter finger preference.
- Draw > Shapes creates primitives; Draw > Stencils selects tracing guides. Active rail highlight matches the distinction.
- Draw > Erasers clearly separates stroke trimming, whole-object deletion and filled area erasure. Preserve native/API and editable-layer validation.
- Draw > Fill exposes all three operations and preserves editable-layer checks.
- Edit > Paths exposes join, offset, compound paths, Pathfinder and scissors/knife. Preserve original callback behavior, stale selection checks and undo.
- Select a node: find exact coordinates, contour actions, object transfer, gradient and text editing without visiting Precision. Test unavailable selections and locked layers.
- Create unfinished Bézier path. Open Options and finish open/closed without losing anchors; browse drawers and cancel. Any action requiring draft disposal must ask explicitly. Test View toggles while draft exists.
- In linked tile project verify linked edge editing, tile dimensions and no accidental manual-only actions. In manual canvas verify linked tile controls are absent from Precision.
- Import photo through Layers; find position/opacity, filters and remove. Verify export excludes reference.
- Save editable project through Project; export layer separation and registration marks through Export.
- On 320/360/420dp, landscape and 200% font scaling, labels wrap or otherwise remain readable and touch targets usable. Existing ToolDrawer accessibility and sizing still require device qualification.

## Design follow-through for Hermes (not implemented by this patch)

- Add visible breadcrumb/back from nested drawers, returning to parent instead of canvas on Back. Limit routine features to one drawer level and advanced ones to two; avoid modal chains when selecting a real object is not required.
- Add optional searchable tool index (synonyms: combine/union, trim/cut, opacity/transparency, stencil/trace, node/anchor); route to existing handlers, not duplicates. Keep primary hierarchy usable without search.
- Context-sensitive affordances: show prerequisites in place (select a path, unlock layer, requires Android 14) instead of only toast after tap. Don't hide generally useful features solely because selection is empty; hide project-specific modes when irrelevant. Make destructive actions visually separate.
- Make Bézier Finish and Close direct controls when a draft exists; active tool settings should be visible and not dependent on long press. Keep same draft lifecycle/undo logic.
- Consolidate all brush nibs into a compact brush selector if it improves canvas width; preserve per-tip long press and visible settings. Use familiar icons plus labels, not icons alone.
- Do not move actions just to fill a grid or introduce new top-level categories without evidence. Every new feature needs a canonical home and at most useful shortcuts.

## Validation completed here

- Java syntax parse of both edited files: PASS (JDK compiler parser; not Android type checking).
- `git diff --check` and reverse patch applicability: PASS.
- Existing 22 JVM suites and release inventory: PASS (949,733 reported checks in 023; see actual gate log). These exercise existing core algorithms, not Android navigation.
- Android build, lint, runtime navigation, touch interactions, accessibility and device screenshots: NOT RUN (no Android SDK/Gradle in environment). No new APK produced, no assertion of UI qualification. The daytime source release is numbered 024.

## Build 030 migration status

Stable categories remain Project / Draw / Edit / Precision / Export. `EditorCommands` is the canonical catalog for the 56 migrated routes; existing indexed or parameterized actions are intentionally not yet centralized. Keep Edit > Appearance separate from Precision. See RELEASE-HISTORY-030.md for rationale and limitations. Use existing handlers and undo transactions rather than inventing duplicate implementations.

## Build 031 layer dock (supersedes previous modal layer list)

Layers toggles the nonmodal dock; the default is right with left brush rail. The explicit mirrored workspace setting is retained. Fixed add and options buttons flank a scrollable, top-to-bottom thumbnail stack. Visibility and lock are direct active-layer options; arrange retains explicit reorder commands. More opens the full layer tools drawer.

## Build 033 simplification

View places zoom, rotation, dock and display toggles on one sheet. Export exposes SVG, PNG background variants, PDF, cutter SVG and separation directly. Text creation/editing and gradient choices no longer require their former intermediate drawers. Precision exposes guide, reference-outline and intersection actions directly. Layer Options shows common actions in one sheet; More layer tools retains groups, masks, alignment and reference controls. Existing groups and project storage are unchanged.

## Build 034 layer visibility

The right dock exposes a direct active-layer Hide/Show action above Options. The same action remains in a long-pressed layer's options for nonactive layers. Both use the existing undoable layer change operation. The dock can still be collapsed via Layers.

## Build 038 drawing first, one home per feature

Tessellation projects are removed: no linked tessellation preset, Edge tool, tile options, tile seams export or linked-boundary setting. An older tessellation file opens as an ordinary drawing that looks the same; each drawn copy becomes its own object. Manual construction (duplicate, mirror, two-point alignment, pivots, repeat last transform) stays in More layer tools.

Removed duplicates, with the home that remains:

| Removed | Remaining home |
|---|---|
| Draw top tile | Left toolbar; colour and opacity on the context bar |
| Pan tool | Two-finger pan/zoom; Touch draws/pans on the toolbar |
| Edit > Select object, Edit nodes | Toolbar Select and Nodes |
| Edit > Selected object | Context bar Object actions |
| Edit > Transform multiple paths | Select with a marquee, then Transform |
| Edit > Edit text, Text to outlines | Toolbar Text |
| Paths & geometry > Contour actions | Nodes options |
| Precision > Guide settings, Saved guides & stencils | Toolbar Stencils & guides |
| Measurements > rulers, construction guide | View; Precision |
| View > Hide/show layers, finger input | Bottom Layers button; toolbar Touch switch |
| Dock Hide button | Eye on each layer |
| Layer options > Show/hide, Lock/unlock | Eye and lock on each layer |
| More layer tools > Reference photo | Dock Photo + |
| Object actions > Move/scale/rotate, Duplicate, Edit nodes | Context bar Transform, Duplicate; toolbar Nodes |
| Project > New project | Gallery NEW PROJECT |
| Brush Options drawer (width, colour, choose brush) | Options opens brush settings directly |
| Shape Options drawer (style, snap, choose shape) | Context bar; Options opens the shape chooser |

## Build 039 flyout rail, symmetry and selection construction

The left toolbar groups tools under five hold-to-choose buttons. A tap runs the button's tool. Holding for 220 ms opens a flyout. Slide onto a choice and lift, or lift first and tap a choice. Each button keeps its central 36 dp out of the system back gesture.

| Change | Home |
|---|---|
| Nodes (rail button) | Select flyout > Nodes; Select context bar > Edit nodes |
| Shapes (rail button) | Bézier flyout > Line, Rect, Ellipse; Choose tool > Shapes |
| Stencils (rail button) | Bézier flyout > Stencils; Choose tool > Stencils & guides |
| Hold Brushes for settings | Brushes flyout > Settings; Options |
| Hold Bézier for stroke & fill | Bézier context bar > Stroke & fill; Bézier Options |
| Hold Eraser for options | Tap Eraser again; Options |
| Brush size and opacity scrubbing | Rail SIZE and ALPHA (SIZE sets the eraser diameter while an eraser is active); the context bar keeps its scrubbers |
| New: Symmetry | Bézier flyout > Symmetry; Bézier Options |
| New: Pinpoint nudge | Select flyout > Nudge; Object actions; Nodes Options |
| New: Step & repeat (linear, radial ring) | Select flyout > Array; Object actions |
| New: Mirror, 2-point align, Repeat last for a selection | Object actions and the group menu (layer-level versions stay in More layer tools > Align & mirror) |
| New: hide toolbars while drawing | On by default; View > Keep tools visible while drawing |
