# VectorDraw 030 — device acceptance checklist (not executed)

Fix1: verify `:app:compileDebugJavaWithJavac` first, then full Android lint/build. In a repeated project select an inner contour, switch to another contour via the contour menu, reverse it and confirm selection offset is retained, the active handle is cleared, and undo restores the original geometry. Verify pinned guide rendering and frame diagnostics. The original user compiler errors were corrected at source level; no Android compilation has been run in this environment.

The preceding build 014 S Pen and native geometry qualification remains required; see `RELEASE-HISTORY-013.md`, `RELEASE-HISTORY-014.md` and `TEST_ANDROID_DEVICE.sh`.

1. Compile with SDK 35, run lintDebug, assembleDebug, and instrumentation on Android 14+ (S22 Ultra preferred). Record OS, device, build hash and output. Also test API 29–33: rich saved files render; text editing and native path operations are gated.
2. Export a v6 project in build 014, open in 015, check reference, repeat, geometry, opacity, guide settings and gallery preview; save as v7, reopen and compare. Preserve original v6 copy.
3. Add straight text (O8, lowercase, punctuation, spaces) and text on straight/curved open paths. Test all font families, exact baselines, insufficient length rejection, text editing after rotation, mirror, scale, undo/redo, save/reopen, conversion to outlines, node editing after conversion. Check counters/holes, glyph overlap and no phantom connecting lines. Test ASCII rejection and maximum contour count.
4. Apply linear/radial gradients, alpha stops, transformations, duplicates, layer transfer, fill to solid and undo. Compare on-screen, layer thumbnail, gallery thumbnail, eyedropper, PNG and SVG. Inspect under canvas rotation and at extreme zoom.
5. Create nested folders, add/move/duplicate/delete layers, attempt invalid split, merge, group state and ungroup. Verify no paint order or visibility changes except explicitly commanded. Test nested name collision rejection.
6. Clip a layer using compound geometry with holes. Hide source; test clear mask, layer transform, undo/redo, preview, thumbnail, eyedropper and save/reopen. Inspect anti-aliasing and clip edges; confirm underlying geometry remains available for editing. Test old and new native editing operations on masked and rich objects.
7. PNG: transparent and white background at 72/300/600 DPI. Validate physical size and dimensions with independent PNG parser, exactly one pHYs chunk, alpha, artboard edge, decoded colors. Test limit rejection, low memory, storage cancellation and failed destination write.
8. PDF: export normal-composition documents; render at 300 DPI with PdfRenderer and a desktop PDF viewer; compare crop/physical dimensions, clipping, holes, strokes, gradients and opacity against PNG/SVG. Inspect actual PDF operators/resources for unexpected rasterization. Verify unsupported blend-mode rejection. Verify page size rounding and no guides/photo in output.
9. SVG: validate XML and reference IDs, open in browser/Inkscape, compare rasterized output with Android at same scale, check nested groups/holes and opacity. Verify cutter preflight rejection of effects, repeats and out-of-bounds geometry. Test plain calibration rectangle and compound hole in actual cutter software. No universal cutter compatibility assumed.
10. Stress: 2,000 objects/20,000 curves within document bounds, rich objects near budgets, long repeated strokes, rapid undo/redo and orientation changes, opening malformed v7 file, worker export cancellation/background lifecycle. Measure preview latency, frame time, memory and ANRs on target phone; record actual values rather than extrapolating from JVM tests.

## Build 016 — workspace and release gates (not executed in this environment)

