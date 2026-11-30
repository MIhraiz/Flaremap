# Flaremap illness profiles: hand-off (brief 4 of 17)

Date: 2026-11-30. Frames are on the "04 Illness profiles" page of the design canvas and, as static
HTML, in `frames/`. Sample data only. Built on briefs 1 to 3.

## 0. Summary

- Drawn: the Illnesses list, add illness (templates), the illness editor, the metric editor, the
  eight metric inputs, the body-area input and photo capture.
- New assets: 16 icons in `icons/` (SVG and XML) and the body silhouette in `illustrations/`
  (front and back, light and dark, SVG and XML).
- The metric inputs in section 3 are the components that briefs 6, 7 and 11 reuse.
- Everything in section 5 is a proposal until the owner answers it.

## 1. Frames

| Sheet (`frames/<name>.html`) | Frames on it |
|---|---|
| `illness-phone-light`, `-dark` | `illnesses-loading`, `-empty`, `-error`, `-content`, `-archived`; `template-content`, `-loading`, `-error`; `editor-template`, `-blank`, `-editing`, `-saving`, `-failed`, `-archived`, `-confirm`, `-shape`; `metric-new`, `-editing`, `-failed`; `photo-permission`, `-unavailable`, `-capturing`, `-preview`, `-saving`, `-failed` |
| `illness-inputs-light`, `-dark` | Every metric input in empty, filled and disabled; the body-area input with nothing selected, one region, several, and a brush in progress |
| `illness-wide-light` | `illnesses-content-light-expanded` (list and a detail placeholder), `editor-editing-light-medium` (editor as a dialog), `bodymap-several-light-wide` |
| `illness-rtl-200-light` | `illnesses-content-light-rtl`, `inputs-filled-light-rtl`, `bodymap-several-light-rtl`, `inputs-filled-light-200` |

## 2. Screens

| Screen | Spec |
|---|---|
| Illnesses list | One 72dp-minimum card per illness (`surfaceContainer`, `extraLarge` corners): a 40dp severity shape in the illness accent, name in `titleMedium`, "Today" or "No entry yet", today's value in `titleLarge` (or "–"), `ic_forward`. "Add illness" is tonal with `ic_add`. Archived illnesses sit under an "Archived" heading with `ic_archive` |
| Add illness | Full screen with `ic_close`. One list row per template (Eczema, IBS, Migraine, Asthma, Acne) with its metric names as supporting text, then "Blank". A tap opens the editor prefilled |
| Illness editor | `ic_close`, title, then: name field; seven accent chips, each a colour dot with its name; "Metrics" list; "Add metric" (tonal); "Archive illness" (tonal, only when editing). "Save" is a filled button in a bottom bar, disabled while the name is empty |
| Metric row | `ic_drag_handle` (48dp button), name in `titleMedium`, type icon and "Scale 0 to 10 · lower is better" in `bodyMedium`, and a "Required" switch |
| Metric editor | `ic_back`, name field, the eight types as a two-column radio group (icon, name, check on the selected one), type settings, "In charts" segmented tabs (Lower is better, Higher is better), "Required in check-in" switch, "Save" in the bottom bar |
| Photo capture | Camera view in a rounded panel, a 72dp `primary` shutter, the privacy line, then "Retake" (tonal) and "Use photo" (filled) |

States: saving shows a disabled button with the reduced progress indicator and "Saving". A failed
save shows an `errorContainer` banner with `ic_warning` and keeps every field. An archived illness
is read-only with a filled "Restore".

## 3. Metric inputs (components)

| Type | Input | Notes |
|---|---|---|
| Scale 0 to 10 | The foundation severity input | Unchanged |
| Yes / no | Two chips, "Yes" and "No" | The selected chip has a check |
| Count | `ic_remove`, the number in `headlineMedium` with its unit beneath, `ic_add` | Minus is disabled at 0 and when empty |
| Duration | Chips: 15 min, 30 min, 1 h, 2 h, Other | "Other" opens an hours and minutes picker (not drawn) |
| Bristol | Seven 40 x 64 buttons, each a glyph (`ic_bristol_1` to `7`) over its number | Selected: `primaryContainer` and a 3dp `primary` ring |
| Body area | Front and Back segmented tabs, the silhouette, then the selection list | See section 4 |
| Photo | Opens photo capture | |
| Note | A three-line text area | |

Each input sits on `surfaceContainerLow` with controls in `surfaceContainerHigh`, as in a sheet.

## 4. Body-area input

- 38 regions, 19 a side: head, neck, chest (upper back), abdomen (lower back), pelvis (buttocks),
  and left and right shoulder, upper arm, forearm, hand, thigh, lower leg, foot. Ids are
  `front_<region>` and `back_<region>`, for example `front_right_forearm`, `back_upper_back`.
  "Left" and "right" are the person's own.
- The illustration files keep one closed path per region, named by its id (`id` in the SVG,
  `android:name` in the XML). Neutral fill `surfaceContainerHigh`, 1.5 outline in `outline`.
