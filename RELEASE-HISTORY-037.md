# VectorDraw 037: tessellation editing, projects with identity, honest save state

Based on build 036 (b6aad5d). Application ID is unchanged: `com.vectordraw.app`, version 0.37.0 (code 37). The debug signing certificate is the same as 036, so 037 installs over it as an upgrade. The codec is unchanged (v7, or v8 for custom tile edges). There are no new permissions or dependencies.

## Changes

| Area | Before (036) | 037 |
|---|---|---|
| Tools in tessellation projects | Erase, Object erase, Filled erase, Fill, Region fill, Scissors and Knife toasted "Use a blank drawing for this tool" | All work. A touch on any drawn copy maps to the stored source through that copy's offset (`RepeatEdits`), so the edit lands on every copy. A sweep that crosses a seam edits each copy it reaches |
| Region fill in a repeat | Not available | Finds the face from tile outlines and artwork across seams. It grows the boundary set only with curves that reach into the face, so neighbouring cells don't exhaust the 1,000-edge budget |
| Region fill with retraced strokes | One stroke that doubled back on itself ("Overlapping boundaries") blocked region fill for the whole layer, in manual drawings too | Collinear overlapping segments are split at each other's ends and merged |
| Construction tools in tessellations | "Construction tools require a manual drawing" | Pick alignment points, two-point alignment, mirror, pivot, join and repeat-last-transform run in tessellation projects. Points picked on a copy are conjugated into source coordinates: `X'(p) = X(p + o) − o` |
| Expand repeat | Missing | Precision > Expand repeat turns every drawn copy into an independent object on a manual page of the same size, after a confirmation that states the object count. One Undo restores the linked tile |
| Repeat inspection | The full repeat was always drawn; the source was marked only by its outline | Precision > Show source tile / Show 3 × 3 repeat. In source view the editable artwork is solid and the other copies are faded. View only; exports are unchanged |
| Projects | One working drawing. "New drawing" replaced it, with only in-session Undo to get it back. The gallery held "saved copies" that did not receive later edits | The open drawing belongs to a gallery project or is Untitled. Autosave writes `current.vdraw` and then the project file. NEW PROJECT leads the gallery. Creating or opening a project never silently discards the open drawing |
| Save state | Not shown | The top bar's Project tile shows the name and Saved / Saving… / Not saved / Not in gallery / Saving off |
| Undo across projects | Undo after opening another drawing brought back the previous drawing | Switching projects clears history. Undo cannot carry one project's artwork into another |
| Gallery operations on the open project | — | Rename and delete detach the open project before touching its file. Deleting it leaves the drawing open as Untitled |

## Verification

- `GRADLE=…/gradle-8.10.2/bin/gradle bash BUILD_ANDROID.sh` passed on a2521a0. That includes VERIFY_SOURCE, TEST_CORE (CORE-REGRESSION-037.log), `:core:check`, `lintDebug`, `lintRelease`, `assembleDebug` and `assembleDebugAndroidTest`.
- New JVM gates:
  - **RepeatEditsGate** (253 checks): instance mapping, seam-crossing and off-page erase, object erase, fill stacking, and region fill on plain and wavy tiles. It includes the SM-T510 regression document (a retraced pen stroke across a seam) and a region closed by four separate lines. It also covers scissors, knife, the alignment conjugation (200 random transforms), Expand repeat placement and independence, and layer guards.
  - **ProjectPointerGate** (28 checks): a project reopens only when `current.vdraw` and its gallery file are byte-identical. It covers interrupted saves and switches, AtomicFile backups, hostile pointer content and unique names.
- PrecisionEditingGate: a doubled outline now fills like a single one, and retraced and spur strokes are covered.
- SM-T510 (Android 13, API 33, touch only), dist APK sha256 `f2034ed5…e3c7`:
  - The instrumentation runner passed 180 checks.
  - The installed upgrade kept app data.
  - Workflows are recorded in DEVICE-TEST-EVIDENCE-037/ and ACCEPTANCE-RESULTS-037.md.
- GitHub Actions run 50377402248 (dev-037, e313925): core, build, and emulator API 29 and API 35 jobs passed. The runner passed 180 checks on each emulator, using the fallback on API 29 and exact cubics on API 35.
- Defect found on hardware and fixed: region fill in a tessellation gave no result (screenshot 03). Reproduced on the desktop from the tablet's own `current.vdraw`. Causes:
  - the edge budget;
  - a retraced stroke end.

## Limits

- S Pen pressure and tilt have not been run on hardware; no S Pen device was available.
- Region fill on a face that is already filled adds another fill object, as in manual drawings.
- Alignment, mirror and repeat-last-transform act on the whole active layer, in manual drawings as before.
- Expand repeat keeps copies that only partly reach the page as whole objects, clipped by the page.
- Debug signing only. PDF pages still round up to whole points.
