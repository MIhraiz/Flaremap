# Meals design: review against the brief and the design system

- Date: 2026-11-30.
- Design: brief 8, `docs/designs/briefs/2026-11-29-meals.md`, answered by `HANDOFF.md` in this folder
  (dated 2026-11-30; "brief 8 of 17").
- Compared against: `DESIGN_SYSTEM.md` revision 3 (DS), `SPEC.md` (B2, B4, C1), `standards.md` (UI-*,
  A11Y-*), the foundation review. The brief said Inter and 4dp; DS revision 3 says Atkinson
  Hyperlegible Next and 2dp. The frames use Atkinson Hyperlegible Next and the 6dp step. Those two
  are not deviations.
- Status: report only. No code has changed. Every (b) item needs the owner before code follows it
  (PROC-01, UI-13).

Classification, as in `docs/designs/foundation/REVIEW.md`:

- **(a)** The design agrees with DS, the brief and the standards, and the code or a frame detail must
  follow them.
- **(b)** The design departs from DS, SPEC or the standards, or depends on an open question. The owner
  decides; each has a recommendation.
- **(c)** A new component or icon, with the commit or feature that should own it.

Question numbers are the hand-off's section 3 ("Q1" to "Q10"), which equal brief part 9.

## 1. What the design pack holds

The pack is `08-meals/results`: 13 files. The results zip holds the same 13 files, byte for byte.

| Kind | Delivered | Copied here |
|---|---|---|
| Hand-off | `HANDOFF.md` (screens, answers Q1 to Q10, 4 deviations, spoken labels, motion) | Yes, unchanged |
| Frames | 3 static HTML sheets in `frames/` (below). No PNG or PDF export | No (HTML artboards only listed) |
| Icon masters | 4 SVG: `ic_favorite`, `ic_eating_out`, `ic_tag`, `ic_usual_meal` | Yes, `icons/svg/` |
| Vector drawables | 4 XML, same names | Yes, `icons/xml/` (kept here for the icon commit; nothing goes into `core/` from this review) |
| Preview sheet | `icons/preview.png`: 24 and 48px, light and dark, default and active colour | Yes |
| Archive | `08-meals-results.zip` | No |

HTML artboards found:

- `meals-phone-light.html` and `meals-phone-dark.html`: 19 frames each, with identical text and
  structure in both themes: `meal-content`, `meal-first`, `meal-filled`, `meal-saving`,
  `meal-failed`, `meal-loading`, `meal-error`, `meal-content-full`, `usual-saved`, `usual-removed`,
  `photo-attached`, `photo-unavailable`, `tags-content`, `tags-empty`, `tags-error`, `tags-confirm`,
  `tags-rename`, `dietcard-content`, `dietcard-empty`.
- `meals-wide-rtl-200-light.html`: `meal-filled-light-medium`, `meal-content-light-rtl`,
  `meal-content-light-200`.

No file has a script, an event handler, an iframe, an image, an `@import` or a `url()`. Each has one
`<link>` to Google Fonts (the phone sheets Bricolage Grotesque, Atkinson Hyperlegible Next and
Atkinson Hyperlegible Mono; the wide sheet also Alexandria and IBM Plex Sans Arabic). Nothing was
opened in a browser. This review read the inline styles and text by script.

### Delivered against the brief's deliverables

| Brief item | Status |
|---|---|
| Every screen and state in part 3, phone, light and dark | Complete: log meal (content, first use, saving, failed, loading, error), tags (content, empty, error, confirm, rename), usual meal saved and removed, photo attached and unavailable, Diet snapshot card (content, empty) |
| Medium, expanded, large frames | Medium dialog only (`meal-filled-light-medium`). Expanded is "the check-in's supporting pane" (deviation 4), not drawn. No desktop frame. See c-note below |
| Right-to-left | Log meal sheet only. Not drawn: tags screen, tag dialogs, Diet snapshot card |
| 200% font | Log meal sheet only. Not drawn: tags screen, Diet snapshot card. The frame scales part of its text (section 6) |
| Interaction notes and tap count | Captions on `meal-content` ("tap 1 opened this sheet") and `usual-saved` ("tap 2 on Porridge logs it"); `HANDOFF.md` section 5. The control that is tap 1 is not shown (b1) |
| Icons, SVG and XML, preview | Delivered for all 4. The brief's reused icons `ic_time` and `ic_repeat` come from brief 6 (c3) |
| Deviation list, question list, spoken labels | Delivered. Spoken labels cover the usual-meal pill, tag chip, tag row buttons and photo remove only; the counters are "as in brief 5" |

