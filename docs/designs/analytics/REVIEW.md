# Analytics (Insights) design: review

- Date: 2026-11-30.
- Design: brief 14, `docs/designs/briefs/2026-11-29-analytics.md`, answered by `HANDOFF.md` in this
  folder (dated 2026-11-30).
- Compared against: `DESIGN_SYSTEM.md` revision 3, `SPEC.md` (D1, D3, B4, C4), `standards.md` (UI-*,
  A11Y-*) and the foundation review with its owner answers. There is no code for this screen yet, so "(a)"
  means "consistent with the design system, the code follows".
- Status: report only. Item IDs are `14-bN`; `docs/designs/REVIEWS-13-17.md` repeats them with a
  recommendation.

Classification: **(a)** consistent, the code follows; **(b)** the owner decides; **(c)** a new component or
icon and which commit owns it. The frames already use Atkinson Hyperlegible Next, the 2dp grid and the 6dp
step; the briefs said Inter and 4dp, so those are expected differences, not deviations.

## 1. What the design pack holds

Folder `14-analytics/results`: `HANDOFF.md`, 3 HTML sheets in `frames/`, `icons/` (2 SVG, 2 XML,
`preview.png`) and a zip (not copied).

| Brief deliverable | Delivered | Missing or partial |
|---|---|---|
| Phone frames, light and dark, every state in part 3 | `insights-content`, `-all`, `-notenough`, `-loading`, `-empty`, `-error`, `-refreshing`, `overlays-none`, `overlays-some`, in both themes | Nothing from part 3 |
| Tablet and desktop | `insights-content-light-expanded`: list of charts beside the chosen chart, 1024 x 768 | 1440 x 900 (same layout, docked rail). Medium keeps one pane (DS 10) |
| Right-to-left with draft Arabic | `insights-content-light-rtl`: time runs right to left, end labels "1 Nov" and "30 Nov" | Only the title, filter chips, range chips and navigation are Arabic. The chart card, overlay chip, legend and summary are English. Brief 13's frame runs left to right, so the pair is split across two screens (X3) |
| 200% font, phone | `insights-content-light-200` | Shows the title and one chart card only, not the range chips, flares or meter. Axis labels keep their size (hand-off deviation 4); A11Y-05 expects them to scale |
| Interaction notes | `HANDOFF.md` section 6 | None needed |
| Frame export | None. HTML only (X1) | PNG or PDF exports owed |
| `icons/` | `ic_chart`, `ic_completeness` | Both are used (17 and 14 uses) |
| Deviation list, question list, chart summaries | Present (sections 3 to 5). Four deviations listed | A few more found (section 3) |

HTML check (all 3 sheets read by script, not opened): no `<script>`, no handlers, no images. The only
external URL is the Google Fonts stylesheet (right-to-left sheet adds Alexandria and IBM Plex Sans Arabic).
Atkinson Hyperlegible Mono is for frame captions only. The only non-token colours are the chip counter badge
(`#DEDBD4` light, `#2E2C27` dark), the foundation's counter badge (its deviation 21).

Artboards found: `insights-phone-light.html`, `insights-phone-dark.html`, `insights-wide-rtl-200-light.html`.

## 2. Frame by frame

- **Head:** "Insights" in `headlineSmall`, filter chips All, Eczema, Migraine, IBS, then the range chips.
- **Severity over time:** a card titled "Eczema · Itch" with `ic_chart` (18dp). A 2.5dp line in the illness
  accent, a dashed `outlineVariant` baseline at 0 and dotted guides at 5 and 10. An "Overlays" chip with a
  counter badge opens the picker. Overlays: Short sleep as `primary` dots, "Cream started" as a 1.5dp
  vertical line. One summary line.
- **Flares:** "2 flares · 10 days" in `titleLarge` and a 16dp track with `secondary` bands.
- **By weekday, by time of day:** brief 13's bar cards. **Days with entries:** "27 of 30 days" and an 8dp
  `primary` meter on `outlineVariant`.
- **"All" view:** one chart per illness, stacked (Eczema · Itch, Migraine · Pain).
- **Not enough data:** each chart is replaced by "Not enough entries in this range yet."; Flares says "No
  flares in this range."
