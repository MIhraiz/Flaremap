# Illness detail design: review

- Date: 2026-11-30.
- Design: brief 13, `docs/designs/briefs/2026-11-29-illness-detail.md`, answered by `HANDOFF.md` in this
  folder (dated 2026-11-30).
- Compared against: `DESIGN_SYSTEM.md` revision 3, `SPEC.md` (C2, D8, E7, B4, D1), `standards.md`
  (UI-*, A11Y-*) and `docs/designs/foundation/REVIEW.md` with its owner answers. There is no code for
  this screen yet, so "(a)" here means "consistent with the design system, the code follows".
- Status: report only. Nothing in the code or the design documents has changed. Every (b) item needs
  the owner (PROC-01, UI-13). Item IDs are `13-bN`; the combined file `docs/designs/REVIEWS-13-17.md`
  repeats them with a recommendation.

Classification, as in the foundation review:

- **(a)** The design agrees with DS, SPEC and standards (or the owner's foundation answers). The code follows it.
- **(b)** The design departs from DS, the brief or SPEC, or depends on an open question. The owner decides.
- **(c)** A new component or icon, with the commit or feature that should own it.

The frames already use Atkinson Hyperlegible Next, the 2dp grid and the 6dp step (the briefs the designer
saw said Inter and 4dp). Those differences are expected and are not deviations.

## 1. What the design pack holds

Folder `13-illness-detail/results`: `HANDOFF.md`, 3 HTML sheets in `frames/`, `icons/` (4 SVG, 4 XML,
`preview.png`) and a zip (not copied).

| Brief deliverable | Delivered | Missing or partial |
|---|---|---|
| Phone frames, light and dark, every state in part 3 | Timeline: content, loading, empty, error. Header with and without a baseline. Patterns: content, weekly, loading, not enough data. Treatments: content. Photos: content, empty, loading, error. Photo full screen, photo delete dialog, good-day sheet. Same set in both themes | Timeline **refreshing** (part 3.2 lists it). Treatments loading, empty and error (UI-06). The go-to-date picker (belongs to the app shell) |
| Tablet and desktop, primary state | `timeline-content-light-expanded`: list and detail side by side at 1024 x 768 | 1440 x 900 (docked rail). 720 x 1024 needs none: DS 10 keeps one pane on medium |
| Right-to-left with draft Arabic | `patterns-content-light-rtl` | Only the header, range chips and tabs are Arabic. The overlay chips, heatmap, bar cards and summaries are still English. Charts run left to right only (hand-off deviation 5). The brief asked for both directions |
| 200% font, phone | `timeline-content-light-200` | Only partly scaled. The title, "Now", "Usual 4" and the tabs are doubled (48, 24, 24sp). The timeline rows stay at 16, 14 and 22sp and the 56sp value stays at 56sp, so the frame does not prove that the rows reflow |
| Interaction notes | `HANDOFF.md` section 6 (tab and range cross-fade, reduced motion) | None needed: no flow has a tap limit |
| Frame export | None. The frames are static HTML only (see X1 in `REVIEWS-13-17.md`) | PNG or PDF exports are owed, as for the foundation |
| `icons/` for part 6 | `ic_baseline`, `ic_good_day`, `ic_heatmap`, `ic_timeline` (SVG, XML, preview) | See section 4: `ic_timeline` is used by no frame in any area |
| Deviation list, question list, spoken labels | All present (`HANDOFF.md` sections 3 to 5) | Several deviations are missing from the list (section 3) |

HTML check (all 3 sheets read by script, not opened): no `<script>`, no event handlers, no images, no
iframes. The only external URL is the Google Fonts stylesheet (Bricolage Grotesque, Atkinson Hyperlegible
Next and Mono; the right-to-left sheet adds Alexandria and IBM Plex Sans Arabic). Atkinson Hyperlegible
Mono is used only for the frame captions, not for app text. Every colour in the frames is a DS token. The
dark sheet is the light sheet with the dark tokens (same frames, same text).

Artboards found: `detail-phone-light.html`, `detail-phone-dark.html`, `detail-wide-rtl-200-light.html`.

## 2. Frame by frame

- **Top bar:** `ic_back`, a 16dp dot in the illness accent, the name in `headlineSmall`, `ic_calendar`
  and `ic_more`, 48dp targets.
- **Status:** a 112dp severity shape (fill = the value's severity colour), the number in `displayLarge`,
  "Now", "+2 vs usual" with `ic_baseline` at 20dp, "Usual 4". Without a baseline: "No usual level yet".
- **Range chips** 7, 30, 90, All, Custom (the selected one has `ic_check`). **Tabs:** four connected
  segments, 48dp, `ic_check` on the selected one.
- **Timeline:** day headings in `titleSmall`, rows for check-in, treatment, meal, sleep, a flare band in
  `secondaryContainer`, and a dashed neutral line for a gap ("26 and 27 Nov · no entries").
- **Patterns:** overlay chips (Short sleep, Stress, Dairy, Treatment start), a month heatmap of 40dp
  cells, a weekday bar card, a time-of-day bar card, each with one summary line.
- **Photos:** a three-column grid of 104dp tiles with dates; the viewer has a fixed dark ground.
- **Good day:** a sheet with the severity input, a "None" chip and a filled "Save" (56dp).
- **Buttons:** "Check in", "Try again", "Add photo" and "Add treatment" are tonal; "Save" in the sheet is
  the one filled button; "Delete" in the photo dialog is `error` / `onError` with a text "Cancel". This
  follows UI-10 and UI-11.

## 3. Comparison

### (a) The design agrees; the code follows it

| # | What | Rule |
|---|---|---|
| a1 | Five-phase screen through `ScreenStateLayout`: loading, empty ("No entries in range", tonal "Check in"), error ("Couldn't load the timeline", "Try again"), content, refreshing | UI-06 |
| a2 | The empty-state placeholder is a 96dp dashed square. The frames draw it in `outline`; DS 11 (the owner's foundation answer b10) says `outlineVariant`. Use `outlineVariant` | DS 11 |
| a3 | The delta sign: "+2 vs usual", "-1 vs usual". Use the locale formatter, a real minus sign (U+2212) and a bidirectional isolate so it stays in place in Arabic. No colour and no "better" or "worse" wording (UI-14) | UI-03, DS 4.2 |
| a4 | Heatmap cells follow DS 3.4: `small` corners, severity fill, 1.5dp stroke where the fill is under 3:1, 1.5dp dashed `outlineVariant` empty cell. The overlay marker is an 8dp dot, with a legend line | DS 3.4, 11 |
| a5 | Every chart and heatmap has a one-line summary, which is also its spoken text. Spoken labels are in `HANDOFF.md` section 5. The frames' `aria-label` on the status shape reads "Severity 6 of 10", the hand-off text "Itch now 6 of 10, 2 above usual": use the hand-off text | A11Y-03 |
| a6 | Selected range chip and selected tab carry `ic_check`, so selection is not colour alone. The 32dp range chips need a 48dp target in code | A11Y-01, 04 |
| a7 | Day gaps are a neutral separator, not "missed" wording | SPEC H3, UI-14 |
| a8 | The Photos tab shows only if the illness has a photo metric; the delete dialog asks first with the `error` roles | SPEC C2, E7; UI-11 |
| a9 | Treatment, sleep and meal rows reuse the other briefs' rows. The treatment row uses `ic_cream`, which brief 10 owns and this pack does not hold (section 4) | |

### (b) Owner decisions

Numbers are `13-bN`. The designer's own question numbers are brief part 9 ("brief Q1") and hand-off section 3.

| # | Item | Design | Recommendation |
|---|---|---|---|
| 13-b1 | **Tabs without icons.** The brief gave Timeline and Patterns the icons `ic_timeline` and `ic_heatmap`. The frames draw text-only tabs | Text only, `ic_check` when selected | Keep text-only. Do not import `ic_timeline` (no frame uses it). `ic_heatmap` is used by the Insights weekday card (brief 14), so it comes with that screen |
| 13-b2 | **New sizes** not on the deviation list: 112dp status shape, 40dp severity shape in timeline rows, `ic_baseline` at 20dp, 16dp accent dot, 8dp overlay dot. The heatmap cell is 40dp, against the 32dp the owner accepted in the foundation review (b16, Q7) | As drawn. The hand-off lists only the 40dp cell (deviation 2, "a month fills the card width") | Accept 112 and 40 as new sizes and add them to DS 6. Accept the 40dp cell for the month grid (7 x 40dp plus gaps fits the 296dp inner width; 32dp leaves a gap) and say in DS 6 that 32dp is the default. Use 18 or 24dp for the delta icon, not 20 |
| 13-b3 | **Tab label weight.** Frames draw 12sp at weight 600 (hand-off deviation 1). The owner answered b4: `labelMedium` (500) for tabs | 600 | Follow the answer: weight 500. Check that four labels fit 328dp, with a scrolling row at 200% |
| 13-b4 | **Good day** (brief Q3). One value per illness, "Itch at or under N", set from the More menu in a sheet. SPEC D8 says a user-defined good day next to a per-metric baseline | As in the hand-off | Accept as the P1 form, scoped to the metric the header shows. Per-metric good days wait for the multi-metric decision (13-b7). Confirm "None" (0) should mean "at or under 0" |
| 13-b5 | **Delta wording** (Q1). "+2 vs usual", signed as the number moved, same words when higher is better | | Accept (see a3) |
| 13-b6 | **Treatments linked to illnesses** (Q2). The tab filters brief 10's list by an illness link. SPEC B5 does not say a treatment has an illness | Linked | Accept the link, with a person-level default. It changes the data model, so it needs a decision in the treatments plan before the Treatments tab is built |
| 13-b7 | **Several scale metrics** (Q5). The header, heatmap and bars show the first required scale metric and the title names it. No switcher is drawn | First required scale metric | Accept for P1; add a metric chip row later. Brief 14 uses the same rule |
| 13-b8 | **Overlays** (Q6). Four are drawn (Short sleep, Stress, a food tag, Treatment start). B4 says every tracker is an overlay in Patterns; D1 lists four. Exercise, caffeine, alcohol and water are left out | The D1 four | Ship the four in both places for P1 and fix the B4 wording in SPEC, or name the extra trackers now |
| 13-b9 | **Backfill** (Q4). Days older than 30 are read and edit only, with no "add" in the timeline. SPEC lists the 30-day backfill limit as open | As in the hand-off | Accept |
| 13-b10 | **Long ranges.** Weekly cells beyond 90 days are drawn ("Itch by week · All (26 weeks)"); monthly beyond a year is not. SPEC lists the thresholds as open (C4) | 90 days, one year | Accept both thresholds as proposed, and draw the monthly form in the build previews |
| 13-b11 | **Minimum-data gate for Patterns.** "Patterns appear after about two weeks of entries" is a number the design invented | About two weeks | Owner sets the gate. Suggestion: 14 days and at least 7 days with entries, shared with the Insights "not enough" rule (14-b6) |
| 13-b12 | **Photo viewer ground.** A fixed `#0F0E09` in both themes (deviation 4). That is `surfaceContainerLowest` dark, so it is a token | Fixed dark | Accept. Add a theme-independent token for it |
| 13-b13 | **Gaps in the frames.** The right-to-left frame is half English and left to right only, the 200% frame is half unscaled, no refreshing frame, no Treatments states, no 1440 frame, and the bar and axis labels (11sp) must be 12sp in Arabic (DS 4.2) | See section 1 | Do not re-run the design for these. Build them from the shared states and prove them with the UI-07 previews (light, dark, 200%, RTL). Ask the designer only if the owner wants to see the chart-direction pair (DS 15.5) |

### (c) New components and icons

| # | Component or icon | Proposed owner |
|---|---|---|
| c1 | Bar chart card ("By weekday", "By time of day"): 6dp-cornered bars in the illness accent, value above, axis letters (hand-off deviation 3). DS 11 defines only line charts. 6dp is now a token, so keep it. Brief 14 reuses it | Illness detail commit; Insights reuses |
| c2 | Month heatmap card with weekday header, overlay dot and legend, and the week and month aggregate cells | Illness detail commit |
| c3 | Status header (shape, number, delta, usual) | Illness detail commit |
| c4 | Timeline row, day heading, quiet gap line, flare band | Illness detail commit (the row types come from briefs 6, 8, 9, 10) |
| c5 | Photo grid tile and full-screen viewer | The photos commit (E7), with the capture flow |
| c6 | Good-day sheet (reuses the severity input from the check-in) | Illness detail commit, after the check-in input exists |
| c7 | Icons `ic_baseline`, `ic_good_day` (and `ic_heatmap`, see 13-b1) | An icon commit with this screen. XML copies are in `icons/xml/` |

## 4. Icons

`icons/svg` and `icons/xml` hold the four icons. Checked by script on the copies:

- 24 x 24 viewBox, one `#000000` colour, presentation attributes only, `path` only, at most two decimals,
  artwork inside the central 20 x 20 (stroke included).
- Every XML `pathData` is identical to its SVG; `#FF000000`; no references; no `autoMirrored`.
- No mismatches. `ic_heatmap` and `ic_timeline` use arc commands, which vector drawables support; this was
  not loaded in Android Studio, and `checkDrawables` has not been run.
- Usage in the frames: `ic_baseline` (14 uses), `ic_good_day` (1), `ic_heatmap` (0 in this area, 5 in the
  Insights frames, identical path), `ic_timeline` (0 anywhere).
- The frames draw an `ic_cream` in the timeline treatment row. It is not in this pack or the 42 starter
  icons. Brief 10 (treatments) owns it. It is not invented, but its master must come from that pack.
- The designer's preview sheet shows the four icons at two sizes in default and active colours.

## 5. Questions

Brief part 9, with the design's answer:

| Brief Q | Answer in the design | Where |
|---|---|---|
| 1 Delta wording | "+2 vs usual", no colour | 13-b5 |
| 2 Treatments and illnesses | Linked | 13-b6 |
| 3 Good day | One value per illness | 13-b4 |
| 4 Backfill | Read and edit only after 30 days | 13-b9 |
| 5 Which metric | First required scale metric | 13-b7 |
| 6 Overlays | Four | 13-b8 |

New questions from this review:

- **N1.** Is the status shape filled with the severity colour (as drawn) or the illness accent? SPEC C2 says
  "accent shape"; DS 5.2 says the pulse card uses the accent and heatmaps the severity colour. The frame
  uses the severity colour and puts the accent only in a 16dp dot. Recommendation: keep the severity colour
  (the number reads against it), and keep the accent dot.
- **N2.** The chart direction in Arabic (DS 15.5) is drawn only left to right here and only right to left in
  brief 14. See `REVIEWS-13-17.md` X3.
- **N3.** The tab label weight and the new sizes (13-b2, 13-b3).

## 6. Invented, not supported by SPEC

- The two-week gate for Patterns (13-b11).
- "One good-day value per illness" and the "at or under" wording (13-b4).
- The treatment link to illnesses (13-b6); SPEC B5 has none.
- Aggregation thresholds (open in SPEC; the design uses the brief's proposal).

## 7. Not verified

- No frame was rendered. This review read the HTML by script, so clipping, overlap and order in the
  right-to-left and 200% frames are unchecked.
- Arabic text is a machine draft.
- Icons were not loaded in Android Studio and `checkDrawables` was not run.
- The 40dp heatmap fit (296dp inner width) is arithmetic, not a render.
- The dark sheet was compared with the light one by text, not line by line.

## 8. Owner decisions (2026-11-30)

The owner took every recommendation on 2026-11-30 ("go with your recommendations on the design
decisions"). Outcomes:

- 13-b1: text-only tabs; `ic_timeline` is not imported; `ic_heatmap` comes with Insights. SPEC C2,
  DS 8.6.
- 13-b2: the 112dp status shape and 40dp row shapes, the 40dp month cell (32dp stays the default),
  and a delta icon of 18 or 24dp, not 20. DS 3.4 and DS 6; owner test DR4.
- 13-b3: tab labels at weight 500 (`labelMedium`), as DS already says.
- 13-b4: one good-day value per illness, "at or under N", for the metric the header shows. SPEC C2.
- 13-b5: "+2 vs usual", no colour (real minus sign, bidi isolate). SPEC C2; owner test DR7.
- 13-b6: the treatment link to illnesses (with 10-b4); the data model is set in the treatments
  plan. SPEC B5 and C2.
- 13-b7: the header and charts show the first required scale metric in P1. SPEC C2.
- 13-b8: the D1 four overlays in both places; SPEC B4 amended.
- 13-b9: read and edit only after 30 days. SPEC C4.
- 13-b10: weekly beyond 90 days, monthly beyond a year. SPEC C4 (closes its open item).
- 13-b12: a theme-independent dark ground for the photo viewer, shared with the camera panel. DS 3.1.
- 13-b13: the gaps are built from the shared states and proven by the UI-07 previews; no re-run.
- X4 (cross-area): time runs left to right in charts in Arabic. DS 12, DS 15.5 closed.

Still open for the owner:

- 13-b11: the Patterns minimum-data gate; the owner sets it (suggested: 14 days, at least 7 days with
  entries). Listed in SPEC open items.
- 13-b4: whether "None" (0) as a good day means "at or under 0".
- N1: whether the status shape is filled with the severity colour (as drawn, recommended) or the
  accent.

Design follow-ups: none for this area beyond exports (`docs/designs/FOLLOW-UPS.md`, F14). Icon:
`ic_timeline` not imported.
