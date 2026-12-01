# VectorDraw 013 — Precision filled-vector editing

Independent Android vector drawing app, version 0.13.0 (13). Based on the actual build 012 source. Project format remains v6; no runtime dependencies added. Earlier drawing tools run on Android 10+. Native filled edits require Android 14+ (API 34), just like existing Pathfinder. Back up editable projects before installing.

## Eight development items

All new commands are in **More tools → Precision editing**. Existing primary brush rail remains unchanged.

1. Native geometry qualification: the instrumentation runner now exercises all five original Pathfinder operations, internal holes, curved union, swept and tap erasure, complementary knife halves, positive and negative offsets, hole contraction and nondividing-cut rejection. The script `TEST_ANDROID_DEVICE.sh` runs these against Android PathOps on the connected device. It was NOT executed in the authoring environment. JVM tests do not substitute for native qualification.
2. Filled vector eraser: choose diameter in mm and sweep the active layer. Only closed, visibly filled objects with transparent strokes are modified. The eraser subtracts round cubic capsule masks along the simplified pointer trajectory, leaving real editable holes and disconnected components; no raster or white paint. Single taps are supported. Maximum 256 sweep points, 512 native subtraction calls, document caps. Other stroked or open objects remain unchanged. A separate **Convert filled path to fill only** command explicitly removes a visible border stroke (appearance change, undoable). The existing trim-stroke and whole-object erasers remain independent. Circular caps use the usual cubic approximation; error grows with radius. Gesture simplification is screen-scale dependent.
3. Straight zero-kerf knife: drag a line whose midpoint is inside the target fill-only object on the active layer. Two complementary half-plane masks split the filled set into separate editable objects. The line is extended across the shape; curved/finite-stroke knife is not included. No intentional gap or stroke is introduced. Each side may contain several disjoint contours. A nondividing knife is rejected. Native float topology/rounding limits still apply; zero intentional kerf is not a certified exact cut.
4. Round inward/outward offsets: enter path number, signed distance (0.01–100 mm magnitude), and whether to keep original. First resolve the input's filled topology through native self-union; subdivide resolved boundaries at <=0.005 mm control-hull flatness (or distance/10 if smaller), then union/subtract round sweep bands. A smaller hole may disappear and an inward offset may split a shape. Reject collapsed results and >256 flattened edges. This is a bounded approximation, not an exact Bézier offset; only round joins, no miter/bevel. Resulting error is not certified; successive float Boolean operations and cubic circle approximation contribute additional uncertainty.
5. Intersection region fill: tap inside a bounded region formed by visible stroked centerlines on the active layer. A double-precision planar graph splits flattened curves at crossings, sorts adjacent half-edges by angle, removes dangling edges, enumerates faces, and represents nested disconnected exterior loops as holes. It inserts a stroke-free editable fill beneath the first visible outline, above earlier fill-only objects. Original outlines are retained and existing fill-only objects are excluded as boundaries so repeated fills work. Geometry is approximated by linear segments at 0.005 mm subdivision flatness; it is not exact original-curve extraction. Reject near-boundary taps, overlapping coincident segments, ambiguous bridge/touching faces, unbounded faces, and complexity beyond 1,000 flattened edges, 4,000 vertices, 6,000 split edges or 512 face loops. Near tangencies and sub-tolerance features may be unreliable. No implicit artboard boundary; use explicit closed construction lines.
6. Multi-object transformations: checkbox selection of paths on one active unlocked layer, common pivot, numeric translation, rotation, uniform scale, horizontal/vertical reflection and optional duplicate. Originals retain drawing order; copies append above existing paths in source order. Compound contours and stroke widths are transformed together. No general lasso, cross-layer selection or direct multi-object drag yet. Linked tiles transform canonical artwork subject to existing capacity limits.
7. Live layer outline: choose one source layer (even hidden/locked) to display its contour centerlines as a non-exported overlay using the existing guide appearance. Changes and transforms reflect immediately, and layer reorder/undo follow immutable source identity when possible. Ambiguous merges/deletions/replacements clear the reference. Hidden source anchors can participate in existing two-point alignment. This is a session-only visual tracing reference, not a persistent constrained-trace guide; the old saved outline/stencil tools remain available. The ordinary layer's artwork still exports if its own visibility allows it.
8. Canvas rotation: explicit angle, optional two-finger rotate while zooming/panning, and reset. Pan and picking use inverse view transforms; artwork and export coordinates do not change. Fit resets rotation. Trace-guide and layer-transform gestures keep their previous meanings (they transform the guide/layer rather than the view). View rotation is session-only.

## Safety and compatibility

Document mutations use immutable snapshots and validated capacity limits. Geometry jobs run on the existing background worker and commit only if the source document, active layer and edit epoch still match and no drawing/transform gesture is active. Failed native results do not partially replace the document. Eraser, knife, offset and region fill require a manual non-repeat drawing. Native conversion retains the existing local-origin float checks, 5,000 mm combined-extent limit and conic rejection. It uses `PathIterator.Segment` (API 34), documented at https://developer.android.com/reference/android/graphics/PathIterator.Segment . The native adapter is not yet validated on real hardware.

## Build on Debian

Requires JDK 21, Gradle 8.10.2, Android SDK platform 35/build tools. Application ID unchanged.

```bash
cd ~/Downloads
unzip -o VectorDraw-013-SourceKit.zip
cd VectorDraw-013
sha256sum -c SHA256SUMS
bash TEST_CORE.sh
bash BUILD_ANDROID.sh
```

APK output after successful build: `dist/VectorDraw-013-debug.apk`.

With one Android 14+ device connected via ADB:

```bash
bash TEST_ANDROID_DEVICE.sh
```

This installs the debug APK and instrumentation APK, then checks real native geometry. Same-signature update is required to retain app data. The build script also runs Android lint; GitHub Actions artifact name now matches build 013.

## Qualification

`CORE-TEST-RESULTS.txt` records the actual local run of all 13 JVM suites and JDK syntax parsing. No Android SDK, Gradle, ADB or connected phone was available in this environment; Android compilation, lint, native geometry tests, rendering/gesture validation and S Pen latency are outstanding. This is a development source candidate, not a qualified APK.

Device acceptance: create two overlapping circles and a square with a hole; erase across interior/exterior and undo, check SVG holes; knife a filled shape and move each side; offset a square, curved shape and ring in both directions; fill several adjacent faces made from open and closed paths and compare at high zoom; transform disjoint selected paths and confirm unselected geometry and ordering are unchanged; select a hidden source layer as live overlay, edit/reorder/delete/undo; rotate canvas 37/90/180 degrees, test pan, pinch anchor, S Pen input, node editing, eyedropper, guide tracing and layer transform; verify SVG dimensions/geometry unchanged by view rotation. Check small shapes and 11-inch artwork, locked/hidden layers, cancellation during background jobs, and all existing project-load/save/export workflows. Record actual failures instead of assuming JVM checks cover native behavior.
