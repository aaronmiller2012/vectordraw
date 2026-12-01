# VectorDraw 0.7.0 — Reference images and project gallery (Build 007)

Independent offline-first Android vector drawing source release. Application ID `com.vectordraw.app`, versionCode 7, versionName 0.7.0, min SDK 29, compile/target SDK 35. No account, network permissions, Adobe libraries, or changes to VinylStudio. This is a source candidate, not a compiled APK.

## Build and install

Requires Java 17 or 21, Gradle 8.10.2, SDK platform 35, build-tools 35.0.0, accepted licenses, and ANDROID_HOME or local.properties. No Gradle wrapper JAR is bundled. First dependency resolution needs network. Keep your existing debug signing key if updating.

```bash
sha256sum -c SHA256SUMS
bash TEST_CORE.sh
bash BUILD_ANDROID.sh
adb install -r dist/VectorDraw-007-debug.apk
```

The script runs all JVM gates, Gradle core checks, Android lintDebug and assembleDebug. The GitHub Actions workflow uses that same script. No repository was pushed. Back up projects before upgrading or uninstalling.

## What's new

### Reference image
- Tap **Photo +** near the bottom of the layer rail, or More tools > Reference image. The system image picker opens; import uses Android ImageDecoder on a serial background worker, with an original-image ceiling of 100 megapixels, downsampled to a maximum 1280 pixels on either side, converted to sRGB and stored as PNG. PNG preserves transparency. A payload ceiling of 7 MiB applies. Some unsupported files may be rejected. No storage permission or persistent URI grant is needed after import; the image is embedded in the native project.
- The image fits inside the canvas, retains its aspect ratio on initial import, and defaults to about 50% opacity. It is a single protected bottom underlay, not an ordinary mergeable/reorderable vector layer. Other artwork is editable as before. Use Photo to toggle visibility, set position/size/opacity numerically, refit, replace or remove. Numeric placement permits independent width/height adjustment. No touch transform or reference rotation yet. Reference mode is only available in manual drawings.
- Image placement and visibility are undoable. The PNG asset is immutable and shared across snapshots. History trims its oldest entries if distinct embedded image assets in the current/undo history exceed 24 MiB, so the 40-step undo maximum can be reduced after repeated image imports. The reference decode is cached for the active asset and stale decode jobs are cancelled or their results ignored.
- SVG export, artwork thumbnails and eyedropper intentionally exclude the reference; the visible underlay is for construction, not finished art. Blend modes apply within the isolated artwork stack, not against the reference. This preserves artwork-only output. Native exports include the reference.
- PNG container size, signature, dimensions, chunk framing, CRC and IEND are checked in the pure Java core. Full image decoding is Android's responsibility; a syntactically valid but undecodable image is reported in the UI. There is no comprehensive image pipeline, filter library or full-resolution photo editing.

### Custom canvas
- New > Custom canvas creates a blank artboard between 1 and 5000 mm per side. More tools > Canvas dimensions resizes an existing manual artboard without scaling or deleting its artwork. Objects outside the new canvas remain editable; the canvas is the clipping boundary for rendering and SVG viewport. Reference placement remains unchanged on resize unless you refit it. Linked p1 projects continue using their tile dimensions.
- All coordinates remain in millimetres; SVG width, height and viewBox use exact stored dimensions. This is numerical design precision, not physical cutter accuracy.

### Project gallery
- Gallery > Save current drawing as a new copy stores a named, independent native project in private app storage. Up to 32 saved copies; names are 1–60 letters, numbers, spaces, underscores or hyphens. Existing names are protected against overwrite. Projects sort newest first.
- The saved snapshot is written atomically on a background worker, then a 240x240 artwork-only thumbnail is generated from its paths, colors, layer opacity and blend modes. No guides, seams or reference images enter the thumbnail. If thumbnail creation fails, the project is still saved. Gallery loads the small cached previews, and offers Open and confirmed Delete.
- **The gallery is explicit saved copies, not live named-project autosave.** Opening a saved copy loads it into the current editor; later edits update the existing current-session autosave, not the saved gallery copy. Save a new named copy to retain those edits in the gallery. Save current work before switching. Gallery files are local, not cloud synced; native exports are the portable backups. Gallery names cannot yet be renamed or overwritten, and thumbnail regeneration is not yet available.

## Compatibility and verification

Native format v4 adds manual artboard dimensions and optional embedded reference. It reads v1–v4; v1–v3 manual canvases migrate to 120x120 mm with no reference. Earlier app versions cannot read v4. All earlier drawing tools, 20 outline shapes, vector layers, 16 blend modes, hand preference, partial eraser and fill, undo/redo, manual transforms and optional p1 tiling are retained. See RELEASE-HISTORY-006.md for earlier features.

`CORE-TEST-RESULTS.txt` records seven executed JVM gates: **544,068 checks**, including 15,324 new media/artboard checks, randomized sizing, immutable payloads, malformed PNG containers, codec migration and truncation, SVG independence, reference placement and preservation through layer edits. All 21 Java sources were parsed with the JDK Java 8 syntax parser. Syntax parsing is not Android type checking. Gradle and Android SDK are absent in the authoring environment; Android compilation, lint, actual image decoding, drawing, gallery thumbnails and lifecycle behavior remain unverified on device. Current-session autosave still serializes on the UI thread (as in 006); large image projects need latency and crash-recovery measurements. No measured frame-rate claim.

### Device acceptance checklist
1. Install over 006 with same signing key. Reopen older projects, test all tools and native/SVG exports.
2. Import a rotated JPEG and transparent PNG. Verify orientation, aspect ratio, opacity and clipping; adjust dimensions, hide, refit, replace, remove, undo and redo. Confirm drawing and merges affect vectors only. Close/reopen offline and verify embedded image. Export SVG and inspect that no image or reference paths exist. Verify eyedropper samples artwork, not the underlay.
3. Exercise import cancellation, unsupported images, large images, rapid undo/reopen and background/foreground transitions. Confirm stale import cannot replace a different edited document. Check memory with repeated imports.
4. Create 100x200 mm and landscape projects, resize without moving geometry, undo/redo, check SVG dimensions and reopen. Verify layer/guide/zoom behavior.
5. Save gallery copies of contrasting artwork; reopen and verify actual thumbnails, ordering, independent edits, duplicate-name rejection, deletion confirmation and native project persistence. Check gallery after reboot. Save current drawing before switching. Check failures with low storage.
6. Test phone and tablet landscape/portrait, S Pen latency, blend modes and layer gestures. Confirm existing tools are not obstructed by gallery and photo controls.

## Next development focus

Build 008: robust vector Boolean/Pathfinder operations and region fill across independent outlines; then filled-contour erasure, knife/scissors and curve joining. Preserve the simple Adobe Draw-inspired workflow, existing manual layer controls and exact outline tracing. Do not introduce proprietary libraries or cloud dependencies. Measure geometry correctness and device latency rather than assuming a custom native renderer is necessary.