1. On API 34+ (including S22 Ultra), execute `bash BUILD_ANDROID.sh` and `bash TEST_ANDROID_DEVICE.sh`. Require PATHFINDER_SMOKE_PASS; no native skip or failure. On API 29 and 33 use `VD_ALLOW_LEGACY=1 bash TEST_ANDROID_DEVICE.sh`; require workspace smoke pass and explicit native skip. Verify Android 15 edge-to-edge controls and Android 16 compatibility on available hardware/emulator. Test an upgrade from 015 using the same debug signing key; preserve legacy current drawing and gallery.
2. Create two saved projects including a reference image, compound hole, gradient, clipping and text, plus a custom stencil. Export a workspace, make unrelated edits and restore it. Compare original artwork, library names and stencil contents. Rebuild previews. Switch to the previous workspace and back. Restart after each activation; check drawing, gallery and stencil library belong to the same selected workspace. Check restore fails without changing current workspace for truncated, corrupt, oversized, duplicate-entry and unsupported-version files. Test low storage, force-stop during staging, process death around activation, and SAF provider failure. Test that a damaged autosave is not overwritten without preservation. Inspect disk use after repeated restores.
3. Rename, duplicate, replace, delete and search/sort gallery copies. Verify deletion and replacement confirmation, no unintended active-document modification, stale thumbnail handling, and gallery limit. Force-stop while saving or renaming a gallery copy: verify at least one valid source/new copy remains. Reopen v1–7 fixture projects.
4. Verify 40-level geometry undo and redo, image history limits, rapid reference swaps, app background/foreground, configuration change while media operations run, and memory pressure. Profile with Perfetto or Android Studio profiler on a representative complex document; record actual p50/p95 frame durations, stroke-to-display latency, peak memory and autosave times. No baseline measurements provided here.
5. Use S Pen pressure, tilt, palm rejection, rotation, zoom, guides and precision geometry. Run full API-specific native tests. Check TalkBack navigation, keyboard entry, 200% font scaling, tablet/landscape layout, contrast and touch targets. Resolve reproducible defects before release.
6. Verify actual SVG files in independent SVG viewer and Cricut Design Space; import physical calibration shape and compound holes; compare sizing and path topology. Verify transparent PNG alpha, pixel size and pHYs in independent decoder. Inspect PDF with pdfinfo and a PDF viewer; measure page/artwork dimensions and identify rasterized effects. Native device tests alone do not establish cutter compatibility.
7. Production signing/application identity, privacy disclosure, distribution method, release lint/build and installation on target devices are still explicit exit gates. Retain debug source candidate until all required checks pass. Do not publish debug signing keys or claim store readiness.

## Build 017 — canvas and state isolation (pending)

Record exact APK SHA-256, build identity/commit, device, Android version, navigation mode, font scale, screen size and test result for each run. The CI matrix is configured for API 29 and 35; CI/emulator results must be obtained, not assumed.

1. Check the permanent mode strip on portrait phones, landscape, split screen, tablet and foldable; both docks independently collapse, Full retains mode/status, width changes adapt defaults, and left/right handed rail placement survives hide/show. Verify 48 dp targets, TalkBack announcements, contrast, 200% font scaling, display cutouts and gesture/three-button navigation.
2. Use Back from all specialized modes, including pending node drag, unfinished Bézier draft, hidden docks, a modal dialog, pending native geometry and dirty storage error. Verify no committed drawing loss. Direct mode switching from a Bézier draft must prompt; explicitly audit old dialog entry points that may still clear uncommitted anchors. Check OS process recreation separately (draft is not saved).
3. Select an anchor by touching within 14 dp, drag with S Pen and with enabled finger drawing. Verify initial grab offset, actual loupe point and numeric coordinates at canvas rotation 0/45/90/180 degrees, high zoom and with grid and intersection snapping. Check loupe never covers the active node and does not appear in any export. Ensure selected-layer identity is clear. Test closed compound inner contours and more than 2,048-segment loupe suppression.
4. Long-press the Pencil tool over a closed shape: it must not invoke fill. Select Fill explicitly and verify undo. Test other trace gestures, pencil dots, palm cancellation, stylus/finger arbitration, transform and node gesture cancellation, and locked/hidden/transparent/clipped layers. Check new clip-aware selection, intentionally exposed handles, and clear refusal of destructive touch edits on clipped layers.
5. Run rapid commits while an autosave write is active, undo/redo during saves, background/foreground, pause during an active node drag, storage-full failures, abrupt force-stop during debounce and during atomic file commit, and workspace activation during pending writes. Reopen and verify latest durable revision, previous workspace preservation and dirty status after failed writes. Profile synchronous lifecycle flush time. The debounce window is not guaranteed durable before process kill.
6. Verify cache and uncached rendering pixel parity (including repeat offsets, compound fills, gradients, clipping and opacity), after pan/zoom/rotation, edits, undo, reference image changes and low-memory trim. Profile p50/p95 frame durations, peak Java/native memory and cache effectiveness during 1,000+ object drawing and rapid zoom. No performance claims until actual measurements.
7. Run full native qualification and external SVG/PDF/PNG verification from preceding sections. Verify `.vdraw` v7 compatibility and workspace backup/restore. No general SVG import is present. Require debug/release lint, API 29 legacy skip and API 35 native pass, then physical target-device tests before signing/distribution.

