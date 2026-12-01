# VectorDraw 034 — Large-document viewport and layer shortcuts

Baseline 033, 230de90. Version 0.34.0 / code 34. Codec v7 and application identity unchanged.

- Cache conservative cubic control-hull bounds in immutable contours and shapes. Return defensive Bounds copies so callers cannot corrupt cached values. This removes repeated control-point scanning across drawing, picking, guides and export preparation.
- Manual canvas uses an O(n)-construction, paint-order-range bounding hierarchy. Inclusive viewport queries return BitSet candidates in original paint order; the query has a conservative extra screen-pixel margin. Only current render layers have index entries, invalidated on immutable layer revision or memory trim. Repeated tile enumeration, artwork geometry, SVG/PNG/PDF rendering, layer blending and clipping remain unchanged. Dense overlaps or spatially scattered paint order can reduce pruning effectiveness. Actual phone frame times remain unmeasured.
- Right layer dock adds an active-layer Hide/Show shortcut, with draft guard, accessible label and existing undo transaction. Thumbnail invalidation ignores name, lock, visibility and group changes when rendered pixels are unchanged; it still updates on artwork, clip, effective opacity, blend, artboard or repeat changes. Fixed shortcut costs 49 dp of vertical dock space. Correct diagnostic build identifier from stale 031 to 034.

## Verification

31 JVM suites passed. New ViewportIndexGate: 1,421,648 assertions, comparing 10,000-object candidate sets against exhaustive scans across ordered and shuffled paint order, edge intersections, bounds mutation isolation and transformed geometry. Release inventory and Java syntax parsing (103 files) passed. Android compiler, lint, native smoke and S Pen/device qualification pending: Android SDK and Gradle unavailable in this environment. No APK included. No claim of device timing or pixel parity until qualification. No new permissions/dependencies.
