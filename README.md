# VectorDraw 039 — touch-first drawing

Version code 39 / version name 0.39.0, application ID unchanged. 039 writes codec v7 and still reads every earlier file; older tessellation files open as ordinary drawings. No new permissions or runtime dependencies. See RELEASE-HISTORY-039.md, FEATURE-PLACEMENT.md and CORE-REGRESSION-039.log for scope and verification; 038 and 037 records remain for those builds.

## Build 039 flyout rail, symmetry and selection tools

The left toolbar has five hold-to-choose buttons (Brushes, Bézier, Select, Eraser, Fill) with size and opacity scrubbers at its foot, and the toolbars fade while a stroke is drawn. Symmetry repeats brushes, Bézier paths, primitives and erasers around a movable centre (2–24 axes, optional kaleidoscope mirror), one undo step per stroke. Selected objects and groups gain Mirror, 2-point align, Repeat last transform, Pinpoint nudge and Step & repeat (linear or radial ring). Refilling a filled region recolours it instead of stacking another fill.

## Build 038 drawing first

The built-in tessellation feature is removed: no linked tessellation projects, Edge tool, tile options or tile-seam export. Manual construction (duplicate, mirror, two-point alignment, pivots, repeat last transform) stays under Layer options > More layer tools. Each feature now has one home: the top bar is Project, Edit, Precision and Export. The left toolbar holds the drawing tools, including Text, while the Pan tool is gone in favour of two-finger pan. Duplicate entries are removed from the menus; FEATURE-PLACEMENT.md lists every home.

## Build 037 tessellation editing and projects

Erasers, fill, region fill, scissors, knife and the construction tools work in tessellation projects. An edit on any drawn copy changes the stored source, so every copy follows. Precision > Expand repeat turns the copies into independent artwork in one undoable step. Show source tile fades the copies so the editable artwork stands out. The open drawing belongs to a gallery project or is Untitled, and the top bar shows its name and save state. NEW PROJECT leads the gallery. Creating or opening a project never silently discards the open drawing.

## Build 036 workspace, shape operations, linked edges and multi-select

Finger drawing is on by default on devices without a stylus, with a Touch draws / Touch pans rail toggle. The layer dock always stays on the right with per-layer eye and lock buttons. Pathfinder and text outlines work on Android 10–13 through flattened results (0.005 mm). Tessellation edges can carry several nodes; the opposite edge follows exactly. Select's marquee picks every object it touches: move, scale, rotate, duplicate, delete, align and distribute them as one undo step.

## Build 035 integration and release integrity

Build 035 adds source-archive provenance checks and version consistency guards. All 034 feature implementations are retained.

## Build 034 viewport and layer workflow

Manual canvas rendering now uses a paint-order-preserving bounds hierarchy to skip off-screen artwork. Immutable curve bounds are computed once and returned defensively. The layer dock has a direct Hide/Show shortcut; thumbnail bitmaps survive metadata-only changes that do not affect their pixels. Repeat enumeration and export renderers remain unchanged.

## Build 033 slider-first interface

Scalar settings now use a common slider with value/unit readout, fine-range narrowing, full-range reset and +/- steps. Brush width, pressure, smoothing, transforms, dimensions, paths, guides and export DPI no longer need numeric keyboard fields. Canvas size uses millimetres with live inch/cm equivalents. Boundary path ordering uses Add path / Remove last. Names and HEX colors remain text. Common View, Export, Precision, text and layer actions are flatter; advanced commands and saved groups remain available. See the release history for details.

## Build 032 direct transforms

Select an object, drag a corner to scale proportionally about its center, or drag the round upper handle to rotate. Drag artwork to move; use Transform for numerical scale, rotation, pivot and translation. Preview is provisional until release. Stroke widths remain fixed for stroked paths. See release history for scope and qualification.

## Build 031 layer dock

The layer thumbnail stack is open by default at phone widths, on the right with the default left brush toolbar. Tap Layers to hide or restore it; the optional mirrored workspace remains available. Add and active-layer Options are fixed above and below the scrollable stack. Tap a layer to select without leaving the canvas. Hold a thumbnail for its options; visibility and lock are top-level actions. Layer thumbnails are refreshed only when their content or artboard changes.

## Build 030 command routing

56 shared command identities and live prerequisites; migrated toolbars, contextual actions and common drawer routes share one dispatcher. Unavailable migrated drawer actions explain why they cannot run. Context buttons keep their identity when availability changes. Advanced/indexed legacy actions remain staged for migration. No changes to geometry or project format.

## Build 029 document capacity

10,000 objects / 100,000 artwork curves. Per-path, construction and repeat limits remain unchanged. Larger files use codec v7 but cannot be reopened by older builds if they exceed their limits. Undo history is also bounded by geometry volume.

