# Today design: review against the brief and the design system

- Date: 2026-11-30.
- Design: brief 12, `docs/designs/briefs/2026-11-29-today.md`, answered by `HANDOFF.md` in this folder
  (dated 2026-11-30; "brief 12 of 17").
- Compared against: `DESIGN_SYSTEM.md` revision 3 (DS), `SPEC.md` (C1, D2, D10, B6, H3), `standards.md`
  (UI-*, A11Y-*), the foundation review and the 03 app-shell review. The brief said Inter and 4dp;
  DS revision 3 says Atkinson Hyperlegible Next and 2dp. The frames use Atkinson Hyperlegible Next
  and the 6dp step. Those two are not deviations.
- Status: report only. No code has changed. Every (b) item needs the owner before code follows it
  (PROC-01, UI-13).

Classes (a), (b) and (c) are used as in `docs/designs/foundation/REVIEW.md`. "Q1" to "Q7" are the
hand-off's section 3, equal to brief part 9.

## 1. What the design pack holds

The pack is `12-today/results`: 12 files. The results zip repeats them byte for byte.

| Kind | Delivered | Copied here |
|---|---|---|
| Hand-off | `HANDOFF.md` (dashboard, answers Q1 to Q7, 5 deviations, spoken labels and chart summaries, motion) | Yes, unchanged |
| Frames | 4 static HTML sheets. No PNG or PDF export | No (listed below) |
| Icon masters | 3 SVG: `ic_suspect`, `ic_insight_line`, `ic_hide` | Yes, `icons/svg/` |
| Vector drawables | 3 XML | Yes, `icons/xml/` |
| Preview sheet | `icons/preview.png` (24 and 48px, light and dark, default and active) | Yes |
| Archive | `12-today-results.zip` | No |

HTML artboards found:

- `today-phone-light.html` and `today-phone-dark.html`: 14 frames each, identical text: `today-content`,
  `-content-full`, `-nosuspect`, `-loading`, `-empty`, `-error`, `-refreshing`, `-pastday`, `-flare`;
  `evidence-content`, `-loading`, `-error`; `editcards-editing`; `suspect-insight-cards`.
- `today-wide-rtl-200-light.html`: `today-content-light-medium`, `-rtl`, `-200`, `-expanded`, `-large`.
- `today-wide-dark.html`: `today-content-dark-medium`, `today-content-dark-large`.

No script, event handler, iframe, image, `@import` or `url()` in any file. Each has one `<link>` to
Google Fonts only. Nothing was opened in a browser.

### Delivered against the brief's deliverables

| Brief item | Status |
|---|---|
| Every screen and state, phone, light and dark | Complete: content, whole scroll, no suspect, loading, empty, error, refreshing, past day, flare mode; evidence (content, loading, error); edit cards; the suspect and insight cards for a food tag and a tracker |
| Tablet and desktop | Light: medium (4 columns), expanded (6), large (docked rail). Dark: medium and large. Better than the brief asked |
| Right-to-left | The whole content state, with one sparkline running each way (brief part 4). **Not drawn:** the evidence screen, edit cards, empty and error states |
| 200% font | The content state, one column. **Not drawn:** evidence, edit cards. The text in the frame is scaled (section 6) |
| Tap count | Not applicable; no flow limit on Today |
| Icons, preview, deviations, questions, spoken labels | Delivered. Spoken labels cover the suspect, insight, evidence rows, edit rows, pulse sparklines and ring |

## 2. Comparison

### 2.1 Tokens

- **Colours.** DS values only, apart from one derived tint: the count badge on the Diet card's tag
  chips (`#DEDBD4` light, `#2E2C27` dark), `onSurface` at 12% on `surface`. It is foundation
  deviation 21.
- **Type, shape, spacing.** DS roles and values only (sizes 11 to 44; radii 4, 8, 12, 16, 20, 28, 32,
  `full`; spacing 2, 4, 6, 8, 12, 16, 24, 32, 48, 112). The 2dp value is not a token. The pulse value is
  `displayMedium`, the suspect value `titleLarge`, the ring `headlineMedium`, as the brief asks.
