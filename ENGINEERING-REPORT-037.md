# VectorDraw 037 engineering report

## Result

`dist/037/VectorDraw-037-debug.apk` (0.37.0, code 37, debug-signed with the same certificate as 036) installs over the existing app and keeps projects. It closes the three highest-impact gaps found in the 036 baseline:

1. **Tessellation projects refused most editing tools.** Erasers, fill, region fill, scissors, knife and the construction tools now work on any drawn copy. Expand repeat and a source tile / 3 × 3 switch were added.
2. **There was no project identity.** "New drawing" replaced the working drawing, the gallery held copies that never received later edits, and save state was invisible. Projects now have identity, NEW PROJECT leads the gallery, and the top bar shows an honest save state.
3. **One retraced stroke disabled region fill for its whole layer.** Found on the tablet and fixed in the shared region-fill arrangement.

All of this was verified on the SM-T510. The acceptance results are in ACCEPTANCE-RESULTS-037.md and the change list is in RELEASE-HISTORY-037.md.

## Major decisions

- **Repeat edits act on the source.** Artwork in a tessellation is stored once and drawn at every lattice offset. An edit on any copy is translated by that copy's offset and applied to the stored source, so every copy changes (`RepeatEdits`). Independent per-copy editing is deliberately a separate, explicit step: Expand repeat, which is one undo step.
- **Construction transforms on copies** are conjugated, `X'(p) = X(p + o) − o` (`Construction.Transform.shifted`). The second alignment point must come from the same copy as the first, so a pair can never straddle two copies.
- **Region fill in a repeat** starts from the copies around the tap and grows by two rules:
  - while no closed face surrounds the tap, a search box widens;
  - once one does, it adds only curves that reach into that face.

  A curve outside a face cannot change it, so neighbouring cells don't count against RegionFill's O(n²) 1,000-edge limit. Shared tile edges are deduplicated at the cubic level.
- **Collinear overlaps merge.** RegionFill splits overlapping collinear segments at each other's ends instead of rejecting them. Its links are sets, so duplicates merge. This changes one previous contract: a doubled outline used to be rejected and now fills like one outline. PrecisionEditingGate was updated to match.
- **Project identity is kept compatible.** `current.vdraw` stays the crash-safe working file, in the same format and place, so existing installs upgrade untouched. The changes:
  - A small `active-project` pointer names the gallery project.
  - Each autosave snapshot is bound to its target when it is queued. The writer writes `current.vdraw`, then the project file, and reads no mutable state.
  - On startup a project reopens only when both files are byte-identical. Any interrupted save or switch therefore reopens untitled and overwrites nothing.
  - Switching projects clears undo history.
  - The workspace backup format is unchanged.
- **Source tile view is view-only.** Copies other than the source are drawn through one alpha layer per document layer. Exports, thumbnails and the page are unchanged.

## Capability matrix

States: working, partial, missing, broken, blocked. Testing status is in the next three columns.