## Build 028 object editing

- Select (arrow) is independent of Nodes. Tap painted geometry with finger or S Pen; topmost editable hit wins. Blank taps deselect. Compound holes pass through to underlying artwork. Selected objects show all contours and a conservative bounds rectangle.
- Drag the currently selected object from its painted geometry to move it. An outline preview is provisional; release commits one undoable edit. Two-finger pinch/cancellation never commits a partial move. Drag movement is unsnapped for now; use Transform for exact placement.
- Transform, Duplicate, Object actions and Deselect are contextual. Duplicate creates an in-place copy at the top of the layer and selects it. Object actions include arrange, transfer, copy, delete and edit nodes. Clipped layers require release of the clipping mask for whole-object mutation. Selecting a layer keeps the 031 dock open.

## Workspace redesign

- Dark charcoal app chrome, native dark dialogs, cyan accent, contrast-backed active states, original white artboard and unchanged artwork/export colors. Styling is an interpretation of the requested VinylStudio-inspired compact layout, not a pixel-identical copy of its UI.
- Five icon-labeled primary drawers: Project, Draw, Edit, Precision and Export. Primary buttons fit a single row on normal phones, split into two rows at narrow widths or larger font scaling. Two or three columns in bottom-docked action sheets, depending on width and font scale. Both side docks independently collapsible via View. Tap Layers for layer management. Undo/Redo remain in the workspace strip; zoom and Fit are in View or pinch gestures.
- Path, contour, reference, guide and measurement actions use icon grids. Construction, layer actions, text/style, export and recovery are further grouped into purpose-specific drawers. Actual item selection (e.g. selecting a saved stencil or numbered path) still uses a list. Existing geometry handlers are reused. Browsing the primary drawers cancels provisional pointer motion but preserves unfinished Bézier anchors; changing away from Pen prompts to discard the draft. Scalar numerical settings use the slider-first controls introduced in 033.
- Tap the brush picker on the rail or Draw > Brushes, then tap a brush to select it. Hold any of the five nibs for its preset, including on the drawer tiles. Options > Brush settings is a direct accessible alternative; tap width for exact size or drag vertically to adjust. The settings sheet has exact size (0.001–100 mm), logarithmic size slider, pressure influence (0–100%), tilt influence (0–100%), smoothing limit (0–5 mm) and an actual engine-generated sample at varying stylus pressures. Preview is fit to the sheet, not a physical scale reference. Reset restores that sheet's default values; Cancel does not change preferences. Apply to a nonactive nib does not switch tools. Technical pen has constant width, so pressure and tilt sliders are disabled for it. Color and opacity remain shared, intentionally.
- Per-tip settings use versioned private preferences and validated double values. Upgrades seed previously global settings into each nib; switching tips restores its own preset. Settings are not stored in drawings or undo history. Old project files remain compatible.

## Validation and build

Build 034 introduced the viewport index and its regression gate. See the 035 regression log for the current run. Android instrumentation includes temporary isolated preference migration/reopen tests and active nib-state checks, not yet executed. No APK or screenshot is claimed. Test dark system bars, 320/360/420 dp layouts, large fonts, TalkBack, S Pen long press and pressure, draft preservation, all drawer destinations and existing export flows using DEVICE-QUALIFICATION.md.

```sh
bash VERIFY_SOURCE.sh
bash TEST_CORE.sh
bash BUILD_ANDROID.sh
```
Expected APK: `dist/VectorDraw-035-debug.apk`. Copy local.properties from a working prior source tree or set ANDROID_HOME. Use Gradle 8.10.2, JDK 17/21 and SDK 35. Run `bash TEST_ANDROID_DEVICE.sh` after compilation (API 29–33: `VD_ALLOW_LEGACY=1`).

## Prior mathematical baseline

## Mathematical changes

