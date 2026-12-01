# VectorDraw 0.6.0 — Layer composition and handedness (Build 006)

Independent source release, continuing the drawing-first interface of build 003. No account, network permissions or telemetry. Application ID `com.vectordraw.app`, versionCode 6, versionName 0.6.0, minimum Android API 29, target/compile SDK 35. Not affiliated with Adobe. No changes to VinylStudio.

## Build and install

Requires Java 17 or 21, Gradle 8.10.2, SDK platform 35/build-tools 35.0.0, accepted licenses, `ANDROID_HOME` or `local.properties`. No Gradle wrapper JAR is bundled. Set `GRADLE=/path/to/gradle` if necessary. First dependency resolution requires network.

```bash
sha256sum -c SHA256SUMS
bash TEST_CORE.sh
bash BUILD_ANDROID.sh
adb install -r dist/VectorDraw-006-debug.apk
```

The script runs JVM gates, Gradle core checks, Android lintDebug and assembleDebug. GitHub Actions uses the same script. Preserve your debug signing key when upgrading. Export native projects before uninstalling. Build 006 writes native format v3 and reads formats v1, v2 and v3. Older builds cannot read v3 files; keep exported backups before upgrading. Legacy layers default to Normal blending. Pressure strokes are represented as existing editable closed paths, not a new object type. No repo has been pushed; no APK is included.

## What's new in build 006

- Layer options > Blend mode: Normal, Multiply, Screen, Overlay, Darken, Lighten, Color dodge, Color burn, Hard light, Soft light, Difference, Exclusion, Hue, Saturation, Color and Luminosity. Group opacity remains independent. All operations keep original editable paths. Layer appearance is stored in the immutable document and participates in undo/redo, duplication, metadata edits and transforms. Non-Normal layers cannot be merged; silently flattening them would alter the appearance. Existing opacity, visibility and lock merge guards remain.
- Renderer uses Android `Canvas.saveLayer` with `Paint.setBlendMode` and group alpha. The artwork stack is isolated from the white display backdrop and temporary guides whenever visible non-normal layers exist. Eyedropper uses the same group-composition method. Individual layer thumbnails deliberately show their own contents, not the final composited appearance. No bundled Skia or Adobe libraries.
- Minimum Android version raised from API 26 to API 29 (Android 10) to use the platform BlendMode API rather than silently approximating modes on older releases. This is a compatibility decision, not a native-engine migration. Confirm the target tablet is on Android 10 or newer before installing.
- More tools > Toolbar side: Left or Right. Swaps the brush and layer rails without recreating the drawing view; local preference persists between launches. No network services.
- SVG uses CSS mix-blend-mode and an isolated artwork group, with no raster flattening or extra background cut path. Some SVG consumers, especially cutter importers, ignore these styles. Check the appearance in the receiving editor; use Normal mode for cutting workflows. No claim of universal preview/export pixel parity.
- Format v3 adds one stable blend-mode ID byte per layer after opacity. Invalid IDs are rejected; formats v1 and v2 map to Normal. All prior geometry features are retained.

### Verification and device gate

The JVM suite ran six gates with 528,727 checks, including 1,090 new composition checks. The new gate tests all 16 modes at five opacity values, immutable edits, duplicate/transform/clear, migration from v2, stable IDs, malformed ID rejection, SVG markup and merge restrictions. These are document/serialization tests, not Android pixel tests. Android SDK/Gradle are unavailable in the authoring environment; no APK, Android lint result or device performance measurement is included.

On Android 10+, create overlapping red/blue filled objects on separate layers. Check Multiply, Screen, Overlay, Difference and all four non-separable color modes, with transparent and opaque artwork. Compare against a browser rendering of the exported SVG on white; sample interiors using the eyedropper. Exercise hidden layers, undo/redo, layer transformations, merge rejection, app pause/resume, native export/open, right toolbar persistence and gesture cancellation during mode changes. Check memory/latency when multiple blended layers fill the viewport.

### Audit-driven priorities

Builds 004–005 already provide five vector brushes, partial vector erasing/filling, color wheel, layer transformations and 20 stencils. Prioritize reference image layers with bounded async decode, project gallery, multi-path region fill, Boolean/knife operations, smoothing and stylus tilt/latency. Later add text, gradients, group/mask hierarchy and optional advanced drawing tools. Native rendering changes require measured profiling evidence. Creative Cloud, Behance, stock integrations, proprietary formats and large raster brush libraries are not prerequisites for manual vector tessellation and are deferred. Features of Illustrator desktop/iPad or Fresco should not be treated as confirmed capabilities of Draw 3.7.29 solely from shared APK libraries.

## What's new in build 005 (historical)