- **Elevation.** Shadows on the phone pill and quick-log button, the floating rail and its FAB
  (medium, expanded). One that DS 6 does not allow: the extended "Log" FAB in the large frame's
  docked rail has the level 3 shadow (a2).
- **Icon tints.** `onSurface`, `onSurfaceVariant`, `onPrimaryContainer`, `onPrimary`. One exception
  to DS 8.5: `ic_suspect` is drawn in `secondary` on all 10 cards (b2).
- **Touch targets.** The edit-cards switches are 52 x 32 (a3). Chips are 32 high (a5). The rest is 48
  or more.
- **Fixed heights.** None on text containers; the fixed heights found are artboard wrappers, avatars,
  the ring and the sparkline.

### 2.2 Screens

| Part | Design | Reference | Class |
|---|---|---|---|
| Grid, phone | 2 columns, 8dp gaps, 16dp margins: ring, three pulse cards (1 x 1), Sleep, Next treatment, Meals today, suspect, insight (2 x 1) | DS 10, brief 3.1 | b10 |
| Today ring | "Check-ins", "3/4": check-ins done out of those expected today (illnesses plus scheduled treatment times) | Brief Q1 | b1 |
| Pulse card | Label, severity shape in the accent, value, 7-day sparkline; gap shows "–" and "No entry yet" | DS 11, H3 | match |
| Suspect card | `ic_suspect` in `secondary`, "Possible link", suspect in `titleLarge`, "Often before worse Eczema days", confidence bar and word, `ic_forward`; absent below the data gate, with no placeholder | Brief 3.2, SPEC D2 | b2, b6, c1 |
| Insight card | `ic_insight_line`, the line in `titleMedium`, confidence bar and word; not a button; absent below the gate | Brief 3.3, SPEC D10 | b6 |
| Evidence | `ic_back`, "Dairy and Eczema"; confidence; "Compared with Sam's usual level of 3"; tiles "After dairy" and "Without", each a shape with its number and day count; three lag rows with "9 of 12" and a `secondary` bar, the strongest outlined; `ic_info` and "This shows a pattern, not a cause. It is not medical advice." | Brief 3.2, SPEC D2 | b7, b9 |
| Edit cards | `ic_close`, "Edit Today", a row per card with `ic_drag_handle`, name, a show switch (`ic_hide` marks a hidden one), tonal "Done"; reached from Settings and by long press | Brief 3.4, Q2 | a3, a4, b4 |
| States | Loading on first launch only; empty "Nothing to track yet" with tonal "Add illness"; error with `ic_warning` and "Try again"; refreshing: the content stays, a small "Updating" pill | UI-06, brief 3.1 | b8 |
| Past day | The date in the title, entries editable | Brief 3.1, C4 | match |
| Flare mode | The flare screen (brief 11) replaces Today | Brief Q3 | 11 b5 |
| 200% | One column; a 1 x 1 tile becomes 2 x 1 and grows | DS 10 (revision 3) | a1 |
| Larger windows | 4 columns medium, 6 expanded, 6 large with the docked rail | DS 10 | a2 |
| Copy | No guilt or loss wording; "Possible link", "Often before worse Eczema days" show association only | UI-14, brief 3.2 | match |

## 3. The lists

### (a) Follow the design system, standards or brief

| # | Item |
|---|---|
| a1 | At 200% font the grid falls to one column and a 1 x 1 tile becomes 2 x 1 (deviation 1). DS 10, revision 3, already says this (foundation b13). It is not a deviation; build it. |
| a2 | In the large frame the extended "Log" FAB inside the docked rail has the level 3 shadow. DS 6 gives no shadow to a FAB in a rail and none to the docked rail. Draw none. The 56dp height of the extended FAB is the app-shell review's b2. |
| a3 | The edit-cards switches are 52 x 32. They need a 48 x 48 target (A11Y-01, DS 6); Material's minimum gives it. |
| a4 | Reordering by dragging needs an alternative for screen readers and keyboards: move up and move down actions on each row (A11Y-03). The handles are labelled "Reorder Sleep", but the move itself is not described. |
| a5 | Chips are drawn 32 high; the code gives each a 48dp touch area (DS 6). The Diet card's tag chips: see 08 b6. |
| a6 | "Done" on the edit screen is tonal. It is the one action of a pushed screen without the quick-log button, so it is filled `primary` (UI-10, DS 11). |
| a7 | The sparkline is one text summary per chart ("Eczema, last 7 days, between 2 and 5, now 4") and the ring is "3 of 4 check-ins done" (A11Y-03). Follow the hand-off. |
| a8 | The three states of the evidence screen and the Today states follow UI-06: one exhaustive `when` over `ScreenPhase`. |
| a9 | Loading only after the short delay, first launch only; "Updating" is the refreshing state with the content kept visible (DS 7, brief Part 2). |

