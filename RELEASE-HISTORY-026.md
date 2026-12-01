# VectorDraw 026 — Compact workspace

Parent: daytime-025 (phone screenshot confirms installation, not full device qualification). Document codec and geometry unchanged. No competing Hermes source edits.

- One brush rail picker replaces five preset tiles; long press edits current brush, all five presets remain in the picker. Bézier and node entry points are visible on the rail.
- Remove permanent brush size, opacity and color duplication. Contextual actions show width and opacity and a color chip. Existing tool command handlers retained.
- Merge undo/redo into the workspace row with Options, Layers, Snap and View. Zoom, Fit and rotation remain in View, with pinch zoom unchanged. Fit is directly available in View. Small widths and large font scales split rows.
- Compact icon, rail and drawer sizing with 48 dp minimum interactive targets under normal phone dimensions. View uses smaller logical groups. Status avoids duplicated active layer on the normal drawing screen.
- WorkspaceLayoutGate: 25,423 policy checks across widths, font scales and tool grouping; existing 23 JVM suites pass. Java parse pass. Android compilation/lint and live device layout remain pending.
- Transfer kit inherits 025-Fix1 Gradle discovery; isolated daytime-026 path. Source hashes, signing and version verification retained.

## Device qualification requested
On S22 Ultra, verify Taper picker, brush size/pressure and color/opacity; switch to Bézier and Nodes; verify finish buttons, undo/redo and layer actions; View > Fit canvas and Zoom & rotation; try portrait/landscape and larger fonts; check all toolbar labels fit and selected colors remain legible. Compare artwork dimensions and stroke appearance to 025. No actual Android UI measurements are claimed yet.