- **Move layer:** select a visible unlocked layer containing artwork, then tap Move layer in the left tool rail (scroll if necessary), or tap its thumbnail again and choose Move layer on canvas. Drag anywhere on the canvas to translate the layer. Drag the blue pivot to place it independently; drag the upper circular handle around the pivot to rotate. Two fingers translate, scale and rotate around their midpoint. The transformed layer is previewed in the existing stack; release commits one undoable document edit. Pinch begins from the original document snapshot, so a one-finger preview before the second finger joins is discarded rather than compounded. Other layers stay unchanged. Canvas zoom is available through Pan mode. This direct mode is for manual projects, not linked-repeat projects.
- Tap Move layer again for Duplicate layer, horizontal/vertical flips, exact transform, numerical pivot placement, reset pivot and return to brush. Quick duplicate retains the pivot for repeated rotations. Numerical transform can apply precise rotation (e.g. 60° or 90°), translation and uniform scale. Moving the pivot alone does not modify artwork or create an undo step. Pivot is session-only and resets on layer selection changes, ordinary layer operations or undo/redo. Scaling scales stroke width as well as geometry, subject to existing valid document limits. Bounds are conservative Bézier control-point bounds, not tight outline bounds.
- **Nine new outline guides:** diamond, right triangle, octagon, parallelogram, rounded rectangle, quarter arc, S-curve, lens and second French curve. Together with the 11 existing stencils, there are 20 choices. The gallery scrolls vertically. Round-rectangle corner radius is 20% of the shorter full dimension; circle/arc/rounded corners are cubic Bézier approximations. Trace and stamp preserve those original cubics exactly. The lens and French curves are designed cubic shapes, not CAD circular-arc primitives.
- **Construction references:** Shapes > Guides > Keep active outline as reference. Up to 12 inactive references can remain visible alongside the active traceable outline. Choose Shapes again to place another outline; select an existing reference from the Guides list to reactivate it (the previously active guide becomes a reference). Only the active guide responds to trace/gesture/stamp/fill. Hide/show all, remove active or clear references from the same menu. Guides remain session-only, are cleared on New/Open, and never enter the saved artwork or SVG unless explicitly traced or stamped.
- Direct gesture previews are held separately from the committed document, with cancellation/invalid-range rejection. Autosave is also deferred during inherited node/edge drags until a committed state is available. Hidden layers cannot be transformed through the numeric engine.
- No new project format, application ID or signing changes. Existing editable projects remain compatible. No automatic tessellation or snapping is enabled by default. No new dependencies.

### Manual tessellation workflow

1. Choose a hexagon, diamond or other outline. Size/rotate it with two fingers or via exact guide settings. Trace a portion, or stamp a full outline onto a construction layer.
2. Keep the outline as a reference and place a circle/arc/French curve over it. Trace the required pieces on a new artwork layer. Toggle the reference guides independently of the saved artwork.
3. Select the finished section's layer; tap Move layer. Set a pivot at a chosen vertex/intersection (drag it or enter coordinates). Duplicate the layer, then use exact transform for the desired rotation or flip; repeat as needed. Merge down when both layers are visible, unlocked and fully opaque. The underlying artwork remains editable.

### New device acceptance checks

- Use all 20 stencils, including partial traces crossing a segment boundary, rounded corners, and a full closed-loop stamp. Pin and activate several outlines, verify inactive references cannot be accidentally traced, and confirm export excludes them.
- In manual drawing mode translate a layer; position a pivot outside its bounds and rotate around it. Test one-finger-to-two-finger transition, pinch/twist, finger lift order, third touch, Android cancellation and app backgrounding. Confirm only one undo step per committed gesture and no artwork changes on a cancelled gesture. Check other layers' paint, opacity and order.
- Duplicate at a selected pivot, rotate exactly 60° six times from original positions for a closure check, flip twice, merge and export. Reopen and verify geometry. Verify invalid scale is rejected without replacing the document. Select hidden/locked/empty layers and check transform is unavailable.
- Review latency with large drawings. Preview currently rebuilds the transformed layer from its initial geometry on each motion event; there is no measured frame-rate guarantee. Android UI and gesture acceptance are still outstanding.

## Drawing tools

- Pen: constant-width technical path, appropriate for manually tracing and constructing tessellations.
- Round: pressure-controlled width with a substantial minimum width.
- Ink: stronger pressure response, narrower light strokes.
- Chisel: 45-degree directional width profile, approximating a broad nib; not a full elliptical-nib sweep or hardware tilt engine.
- Taper: pressure modulation and narrowing at both stroke ends.
- All brushes support size, color and opacity. Freehand vector strokes read Android stylus pressure and historical positions/pressure. Finger drawing uses full pressure. A tap creates a vector dot. Variable-width strokes use a single filled contour rather than overlapping translucent stamps, with sampled rounded caps and local normal-based widths; the contour is editable with the node tool. It does not retain an editable centerline or pressure profile. Sharp turns/self-overlaps can produce outline artifacts. No hardware tilt or predictive rendering yet. Stroke width/taper is not applied to geometric stencil traces, which remain exact cubic subpaths with constant width.
- Strokes currently have a 1,800 accepted-sample limit per gesture; exceeding it rejects the gesture with a message. The existing 20,000 document-segment and repeat budgets still apply. Very long or fast strokes need testing; future work should use incremental curve fitting rather than retaining all samples.

## Erasing and filling