- **Overlay picker:** a bottom sheet of rows with switches (Sleep, Stress, A food tag, A treatment start);
  the last two show chips to pick one. A tonal "Done", 56dp.
- **Navigation:** the floating pill with Today, Illnesses, Insights (filled) and the Quick log button.

## 3. Comparison

### (a) The design agrees; the code follows it

| # | What | Rule |
|---|---|---|
| a1 | Seven phases through `ScreenStateLayout`, with "Updating" as the small indicator while content stays visible | UI-06 |
| a2 | The empty state: dashed square, "No entries yet", tonal "Check in". The frame draws the square in `outline`; DS 11 (owner answer b10) says `outlineVariant` | DS 11 |
| a3 | Charts: 2.5dp stroke, round joins, a gap breaks the line, dashed `outlineVariant` baseline, overlays in `primary` and `onSurfaceVariant`, never `tertiary` | DS 11 |
| a4 | Every card ends in one summary line that is also its spoken text; the line and flares track carry `aria-label`s. Spoken labels are in `HANDOFF.md` section 5 | A11Y-03 |
| a5 | Data completeness is neutral ("27 of 30 days"), `primary` on `outlineVariant` | SPEC D1, H3 |
| a6 | "Check in" and "Try again" are tonal; Quick log is the one filled action on a destination | UI-10 |
| a7 | The "Overlays 2" chip uses the foundation's counter badge | Foundation c2 |
| a8 | The 11sp axis and day labels are `labelSmall` ("dense annotations only"). In Arabic use 12sp, `labelSmall` is not used there | DS 4.2 |
| a9 | Reuse of `ic_filter`, `ic_sleep`, `ic_stress`, `ic_medication`, `ic_flare`, `ic_heatmap` (13) | |

### (b) Owner decisions

| # | Item | Design | Recommendation |
|---|---|---|---|
| 14-b1 | **"All"** (brief Q1). One chart per illness, stacked, each in its own accent; no single chart with every line (cross-illness overlay is P2) | One chart each | Accept |
| 14-b2 | **Expanded layout** (Q2). A list of the charts on the leading side and the chosen chart large beside it. DS 10 says "list and chart side by side" | List of charts | Accept. A list of illnesses would repeat the filter chips |
| 14-b3 | **Line colour** (Q3). The illness accent, with the name in the card title; no severity colours on the line. Terracotta and Mustard sit near the severity ramp (DS 3.6) | Accent | Accept. The name always sits in the card title, which DS 3.6 requires |
| 14-b4 | **Several scale metrics** (Q4). The first required scale metric, named in the title; no switcher drawn | First metric | Accept for P1, same rule as 13-b7 |
| 14-b5 | **Overlays** (Q5). The four from D1 (Sleep, Stress, a food tag, a treatment start). B4 says every tracker; D1 says four | D1 four | Same decision as 13-b8: four in both places for P1, then fix B4 |
| 14-b6 | **Chart guides.** Dotted guides at 5 and 10 with numbers, plus the dashed baseline at 0 (deviation 1). DS 11 names only the baseline | Added | Accept, and add the guides to DS 11. The same minimum-data gate as 13-b11 decides when "Not enough entries" shows |
| 14-b7 | **Axis labels at 200%** (deviation 4). They keep their size; only the summary grows | Fixed size | Reject. Axis labels are text in `sp` and scale (A11Y-05). Where they do not fit, show fewer ticks or place them below, as the brief says. The summary stays the carrier of meaning |
| 14-b8 | **Chart summaries are not insights.** "Higher on Saturdays and Sundays", "Highest in the evening" read like findings. SPEC says an insight carries a confidence level and a minimum-data gate, and association is never causation | Plain one-liners | Treat them as descriptions of the drawn chart: fixed templates, numbers only, no cause words, shown only above the data gate. Insights with a confidence level stay in the rule engine (D10) |
| 14-b9 | **Flare track** (deviation 2). A 16dp track across the range with a `secondary` band per episode. `secondary` is the caution colour in DS 3.3 | New | Accept as a new component (c2) |
| 14-b10 | **Card-title icons at 18dp** (`ic_chart`, `ic_time`, `ic_heatmap`, `ic_completeness` in a row above the title). DS 6 allows 18dp only in a selected chip or segment | 18dp | Accept 18dp for card titles and add it to DS 6, or use 24dp |
| 14-b11 | **Chart direction in Arabic** (DS 15.5, deviation 3). Drawn right to left here, left to right in brief 13 | Both, across screens | See X3 in `REVIEWS-13-17.md`. Recommendation: keep time running left to right in charts, since digits are always Western, with axis end labels unambiguous |

