# VectorDraw 027 — Research-led touch controls

Parent: 026, daytime-027 branch; versionCode 27, versionName 0.27.0. Document codec, application ID, and drawing geometry algorithms unchanged.

## Interaction changes
- Native Android long click (system touch-and-hold delay, native pressed state and haptic policy); no separate fixed timeout, no second haptic. Same behavior for finger and S Pen. Dedicated long-click accessibility labels.
- Shared ControlPress adapter uses scaled touch slop, historical samples, pointer identity, cancellation flags, focus loss and detach. Native tap/long click remain responsible for activation; motion beyond slop cancels tap/hold or transfers to scrub. No new canvas delay. Root/rails avoid splitting a single gesture across unrelated controls.
- Tap current brush to pick preset, hold it or any preset to configure it. Visible Brush settings tile remains. Tap width to enter a numeric value, tap opacity for slider; drag either vertically to preview adjustment and release to commit. Cancelled scrub does not change saved value. Width uses multiplicative adjustment, opacity linear (120 dp doubles/halves width or changes opacity by 50 percentage points, clamped to existing limits). Tap color for palette; hold for eyedropper; visible eyedropper in palette.
- Tap Bézier selects tool, hold opens stroke/fill settings. Tap eraser selects stroke eraser or opens options if already active; hold opens eraser options. Visible alternate routes via tool options/Draw. Snap tap toggles, hold opens snap settings, also accessible from Precision.
- Layers tap opens actual layer panel; select layer, change visibility/lock, open visible overflow or hold layer name. Selected layer exposes Move up/down buttons. Layer More retains merge and advanced actions. View and Layers no longer toggle docks via hidden holds; View > Individual docks exposes both. Layer reordering remains explicit buttons, not drag-and-drop, pending device validation.
- Removed the old timed trace-canvas stamp gesture. Outline guide options now explicitly expose outline and filled stamp, with existing blocked-layer checks. No global canvas long press was added.
- One-time brush-use guidance and visible drawer hints. Optional hover tooltip/progress ring and drag-handle layer sorting deferred rather than adding untested gesture paths.
- Updated Android smoke tests for actual 026/027 nested toolbar layout and long-click routing; replaced stale call to removed updateBrushRail method.

## Research basis
Adobe Illustrator Draw archives: https://blog.adobe.com/jp/publish/2015/01/06/how-to-use-illustrator-draw and https://blog.adobe.com/jp/publish/2018/10/29/dtp-adobe-mobile-apps-digital-art-illustrator-draw-01 . Historical behavior differed by version; no claim about Adobe's exact timing. Android platform: https://developer.android.com/reference/android/view/ViewConfiguration ; https://support.google.com/accessibility/android/answer/6006989 ; https://developer.android.com/develop/adaptive-apps/cookbook/stylus-palm-rejection ; https://developer.android.com/guide/topics/ui/accessibility/views/principles-views . Native timing chosen to respect accessibility, not a custom 400 ms threshold.

## Verification
All 25 JVM regression suites passed; new PressPolicyGate: 840,581 checks. Java syntax parser passed all 91 Java source files. Release inventory passed. JVM gate tests movement/scrub math, not Android runtime timing. Actual Android build, lint, instrumentation execution and S22 Ultra qualification pending: this environment has no Android SDK or Gradle. TransferKit uses 026 compatible Gradle selection and isolated NAS root. No APK included before NAS build.
