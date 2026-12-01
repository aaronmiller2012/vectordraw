# VectorDraw 024 — daytime development checkpoint

- Parent: uploaded build 023 SourceKit, SHA-256 d78fe01941e78b03fd65ffbacb117591409b34cb0fefed421e676dbf63cfd5cd.
- Track: `daytime-024`, independent of Hermes's parallel development. Version code 24, version name 0.24.0. This is a source release, not a qualified APK.
- Changes: reorganized Draw, Edit, Precision and Export drawers; dedicated Layers and View entry points; context-sensitive tool options; more explicit naming and placement for geometry, stencils, erasers, fill and reference images. See FEATURE-PLACEMENT.md for exact routes and outstanding usability work.
- Compatibility: unchanged application ID, codec v7, core source and export engines. No permission changes.
- Verification: TEST_CORE.sh passed all 22 JVM suites and the release inventory gate on JDK 21. See CORE-REGRESSION-024.log. git diff --check passed. Android SDK and Gradle unavailable in authoring environment; Android type checking, lint, APK build and device testing remain pending.
- Packaging: generated build files, local SDK configuration, stale APKs and stale manifests excluded. Source manifest generated over the committed archive payload. Source history is provided separately as a Git bundle for later comparison.

## Parallel development and later reconciliation

Keep the original 023 archive and Hermes's final archive unchanged. Build future daytime checkpoints from this source. Do not overwrite one development track with the other. On returning home, compare both against 023; identify independent changes, overlapping edits and regressions. Prefer a three-way merge or targeted cherry-picks, resolving conflicts in the active UI components by behavior. If Hermes independently uses build 024 or later, distinguish by branch and commit, not the version number alone. Allocate a new final version code greater than both tracks only after integration. Re-run Android compilation, lint, all regression gates, and phone/emulator navigation acceptance before publishing the integrated APK. Do not install competing APKs with the same version code as though they were equivalent builds.
