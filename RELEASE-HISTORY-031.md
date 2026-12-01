# Build 031 — Persistent layer dock

Baseline: build 030 (`f04513d`); version 0.31.0 (31).

- Default phone workspace shows a compact right-side layer dock instead of hiding it below 420 dp. Existing optional mirrored brush toolbar setting is retained.
- Layers shortcut toggles the dock without opening a modal layer list. Fixed Add layer and active-layer Options flank the scrollable thumbnail stack. The former modal management list is removed. Advanced layer tools and reference photo remain in the stack.
- Visibility and lock are direct layer options; all existing ordering, opacity, blending, duplicate, merge, transform, clipping, folder and destructive operations remain available.
- Row views are reused when the number of layers is unchanged; unchanged layer thumbnail caches survive document revisions. Hidden and zero-opacity layers show an identifying isolated preview while their document state remains unchanged.
- Adaptive layer width and Android accessibility labels; no new permissions, document-format changes or geometry changes.

Verification: 28 JVM suites passed, WorkspaceLayoutGate 28,097 checks, release inventory passed. Added Android smoke assertions for dock visibility and configuration behavior. Android SDK and physical device unavailable; compile, lint, instrumentation and S Pen performance still pending. Advanced options still use existing modal drawers; drag reordering not implemented.