## Build 018 — workflow and previous-autosave recovery (pending)

1. Restart after changing each brush, ARGB color/opacity, width, fill, eraser, grid and snap setting; verify defaults restore independently of project contents. Test invalid preference types and bounds, and confirm first-use hints do not repeat after dismissal/restart.
2. Open each canvas preset, resume autosave, open gallery, verify new drawing is undoable. Create unfinished Bézier anchors then attempt New, Gallery, Share and layer-rail selection; confirm guard and unchanged draft on cancellation. Audit remaining dialogs separately.
3. Overlap two outlines, show path labels, choose each contour by number, drag its exposed handles, undo once and check unrelated geometry is unchanged. Test locked, hidden, transparent and clipped layers; ensure numbered selection cannot bypass these guards. Confirm explicit trace/stamp actions are available on editable layers and blocked for unavailable ones; canvas holding must not stamp.
4. Vary PNG DPI and paper size; verify displayed dimensions equal independent exported metadata. Check invalid DPI and memory-limit warnings and provider cancellation.
5. Create several durable autosaves, restore the previous one, undo restoration, restart and inspect files. Inject an invalid prior autosave or checkpoint, no-space/permission errors and abrupt force-stop during stage/rename/current-save boundaries. Verify a valid checkpoint is never overwritten by malformed input, current autosave still attempted if checkpoint cannot be updated, and checkpoint recovery does not silently replace unsaved artwork. Test workspace switch isolation and note that portable backup excludes the checkpoint. Measure lifecycle flush and storage overhead with a large reference image.
6. Exercise native malformed/degenerate and open-path rejection, reference decode failures, stale gallery/reference open results during drawing and pause, and cache cleanup. All inherited acceptance requirements remain.

## Build 019 — production output and renderer (pending)

1. Compile and lint both variants; run JVM and API 29/35 emulator tests, then S22 Ultra native device tests. Record exact APK SHA-256 and verify BUILD-IDENTITY says 019. No prior native qualification is inferred from core tests.
2. Compare local path cache with original screen mapping for plain open strokes, compound holes, rotated viewport, panning/zoom, repeated offsets, clipping, alpha and all blend modes. Include high zoom/large coordinates triggering fallback; gradients must stay on original backend. Check per-pixel differences at antialiased edges and appearance. Profile allocations, p50/p95 frame times, thermal behavior, peak Java/native heap and S Pen latency on device, before and after cache changes; test low-memory trim. Reject optimization if parity or performance regresses.
3. On phone portrait/landscape, tablet and split screen, test bottom Undo/Redo/Zoom+/Zoom−/Fit, 48 dp reach targets, both handedness settings, TalkBack and 200% font scale. Test white/dark/multicolor backgrounds and high-contrast handles/snap crosshair. Check that control use never commits a partial gesture. Test pen arrival during finger pan, pinch and guide manipulation, cancelled pointer-up, palm on canvas during pen movement and lift with other fingers still down. Test layer gestures independently; no blanket palm rejection claim.
4. Open all seven golden codec fixtures on Android, save a new copy, restart, compare source geometry and rendered artwork. Test diagnostic export: review displayed fields, cancel, save, verify no document names, content, raw logs or device IDs appear; confirm no network permissions.
5. Use manual 10 × 5 in artboard (254 × 127 mm). Draw known 100 mm calibration shape and multiple layers including hidden one. Preview and export each layer with 3 mm inset/size marks. Check identical mark coordinates across plates, preserved artboard dimensions, no source changes, rejection on collision with other visible/hidden layers, and cutter preflight for rich effects. Load actual SVG into desktop viewer and cutter software; measure actual imported geometry and alignment; do not assume viewBox preserved. Confirm open-contour warning and no overlap-certification claim. Test SAF cancellation and process recreation in destination picker.
6. Verify HEX/RGB and approximate CMYK readouts, source swatches, text editing/outline conversion and saved outlines on a second device with different fonts. Test path overflow, similarity-transform enforcement and undo. Check PNG/PDF physically and visually under prior acceptance protocol. No true CMYK/ICC export, bundled fonts or arbitrary SVG import.
7. Upgrade an existing install and verify one dismissible release notice; clean install should skip upgrade notice. Audit current store target SDK, privacy/data safety, signing and distribution requirements separately. Keep unqualified build labeled source candidate.

