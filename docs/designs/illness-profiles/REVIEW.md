# Illness profiles design: review against the brief and the design system

- Date: 2026-11-30.
- Design: brief 4, `docs/designs/briefs/2026-11-29-illness-profiles.md`, answered by `HANDOFF.md`
  in this folder (dated 2026-11-30; "brief 4 of 17").
- Compared against: `DESIGN_SYSTEM.md` revision 3, `SPEC.md` (A2, E1, E7, B1), `standards.md` (UI-*,
  A11Y-*), the foundation review. The designer's brief said Inter and 4dp; DS revision 3 says Atkinson
  Hyperlegible Next and 2dp. The frames use Atkinson Hyperlegible Next. Not deviations.
- Status: report only. No code changed. Every (b) item needs the owner before code follows it (PROC-01,
  UI-13).

Classes: **(a)** code should follow the design; **(b)** owner decides; **(c)** a new component or
icon and its owning commit. "Q" is the hand-off's question (section 5), which equals brief part 9.

## 1. What was delivered

| Brief deliverable | Delivered | Gap |
|---|---|---|
| Illnesses list: loading, empty, error, content, with archived | `illnesses-loading`, `-empty`, `-error`, `-content`, `-archived`, light and dark | none |
| Add illness: content, loading, error | `template-content`, `-loading`, `-error`, light and dark | none |
| Editor: new from template, new blank, editing, saving, save failed, archived, confirm archive, shape option | `editor-template`, `-blank`, `-editing`, `-saving`, `-failed`, `-archived`, `-confirm`, `-shape`, light and dark | none |
| Metric editor: new, editing, failed | `metric-new`, `-editing`, `-failed`, light and dark | none |
| Photo: permission, unavailable, capturing, preview, saving, failed | six frames, light and dark | none |
| Eight metric inputs: empty, filled, disabled | `illness-inputs-light` and `-dark` | the Duration "Other" hours and minutes picker is not drawn |
| Body-area input: nothing, one, several, brush | on the inputs sheets | none |
| Larger windows | `illnesses-content-light-expanded`, `editor-editing-light-medium`, `bodymap-several-light-wide` | no 1440 x 900 desktop frame (expanded covers the list and detail pane) |
| Right-to-left | `illnesses-content-light-rtl`, `inputs-filled-light-rtl`, `bodymap-several-light-rtl` | no editor frame in right-to-left |
| 200% font | `inputs-filled-light-200` | no frame for the Illnesses list or the editor at 200% |
| PNG or PDF export | none; HTML only | owed |
| Icons (SVG, XML, preview) | 16 icons, `preview.png` | see section 3 |
| Illustration, front and back, light and dark | 4 SVG, 4 XML | see section 3 |
| Deviations, questions, spoken labels, motion, taps | `HANDOFF.md` sections 7, 5, 8 | no chart in this brief |

Copied here: `HANDOFF.md`, `icons/svg` (16), `icons/xml` (16), `icons/preview.png`,
`illustrations/svg` (4), `illustrations/xml` (4). Not copied: the two zips, the HTML sheets.

HTML artboards found: `illness-phone-light`, `illness-phone-dark`, `illness-inputs-light`,
`illness-inputs-dark`, `illness-wide-light`, `illness-rtl-200-light`. None has a script, an event
handler, an image or an iframe. Their only external URL is a Google Fonts stylesheet. They were not
opened in a browser; their text and inline styles were read by script. Off-token colours in them are
pre-blended disabled and state-layer values (for example `#A5A29C`, `onSurface` at 38% over the
surface), plus `rgba(233,227,215,0.6)` on the camera panel.

## 2. Comparison

