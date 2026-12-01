# VectorDraw 035 — Integration and release integrity

Based on 034 (b1bd693ba6845fea86cc8375d55cdd407ac00ef0). Version 0.35.0, code 35. Uploaded Hermes 023 Complete archive is identical to the original; all 126 tracked files match the original import. There is no divergent feature code to cherry-pick. All 034 application features are retained; the only application source change is the diagnostic build number.

- Require a valid source revision and checksum coverage for source archive builds before Gradle compilation. Git checkouts use their own commit identity.
- Fix tagged CI checks that previously required an archive-only manifest in a normal checkout.
- Check the version name and diagnostic build number alongside APK/CI artifact naming.
- Preserve Gradle selection, Android compilation, lint, instrumentation packaging and emulator matrix. Transfer kit verifies source provenance before upload; NAS publishes only its isolated 035 artifact.

See INTEGRATION-REPORT-035.md and CORE-REGRESSION-035.log. No Android SDK or compatible Gradle installation available locally; Android compilation, lint, emulator and S Pen tests remain pending. No APK is included. No feature merge from a newer Hermes branch is claimed.