## Build 020 — input/topology/tracing and release qualification (not executed)

1. Verify source manifest; compile debug/test APKs and run debug/release lint, API 29/35 CI smoke gates. On API 34+ run actual native sanitation, all Pathfinder operations, offsets and eraser/knife. Verify PATHFINDER_SMOKE_PASS and no failures; record APK digest and build identity 020. On legacy verify explicit native skip. Confirm upgrade preserves v7 documents.
2. Select nodes at 0/45/90-degree canvas rotation and at multiple zooms; motion below 4 dp must not move geometry or create undo entries, crossing threshold then returning must not reset classification. Test stylus arrival during touch navigation, palms, cancellation, pointer lifting and finger drawing off/on. Check pressure and tilt in fast strokes. No prediction or new palm heuristic introduced.
3. Enable geometry snapping and build competing anchor/intersection/midpoint/guide/grid targets. Check ranking, marker shapes, excluded selected object, hidden/clipped layers, stale intersections, guides toggled off, repeat legacy behavior, Snap bypass and re-enable. Check 45/90-degree line constraints, fixed length, rotated view and numeric output. Measure snap scan CPU time on large documents.
4. Boolean and offset: confirm actual preview, cancel, verify byte-identical original and unchanged history; confirm one undo entry; verify empty result and stale revision guards. Verify degenerate cleanup preserves loop topology and original operands, invalid open/point-only shapes rejected, winding and holes retained. Stress preview rendering and long operations while rotating/backgrounding.
5. Reference filters, X-ray, grid, opacity and export: confirm exported artwork and saved media unaffected; removal resets display mode; check reference under dark/light art, clipping/blend layers, repeated switches. Verify stencil search mapping, selection, rename/duplicate/delete and portable import/export.
6. Verify LOW/STANDARD/FULL on representative heap classes; undo caps and cache budgets, visual parity with direct renderer, repeated pan/zoom, low-memory trim and long brush gestures. Compare CPU onDraw stats with Perfetto full-frame and stylus latency; no benchmark-derived thresholds supplied. Verify no telemetry; diagnostics is explicitly local and contains no artwork or IDs.
7. Run existing external cutter calibration, SVG/PNG/PDF inspection, accessibility, lifecycle/persistence, and signing/policy requirements. Bitmap golden baselines must be collected on controlled emulator/device; general SVG import, full state/gesture decomposition, dirty raster tiles, advanced typography and draft persistence remain open. No production acceptance until required device and external interoperability checks pass.

## Build 021 mathematical qualification (not executed on Android)