| Topic | Design | DS / SPEC / standard | Class |
|---|---|---|---|
| Illnesses list | 72dp-minimum `surfaceContainer` card, `extraLarge` corners, 40dp severity shape in the accent, name `titleMedium`, "Today" or "No entry yet", value `titleLarge` or a dash, `ic_forward`; "Add illness" tonal with `ic_add`; "Archived" heading with `ic_archive` | DS 5.2, 11; UI-10; UI-15 (minimum height) | match; 40dp shape is b8 |
| Add illness | Full-screen list of Eczema, IBS, Migraine, Asthma, Acne, Blank; each with its metric names | SPEC A2 | match |
| Editor | Name field, seven accent chips each with dot and name, metric list, "Add metric" tonal, "Archive illness" tonal only when editing, "Save" filled in a bottom bar, disabled while the name is empty | SPEC A2; brief 3.3; UI-10; A11Y-04 (accent never alone) | match |
| Metric row | 48dp drag handle, name, type icon, "Scale 0 to 10 · lower is better", "Required" switch | Brief 3.3 | match |
| Metric editor | Name, eight types as a two-column radio group, type settings, "In charts" segmented tabs, "Required in check-in" switch | Brief 3.4 | match; direction scope b5 |
| Save feedback | Disabled button, reduced indicator and "Saving"; failed save: `errorContainer` banner with `ic_warning`, fields kept | Brief part 2; DS 8.5 | b9 (banner is new), a-items |
| Archived | Read-only editor with filled "Restore" | SPEC A2 (archived, never deleted) | b4 |
| Disabled input | Whole input at 38% opacity | Material disabled, DS 11 buttons (38% label) | a1 |
| Bristol buttons | Seven 40 x 64dp, glyph over number, selected `primaryContainer` with a 3dp `primary` ring | A11Y-01 needs 48dp targets | b3 |
| Body map | Block silhouette, 38 regions, tabs Front and Back; selected region takes its value's severity colour and a number badge (`surface` disc, `onSurface` number); list below names each region; two taps; brush with `primary` outline on `primaryContainer` | DS 3.4 (no small text on a severity fill), E1 (about 30 regions, two taps) | a2, b2 |
| Camera panel | Fixed dark panel `#0F0E09` (`surfaceContainerLowest` dark) in both themes; 72dp `primary` shutter; privacy line; "Retake" tonal, "Use photo" filled | DS 11, UI-10 | b7 |
| Larger windows | List and detail side by side; editors as a 560dp dialog | DS 10 | match |
| Right-to-left | Silhouette does not mirror, tabs and list do | Brief part 4 | match |
| Spoken labels | "Reorder Itch", "Bristol type 4", "Body, front: Right forearm 5, Chest 3, Left hand 8", "Remove Right forearm", "Take photo" | A11Y-03 | match |
| Motion | Dragged row steps one surface tier, no shadow; region fill cross-fades; template expands to editor; each with a reduced-motion form | DS 7, A11Y-06 | match |
| Taps | Custom illness: seven taps plus typing; region: two taps | SPEC A2 under a minute; E1 | match |

## 3. Icons and illustrations (checked)

Checked by script and by eye: each SVG is 24 x 24, one `#000000` colour, one `path` with presentation
attributes only (`fill="none"`, stroke width 2, round caps and joins), no forbidden element, at most two
decimals. Each XML has `android:width`/`height` 24dp, viewport 24, `#FF000000` stroke, literal values only,
no `autoMirrored`, `tint`, group or clip path.

**Result: all 16 XML `pathData` strings equal their SVG `d`, stroke width, cap and join. No mismatch.**
Artwork bounds (central 20 x 20) were judged from `preview.png`, not computed. `checkDrawables` has not
been run.

| Icon | Meaning | Note |
|---|---|---|
| `ic_drag_handle` | Reorder handle | Two bars. Reads as "equals" next to text; acceptable for a handle |
| `ic_restore` | Restore | Archive box with an up arrow. Close to `ic_archive`; the arrow is the difference |
| `ic_body_area`, `ic_scale`, `ic_yes_no`, `ic_count`, `ic_duration`, `ic_bristol` | Metric type | Used in the metric editor radio group and metric rows |
| `ic_bristol_1` to `ic_bristol_7` | Bristol glyphs | Abstract shapes: lumps, sausage, cloud, wave. None mirrors |
| `ic_flip` | Front and back toggle | **Not used by any frame** (the hand-off says segmented tabs replaced it). Recommend not importing it (b6) |

Preview: `icons/preview.png` shows all 16 at 24 and 48px, light and dark, default and active colour.
No icon mirrors, so no flipped variant is needed.