- Tap Eraser, enter diameter, then choose Trim strokes or Whole objects. Drag across artwork. The red translucent trail is a temporary eraser guide, not an erase preview; release commits the edit atomically as one undoable document change.
- Trim strokes operates on open stroked paths on the selected visible unlocked layer. It uses a swept circular eraser and recursive de Casteljau splitting, preserving the remaining cubic subcurves. It conservatively removes centerline sections within eraser radius plus half stroke width, with bounded subdivision tolerance, so the trimmed round caps may leave a slightly larger gap than a true outline subtraction. Closed paths and filled pressure-brush contours are deliberately unchanged by Trim strokes.
- Whole objects deletes touched paths, including filled outlines. Interior hit tests use bounded cubic sampling. Whole-object hit testing and trimming are approximate; near-tangent cases may be conservatively erased. There is no general Boolean subtraction of filled contours or compound paths yet. Erase work is bounded; very complex gestures may be rejected. These editing tools are currently restricted to blank/manual drawing projects, not linked repeat projects.
- Fill: tap inside a single closed or nearly closed path in the selected editable layer. Long-press and release inside a path while using a brush also fills it. A near-closed path may be closed by a straight segment if its endpoint gap is within 10dp converted to document units, capped at 3 mm. This is a single-path fill, not a bucket fill of regions formed by intersections of several paths. No arbitrary flood fill, and no detection of enclosed regions across layers. Existing stroke color and width are retained. Shape stencil fill still works as in build 003.

## Color and layers

- Color swatches, HSV hue/saturation wheel, brightness slider, editable six-digit HEX field, and opacity. The color wheel changes hue/saturation by touch; HEX is applied when the dialog is confirmed. More > Technical pen colors retains separate closed primitive fill color entry. Existing brush alpha remains independent of sampled or selected RGB.
- Sample (eyedropper): tap the visible artwork. A tiny offscreen Canvas composites the relevant vector paths and visible layer opacity against white; guides and UI are excluded. It uses the existing Android renderer at the current zoom, and then returns to the selected brush. Actual color fidelity and edge antialiasing require device testing.
- All build 003 layer controls remain: 32 layers, thumbnail rail, group opacity, visibility/lock, duplicate, reordering, transforms, flip, merge down/visible, clear/delete and undo. Merge restrictions remain fully opaque, visible, unlocked layers; merge-visible requires adjacency. New drawing tools never modify other layers.

## Existing manual drawing tools retained

Twenty traceable outlines including circles, ellipses, polygons, stars and French curve; two-finger guide positioning, rotation and scaling; partial vector trace; outline stamping and stencil fill; numeric guide dimensions; path/node editing; exact transforms and duplication; optional snapping/grid; normal canvas pan/zoom; optional p1 linked translation patterns; 40-step session undo; local autosave; native project import/export and SVG export. Advanced controls remain secondary. No new file format. The workspace starts with a blank manual drawing, not a guided workflow.

## Historical build 005 verification

`CORE-TEST-RESULTS.txt` records actual JVM regression results and Java 8 syntax parsing: 527,636 checks across five suites, including 2,000 randomized layer transforms and 2,000 randomized guide configurations in each of the two guide-related suites. Java parsing is not Android type checking. New gates cover brush connectivity and pressure response, single alpha outlines, erasing cubic segments, randomized swept erasures, near-closure, fills, layer protection, native/SVG persistence. An explicit `com.vectordraw.core.Outline` import also resolves an inherited ambiguity with `android.graphics.Outline`.

Android SDK and Gradle were unavailable in the authoring environment, so Android type checking, lint, APK compilation and device testing have NOT been completed. This is a source candidate, not a qualified APK. The original Adobe APK is not available for direct side-by-side comparison; behavior follows the documented original Draw workflow, not a reproduction of its proprietary algorithms.

### Device acceptance checklist

1. Install over build 004 with the same signing key. Reopen an existing drawing, test native export/reopen and verify SVG output.
2. Draw with S Pen and finger; compare all five profiles using slow and fast strokes, varying pressure and reversing directions. Verify single dots, long gestures, transparency, and no unintended strokes from palm touches.
3. Trace a circle/triangle guide with the technical pen width; pinch/twist/drag the guide, then stamp and fill it. Confirm exact existing guide behavior survives.
4. Erase part of an open Bézier path, verify two vector fragments and undo. Confirm closed/fill paths are unchanged by Trim strokes, and Whole objects works on pressure strokes. Ensure hidden/locked layers are protected.
5. Fill a closed outline and a nearly closed hand-drawn technical pen path. Verify an open outline with a large gap is not filled; undo the closing/fill. Try overlapping closed shapes and confirm topmost containing path on active layer is selected.
6. Choose colors from wheel and HEX, adjust brightness and opacity, sample a composited semi-transparent layer; verify guides are excluded and SVG output color is correct.
7. Duplicate/flip/merge layers and reopen. Check portrait/landscape, narrow phone, tablet, full-canvas mode and scrollability of brush rail.

Next priorities: reference-image layers, a saved project gallery with rendered thumbnails, planar-region fill, Boolean erasure of filled contours, improved pressure-stroke fitting, persistence of optional guide layouts, and Android performance measurements. Direct layer gestures and nine new stencils are in build 005. Keep the manual drawing experience primary.