- Render a 2 mm Round brush out-and-back, U-turn, cusp, loop and self-crossing at multiple zooms; inspect alpha, fill coverage, undo, reopen, artistic SVG and clipping. Test 1,800-sample strokes, pressure/tilt, native normalization and conservative cutter rejection. Measure preview CPU/GPU latency and allocation under sustained stylus use.
- Compare ManualEdit and Outline containment against native rendering near curved boundaries, holes, extrema, repeated nodes and reflected contours. Check incomplete intersection results disable snapping; verify two close crossings and near misses, nonlinear intersections and tangencies.
- Run actual Pathfinder and NativeEditing operations, including offset/knife/eraser tests, near-coincident float points and valid shared endpoints. Confirm failures preserve the original document. Do not claim exact topology from point-collapse checks.
- Export 1 × 1.2 mm at 72 DPI; confirm 3 × 4 pixels and equal pHYs values (2834 pixels/metre). Verify actual SVG/PNG scale on calibration art; check 100 mm PDF page is 284 points while artwork stays 100 mm. Test user-visible dimensions and confirm cancellation.
- Inspect derived circle, square and equilateral triangle fields, rotated resizing and library persistence.
- Confirm all 21 portable gates, actual Android lint and device instrumentation; attach test logs to the exact build identity.

## Build 023 UI acceptance (pending)

- [ ] Launch and resume an existing v7 drawing from 021 Fix1. White artboard and existing colors unchanged; dark window/dialog/toolbar/system bars.
- [ ] Every primary category visible without horizontal scrolling at normal portrait widths; two-row header at narrow/large-font sizes. Rotate, resize and verify icon labels remain readable.
- [ ] Verify Project, Draw, Edit, Precision and Export drawers and their nested layer, construction, style, and recovery groups. Check each original action destination.
- [ ] Long-press each brush on rail and Draw > Brushes. Check numeric size, slider range, pressure/tilt/smoothing, preview, Cancel, Reset and Apply. Technical pen constant width and disabled pressure/tilt.
- [ ] Save different settings for Ink, Round, Chisel and Taper; switch among them, background, restart and verify settings persist. Editing inactive nib leaves active nib unchanged.
- [ ] Draw actual low/high pressure S Pen strokes with 0/100% pressure influence; verify geometry and undo.
- [ ] Start a Bézier draft, browse drawers and brush settings, cancel, then finish. Switching modes should require explicit discard.
- [ ] TalkBack announces brush labels and hold hints; verify keyboard/focus traversal, 48 dp targets, font scaling, button contrast, dialog Back, and layer shortcut.
- [ ] Test Android lint, compile and existing native instrumentation including isolated preference migration and selection checks.
- [ ] Repeat SVG, PNG, PDF, cutter and workspace backup tests without artwork color/geometry changes.

## Build 024 navigation acceptance (pending)

Run every acceptance check in FEATURE-PLACEMENT.md in addition to the retained historical checks above.

## Build 026 contextual controls (pending physical device)
- Select each brush: brush settings, color and opacity are directly accessible.
- Switch to Bézier: finish actions disabled at zero/one anchor, open at two and closed at three; discard requires confirmation. Complete a path and check that both finish buttons reset immediately. Lock/hide the layer and confirm finishing is blocked.
- Select nodes: numbered selection before a pick (manual canvases), object and contour actions after a pick, coordinates only for an actual handle.
- Erasers: change diameter without changing eraser type; invalid values retain the dialog and old diameter.
- Shapes, fill, stencil, pan, eyedropper, layer transform, linked edges, measurements, scissors, knife and alignment all expose relevant actions. Switching tools replaces old shortcuts.
- Verify controls at 320/360/420 dp, 100/130/200% fonts and landscape. Check that the active tool label, disabled states, Back, rotation, locked-layer warnings and S Pen interactions remain accessible.
- Verify physical APK signing identity against installed development release before updating. No device result claimed until these steps are run.

## Build 027 — touch and hold qualification (pending)

