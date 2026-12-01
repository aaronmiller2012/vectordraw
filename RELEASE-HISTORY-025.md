# VectorDraw 025 — contextual tool access

Parent: independent daytime 024; branch daytime-025. Version code 25, version name 0.25.0, same application ID and codec v7.

- Introduced a pure Java ContextTools policy for active tool actions, prerequisites and guidance.
- EditorChrome now renders a persistent contextual command strip; displays the active tool name rather than generic Options. Buttons are rebuilt only if policy or layout changes; narrow screens and large fonts use two columns.
- MainActivity routes commands to existing handlers. Bézier completion and discard directly accessible; open/closed prerequisites checked by anchor count and active-layer editability. Refresh after finishing or canceling a draft. Node coordinates only enabled for a selected handle; object/contour actions only exposed with a valid selection. Eraser diameter updates without changing its type. Brush-only rail size and opacity hidden for unrelated tools. Contextual instructions for Bézier, nodes, pan and sampling.
- No geometry algorithms, exporters, document format, permissions or application identity changed. Existing common stroke/fill settings retained; no separate per-shape preset migration.
- Validation: all 22 previous JVM suites plus ContextToolsGate (36,035 checks) passed. Android SDK and Gradle unavailable here; Android type checking, lint, build, signed APK and physical usability qualification remain pending. See device checklist.
- Transfer kit targets an isolated NAS directory ~/VectorDraw-builds/daytime-025. The actual NAS environment and debug signing identity are not verified from this environment. The phone scripts validate release/source identity and hashes, preserve prior published results and support receive-only retrieval.
- Keep 024 and Hermes's branch intact. Merge later against common ancestor 023 and allocate a final release version higher than both development tracks.
