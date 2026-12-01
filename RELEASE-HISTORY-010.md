# VectorDraw 010 — Advanced shape editing

Independent Android vector drawing application, version 0.10.0 (10). Android 10+ for existing tools, Android 14+ for Pathfinder. No Adobe libraries, network service or account. Native project format remains version 5; build 009 files remain readable.

## New tools

Open **More tools → Shape editing**. The main manual-drawing interface is unchanged. All commands work on the active visible, unlocked layer of a manual drawing, and commit as a single undoable immutable document update. No tool automatically creates tessellations.

- **Pathfinder**: Unite, Subtract B from A (also a shape-based eraser), Intersect, Exclude/XOR, Divide (A-only, common area, B-only). Select two adjacent closed paths by drawing-order numbers. A is the first operand for subtraction. Both operands are replaced; results use A's stroke and current brush color as fill, or choose outline-only. Empty results require confirmation. Divider pieces are separate filled objects, with shared boundaries if stroked. Originals are retained when an operation fails. The path number overlay can be toggled from Shape editing and is not exported.
- **Scissors**: tap near an unfilled vector outline or open stroke; the closest curve parameter within 12 dp is selected numerically. A closed outline opens at the cut without discarding its implicit closing edge. Open strokes split into two. Exact scissors also accepts the 1-based path number, 1-based curve number (including any implicit closing edge), and a fraction from 0 to 1. Filled objects and endpoint-only cuts of open strokes are protected. Geometry uses de Casteljau subdivision, preserving the original curves to floating-point roundoff; touch picking is approximate.
- **Fill connected boundary**: specify distinct open paths in cyclic order (e.g. `1, 2, 3, 4`) with maximum endpoint gap (default 0.001 mm; range 0–0.1 mm). Paths can run in either direction. The new vector fill is inserted below the first selected outline, while original paths remain unchanged. Small accepted gaps are joined by straight segments. This is not general planar-region detection: intersecting paths must be split at junctions first. Self-intersecting boundaries follow the existing nonzero winding fill rule.
- **Show path numbers**: optional, session-only overlay showing active layer drawing-order indices. Labels may overlap on complex drawings; use zoom and the exact scissors dialog as needed.

## Geometry decisions and limitations

The core format still stores one contour per Shape. Android's supported `Path.op` API calculates Boolean vector geometry; `PathIterator` (API 34) extracts line, quadratic and cubic segments, converting quadratics to cubic equivalents. The adapter uses a local origin to reduce single-precision coordinate loss and rejects extents above 5,000 mm or input conversion errors over 0.001 mm. These checks are not a certified output error bound; Boolean operations are approximate, not double-precision exact predicates. API 29–33 users retain all earlier features and the new JVM scissors/fill tools; Pathfinder is unavailable there.

Compound paths with holes are deliberately unsupported in this release. Each native operation rejects output contour groups with overlapping or touching control-hull bounding boxes, including some valid separate contours; this conservative rule avoids incorrectly filling holes. Rational conic output is also rejected. The input budget is 2,000 curves across adjacent operands. PathOps is synchronous and may still be slow for complex inputs. Native Android rendering and PathOps need device qualification. Freehand erasure of filled shapes, arbitrary line knife, automated intersection-region filling, live layer outline links, and offsets remain future work. Subtract can remove a filled shape's edge area when the result is representable; it is not a gesture eraser.

References: https://developer.android.com/reference/android/graphics/Path , https://developer.android.com/reference/android/graphics/PathIterator , https://developer.android.com/reference/android/graphics/PathIterator.Segment .

## Build

Install Java 17/21, Gradle 8.10.2, Android SDK platform 35 and build tools 35.0.0. Set ANDROID_HOME or local.properties if needed. Preserve the existing signing key for upgrades.

```bash
cd ~/Downloads
unzip -o VectorDraw-010-SourceKit.zip
cd VectorDraw-010
sha256sum -c SHA256SUMS
bash TEST_CORE.sh
bash BUILD_ANDROID.sh
```

APK output: `dist/VectorDraw-010-debug.apk` after a successful compile/lint/build. GitHub Actions runs the same build script.

## Qualification

All ten independent JVM suites passed: 646,183 assertions total, including 59,021 new assertions on curve subdivision, closed-path opening, contour safety, replacement atomicity, 1,000 randomized endpoint-connected fills, save/reopen and SVG export. Java 8 syntax parse passed for 31 source files (not Android type checking). See CORE-TEST-RESULTS.txt. No Android SDK or Gradle is installed in the packaging environment. Android compilation, lint, emulator and physical S Pen testing were not performed. No APK is included.

An optional device smoke runner is included to exercise the actual native Boolean adapter. Connect a compatible Android 14+ device using USB debugging (or an emulator), then run:

```bash
bash TEST_ANDROID_DEVICE.sh
```

This builds and installs both debug APKs (requires matching signing key to upgrade an existing install), then runs the instrumented native geometry checks. A successful run prints `PATHFINDER_SMOKE_PASS`. This test has not been executed during packaging.

Manual checks: open an earlier project; cut a curved stroke and undo; cut a closed outline on the implicit closing edge; assemble four separately drawn boundary edges and fill; use two overlapping stamped shapes for each Pathfinder operation, test empty and hole-producing outputs; inspect SVG in a desktop vector editor; confirm hidden/locked layer protections, zoom and pinch interactions. Confirm path numbers are never exported. Test complex shapes on the S22 Ultra before treating this as production-ready.

Next: compound contours with true holes and SVG fill rules, full filled-area eraser/knife, planar intersection-region filling, then canvas rotation and live construction references. Keep all advanced tools optional.
