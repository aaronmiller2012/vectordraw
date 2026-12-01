# VectorDraw 011 — Compound paths and holes

Independent Android vector drawing application, version 0.11.0 (11). Existing tools require Android 10+, Pathfinder requires Android 14+ (API 34). No Adobe libraries, accounts, cloud service, or new third-party runtime dependencies.

## What changed

- Each artwork object owns up to 128 immutable contours, with independent closure flags and an explicit nonzero or even-odd fill rule. Compound objects require closed contours. Single-contour legacy behavior is retained, including ignoring paint fill on open strokes. All geometry is stored as double-precision cubic Béziers in millimetres.
- Native Pathfinder accepts compound inputs and returns one compound object per nonempty Boolean result, so nested holes, islands and disjoint regions are no longer rejected merely because their bounding boxes overlap. Divide can return up to three separate objects. Both operands are still replaced atomically; undo restores them. Output inherits operand A's stroke and the selected fill color, as in 010. A stroked Divide result may have coincident shared boundaries; use fill-only if duplicate cut edges are undesirable.
- SVG writes multiple independent M/C/Z subpaths in a single path, with an explicit fill-rule. No synthetic connector is added between contours. Canvas drawing, layer thumbnails, gallery artwork thumbnails, fill picking, whole-object eraser, layer transforms and alignment, anchor selection, intersection detection and repeat bounds consider all contours. Construction folder capture exposes each contour as a separate tracing guide; it does not change the artwork.
- Native document format is now v6. The reader accepts versions 1–5, migrating single contours to nonzero fill. v6 writes a stable fill-rule byte (0 nonzero, 1 even-odd), stroke, fill, width, contour count, then each contour's closed flag and cubic coordinates. The existing construction-folder wire layout is unchanged. Older application versions cannot read v6 projects or newly written stencil libraries. Back up projects before upgrading.

## Geometry precision and limitations

The Android bridge uses Path.op and PathIterator with a local origin; native input conversion rejects >0.001 mm coordinate error or >5,000 mm extent. This is a conversion check, NOT a guaranteed output error or topology bound. LINE and QUAD are represented as exact polynomial cubic equivalents of the native coordinates; CUBIC is retained; rational CONIC and inverse fill output are rejected. Malformed/disconnected/unclosed results and capacity violations are rejected. Native PathOps can change geometry numerically, and the Android result still needs device qualification. Hit testing uses the existing 48-sample-per-cubic winding approximation across every contour; very small curved details can be misclassified. No polygon flattening is applied to stored or exported geometry.

The existing node editor, scissors and custom-stencil conversion are restricted to single-contour objects. The core has an indexed contour edit operation, not yet exposed in the UI. Compound objects can be recolored, transformed or deleted as a whole. Segment eraser does not modify compound objects. Freehand filled-area eraser, filled knife, arbitrary intersection-region filling, contour split/combine commands and live guides remain deferred. No cutter-specific qualification has been performed; SVG consumers must correctly handle fill rules.

Research references: [SVG paths](https://www.w3.org/TR/SVG2/paths.html), [SVG painting/fill rule](https://www.w3.org/TR/SVG2/painting.html), [Android Path](https://developer.android.com/reference/android/graphics/Path), [PathIterator](https://developer.android.com/reference/android/graphics/PathIterator), [Skia PathOps](https://api.skia.org/SkPathOps_8h.html). Native Android operations were retained instead of introducing polygon-only Clipper2 or JTS, since those would require flattening the authoritative cubic paths.

## Build on Debian

Requires JDK 21, Gradle 8.10.2 (or compatible wrapper), Android SDK platform 35 and build tools. Existing application ID is unchanged.

```bash
cd ~/Downloads
unzip -o VectorDraw-011-SourceKit.zip
cd VectorDraw-011
sha256sum -c SHA256SUMS
bash TEST_CORE.sh
bash BUILD_ANDROID.sh
```

Successful APK output: `dist/VectorDraw-011-debug.apk`.

With an Android 14+ device connected through adb, run `bash TEST_ANDROID_DEVICE.sh`. This builds/installs the debug and instrumentation APKs and tests native Boolean behavior, including nested subtraction. Test the five Pathfinder operations, a hollow shape above a contrasting lower layer, recoloring, undo/redo, save/reopen, thumbnail appearance, mirrored geometry and SVG import in a separate vector editor. Confirm hole transparency and no spurious cut connectors.

## Qualification

`CORE-TEST-RESULTS.txt` records the actual JVM run. All eleven suites passed. CompoundPathGate adds randomized mirrored/rotated rings, both fill rules, nested islands, disjoint contours, codec round trips and truncation, v5 fixture generated by the unmodified 010 encoder, SVG output, construction capture, safe tool refusal, and hit testing. Core Gradle check now registers all eleven suites. Android compile/lint, native instrumentation and physical device testing were not run because Gradle/Android SDK are unavailable in the working environment. This source kit is a candidate, not a qualified APK.

## Next

Contour-aware node selection/editing, explicit compound make/release operations with fill-rule safeguards, then filled-shape knife and freehand filled eraser. Keep the existing drawing interface uncluttered.
