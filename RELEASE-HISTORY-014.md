# VectorDraw 014 — Input and precision construction foundation

Version 0.14.0 (14). Source candidate based on actual 013; original history preserved in RELEASE-HISTORY-013.md. The consolidated roadmap is 014 input/precision, 015 rich documents/export, 016 project library/production. This package implements the first release's core and UI changes, but is not hardware qualified. Project format remains v6; no runtime dependencies added. minSdk 29, compile/target 35, Java 8 source compatibility.

## Engineering decisions

* **Authoritative geometry:** retain immutable double-precision document paths in millimetres. Stroke samples are transient; original stylus data is not serialized. No Ink mesh representation or schema change. The finalized technical stroke uses simplified line segments represented as cubics; filled variable-width strokes use closed vector outlines, not bitmap stamps. Full cubic fitting and post-commit adjustment of brush provenance are not included.
* **Input:** preserve observed historical and current coordinates, event time, normalized pressure, tilt and orientation. Pressure uses the device-reported range when valid (fallback 0–1). Tilt and orientation remain separate inputs; orientation is converted to the rotated document coordinate system. At lift, use last observed pressure rather than a zero-pressure synthetic taper. Distinct observed samples are retained until the existing 1,800-sample limit; consecutive identical coordinates retain the latest sample. At capacity reject the stroke, never silently truncate it. Finger drawing is off by default (enable under Precision settings); S Pen remains drawing input. Existing canceled-gesture rollback is retained. S Pen button/eraser mapping and hardware-specific calibration are not certified.
* **Smoothing:** `StrokeDynamics` applies a symmetric single-pass local filter with a user-defined maximum displacement (0–5 mm, default 0.02 mm). Endpoints and sharp turns (cosine <=0.5) are fixed; settings affect only future strokes. Technical pen simplification uses a 0.005 mm final tolerance, independent of zoom. Variable nib boundaries remain sampled polygonal outlines. This is a displacement bound on the conditioning step, not a certified overall geometric error bound for the brush outline or Boolean operations.
* **Pressure and tilt:** 0–100% influence. Technical pen remains constant width. Tilt widens round/ink/taper nibs and blends the chisel direction toward the observed pen orientation. Default tilt influence is 0% for backward behavior. Preferences are local. Preview uses at most 256 samples, with the most recent quarter retained; final geometry uses the full accepted capture. This bounds preview construction work but is not evidence of lower measured pen latency. Long-stroke preview may differ from final shape. No AndroidX front-buffer or prediction path has been added; these need measured Android baseline and lifecycle qualification.
* **Instruments:** More tools → Rulers and measurements. Artboard rulers follow view rotation, use 1/2/5 decade ticks, display millimetres, and cap ticks at 512 per axis. Two-point distance and three-point angle are session overlays; taps are interpreted in world coordinates, not exported. Numerical guide takes origin X/Y and angle in degrees, clips an infinite line to the artboard, stores it in construction folders and activates it for tracing. Existing guide manipulation remains available; snapping remains opt-in. Measurements use selected touch positions (not metrology-grade hardware calibration).
* **Stencils:** 28 built-in tracing templates, adding pentagon, heptagon, decagon, dodecagon, equilateral triangle (width determines height), semicircle, ogee and teardrop. Shared library supports rename, duplicate, SAF import (append/merge) and export; existing 32-entry and 512-curve limits retained. Merge validates before atomic local save. Transfer uses existing versioned construction format. Folders/tags and full project backup belong to 016; external-provider atomic replacement is not guaranteed. All existing 013 features retained.

## Testing and build

```
cd ~/Downloads
unzip -o VectorDraw-014-SourceKit.zip
cd VectorDraw-014
sha256sum -c SHA256SUMS
bash TEST_CORE.sh
bash BUILD_ANDROID.sh
```

Requires JDK 21, Gradle 8.10.2 and Android SDK platform 35. APK path after successful Android build: `dist/VectorDraw-014-debug.apk`. Run `bash TEST_ANDROID_DEVICE.sh` with an Android 14+ device. See DEVICE-QUALIFICATION.md for the prerequisite 013 baseline and manual S Pen comparisons. The authoring environment lacks Gradle, Android SDK and ADB; Android compile/lint, native tests, device gestures and latency are not verified here. See CORE-TEST-RESULTS.txt for executed JVM and syntax checks.

## Consolidated remaining scope

* 015: stable rich document schema, editable text and text on path, linear/radial gradients, nested groups and clipping, shared rendering/export semantics, PNG, PDF, artwork SVG and cutter SVG. Migration fixtures and independent export checks required.
* 016: project repository, reusable asset folders/tags, backup/restore, gallery and interface refinement, compatibility and performance profiling, release qualification. Keep the 014 Android/hardware gate open until actually passed; do not claim production readiness.