- A selected region takes its value's severity colour and a number badge (`surface` disc,
  `onSurface` number) so no small text sits on a severity fill. The list under the figure names
  each region with its value and a remove button. That list alone is the screen-reader form.
- Two taps: tap a region, then a band button in the strip that opens under its row. A second tap
  on the same band gives the upper value, as in the severity input.
- Brush: regions under the finger get a `primary` outline on `primaryContainer`; on release the
  same strip sets one value for all of them.
- The figure never mirrors. The tabs and the list do.

## 5. Questions and proposals (brief part 9)

1. **Identity shape.** The editor is drawn with an accent only. `editor-shape` shows the option:
   a row of four shapes (circle, square, arch, pill) in the accent colour.
2. **List content.** Each illness shows today's value, or "–" and "No entry yet".
3. **Template preview.** The template row lists its metrics. Choosing one opens the editor, which
   is where metrics are confirmed.
4. **Archived illnesses.** They sit under "Archived" at the end of the list. Opening one shows the
   read-only editor with "Restore".
5. **Removing or editing a metric.** One line under the changed setting, only when old entries read
   differently, for example "Earlier entries keep the unit they were logged with."
6. **Direction.** Scale, Count and Duration have one. Yes / no, Bristol, Body area, Photo and Note
   do not, and the "In charts" control is hidden for them.
7. **Type settings.** Count: a unit. Duration: none beyond the chips. Body area: none.
8. **Yes / no and duration.** Chips for both.
9. **Bristol.** A glyph with its number, never a glyph alone.
10. **Region set.** The 38 regions in section 4, a draft for the owner to approve. The brief says
    "about 30"; hands and feet could merge into forearm and lower leg to reach 30.
11. **Camera on desktop.** "Choose a file".
12. **Privacy copy.** "Kept inside Flaremap. Not added to your gallery." It makes no claim about
    backups, so it holds on both platforms.
13. **Editors on larger windows.** A 560dp dialog.
14. **Discarding an unsaved photo.** No confirmation: "Retake" replaces it.
15. **Primary action.** "Add illness" is tonal on the destination, as proposed.

## 6. Icons and illustration

| File | Meaning |
|---|---|
| `ic_drag_handle` | Reorder handle |
| `ic_restore` | Restore an archived illness |
| `ic_body_area`, `ic_scale`, `ic_yes_no`, `ic_count`, `ic_duration`, `ic_bristol` | Metric types |
| `ic_flip` | Front and back toggle. Drawn, but the frames use segmented tabs instead (brief part 7) |
| `ic_bristol_1` to `ic_bristol_7` | Bristol type glyphs |
| `body_silhouette_front_light`, `_front_dark`, `_back_light`, `_back_dark` | 200 x 430, 19 named regions each |

None mirrors. The 16 icons pass the DS 8 script checks from brief 1. The silhouettes use two
colours and a 1.5 stroke, as illustrations may. Nothing was loaded in Android Studio or Compose.

## 7. Deviations

| # | Where | This design | Reason |
|---|---|---|---|
| 1 | Region count | 38, not "about 30" | Question 10 |
| 2 | Region number | In a badge on the region, not on the fill | DS 3.4: no small text on a severity fill |
| 3 | Disabled severity input | The whole input at 38% opacity | No disabled form in the foundation |
| 4 | Bristol buttons | 40 x 64 | Seven must fit 328dp; the target is 40dp wide, under 48 |
| 5 | Camera panel | A fixed dark panel `#0F0E09` in both themes | It stands in for a live camera view |
| 6 | Error banner | `errorContainer` / `onErrorContainer`, `large` corners | A failed action; not in DS 11 |
| 7 | Silhouette | A plain block figure | Neutral and not clinical; a draft for an illustrator to refine |

Deviation 4 fails the 48dp target rule. Options: two rows (4 and 3), or a horizontal scroll.

## 8. Spoken labels, motion, taps

| Control | Spoken label |
|---|---|
| `ic_drag_handle` | "Reorder Itch"; on desktop, Move up and Move down from the keyboard |
| Metric switch | "Itch required in check-in" |
| Count steppers | One fewer; One more |
| Bristol button | "Bristol type 4" |
| Silhouette | "Body, front: Right forearm 5, Chest 3, Left hand 8" |
| Region remove | "Remove Right forearm" |
| Shutter | Take photo |

| Moment | Motion | Reduced motion |
|---|---|---|
| Reorder | The dragged row steps one surface tier up, with no shadow; the others make room on the default spatial spring | Rows swap with a cross-fade |
| Region selection | The region's fill cross-fades to its severity colour | Instant fill |
| Template to editor | The row expands into the editor | Cross-fade |

Creating a custom illness: name, accent, "Add metric", name, type, "Save", "Save" is seven taps
plus typing, well under a minute. A body region is logged in two taps.

## 9. Not verified

- The artboards were published without being opened or rendered.
- The Arabic is a machine draft.
- The silhouette XML files were not loaded in Compose; path names (`android:name`) are untested there.
