# VectorDraw 012 — Precision contour editing

Independent Android vector drawing application, version 0.12.0 (12). Builds on the actual 011 source. Existing tools require Android 10+, Pathfinder requires Android 14+ (API 34). No new runtime dependencies. Project format remains v6; earlier supported file versions remain readable. Back up existing drawings before installing a candidate.

## New workflows

- More tools → Edit nodes: tap a boundary or anchor, including an interior hole or disconnected contour. The chosen contour is highlighted, with its anchors and control handles visible. Drag a node or handle; More tools → Node coordinates allows numerical canonical coordinates in mm. In a linked tile project, picking a repeated instance edits its canonical contour, not just the copy. Selection clears when the underlying object or tile changes; node edits retain selection. Undo/redo restores immutable document snapshots.
- More tools → Shape editing → Make compound path: select multiple adjacent paths from a checkbox list, then choose even-odd or nonzero. Paths must be closed with identical stroke, fill and width; existing compound operands must share the chosen fill rule. Geometry is assembled without resampling, native Booleans or artificial connectors. This is not a union: overlaps, holes and alpha appearance can change. Adjacent-only selection avoids reordering unrelated artwork. Maximum 128 contours per object; existing document limits apply.
- With a contour selected, More tools → Shape editing → Selected contour / release: choose a contour by number, reverse its winding direction, change the object's fill rule, release all contours into separate outlines or filled objects, or activate the selected contour as a tracing guide. Releasing outlines discards fill and uses the current visible brush color if the original stroke is transparent. Releasing filled objects can fill holes; explicit confirmation explains this. Undo restores the original compound. Guide creation preserves Bézier curves and is limited to 512 segments; existing guide/stencil save commands can store it for reuse.
- More tools → Shape editing → Scissors: tap an unfilled compound boundary, or specify path, contour, curve and fractional position using Exact scissors. The selected contour is opened into an independent path; remaining closed contours retain their group and coordinates. Filled objects are protected. Scissors and native Booleans remain restricted to manual (non-repeat) drawings. Contour make/release and node editing work with linked tiles subject to repeat capacity limits.

## Implementation and safeguards

`ContourEditing` is a new pure-Java core class for contour picking, assembly, release, winding reversal, fill-rule changes, extraction and outline scissors. Anchor/handle selection uses double-precision document coordinates; handles are prioritized on the selected contour. Boundary picking uses bounded adaptive Bézier subdivision, not a certified exact nearest-point solver. A work cap prevents pathological selection; zoom in or select a contour by number for crowded artwork. Visible unlocked nonzero-opacity layers participate in picking. No geometry is flattened in storage or export. Android Pathfinder is unchanged, including its precision/conic limitations documented in 011. Document edits go through immutable snapshot validation, history and autosave. General multi-object transforms are not implemented; multi-selection applies to make-compound only. Filled knife, freehand filled eraser, offsetting and intersection-region filling are deferred until native geometry and topology can be qualified.

## Build on Debian

Requires JDK 21, Gradle 8.10.2 (or compatible wrapper), Android SDK platform 35 and build tools. Application ID remains unchanged.

```bash
cd ~/Downloads
unzip -o VectorDraw-012-SourceKit.zip
cd VectorDraw-012
sha256sum -c SHA256SUMS
bash TEST_CORE.sh
bash BUILD_ANDROID.sh
```

APK output: `dist/VectorDraw-012-debug.apk`. With an Android 14+ device connected through ADB, `bash TEST_ANDROID_DEVICE.sh` builds/installs debug and instrumentation APKs and exercises existing native Pathfinder smoke tests. It does not automate the new touch UI.

## Qualification and device checklist

`CORE-TEST-RESULTS.txt` records the actual JVM test run: all twelve gates, including 500 randomized new cases. New coverage includes selection of inner contours and implicit closing edges, handle exposure, repeated offsets, curve preservation, fill rules, winding, locked-layer protection, release and fallback stroke, outline-only scissors, tracing extraction, save/read and SVG. Java syntax parsed successfully. Android compilation, lint, instrumentation and physical S Pen tests were not run because Gradle and Android SDK are not installed here. Treat this as a source candidate, not a qualified APK.

On the phone: draw two nested same-paint shapes; make even-odd compound; select the hole edge then drag a node; set exact coordinates; undo/redo; change fill rule and reverse inner winding; activate the inner contour as a guide; release outlines and cut only one contour; reopen project and compare SVG transparency. Check overlapping/near-coincident contours, high zoom, repeated instances and locked layers. Verify no unintended edits when cancelling or switching layers. Test Android 10 compatibility and native operations on Android 14+ independently.

## Next release

First run device qualification for native Pathfinder and touch editing. Then implement a filled-region eraser with explicitly bounded vector approximation, a zero-kerf filled knife with separate resulting objects, and contour offsetting with self-intersection handling. Keep these operations out of the primary drawing rail until validated.