- Samsung S22 Ultra: with system touch-and-hold delay Short, Medium, Long, test quick tap and sustained hold on brush, each preset, color, eraser, Bézier, Snap and layer name. Verify only one action, settings appear before release, and no click follows successful long click. Test both S Pen and finger. Haptic must respect system setting. Record actual system delay (do not assume Samsung uses AOSP's values).
- Move within/outside system touch slop; scroll a brush drawer; add another pointer; cancel via focus loss or app switch; test palm rejection. Cancelled gestures must not click or open settings later. Hover must not activate controls.
- Width and opacity: tap opens editor; vertical drag updates displayed value; release commits once, cancel retains prior value. Horizontal motion must not open adjustment. Width clamps 0.001–100 mm; opacity clamps 0–100%. Check switching presets, reload, rotation, no accidental canvas marks, and no document undo entry from changing brush preferences.
- Color tap opens palette; hold opens eyedropper; visible eyedropper works. Verify eraser and Bézier tap/hold plus visible settings alternative, Snap tap/hold plus Precision route. Check draft protection.
- Layers opens panel directly. Test active selection, eye/lock actions, overflow/hold, ordering with explicit Move up/down, edge disabled states, grouping validation, undo, duplicate, merge and deletion guard. View > Individual docks replaces former hidden dock shortcuts.
- Trace stencil: stationary contact must not stamp; explicit filled and outline stamp work only with visible guide and editable layer. Drawing latency must remain independent of UI hold delay. Test pen and palm together on canvas and near UI edges.
- Test TalkBack named long-click actions, keyboard/Switch Access via visible routes, 320/360/420 dp and large font. Run instrumentation smoke gate; measure actual touch behavior rather than treating JVM movement tests as device proof.

## Build 028 — object editing qualification (pending)
- Draw overlapping filled objects and a thin outline, then Select with finger and S Pen. Tap fill interiors and strokes; check topmost editable hit, hole passthrough and blank deselection.
- Tap selected object, drag; outline preview tracks pointer, original stays visible until release. Release commits once, Undo restores original, Redo restores move. Cancel via Back, multi-touch or pause; verify no partial geometry edit.
- With rotation/zoom, drag a selected object and verify physical displacement. Repeated motif drag affects all instances on release. Finger drag in Select moves the selected object; use two fingers or Pan for navigation.
- Duplicate in place, drag copy, arrange front/back, move/copy to other layer, exact numerical transform and deselect. Verify selection identity remains correct. Locked, hidden, transparent and clipped layers must not permit whole-object mutation.
- Select layer in panel; verify it closes and drawing resumes. Toggle visibility and lock and reorder; panel remains accessible.
- Verify selected contours and contextual buttons at 320/360/420 dp and 200% font scale. Execute the added Android contextual command smoke checks.

## Build 029 — capacity (pending)
- Open existing saved artwork, draw past the old limit, save/reopen, export and undo/redo.
- Observe memory and responsiveness at 25k, 50k and 100k curves; test background/restore and reference image.
- Confirm large project backup/restore and capacity diagnostics.

## Build 030 — command routing (pending device qualification)

- Open Edit with no selection: Selected object and Exact node coordinates must explain prerequisites in the migrated drawers. Select an object and reopen Edit: the action is enabled. Locked/hidden/transparent and clipped-layer restrictions remain correct.
- Start Bézier; inspect Options after 0/1/2/3 anchors. Finish open requires two anchors, closed requires three. Changing enablement must not recreate buttons or lose focus. Browsing/canceling drawers must not lose a draft.
- Duplicate from the context strip and Selected vector object drawer; each commits one undoable edit, preserves original, selects copy. Undo/Redo restore geometry. Verify transformed duplication is still available.
- Select object then tap Nodes; confirm selected path remains highlighted. Tap Nodes again with active handle; preserve handle. Select mode still distinct from Nodes.
- Exercise all five primary drawers, global Undo/Redo, Layers, Snap, View, Options; test rail actions and long-press aliases. No duplicate callbacks or unintended edits.
- Verify unavailable reason text at 320/360/420dp and 200% font scale, landscape, TalkBack. Measure target bounds; target 48dp minimum for ordinary controls. Not yet certified.
- Run existing Android smoke gate; it now asserts stable contextual button object identity across disable/enable. Verify project save, autosave, export and 029 large-document compatibility on the phone.

## Build 031 — layer dock (pending Android qualification)

- On phone width, fresh launch shows the layer dock to the right of the canvas. Tap Layers twice: collapse and restore, without changing document, tool, selection or unfinished Bézier draft. Rotate and resize while open and closed. Check optional mirrored workspace.
- Add 32 layers, scroll top to bottom, select bottom and top, verify highlight and paint order. Add disables at capacity. Fixed Options opens active-layer operations; holding a thumbnail opens that layer’s options. Test visibility, lock, reorder, opacity, duplicate, merge, rename, delete and undo; verify hidden/transparent thumbnails still identify contents.
- Draw repeatedly on one layer while others remain unchanged: layer row identity and other thumbnail caches should remain stable. Verify no unwanted layer selection on scroll, hold or cancelled pen gestures. Test at 100k curves, landscape and enlarged fonts.
- Android smoke tests added for default dock visibility and rotation preserving a manually hidden dock; not executed in this environment.

## Build 032 — object transformation handles (pending device qualification)

- In Select mode choose a filled path, open stroke, compound path, editable text and gradient object. Confirm four corner handles and round rotation handle; scale proportionally around center, rotate and move separately. Verify original artwork persists until release and exactly one undo/redo restores/reapplies the change. Verify a tap on a handle does not deselect or mutate.
- Use tiny geometry and different zoom/rotation levels; check finger and S Pen grab offset, handle spacing and numeric Transform access. Check repeated motifs, locked/hidden/clipped layers, switch tools, Android cancellation and finger pinch interrupting a finger drag. A retained pen gesture follows existing palm-rejection policy.
- Exact Transform: test 50%, 200%, 100% no-op, numerical pivot, combined rotation and movement, invalid 0% and >10000%, duplicate with scale. Confirm stroke widths remain unchanged for centerline strokes. Save, reopen and export SVG/PNG/PDF; compare rich appearance and repeat seams.
- Confirm the 031 right-side dock remains usable and no extra modal is shown during drag. Test 100k-curve document responsiveness separately; no device latency claims.

## Build 033 slider and navigation acceptance (pending)

- Verify sliders respond to S Pen and finger, hardware keyboard/accessibility adjustment, fine range and full range. Opening then applying an untouched field must not visibly change its value. Check boundary values, +/- increments, long forms and 200% font scale.
- Test brush preview, size/pressure/tilt/smoothing, layer/reference opacity, signed coordinates, tile bends, object and layer transforms, guide derived dimensions and DPI readout. Cancel must not commit.
- Test custom canvas in mm with inch/cm equivalents, ordered boundary-path selection, and every flattened menu route. Check group/mask data, layer dock, backup/recovery, and saved project round trips.
- Android compile, lint, instrumentation and physical device tests remain unexecuted in this environment.

## Build 034 viewport and layer acceptance (pending)

- Compare canvas against unchanged PNG/SVG render at matching zoom, including partially visible thick strokes, compound holes, gradients, blend modes and clipped layers. Pan and rotate at 0/45/90/180 degrees, zoom across boundaries, undo/redo, change layer order and transform objects. Check no artwork is missing. Repeat projects must retain their previous behavior.
- Profile 033 vs 034 on the S22 Ultra using identical 1,000/5,000/10,000-object documents at fit and high zoom. Record draw p50/p95, peak memory and responsiveness during continuous strokes, pan and zoom. Compare ordered versus scattered overlapping artwork. First index construction still runs on the UI thread; no device performance improvement is claimed without measurements.
- Verify right dock Hide/Show toggles only the active layer, is undoable, labels follow selection, and unfinished Bézier paths prompt before change. Rename/lock/hide/show must retain thumbnail pixels and avoid rebuilding the thumbnail unless artwork/appearance changes. Verify 200% text scale, landscape and TalkBack; additional dock button reduces thumbnail scroll space by 49 dp.

## Build 035 integration acceptance (pending Android/device)
- Verify source archive checksum and revision; build with Gradle 8.10.2 and SDK 35. Preserve 034 and the 023 APK separately. Check 035 APK package, version, signature, and source provenance.
- Run the existing API 29/35 smoke matrix and physical S Pen checks from earlier releases. Reopen a 023 project and a 034 large project, verify layers/slider controls, save/reopen, and exercise SVG/PNG/PDF output and undo. Do not downgrade a large document to 023. Back up projects before any signing-related install changes.
- No Android qualification result from 023 is transferable to the newer source. Record the actual 035 build/lint/device output.