## 2. Comparison

### 2.1 Tokens

A script scan of all three sheets:

- **Colours.** Every colour is a DS value except four derived tints. Three are the disabled "Saving"
  button: container `#E0DBD2` and label `#A49F98` in light, `#2F2C28` and `#69655E` in dark. The
  fourth is the tag-count badge `#DEDBD4` (light) and `#2E2C27` (dark). Compositing `onSurface` over
  the parent surface gives about 10% for the disabled container and about 38% for its label, and
  about 12% for the badge. DS says 12% for disabled (foundation b6). See a1 and a6.
- **Type.** Sizes 11, 12, 14, 16, 22, 24, 28, 32 and 44 only, all DS roles. Bricolage Grotesque for
  numbers and titles, Atkinson Hyperlegible Next for the rest. No letter spacing on app text; the one
  tracked label is the artboard's own eyebrow. The RTL frame uses IBM Plex Sans Arabic and Alexandria.
- **Shape.** Radii are DS values (8, 12, 16, 20, 28, 32, `full`), plus 4dp on text fields and 2dp on
  the drag handle, as in the foundation review.
- **Spacing.** 4, 6, 8, 12, 16, 24, 32, 48. Also a 2dp value (six uses) that is not a token, and
  112 and 120dp bottom padding, which is the clearance under the floating pill (DS 9.1).
- **Elevation.** The only shadows are on the navigation pill and the quick-log button (level 3), as
  DS 6 allows. The sheet, dialogs and snackbar have none.
- **Icons.** All `data-icon` references are named components. Tints are `onSurface`,
  `onSurfaceVariant`, `onPrimaryContainer` (selected chips and the active tab), `onPrimary` (filled
  buttons) and `onErrorContainer` (the failed-save banner, a component accepted in 04 b9). No
  exception to DS 8.5.