- **Brush**: retain the original compact strip for simple, non-sharp-turn geometry. For turns exceeding 60 degrees, crossing strips or an exhausted bounded polygon check, `SweptBrush` constructs consistently wound convex hulls of consecutive variable-radius circular nibs. Each pair uses common external tangents plus cubic arc approximations; containment of a smaller disc is handled explicitly. A single nonzero fill applies alpha once. Up to 1,800 accepted samples are supported within the existing contour/segment limits; long fallback strokes group positive-winding loops using retraced zero-area connectors. This fixes the observed out-and-back missing-fill bug. This is not a fully normalized planar union: overlapping internal edges remain and cutter preflight rejects unresolved boundaries. Normalize with native Pathfinder (API 34+) where possible, or reconstruct as clean outlines. Not an exact ellipse/chisel sweep; pressure/tilt still determine the existing effective scalar radius. Typical strip geometry remains a sampled approximation.
- **Curve containment**: `CurveMath` partitions cubics at derivative extrema and uses half-open horizontal ray crossings, with bracketed parameter refinement. Shared endpoints and extrema do not double-count a crossing; even-odd/nonzero rules and implicit closure are preserved. No fixed polygon samples for containment. Boundary-point ties follow the half-open convention; finite precision and tolerated sub-1e-8 mm endpoint discontinuities remain limitations. `Outline` uses even-odd as before. The original near-boundary circular probe passes both APIs.
- **Intersections**: signed-distance cubic roots for straight-line operands are isolated on monotone intervals. Separate roots are not merged by the former 2*tolerance physical radius. Nonlinear pairs use bounded control-hull subdivision, parameter refinement and a contraction screen using a second-derivative bound. Unsure roots, overlapping curves, near-singular Jacobians, endpoint ambiguities and work-limit results are reported incomplete; the existing UI disables intersection snapping for incomplete results. Floating-point screening is conservative engineering, not formal directed-rounding certification. The original close-root and near-miss cases now pass, as does a transverse nonlinear case.
- **Closest point and extrema**: stationary roots of squared distance (degree at most five) plus endpoints are evaluated for closest-point selection; polynomial derivative recursion replaces local sampled minimization. `CurveMath.tightBounds` computes axis extrema; existing conservative hull bounds are intentionally retained in rendering, tile expansion and safety preflight. Stationary-root search remains double precision; ill-conditioned multiple roots are not formally certified.
- **Text arc length**: subdivision shares a total 0.0005 mm control-polygon-minus-chord budget across the entire baseline; chord lower and polygon upper lengths are available. Local inverse uses bracketed partial chord evaluation and the actual cubic tangent, with a chord fallback at a stationary tangent. Flatness 0.005 mm, 32,768 piece and depth limits remain. This bounds the analytic geometric approximation apart from floating-point summation error. Existing stored text outlines are unchanged until regenerated.
- **Region fill and cut topology**: exact-double BigDecimal orientation fallback when scalar determinant cancellation is close; nearly parallel, potentially intersecting region edges are rejected rather than silently discarded. Arrangement still uses flattened centerlines and existing positional tolerances; not a fully exact arrangement kernel. Cutter SVG preflight uses bounded 0.005 mm flattening, rejects self-crossing/touching closed contours and redundant nonzero filled nested boundaries. It may reject high-complexity artwork (1,200 subdivision-point limit) or ambiguous geometry; this is not proof of minimum cut width, kerf, non-overlap between different objects, or cutter compatibility. Open unfilled plot paths remain supported. Native Pathfinder checks for distinct control points collapsing to identical local float positions across both operands, with a roundoff allowance; this is not a comprehensive native topology proof. Native offsets retain round joins and bounded flattening, with existing complexity limits; no exact offset-error certificate.
- **PNG**: one `RasterPlan` quantizes DPI down to an integer pixels-per-metre value, uses that pitch for both axes and rounds pixel extents up. Rendering and pHYs use the same pitch. No physical aspect-ratio distortion from independent axis metadata. Extent padding is less than one pixel per axis; effective DPI differs from requested by less than 0.0264 DPI. UI shows actual resolution and raster extent. External applications must honor pHYs.
- **PDF**: Android PdfDocument requires integer page points; artwork keeps 72/25.4 points/mm, while page size is rounded up. Confirmation displays requested artwork and actual page dimensions. Exact page boxes remain an outstanding backend limitation. Use SVG for exact physical page size.
- **Stencil dimensions**: circle and square heights derive from width; equilateral height is sqrt(3)/2 times width. The numeric form updates the derived field and disables editing it. Existing artwork is unchanged.

## Verification

`TEST_CORE.sh` and Gradle `check` register `MathematicalCorrectnessGate`. It exercises all executable build 020 math counterexamples, long retracing, multiple nibs, near-boundary inclusion/exclusion, near-miss and close roots, transverse nonlinear intersection, tangent ambiguity, analytic extrema and nearest point, global arc-length bracket and nonuniform line inversion, PNG pitch and pHYs bytes, PDF rounding, float collapse and orientation signs. 600 deterministic randomized cases compare closest-point distance against a 129-sample reference and check extrema and raster sizing. All 21 JVM suites passed. The test log includes actual assertion counts. Android instrumentation has additional native bitmap and PNG metadata cases, not executed here.

## Release limitations

Feature freeze remains appropriate. Before production: compile/lint, run native instrumentation, measure stroke preview performance (especially complex overlapping strokes), test native float-collapse guards and native offsets, inspect generated PNG/PDF and cutter imports on real hardware. No general SVG importer, full certified topology kernel, exact fractional PDF page box or benchmark-calibrated performance claim. Keep prior source and artwork backups.
