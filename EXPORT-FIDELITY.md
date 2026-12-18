# VectorDraw 021 — output contracts

Native `.vdraw` is the lossless project format for supported features; v7 reads v1–v7 and rewrites v7. Keep original copies during migration. Files written by v7 cannot be read by older codecs. The following describes implemented intent, not independent device or cutter verification.

| Feature | Artistic SVG | Cutter SVG | PNG | PDF |
|---|---|---|---|---|
| Cubic and compound geometry | exact coordinate serialization, fill rule | same, subject to preflight | rasterized | Canvas backend |
| Stroke and fill | round cap/join, opacity | plain opaque or absent paint | rasterized | Canvas backend |
| Text | saved outlines, no editable text metadata | saved outlines | rasterized | saved outlines |
| Gradient | user-space linear/radial | rejected | rasterized | backend may rasterize |
| Clip / opacity | SVG clip and opacity | rejected | composited | backend dependent |
| Layer folders | nested groups | groups allowed; no independent compositing | flattened visually | flattened organizationally |
| Blend modes | CSS, renderer-dependent | rejected | Canvas compositing | rejected |
| Repeated motifs (before 038) | expanded instances | rejected | expanded render | expanded render |
| Reference photo, guides, selection | excluded | excluded | excluded | excluded |
| Physical size | mm width/height + viewBox | same | shared integer pixels/metre pitch, extents rounded up; padding less than 1 px per axis | integer point page, artwork scale 72/25.4 |

No general SVG importer. Core round-trip checks reconstruct the supported emitted cubic path syntax, not arbitrary external SVG. Cutter preflight is intentionally conservative but includes bounded closed-boundary self-intersection and redundant winding checks but does not prove valid cutting topology, inter-object overlap, minimum feature sizes, material suitability or correct import scale. Some external apps normalize viewBox bounds or interpret strokes differently. Verify calibration artwork and actual registration alignment. SAF destinations can fail mid-write; external providers do not guarantee atomic replacement. Exports are staged locally before writing to the selected URI. Keep originals and external backups.

Build 021: the PNG pHYs values are equal; quantized pitch is shared by rendering and metadata. PDF page bounds round up to integer points; actual page dimensions are disclosed before exporting. Artistic SVG supports overlapping positive-winding swept-brush loops, but cutter export rejects unresolved overlaps/retraced bridges or excessively complex closed geometry. Native Boolean normalization may be required and must be verified on device.

Build 038 removed tessellation projects and the "SVG with tile seams" export. An older tessellation opens as an ordinary drawing whose copies are independent objects, so every export treats them as ordinary artwork.
