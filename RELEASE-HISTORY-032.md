# VectorDraw 032 — Direct object transformations

Baseline: build 031, commit c50497e. Version 0.32.0 / code 32. Independent daytime branch; no document codec change.

- Select mode shows four proportional scaling handles and one rotation handle above the object. Drag painted geometry to move as before. Corners scale around the center of the control-point bounds; the round handle rotates around that center. Small objects receive a minimum-sized handle frame. Handle hit-testing precedes ordinary object hit-testing, and the initial grab offset is retained.
- Transform previews are outlines only; the immutable source document is preserved until release. One successful release creates one undoable transaction. A cancelled gesture or stale document cannot commit. Locked, hidden, transparent and clipped layers do not expose transform handles.
- Exact Transform and Duplicate with transform now include proportional scale (1–10000%) alongside translation, rotation and numerical pivot. The form is scrollable. Stroke width is kept constant for stroked paths; filled brush outlines scale as geometry. Compound fill rules, text frames and gradient metadata are preserved. Repeated motifs transform in canonical coordinates; repeat limits still apply.
- Existing right-side layer dock and large document capacity are unchanged.

## Verification

29 portable JVM suites passed, including 8,085 ObjectHandlesGate checks for hit targets, no-op/offset, scale limits, rotation, compound and rich objects, repeated motifs, stale revision rejection, undo and randomized preview/commit correspondence. Release inventory and Java syntax parsing passed. Android SDK/Gradle toolchain not available here: Android compilation, lint and physical S Pen verification pending. No APK is included.

## Scope

Center-anchored uniform scaling only; independent-axis scale, snapping during object drag, multi-object selection, live dimensions and movable on-canvas pivots remain future work. The frame uses conservative control-point bounds, not exact curve extrema. Outline preview does not hide the original artwork. Very large objects may have handles outside the viewport: zoom out or use exact Transform. No promise of device performance until measured.