### (c) New components and icons

| # | Component or icon | Proposed owner |
|---|---|---|
| c1 | Line chart with guides, overlay dots, overlay vertical marks and legend | The analytics commit |
| c2 | Flare track | The analytics commit |
| c3 | Overlay picker sheet (rows with switches, chips when on) | The analytics commit |
| c4 | Completeness meter (8dp bar) | The analytics commit |
| c5 | Bar chart card (from brief 13, c1 there) | Illness detail first; reuse here |
| c6 | Icons `ic_chart`, `ic_completeness`. XML copies are in `icons/xml/` | An icon commit with this screen |

## 4. Icons

Checked by script on the copies in `icons/`:

- 24 x 24 viewBox, `#000000`, presentation attributes, `path` only, at most two decimals, artwork inside
  the central 20 x 20 (stroke included). XML `pathData` identical to the SVG, `#FF000000`, no references.
  No mismatches. Not loaded in Android Studio; `checkDrawables` not run.
- The frames use `ic_time` (card title, 18dp) and `ic_tag` (the "A food tag" row). Neither is in this pack
  or the 42 starter icons. Brief 6 (check-in) owns `ic_time` and brief 8 (meals) owns `ic_tag`. Their
  masters must come from those packs. `ic_tag` is listed as "reuse" in this brief although it is not in
  the starter inventory.
- `ic_heatmap` is brief 13's icon; the path in these frames equals brief 13's master.

## 5. Questions

| Brief Q | Answer | Where |
|---|---|---|
| 1 "All" | One chart per illness | 14-b1 |
| 2 List in the expanded layout | A list of charts | 14-b2 |
| 3 Line colour | Illness accent | 14-b3 |
| 4 Several scale metrics | First required one | 14-b4 |
| 5 Overlays | The four from D1 | 14-b5 |

New questions: 14-b7 (axis labels at 200%), 14-b8 (summaries versus insights), 14-b11 (chart direction).

## 6. Invented, not supported by SPEC

- The chart summaries' wording (14-b8) and the dotted guides (14-b6).
- Both sample charts carry the same summary text. That is sample data, not a rule.
- "Cream started" as the treatment-start overlay label (the treatment's name). Fine as a pattern; confirm the
  label rule.

## 7. Not verified

- No frame was rendered. Clipping and order in the right-to-left and 200% frames are unchecked.
- Arabic is a machine draft; icons not loaded in Android Studio.
- Contrast of the overlay dots and the guide lines on the card was not computed (`outlineVariant` guides are
  decoration; the summary carries the meaning).

## 8. Owner decisions (2026-11-30)

The owner took every recommendation on 2026-11-30 ("go with your recommendations on the design
decisions"). Outcomes:

- 14-b1: "All" is one chart per illness, stacked. SPEC D1.
- 14-b2: on expanded windows a list of charts beside the chosen chart.
- 14-b3: the line in the illness accent, the name in the title. SPEC D1.
- 14-b4: the first required scale metric (as 13-b7). SPEC D1.
- 14-b5: the D1 four overlays (as 13-b8). SPEC B4 and D1.
- 14-b6: dotted guides at 5 and 10 with the dashed baseline. DS 11. When "Not enough entries" shows
  follows the gate of 13-b11 (open).
- 14-b7: rejected as drawn: axis labels scale at 200%, with fewer ticks if needed (A11Y-05). DS 11;
  owner test DR5.
- 14-b8: chart summaries are fixed templates, numbers only, no cause words, shown above the data
  gate. SPEC D1.
- 14-b9: the flare track is a new component. DS 11.
- 14-b10: 18dp icons in card titles. DS 6.
- 14-b11: time runs left to right in Arabic (X4). DS 12, DS 15.5 closed; owner test DR6.

Still open for the owner: the minimum-data gate shared with 13-b11; the label rule for a treatment-start
overlay (the treatment's name, section 6).

Design follow-ups: none for this area beyond exports (`docs/designs/FOLLOW-UPS.md`, F14).
