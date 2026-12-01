# VectorDraw 015 — Rich vector documents and artwork export

Source candidate based on VectorDraw 014. Android minSdk 29, compile/target SDK 35, Java 8 language level, Gradle 8.10.2. No new runtime dependencies. **This source candidate is not an Android-qualified APK.**

## Build

```
sha256sum -c SHA256SUMS
bash TEST_CORE.sh
bash BUILD_ANDROID.sh
# On an Android 14+ device, with adb authorized:
bash TEST_ANDROID_DEVICE.sh
```

Expected debug APK: `dist/VectorDraw-015-debug.apk`. Build requires Android SDK 35, Gradle and JDK 17 or 21. Use the same signing key when installing over earlier builds; export editable projects first. Build 014 and older readers cannot open new v7 files. Do not overwrite the only copy of an older project.

## Rich vector editing

Open More tools → Text, gradients and layer folders. Path numbers are in bottom-to-top drawing order, layers are numbered bottom to top. The existing drawing tools and manual stencil workflow remain in place.

- Add text: choose generic sans-serif, serif or monospace and an em size in mm, with an explicit baseline origin. On Android 14+ the system font outline is acquired at an enlarged local size and converted from native lines/quadratics/cubics to document cubics. Quadratic elevation is exact for the input geometry. Conics, open or excessive contours are rejected. The saved outlines, not a font file, are authoritative for rendering, export and reopen. Text source, font family, size and similarity frame remain editable; node/Boolean edits require an explicit conversion to outlines. Stored outlines render on API 29–33; text creation and editing require API 34+. Text is limited to one line of printable ASCII (max 256 characters, 128 contours, normal document curve limits); there is no general complex-script/BiDi shaping, font embedding, font import or multiline layout. The actual contour limit may be reached well before 256 characters. Regenerating text uses the current device font and can change appearance relative to an earlier OS font.
- Text on path: select a single open source path on the active layer. A frozen copy of its local cubic geometry (up to 512 segments) is saved with the text; original remains unchanged. Adaptive arc-length sampling places individual glyphs with tangent rotation. The 0.005 mm flatness and 0.0005 mm control-polygon/chord difference are per subdivision, not a proof of globally bounded arc-length error. Per-glyph advances do not implement kerning/ligatures or complex text shaping. The baseline does not track later source edits. Text that does not fit is rejected.
- Linear and radial gradients: two editable ARGB stops in the UI; immutable core and codec support 2–16 stops. Explicit document-space endpoints, clamp behavior, alpha stops. Gradients follow translations, similarities and reflection with the shape, not viewport rotation. Fill tool replaces a gradient with a solid fill; Remove gradient restores underlying solid paint. Geometry-changing operations that would lose rich styling are guarded or skip rich objects; convert text to outlines and remove gradients first. Text outline conversion retains gradients. Original build 014 geometry tools are unchanged for plain shapes.
- Layer folders: nested contiguous ranges (depth up to four); preserve existing flat paint order. Batch show, hide, lock, unlock descendants; these explicitly change child flags and do not restore previous individual states automatically. Layer labels show folder paths. Group folders are organizational, not isolated compositing groups, and have no independent opacity or blend modes. Group creation/release uses numerical layer ranges. Layer reordering cannot split a folder into noncontiguous ranges; merges require same folder and no clips.
- Clipping: non-destructive geometric clip from a closed shape on any layer; source is retained, clip snapshot is stored separately on active layer. Compound fill rule preserves holes. Layer transforms carry the clip along; individual object edits do not transform the mask. Release mask restores complete underlying artwork. Manual artboards only. Rendering and export respect masks, but geometry-editing tools can still operate on underlying unclipped shapes, so the clip is not a Boolean cut or a selection boundary. No live clip linking, alpha masks, group-level clipping or mask node editor in this release.

## Unified rendering and exports

`VectorRenderer` shares shape and clip rendering across drawing canvas, eyedropper, layer and project thumbnails, PNG and PDF. Interactive canvas retains viewport culling and live preview. SVG has an independent standards-oriented serializer sharing the immutable geometry/appearance model. Export excludes photos, reference guides, measurements and UI overlays.

Share → Files:

- Artwork SVG: millimetre dimensions, cubic compound paths, gradients (`userSpaceOnUse`), clipping paths with fill rule, nested folder elements and layer opacity / CSS blend mode. Text is outlined (no external fonts required); editable text remains in `.vdraw`. CSS blend modes are viewer-dependent. Existing seam export remains available in linked-tile projects.
- Cutter SVG: conservative preflight, manual artboards only, no gradients, masks, partial opacity, non-normal blend, translucent paint or out-of-artboard control hull including visible stroke padding. No automatic clipping/flattening or stroke-to-outline conversion. Hidden and zero-opacity layers omitted. Plain SVG does not guarantee specific cutter import behavior; verify size, compound holes and open strokes in the target cutter software.
- PNG: transparent or white background, 72–1200 DPI, 8192 pixels per side and 16 MP maximum, rejects oversize instead of silently reducing DPI. `pHYs` chunk inserted after IHDR to express rounded pixel dimensions in pixels/metre; native encoder behavior must be checked on device. Uniform scaling preserves aspect ratio, with subpixel padding due to integer rounding. PNG is raster, not cut geometry.
- PDF: Android PdfDocument canvas, page size rounded up to integer PostScript points, artwork coordinates exactly scaled by 72/25.4 points per mm before backend float conversion. Non-normal blend modes explicitly rejected; choose PNG or SVG. Android PDF backend may rasterize some effects, so do not assume fully vector output or PDF/X/CMYK compliance. PDF page bounds can exceed requested artwork dimension by <1 point per side dimension. Real PDF output and rendering must be verified on device.

Export worker stages content in a temporary file before copying to SAF destination. Provider-level copy is not atomic, and a provider write failure can leave a partial file. Large bitmap allocation can fail; the worker reports failure. No performance benchmarks or real cutter test results claimed.

## Architecture and validation

- `RichStyle`: immutable gradient, editable text source/frame, bounded arc sampler; double precision authoritative geometry.
- `RichLayers`: contiguous nested folder validation, non-destructive clip snapshots, batch state operations.
- `Document`, `Codec`: v7 schema; bounded reads, v1–6 migration, rich shape metadata, folder paths and clip geometry. Text baselines and clip segments included in document segment budget. Existing construction data stays geometry-only. Undo/redo use immutable snapshots.
- `Svg`, `ExportSizing`: rich SVG serializer, cutter preflight, bounded raster sizing and PNG physical-resolution chunk.
- `VectorText`, `VectorRenderer`, `ArtworkExport`: native Android adapters; API 34+ text generation, API 29+ rendering/export.
- `RichDocumentGate`: real v6 fixture generated with build 014 codec, randomized rich transforms, exact roundtrip, truncation rejection, SVG XML, cutter guard, arc sampling, resolution and PNG chunk structure.
- `PathfinderSmokeRunner`: added actual native font outlines, curved text, gradient/clip raster checks, PNG decode and PDF page-size checks. **Written, not executed** in this environment.

See `CORE-TEST-RESULTS.txt` for executed tests and `DEVICE-QUALIFICATION.md` for outstanding qualification. Syntax parsing is not Android compilation. No APK produced here.

## Next consolidated release: 016

Gallery and repository hardening, asset management and backup/restore; accessibility and UI improvements; performance measurements; Android compile/lint and API matrix; S Pen and geometry qualification; verify SVG/PDF/PNG against actual output and cutter software. Address remaining limited text support, mask-selection semantics and export parity before calling the product complete.