### (b) Needs the owner

| # | Item | Design | Recommendation |
|---|---|---|---|
| b1 | What the Today ring measures (Q1) | "3/4": illnesses with an entry today plus scheduled treatment times done. SPEC C1 only names a "Today ring" | Count illnesses with an entry today only, out of the person's illnesses; the doses belong to the Next treatment card. "Check-ins" then means the check-in (B1) and the number can be explained in one phrase. The alternative as drawn mixes two kinds of action |
| b2 | `ic_suspect` in `secondary` | DS 8.5 allows icons only in `onSurfaceVariant`, `onSurface` or an on-container colour. The brief asked for the suspect in `secondary` (caution, DS 3.3) | Allow `secondary` for `ic_suspect` and the confidence bar, and amend DS 8.5. Contrast of `secondary` on `surfaceContainer` is above 3:1 (DS 3.7). Same kind of exception as 10 b3 |
| b3 | Edit Today is reached from Settings and by a long press on a card (Q2) | The top bar has avatar, date, go-to-date and Settings only | Accept the long press. Put an "Edit Today" row in Settings (brief 16). A hidden card can be shown again only there |
| b4 | Cards that can be hidden | The ring, the pulse cards and every other card have a switch | Allow all, including the ring, but keep at least one card on, so Today is never empty by choice |
| b5 | Suspect and insight wording (Q4) | "Possible link", "Often before worse {illness} days"; for a tracker "Stress 4 or more"; never "causes" or "triggers". The insight sample is "Sleep under 6h on 3 of your 4 worst days" | Accept the pattern. The insight text comes from rules (D10), so the copy is a sample; "worst days" is fine as wording, not as a claim |
| b6 | Evidence (Q5) | Tiles "After dairy" and "Without" (each with its shape and a day count), lag rows (0 to 6, 6 to 24, 24 to 72 hours) with "n of m", an `ic_info` caveat | Accept. The numbers are invented samples; the D2 engine supplies the real ones, with its minimum-data gate |
| b7 | The "Updating" pill (Q6, deviation 4) | A `surfaceContainerHighest` pill with the reduced progress indicator, under the top bar | Accept. It is DS 7's refreshing state; add it to DS 11 |
| b8 | Evidence bars (deviation 2) | An 8dp `secondary` bar on `outlineVariant` | Accept; it needs its text summary (given). Add to DS 11 |
| b9 | Suspect icon (deviation 3) | Two linked rings (a chain link), to stay apart from the logo's magnifier and star | Accept. A chain link reads as "link", which matches "Possible link"; check it does not read as a web link in the Arabic copy |
| b10 | The Sleep card stays 2 x 1 on wide windows (deviation 5) | Holds five moon buttons in the morning | Accept (09 b10) |
| b11 | Today while flare mode is on (Q3) | The flare screen replaces Today | Accept; see 11 b5 for treatments |
| b12 | The 200% grid (Q7) | One column | Already DS 10 (a1) |

### (c) New components and icons

