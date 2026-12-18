# VectorDraw 037 acceptance results

**Environment.** Samsung SM-T510, LineageOS 20 GSI, Android 13 (API 33), 1920 × 1200 landscape, touch only (no stylus), wireless ADB. Build: `dist/037/VectorDraw-037-debug.apk`, 0.37.0 (code 37), sha256 `f2034ed51a926602496d43fb3271a9cde34b3aa3d96f26206970b0b8a7e6e3c7`, source a2521a0. The APK pulled back from the tablet has the same SHA-256.

**Evidence.**
- Screenshots: DEVICE-TEST-EVIDENCE-037/NN-*.png (037) and DEVICE-TEST-EVIDENCE-036/ (036 build 40b1b05, same tablet, earlier on 2026-12-18).
- JVM gates: CORE-REGRESSION-037.log.
- On-device instrumentation: `PathfinderSmokeRunner`, 180 checks passed on 037.

**States.** *pass*, *partial* (some of the expected behaviour verified), *fail*, *blocked*, *not run*, *N/A*. "Device" means a hand-driven workflow on the tablet; "runner" means the on-device instrumentation; "JVM" means core gates only.

| ID | Test | Result | Where | Evidence and notes |
|---|---|---|---|---|
| VD-01 | Build baseline, open existing project | **pass** | Device, 037 | 037 installed over the dev build as an upgrade. The user's two-layer drawing opens, and `current.vdraw` sha256 `9052a3f9…5754` is unchanged after launch (22) |
| VD-02 | Create a project on the tablet | **pass** | Device, 037 | Gallery NEW PROJECT → preset list with mm sizes → name → the open untitled drawing offered "Save to gallery" → new project open, "Saved"; a finger stroke draws (09–13) |
| VD-03 | Tap, hold, drag across tools | not run | JVM | PressPolicyGate (840,581 checks) passes; not exercised by hand on 037 |
| VD-04 | Fast/slow/tiny/looping/backtracking strokes | not run | — | One real swipe ended by retracing itself and was kept intact; region fill now accepts it. No systematic stroke test |
| VD-05 | Adjust brush presets | **pass** | Runner, 037 | `brushPresetSmoke`: presets persist independently, no leftover preference file |
| VD-06 | Real S Pen | **blocked** | — | No S Pen device available. Pressure and tilt are unverified on hardware |
| VD-07 | Two-finger pan/zoom/rotate | not run | — | |
| VD-08 | Cancel/intercept a gesture | not run | — | |
| VD-09 | Open Bézier path | not run | — | |
| VD-10 | Select overlapping objects, multiselection | **pass** | Device, 036 | Marquee selected 4 objects on two layers (036 evidence 07–29); not repeated on 037. Locked layer blocks drawing |
| VD-11 | Nodes at high zoom and rotated view; loupe | partial | Device, 036 | Loupe shows point and coordinates during edge drags. It was seen covering part of the linked tile. Rotated view not tested |
| VD-12 | Split, join, reverse, close | not run | JVM | Scissors on repeat copies (RepeatEditsGate) and joins (ConstructionGate) pass |
| VD-13 | Compound paths, fill rules | not run | JVM | |
| VD-14 | Move, scale, rotate, pivot | **pass** | Device, 036 | Group move, proportional scale and 45° rotate; one Undo reverted the rotation |
| VD-15 | Duplicate, mirror, repeat transform | not run | JVM | Repeat-last-transform is recorded in source coordinates for tessellations (RepeatEditsGate) |
| VD-16 | Two-point alignment | **pass** | Device, 037 | On a repeat copy:<br>• Unequal picked lengths were refused ("Point distances differ; enable scaling").<br>• With "Allow uniform scale" ticked, the layer turned 90° about the first picked point in every copy (19–21).<br>• Coincident points are rejected (PrecisionPickingGate) |
| VD-17 | Guides, measures, snapping | not run | — | |
| VD-18 | Constrained primitives | not run | — | |
| VD-19 | Boolean operations | **pass** | Device 036, runner 037 | Subtract preview correct on 036. The runner exercises native operations through the API 33 fallback |
| VD-20 | Erase and cut | **pass** | Device, 037 | Segment erase on a tile copy gapped every copy (02). After Expand, erasing one copy left the others (07). Scissors and knife on copies are covered by the JVM gate only |
| VD-21 | Fill object and bounded region | **pass** | Device, 037 | Defect found and fixed: no result at first (03); the wavy tile face then filled across all copies (04). Open boundaries are rejected with a message (JVM) |
| VD-22 | Layer operations | partial | Device, 036 | Eye hides and lock blocks. Reorder, duplicate and delete were not run on hardware |
| VD-23 | Group, isolate, mask | not run | — | |
| VD-24 | Fill/stroke, alpha, gradients | not run | — | Colour change used during region fill only |
| VD-25 | Reference image workflow | not run | — | Still unavailable in tessellation projects by design |
| VD-26 | Linked tile boundary | **pass** | Device 036, JVM | Edge tool: added node mirrored on the opposite edge, linked drag exactly one tile away. TessellationEdgeGate: 400 random tiles, worst seam 1.1e-13 mm |
| VD-27 | 3 × 3 repeat, Expand | **pass** | Device, 037 | Source tile / 3 × 3 switch (17, 18). Expand confirmed 71 objects (5) and looked identical (6); the copies were independent (7); one Undo restored the linked tile (8) |
| VD-28 | Invalid tile / degenerate size | not run | JVM | Crossing, out-of-band, disconnected and off-corner edges are rejected atomically (TessellationEdgeGate) |
| VD-29 | Save, close, reopen, duplicate | **pass** | Device, 037 | Force-stop and relaunch reopened the same project as "Saved", byte-identical to its gallery file (15). Renaming the open project moved the pointer and left no duplicate. Duplicate itself was not exercised on hardware |
| VD-30 | Interrupted saving | partial | Device, JVM | Force-stop after a save recovers. Interrupted save/switch ordering is covered by ProjectPointerGate and the existing workflow-safety gates; there was no physical mid-write interruption |
| VD-31 | SVG export | not run | JVM | SVG XML and physical dimensions checked in the core gates; not exported from the tablet UI |
| VD-32 | PNG export | **pass** | Runner, 037 | Transparency, holes and all repeat cells painted |
| VD-33 | PDF export | partial | Runner, 037 | Page size checked; pages round up to whole points (Android PdfDocument) |
| VD-34 | Medium/large fixtures | not run | — | No timing measured |
| VD-35 | Large fonts, phone layout, insets | not run | JVM | WorkspaceLayoutGate passes; not checked on hardware |
| VD-36 | Packaged build identity | **pass** | Device, 037 | The installed base.apk has the same SHA-256 as dist; versionCode 37; certificate SHA-256 `b997a84c…d2c0` (dist/037/BUILD-IDENTITY.txt) |

**Totals:** 14 pass, 4 partial, 0 fail, 1 blocked, 17 not run.
