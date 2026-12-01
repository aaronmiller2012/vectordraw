# VectorDraw 028 — Whole-object editing

Parent 027, branch daytime-028. Version code 28 / 0.28.0. Same application identity and document codec v7.

## User-facing implementation
- Separate Select and Nodes shortcuts. Select hits painted interiors or strokes in reverse paint order, skips unavailable layers and respects compound holes and clipping at hit location. It does not pick Bézier handles. Touch outside the artboard does not select. Blank tap clears selection. Selection outlines and conservative bounds are non-exported overlays.
- Finger and S Pen can select. Drag from the currently selected, topmost editable hit: immutable move transaction, outline-only preview, one commit on release, no mutation on cancellation. Repeat instances edit the canonical motif; the selection retains the clicked offset. This initial translation is unsnapped; precise move/rotation remains available via numerical Transform. Two-finger navigation and Pan remain available.
- Contextual Transform, Duplicate, Object actions and Deselect. Duplicate retains selection of the newly created in-place copy. Bring to front, forward, backward and send to back operate within the selected layer. Layer transfers, exact transforms and arrangement retain whole-object selection when applicable. Stale document revisions are rejected. Clipped layer whole-object changes are blocked until the mask is released. Nodes remains independent.
- Layer name tap now returns to the canvas instead of reopening the same modal; other layer panel controls retain their existing behavior.

## Implementation and safety
ObjectEditing.java contains the immutable whole-object operations and Move transaction. ContourEditing adds hit testing without replacing the node picker. SelectionState, ContextTools, EditorModes, WorkspaceLayout, MainActivity and DarkChrome bind the new mode. The shared existing history and autosave pathways are retained; no codec/export or brush-engine changes. No runtime dependencies or permissions added.

## Verification
All 26 portable JVM regression suites pass, including ObjectEditingGate (2,610 checks); ContextToolsGate extended to 37,699 checks. Java syntax parser passes all 93 Java files. Added Android smoke assertions for Select context command routing and disabled states; these are not executed here. Android compilation, lint, signed APK, emulator and physical S Pen tests remain pending. The selection preview is an outline rather than a full live redraw, and on-canvas rotation/resize handles, snapping for whole-object drag, multi-select gestures and layer drag-reordering are deferred.

## Packaging
Separate NAS root ~/VectorDraw-builds/daytime-028; compatible Gradle discovery retained. TransferKit has versioned source checksums and scripts. No APK included; build on NAS. Merge via the Git bundle or patch relative to 027.