| # | Item | Proposed owner |
|---|---|---|
| c1 | `ic_suspect` (chain link), `ic_insight_line` (a lamp), `ic_hide` (eye with a slash). One path each, 24 x 24, `#000000`, round caps, inside the central 20 x 20; XML equals SVG for all three. `ic_hide` and `ic_waking` (09) share the eye path (09 b9) | One icon commit, as foundation c8; run `checkDrawables` (UI-04) |
| c2 | Today grid and bento placement; Today ring; illness pulse card with sparkline (foundation c6); suspect card; insight card; evidence screen (outcome tiles, lag rows with bars); "Updating" pill; edit-cards screen (drag rows, show switches); past-day title | The Today commit (C1) for the grid, ring, pulse, insight, pill and edit screen. The suspect card and evidence screen: the D2 suspect commit, after the Today commit. The confidence bar and sparkline: illness detail and analytics (briefs 13 and 14) if they are first |
| c3 | Dependencies, not copied: `ic_drag_handle` (brief 4), the pills and rail (brief 3), the cards of briefs 8, 9 and 10, the severity shape (brief 6), the flare screen (brief 11) | Their own lanes |

## 4. Questions: the design's answers and new questions

| Brief Q | Design's answer | Class |
|---|---|---|
| Q1 the ring | Check-ins done out of those expected today | b1 |
| Q2 hide and reorder | An "Edit Today" screen from Settings and by long press | b3 |
| Q3 flare mode | The flare screen replaces Today | b11 |
| Q4 suspect wording | "{Suspect}", "Often before worse {illness} days" | b5 |
| Q5 evidence | Section 2.2 | b6 |
| Q6 refreshing | While insight and suspect calculations rerun | b7 |
| Q7 200% | One column, 2 x 1 tiles | a1 |

New questions:

- **n1.** How many suspects at most are shown on Today (the frames draw one, and a second for a
  tracker in `suspect-insight-cards`)? The hand-off does not say.
- **n2.** Does the Today ring count a treatment as "expected" when it has no reminder time?
- **n3.** The insight and suspect cards are not hideable by data gate; are they hideable by the user
  when present? The edit screen says yes (b4).

## 5. Invented beyond SPEC

Nothing contradicts SPEC. Beyond it:

- The ring's definition (b1).
- The long press on a card and the Edit Today screen's place (b3).
- The "Updating" pill (b7).
- The evidence screen's tiles and the comparison with "Sam's usual level of 3".
- The tracker suspect, "Stress 4 or more".
- The suspect icon (a chain link).

## 6. Not verified

- **No frame was rendered.** The hand-off says the artboards were published without being opened.
  Clipping, overlap and order in the RTL and 200% frames are not confirmed, nor which side the FAB and
  rail sit on in the Arabic frames.
- **The 200% frame** scales its text by script count (the title 24 to 48sp, labels 12 to 24sp), one
  column, 1400dp high. A real render is still needed to see clipping (see also 05 b9).
- **Icons** were read by eye and by script; `checkDrawables` and Android Studio were not run.
- **Evidence numbers** are invented samples (the hand-off says so).
- **Arabic** is a machine draft.
- No PNG or PDF export of the frames exists; those are still owed.

## 7. Owner decisions (2026-11-30)

The owner took every recommendation on 2026-11-30 ("go with your recommendations on the design
decisions"), including every "accept as proposed" item. Outcomes:

- 12-b1: the ring counts the illnesses with an entry today only; doses stay on the Next treatment
  card. SPEC C1.
- 12-b2: `secondary` is allowed for `ic_suspect` and the confidence bar. DS 8.5.
- 12-b3: Edit Today by a long press on a card and from a Settings row. SPEC C1.
- 12-b4: any card can be hidden, the ring included, with at least one kept on. SPEC C1.
- 12-b5: the suspect and insight wording pattern; the insight text is a sample.
- 12-b6: the evidence screen; real numbers come from the D2 engine.
- 12-b7: the "Updating" pill. DS 11.
- 12-b8: the evidence bars. DS 11.
- 12-b9: the chain-link suspect icon (owner test DR9 for the Arabic reading).
- 12-b10: the Sleep card stays 2 x 1.
- 12-b11: the flare screen replaces Today. SPEC C1 and the navigation section.
- 12-b12: one column at 200%, already in DS 10.

Still open: none of the (b) items. The section 4 questions n1 (how many suspects at most) and n2
(whether a treatment without a reminder time counts) remain open; n2 no longer affects the ring
(b1); n3 is answered by b4.

Design follow-ups (`docs/designs/FOLLOW-UPS.md`): exports (F14).