**Illustrations.** The four SVGs (200 x 430, 19 closed paths each, named `front_*` and `back_*`) and
four XMLs: **every path name and `pathData` string equals its SVG counterpart; no mismatch.** Fills and
strokes use tokens only: light `#EAE5DC` (`surfaceContainerHigh`) and `#7B7769` (`outline`), dark
`#2A2823` and `#969082`; stroke 1.5. No forbidden element. Left and right are the person's own: in the
front view the person's right is on the viewer's left, in the back view the person's left is on the
viewer's left, which is right. The figure is rounded rectangles only (deviation 7); the draft is
acceptable only as a placeholder. Android vector paths accept the arc commands used, but the XML was not
loaded in Compose (hand-off section 9), so `android:name` handling is untested.

## 4. Lists

### (a) Code should follow the design

| # | Item |
|---|---|
| a1 | Disabled input form: content at 38%, as Material (deviation 3). Use the design system's disabled colours, not an alpha on a group |
| a2 | The region number sits in a `surface` disc on the severity fill, never directly on it (deviation 2, DS 3.4) |
| a3 | The selection list under the silhouette is the screen-reader form: every region can be selected and given a value from the list alone (brief 3.6, A11Y-03) |
| a4 | Region ids stay stable and are stored as ids, `front_<region>` and `back_<region>` (SPEC E1). Region names in the list come from string resources (UI-03) |
| a5 | Drag handles work from the keyboard: move up, move down (brief part 4) |
| a6 | Text input kept after a failed save; "Save" disabled while the name is empty (brief 3.3) |

### (b) Owner decisions

| # | Item (Q) | Design | Recommendation |
|---|---|---|---|
| b1 | Identity shape (Q1, DS 15.2) | The editor has an accent only; `editor-shape` shows a row of four shapes in the accent: circle, square, arch, pill | Adopt a picker, since SPEC A2 gives an illness a shape and an accent must never signal alone (DS 3.6). Do not offer a circle: it is severity band 1 (DS 3.4). Offer square, arch, pill and one more. Closes DS 15.2 for illnesses; people (brief 7) decide separately |
| b2 | Region set (Q10, deviation 1): 38 regions | 19 a side, including hands and feet | Use 30 regions as SPEC says: merge each hand into its forearm and each foot into its lower leg (front 15, back 15). Hands and feet are about 22 x 30 units in a 200-unit-wide figure, so they fall below 48dp on a phone (A11Y-01). Freeze the ids before code, because they are stored. Treat the block silhouette as a placeholder and refine the drawing later without changing ids |
| b3 | Bristol buttons 40 x 64 (deviation 4); seven do not fit 328dp at 48dp, and inside a card the width is about 296dp | 40dp wide | Two rows (4 and 3) at 48dp or more, or a larger target around a 40dp visual that still passes A11Y-01. Recommend two rows |
| b4 | Archived illnesses (Q4) | Under an "Archived" heading at the end; opening one shows the read-only editor with filled "Restore" | Accept |
| b5 | Direction scope (Q6, Q7): Scale, Count, Duration have a direction; the control is hidden for the other five. Count has a unit; Duration and Body area have no settings | As drawn | Accept. SPEC A2 says "each metric has a direction"; store it as not applicable for yes/no, Bristol, body area, photo and note. Body-area severity is always on |
| b6 | `ic_flip` is unused | Delivered anyway | Do not import it. The tabs carry front and back |
| b7 | Camera panel colour (deviation 5): `#0F0E09` in both themes | As drawn | Accept; it is a stand-in for a live view, not a token use |
| b8 | New sizes: 40dp severity shape in list rows, 72dp row minimum, 72dp shutter, 48dp drag handle | As drawn | Accept; all on the 2dp grid. Add the shutter and list shape to DS 6 |
| b9 | Failed-save banner: `errorContainer` / `onErrorContainer`, `large` corners, `ic_warning`, not in DS 11 (deviation 6) | As drawn | Accept as a new component. The icon colour is on-container, so it conforms to DS 8.5 |
| b10 | List content (Q2), template preview (Q3), explanatory line on metric edits (Q5), Yes/no and Duration chips (Q8), Bristol glyph plus number (Q9), desktop file picker (Q11), privacy line (Q12), 560dp editor dialog (Q13), no confirm on discarding a photo (Q14), tonal "Add illness" (Q15) | As described in the hand-off | Accept all. Q12 line: "Kept inside Flaremap. Not added to your gallery." makes no backup claim, so it is true on iOS and Android |
| b11 | Bristol shows no words, only "Type 4" to a screen reader | Glyph and number | Ask whether a one-word help line (for example "Normal") is wanted. SPEC does not say |