- **Touch targets.** Buttons are 48 or more, except 117 chips drawn 32 high (a3), the 40 x 48
  counter steps (a2) and the 40dp "Undo" (the owner's exception).
- **Fixed heights.** No fixed height on any text container. The only fixed heights are avatars, the
  top bar, the ring and the artboard wrappers.

### 2.2 Screens

| Part | Design | Reference | Class |
|---|---|---|---|
| Log meal sheet | `surfaceContainerLow`, 32dp top corners, handle, pinned 56dp "Save" | Brief 3.1, DS 11 | match |
| Order | Usual meals; New meal (name, ingredients, portion, chips Now, Eating out, Photo); Who ate; Drinks; Save as usual, Favorite | Brief 3.1, SPEC B2 | match |
| Usual-meal item | 48dp pill with `ic_favorite`, `ic_usual_meal` or `ic_repeat`; one tap logs at once and shows "Logged Porridge" with Undo | Brief 3.1, Q9, SPEC B2 | b2, b7, c2 |
| Tag chips | Wrap; unselected `surface`/`surfaceContainerHigh`, selected `primaryContainer` with `ic_check`; "Add tag" chip | Brief 7, DS 11 | match |
| Portion | Segmented tabs S, M, L, selected with `ic_check` | DS 11 | match |
| Drinks | Counter chips from brief 5 | Brief 5 | a2 |
| Photo | 72dp thumbnail, "Photo attached", "Kept inside Flaremap.", `ic_close` remove; without a camera "Choose a photo file" | Brief 3.4, SPEC B2 | b9 |
| Tag list | `ic_back`, filter field, row with `ic_tag`, name, "12 meals" or "Not used yet", rename and remove buttons, tonal "Add tag" | Brief 3.2 | b4, b5 |
| Remove tag | Dialog "Remove Dairy?", "12 meals use it. They keep their other tags.", "Remove" in `error` | Brief 3.2, UI-11 | b4 |
| Diet snapshot | 2 x 1 card: "Meals today", "3 meals · 5 drinks" in `titleLarge`, latest meal, tag chips with counts; empty: dashed shape and tonal "Log meal" | Brief 3.5, SPEC C1 | b6, c2 |
| States | Loading uses the shared indicator; error "Couldn't load your meals" with `ic_warning` and `ic_retry`; failed save keeps input, banner "Couldn't save. The meal is still here." | DS 11, UI-06, UI-12 | match; copy is sample (foundation N7) |
| Copy | No guilt or loss wording anywhere | UI-14 | match |

## 3. The lists

### (a) Follow the design system, standards or brief

| # | Item |
|---|---|
| a1 | The disabled "Save" container is drawn at about 10% of `onSurface`. DS 11 says 12% (foundation b6, answered). Build it at 12% and 38% for the label. |
| a2 | The drink counters are the brief 5 chips. Their step buttons are 40 x 48 and fail A11Y-01. That is 05 b3; follow its answer here. |
| a3 | Chips are drawn 32 high with no larger hit area. DS 6 requires a 48 x 48 target, so the code gives each chip a 48dp touch area (A11Y-01). |
| a4 | Text in the Arabic frame is partly English: the counters' spoken labels ("One less الماء"), the portion letters S, M, L and the Today background. All strings come from resources (UI-03), with the portion letters localised. |
| a5 | Section 2.1 spacing: the 2dp value is not a token; use a token or the 4dp step. |
| a6 | The tag-count badge is `onSurface` at 12% on the chip's `surface`. This is foundation deviation 21; give it one token, not a raw value. |
| a7 | Selected chips and tabs show `ic_check` at 18dp, and "Eating out" shows it when on. This matches DS 11. |
| a8 | `ic_time` and `ic_repeat` are used on the pills and chips. They come from brief 6 and are not in DS 8.6 (c3). |

### (b) Needs the owner

| # | Item | Design | Recommendation |
|---|---|---|---|
| b1 | Entry points (Q1) | The Diet snapshot card on Today, and a "Meal" choice from the quick-log button. The second needs the FAB menu (DS 9.2 option 3, DS 15.6). SPEC says quick log opens the check-in (B1). The walk-through does not show what tap 1 is | P1: the Diet card (and its empty "Log meal") only. Revisit the "Meal" choice when the FAB menu is decided. The 03 review (b11) recommends not shipping it |
| b2 | Usual meal logs at once with Undo (Q9) | One tap saves, then a snackbar offers Undo; two taps in all. Not drawn: what is saved (time, portion, tags) | Accept. Save the saved meal's name, tags and portion, time now, for the active person; Undo stays until used or dismissed (UI-11) |
| b3 | Several people (Q10) | "Who ate" chips, the active person preselected; the meal is saved once per selected person | Accept. One record per person, each editable alone. Say so in the plan |
| b4 | Removing a used tag (Q6), renaming (Q5) | Removing keeps the meals' other tags and says how many meals use the tag; rename applies to past meals | Accept; it matches SPEC "tag edits propagate to history". Add the missing case: renaming to a name that exists (n1) |
| b5 | Tag list and search (Q5) | A filter field over the list; ten of the starter tags are drawn (deviation 3) | Accept. Starter set content is content, not layout |
| b6 | Diet snapshot card (Q7) | Counts, latest meal, tag chips with counts. The chips are buttons in the markup but no action is drawn | Accept the content. Make the chips non-interactive labels, so there is one tap target on the card |
| b7 | Usual-meal pill is 48dp high (deviation 2) | DS 11 gives chips 32dp | Accept 48; add a "usual-meal item" row to DS 11, with the counter chip (05 b4) |
| b8 | `ic_favorite` is a bookmark (deviation 1) | Stars belong to severity | Accept |
| b9 | Photo states (brief 3.4) | "Kept inside Flaremap." and a file picker where no camera exists | Accept. The picker row is the "not available" form the brief asks for |
| b10 | Sheet on phone, 560dp dialog on medium, supporting pane from expanded (Q8) | Matches DS 10 | Accept |
| b11 | Meal name optional; a meal with no name is listed by its tags (Q2); backfill is the check-in's 30 days (Q3); drinks and trackers are one record (Q4, 05 b6) | As drawn or stated | Accept all four |

### (c) New components and icons

| # | Item | Proposed owner |
|---|---|---|
| c1 | `ic_favorite`, `ic_eating_out`, `ic_tag`, `ic_usual_meal`. Each is one path, 24 x 24, `#000000`, round caps and joins, inside the central 20 x 20. XML equals SVG for all four. Three would be better checked: `ic_tag` ends with a 0.01dp dot, as `ic_bedtime` and `ic_skip` do (see 6) | One icon commit, as foundation c8; run `checkDrawables` (UI-04) |
| c2 | Usual-meal item (48dp pill); tag chip row and "Add tag" chip; ingredient-tag list row with rename and remove buttons; rename and remove dialogs; photo attachment row (72dp thumbnail); "Who ate" chip group; Diet snapshot card (2 x 1) with the count badge | The meals commit (B2). The card is placed by the Today commit (12), as the brief says |
| c3 | Dependencies, not copied: `ic_time` and `ic_repeat` (brief 6, check-in review c5), the counter chips (brief 5), photo capture (brief 4), the date and time pickers (brief 3) | Their own lanes |

## 4. Questions: the design's answers and new questions

| Brief Q | Design's answer | Class |
|---|---|---|
| Q1 entry points | Diet card, and "Meal" in the quick-log menu | b1 |
| Q2 meal name | Optional; listed by tags if none | b11 |
| Q3 backfill | 30 days, the check-in's picker | b11 |
| Q4 drinks | One record with the trackers | b11 |
| Q5 tag search | A filter field | b5 |
| Q6 removing a used tag | Removed from those meals; count shown | b4 |
| Q7 Diet card | Section 2.2 | b6 |
| Q8 sheet or screen | Sheet, dialog, pane | b10 |
| Q9 tapping a usual or recent meal | Logs at once with Undo | b2 |
| Q10 several people | "Who ate" chips; saved once per person | b3 |

New questions:

- **n1.** Renaming a tag to a name that already exists: merge, or refuse?
- **n2.** What does the "Now" chip open (the check-in's date and time picker)? Not drawn here.
- **n3.** Is a "recent" meal (`ic_repeat`) the last N distinct meals? The list length is not stated.
- **n4.** Does the usual-meal one-tap use "Who ate", or only the active person?

## 5. Invented beyond SPEC

Nothing contradicts SPEC. Beyond it:

- The Undo snackbar after a one-tap log (b2).
- Tag usage counts ("12 meals") and "Not used yet" in the tag list.
- "Kept inside Flaremap." as photo copy.
- The count badge on Diet-card tag chips.

## 6. Not verified

- **No frame was rendered.** The hand-off says the artboards were published without being opened.
  Clipping, overlap and order in the RTL and 200% frames are not confirmed.
- **The 200% frame is partly scaled.** In `meal-content-light-200`, "Portion" and "Usual meals" go
  from 14 to 28sp and the values from 24 to 48sp, but "Ingredients" stays at 16/24, and the Today
  background behind the sheet stays at 100%. The frame is 1100dp high. Ask for a real 200% render
  (see also 05 b9).
- **Icons.** Read by eye and by script (viewBox, one colour, path only, two decimals, central 20 x 20
  by path points, XML path data equal to SVG). `checkDrawables` and Android Studio were not run. A
  0.01dp line as a dot (`ic_tag`) is a known risk for converters.
- **Arabic** is a machine draft.
- **Touch targets** of chips cannot be shown in static HTML (a3).
- No PNG or PDF export of the frames exists; those are still owed.

## 7. Owner decisions (2026-11-30)

The owner took every recommendation on 2026-11-30 ("go with your recommendations on the design
decisions"), including every "accept as proposed" item. Outcomes:

- 08-b1: in P1 meals are logged from the Diet card (and its empty "Log meal") only; a "Meal" choice
  on the quick-log button is revisited when the FAB menu is decided. SPEC B2, DS 9.2.
- 08-b2: a usual meal logs at once with Undo: its name, tags and portion, time now, for the active
  person; Undo stays until used or dismissed (UI-11). SPEC B2.
- 08-b3: one record per selected person, each editable alone. SPEC B2.
- 08-b4: removing or renaming a used tag changes past meals, with the count shown.
- 08-b5: a filter field over the tag list.
- 08-b6: the Diet card's tag chips are non-interactive labels.
- 08-b7: the 48dp usual-meal item. DS 11.
- 08-b8: `ic_favorite` is a bookmark.
- 08-b9: the photo states and the file-picker fallback.
- 08-b10: sheet, 560dp dialog, supporting pane.
- 08-b11: optional name, the 30-day backfill, drinks and trackers one record (with 05-b6). SPEC B2.

Still open: none of the (b) items. The section 4 questions n1 to n3 (renaming to an existing tag,
what "Now" opens, the length of "recent") remain open; n4 is answered by b2 (the active person).

Design follow-ups (`docs/designs/FOLLOW-UPS.md`): the tags screen and Diet card at 200% and in
right-to-left (F13), exports (F14).