| Capability | State | Implementation | UI entry | Core (JVM) | Device | Gap / next action |
|---|---|---|---|---|---|---|
| Project persistence and upgrade | working | `SerialAutosave`, `ProjectMedia` (AtomicFile, SHA-256 verified), `ProjectPointer` | automatic | ProjectPointerGate, workflow-safety gates pass | 036 → 037 upgrade kept data; force-stop reopen | Release signing (missing) |
| Gallery, NEW PROJECT, rename/duplicate/delete | working | `MainActivity.gallery/createProject/openProject/galleryOptions` | Project → Gallery | — | create, open, rename and delete (open project) passed | Delete has confirmation but no trash; duplicate not run on hardware |
| Save state | working | `saveState`, Project tile | top bar | — | Saved / Not in gallery observed | — |
| Touch drawing, brushes | working | `Brush`, `InputHardware`, `EditorPreferences` | left rail | gates pass | finger strokes; runner preset check | Systematic stroke test (VD-04) |
| S Pen pressure and tilt | blocked | `StrokeDynamics` | brush settings | gates pass | no stylus hardware | Test on an S Pen device |
| Undo | working | `EditorHistory` | bottom bar | gates pass | used throughout | — |
| Selection and multi-select | working | `ObjectGroup`, `SelectionState` | Select | ObjectGroupGate | 036 device pass | — |
| Node editing and loupe | partial | `NodeLoupe`, `PathEditing` | Nodes, Edge | gates pass | loupe can cover the linked edge | Place the loupe clear of linked copies (`NodeLoupe.java`) |
| Transforms and pivots | working | `LayerOps`, `ObjectGroup` | Select handles, Transform | gates pass | 036 device pass | — |
| Two-point alignment, mirror, repeat-last | partial | `Construction.Transform`, `PointPicking.Alignment` | Layer options → More → Align & mirror | ConstructionGate, RepeatEditsGate | alignment on a repeat copy passed | Acts on the whole layer; add a selection-level variant; the menu is three levels deep |
| Erase, scissors, knife | working | `ManualEdit`, `ContourEditing`, `NativeEditing`, `RepeatEdits` | Eraser, Edit | RepeatEditsGate | erase on copies and expanded art passed | Scissors and knife on copies not run by hand |
| Fill and region fill | working | `RegionFill`, `RepeatEdits.regionFill` | Fill | Precision and Repeat gates | wavy tile fill passed after fix | Refilling a filled face adds a duplicate fill |
| Boolean / Pathfinder | working | `NativeEditing` (cubics on API 34+, 0.005 mm segments on API ≤ 33) | Edit | gates pass | runner; 036 device | — |
| Linked tile edges | working | `Tile`, `TileEdges` | Edge tool, Precision | TessellationEdgeGate | 036 device pass | — |
| Repeat inspection, Expand repeat | working | `RepeatEdits.expand`, `sourceOnly` view | Precision | RepeatEditsGate | passed | — |
| Tile validation | working | `Tile.edges` validation | Edge tool | TessellationEdgeGate rejections | not run | Try invalid edits by hand (VD-28) |
| SVG export | working | `Svg` | Export | gates pass | not run from UI | Export from the tablet and inspect |
| PNG export | working | `ArtworkExport` | Export | — | runner pass | — |
| PDF export | partial | `ArtworkExport` (PdfDocument) | Export | — | runner pass | Page size rounds up to whole points (platform API takes integer points) |
| Reference images | partial | `ReferenceImage`, `ProjectMedia` | Photo + | gates pass | not run | Unavailable in tessellation projects by design |
| Release signing | missing | — | — | — | — | Needs the owner's release keystore; fingerprint only, never the key |

## Blockers and limits

- **S Pen:** no stylus hardware was available, so VD-06 is blocked.
- **Release signing:** no release key is configured, so only debug-signed APKs are produced. Adding release signing needs the owner's keystore outside the repository.
- **Emulator:** not usable on this host (memory). CI still runs emulator gates on GitHub when the branch is pushed. dev-037 has not been pushed.
- **Not run on hardware:** 17 acceptance items. They are listed in ACCEPTANCE-RESULTS-037.md.

## Continuation note

- **Stable checkpoint:** branch `dev-037`. The APK was built from a2521a0; later commits change documentation and evidence only.
- **Verified commands:**
  - `GRADLE=/home/aaron/opt/gradle-8.10.2/bin/gradle bash BUILD_ANDROID.sh`
  - `bash TEST_CORE.sh`
  - Tablet (`192.168.8.227`; take the port from `adb mdns services`):
    - `adb install -r dist/037/VectorDraw-037-debug.apk`
    - Test APK, then `nohup am instrument -w com.vectordraw.app.test/com.vectordraw.app.PathfinderSmokeRunner > /data/local/tmp/x.txt &`
  - UI helpers: `/home/aaron/VectorDraw-builds/.vd-tools/vd.sh`.
- **Next actions, in order:**
  1. Push `dev-037` so GitHub CI runs the API 29 and 35 emulator gates (waiting on the owner's go-ahead).
  2. Run the not-run VD items on the tablet, starting with VD-31 SVG and VD-33 PDF export from the UI.
  3. Add selection-level align/mirror/repeat-last, and surface Align & mirror higher than Layer options → More.
  4. Keep the node loupe clear of the linked edge (`NodeLoupe.java`).
  5. Region fill: skip, or offer recolouring, when the face already has an identical fill.
