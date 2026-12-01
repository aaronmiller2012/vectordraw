# VectorDraw 008 — Manual Construction

Independent Android vector drawing application. Version 0.8.0 (8), same application ID as 007. Android 10+, target SDK 35. Build 007 artwork and tools retained. No Adobe libraries or network services required.

## Construction workflow
Open Shapes → Guides → Construction tools (or More tools → Construction). These commands operate on manual drawings, not linked p1 tiles.

- Save active outline: store the active stencil in a named project-local folder. Capture layer outlines: store a snapshot of all the selected layer's path contours (not live linked artwork). Original artwork is unchanged; you may hide the original layer and work on another layer. Saved folders can be shown, hidden, removed or used to activate one path as a traceable stencil. Drag, pinch and twist it or use numerical settings. An activated stencil can be saved again. Closed paths include their implicit closing edge when activated. Up to 32 construction folders and 20,000 total construction segments; interactive custom paths limited to 512 segments. Folders are independent of painted layers, not nested artwork groups. Saved construction paths contain geometry only and are excluded from SVG and gallery thumbnails.
- Guide appearance: HEX color, opacity and screen line thickness (0.25–8 dp); hide all saved folders or individual folders. Existing temporary guide visibility still applies. Active guide placement and temporary pinned guides are session-only unless explicitly saved.
- Persistent rotation pivot: save a fixed project-coordinate pivot, which survives reopening and layer selection. The layer transform tool uses it; dragging the fixed pivot updates the saved point. Clear it to return to per-layer pivots. Pinch transforms still use the touch midpoint.
- Two-point alignment: enter two source and two destination coordinates in mm; choose rigid alignment or uniform scaling. Apply to active layer or create a copy. Distance mismatch is rejected when scale is off.
- Mirror layer copy: enter two points defining the mirror line. The original is preserved and the copy appears on a new editable layer. Coordinates are double precision, not symbolic exact arithmetic.
- Join two open paths: choose by one-based path order in the current layer. The closest endpoints must be within the entered gap (0–10 mm), and paint and width must match. The incoming endpoint and adjacent control handle are adjusted for C0 positional continuity; no tangent smoothing or automatic closed-region reconstruction. Joining may change stacking relative to intervening paths. Undo available.
- Duplicate last transform: repeat the last successful layer transform on a new copy of the current layer. The transformation is stored in fixed document coordinates, including scale, rotation, translation and reflection, and persists on save. This operates on the current layer, not a hidden master; repeated copies may accumulate floating-point error. Transform operations use layer locks and capacity checks. No automatic pattern generation.
- Outline intersections: select active guide and a saved path; the bounded cubic subdivision routine reports numerical intersection candidates and marks them on canvas. Approximate 0.001 mm tolerance, max 256 markers and bounded work; identical/reversed curves and work-limit cases report partial results. Not an exact or certified topology solver; very near crossings, tangencies and coincident spans may be ambiguous or missed. Markers are temporary, not automatic snapping. Computation runs on the media worker.

## Compatibility and tests
Project format v5 appends construction metadata. Reads v1–v4; previous versions cannot read newly saved v5 files. Gallery entries remain named snapshots. Existing project backup recommended before upgrading. New core gate exercises alignment, reflection, custom guide tracing, joining, intersections, persistence, truncation and SVG exclusion. See CORE-TEST-RESULTS.txt. All eight JVM suites passed and Java syntax parsed with the JDK compiler. Android SDK/Gradle unavailable in packaging environment; no Android compilation, lint, emulator, S Pen or device rendering qualification. No APK supplied.

## Build
Install Java 17/21, Gradle 8.10.2 and Android SDK platform 35 + build-tools 35.0.0. Set ANDROID_HOME or local.properties if needed.

```bash
cd ~/Downloads
unzip -o VectorDraw-008-SourceKit.zip
cd VectorDraw-008
sha256sum -c SHA256SUMS
bash TEST_CORE.sh
bash BUILD_ANDROID.sh
```

APK on successful build: `dist/VectorDraw-008-debug.apk`. GitHub Actions also runs the same build script. Preserve the original debug signing key for upgrade installation.

## Remaining priorities
Device qualification, live layer-outline links, cross-project stencil library, touch-picked alignment and path joining, certified intersection handling, Pathfinder / multi-path fill / filled eraser, brush performance, and project gallery improvements.