### (c) New components and icons

| # | Item | Proposed owner |
|---|---|---|
| c1 | Illness list card, accent chips, metric row with drag handle, illness and metric editors | The illness-profiles feature commits (A2) |
| c2 | The eight metric inputs: yes/no chips, count stepper, duration chips, Bristol, note area; scale reuses the check-in severity input | One metric-inputs commit, before check-in uses them |
| c3 | Body-map input and the silhouette resources, region list | The body-area commit (E1 region input); its resources with it |
| c4 | Photo capture screen | The photo-capture commit (E7) |
| c5 | Error banner | A design-system commit with the first screen that uses it |
| c6 | 15 icons (all but `ic_flip`) and 4 illustrations | One icon commit: add the XML to `composeResources/drawable/`, add `AppIcons` entries, run `checkDrawables` (UI-04) |

## 5. Questions

The designer answered every brief question (hand-off section 5). Open or new:

- **N1.** Duration "Other" picker is not drawn. It needs a frame or the owner's go-ahead to follow the
  foundation time picker.
- **N2.** No Illnesses list or editor frame at 200%, and no editor in right-to-left. They are in the brief's
  acceptance list; ask for them or accept the inputs-only coverage.
- **N3.** Frame exports (PNG or PDF) are owed.
- **N4.** Template metric lists in the frames (for example "Itch" for eczema) are sample data; SPEC says
  templates ship as data files, so the real lists need an owner source.

Invented, not in SPEC: the four identity shapes, the 38-region list, the Bristol glyph art, the privacy
line, the "Required" label and the "In charts" wording. Each is a proposal above.

## 6. Not verified

- No frame was rendered. The hand-off says the designer did not open them either.
- The Arabic is a machine draft.
- Silhouette XML and `android:name` were not loaded in Compose or Android Studio.
- Icon bounds (central 20 x 20) were not computed.
- Dark frames were checked by token scan only.

## 7. Owner decisions (2026-11-30)

The owner took every recommendation on 2026-11-30 ("go with your recommendations on the design
decisions"). IDs are written `04-bN` in the project documents. Outcomes:

- b1: a shape picker beside the accent, with no circle: square, arch, pill and a fourth to be
  drawn. DS 5.3 and DS 15.2 (closed); SPEC A2. People follow the same rule (07-b8).
- b2: 30 regions, 15 a side: each hand merged into its forearm, each foot into its lower leg; ids
  frozen before code; the silhouette is a placeholder. SPEC E1.
- b3: Bristol in two rows of four and three, 48dp or more. DS 11 (Bristol input) and SPEC A2.
- b4: archived illnesses under "Archived", read-only editor with "Restore", as drawn.
- b5: direction for scale, count and duration only, stored as not applicable for the rest; count has
  a unit; body-area severity always on. SPEC A2.
- b6: `ic_flip` is not imported. DS 8.6.
- b7: the camera panel's fixed `#0F0E09`, now a theme-independent token shared with the photo viewer
  (13-b12). DS 3.1.
- b8: 40dp list shape, 72dp list-card minimum, 72dp shutter, 48dp drag handle. DS 3.4 and DS 6.
- b9: the failed-save banner is a new component. DS 11.
- b10: Q2, Q3, Q5, Q8 to Q15 accepted as answered in the hand-off, including the privacy line
  "Kept inside Flaremap. Not added to your gallery."

Still open for the owner:

- b11: whether Bristol gets a one-word help line (for example "Normal"); SPEC is silent.
- N4: the real template metric lists need an owner source. N1 and N2 are design follow-ups.

Design follow-ups (`docs/designs/FOLLOW-UPS.md`): the fourth identity shape (F11), the Duration
"Other" input (F7), the Illnesses list and editor at 200% and the editor in right-to-left (F13),
exports (F14). Icon: `ic_flip` not imported.
