# Context trackers design: review against the brief and the design system

- Date: 2026-11-30.
- Design: brief 5, `docs/designs/briefs/2026-11-29-context-trackers.md`, answered by `HANDOFF.md` in
  this folder (dated 2026-11-30; "brief 5 of 17").
- Compared against: `DESIGN_SYSTEM.md` revision 3, `SPEC.md` (B4, B1, B2, D1), `standards.md` (UI-*,
  A11Y-*), the foundation review. The designer's brief said Inter and 4dp; DS revision 3 says Atkinson
  Hyperlegible Next and 2dp. The frames use Atkinson Hyperlegible Next. Not deviations.
- Status: report only. No code changed. Every (b) item needs the owner before code follows it (PROC-01,
  UI-13).

Classes: **(a)** code should follow the design; **(b)** owner decides; **(c)** a new component or icon
and its owning commit. "Q" is the hand-off's question number (section 3), equal to brief part 9.

## 1. What was delivered

| Brief deliverable | Delivered | Gap |
|---|---|---|
| Four input styles in empty, set, disabled, light and dark | `trackers-inputs-light` and `-dark`: level scale, counter chips, duration chips, toggle, each in three states | none |
| Same inputs in right-to-left and 200% | A "Context" section in right-to-left, and "larger text" | The larger-text frame is at 150%, not 200% (deviation 4). Acceptance asks for 200% |
| Trackers on and off: loading, content, error, light and dark | `trackers-content`, `-loading`, `-error`, both themes | The screen has no right-to-left, 200%, or larger-window frame (the brief asks for the primary state of each main screen) |
| Context section as in the check-in, all five on | On the inputs sheets | none |
| Tablet and desktop frames | none | The brief asks "where the layout differs from the phone"; this screen and these inputs would not differ much, so the gap is minor |
| PNG or PDF export | none; HTML only | owed |
| Icons | none; none were new | see b1: the stress level glyph is drawn inline |
| Deviations, questions, spoken labels, motion | `HANDOFF.md` sections 4, 3, 5 | no chart in this brief |

Copied here: `HANDOFF.md` only. There are no icons or illustrations. The zip is not copied.

HTML artboards found: `trackers-inputs-light`, `trackers-inputs-dark`, `trackers-phone-light`,
`trackers-phone-dark`. None has a script, an event handler, an image or an iframe. Their only external
URL is a Google Fonts stylesheet. They were not opened in a browser; text and inline styles were read by
script. Off-token colours are disabled and state-layer blends (`#A49F98` is `onSurface` at 38% over
the surface, and similar), not new colours.

## 2. Comparison

| Topic | Design | DS / SPEC / standard | Class |
|---|---|---|---|
| Level scale (Stress) | Five 56 x 56 buttons, `large` corners, rising-bars glyph over the number 1 to 5; unselected `surfaceContainerHigh`; selected `primaryContainer` with 3dp `primary` ring; "Calm" and "Very stressed" under the ends in `bodySmall`; tapping the selected level again clears it | Brief Q2; DS 3.4 (reserves the star shapes and warm ramp for severity); A11Y-04 (ring plus number) | b2 for the scale; b1 for the glyph |
| Counter chip (Caffeine, Alcohol, Water) | 48dp-high pill: `ic_remove`, tracker icon 20dp, name `labelLarge`, count `titleMedium` tabular; at 0 `surfaceContainerHigh` with minus disabled; above 0 `primaryContainer`; chips wrap | DS 11 chip is 32dp high; DS 6 icon 24 (18 in chips) | b3, b4 |
| Counter step buttons | 40dp wide | A11Y-01 (48 x 48) | b3 |
| Duration chips (Exercise) | 15 min, 30 min, 60 min, Other, as the brief 4 duration input | DS 11 chip; DS 6 chip 32 | match; "Other" picker not drawn (N1) |
| Toggle | Label and the foundation switch; no core tracker uses it | Brief 3.1; SPEC B4 lists toggle as a style | match |
| Tracker heading | Icon plus 1 to 3 word name in `titleMedium` | Brief 3.1; UI-14 | match |
| Right-to-left | Scales and chips start from the right; plus and minus swap sides with the layout; `ic_exercise` mirrors | DS 12 | match |
| Trackers screen | "Sam's trackers", one row per tracker with icon, name and switch, no Save; copy "Trackers that are on appear in the check-in." | Brief 3.2, SPEC B4 | match; Q3, Q4 are b5 |
| Loading and error | Foundation indicator; "Couldn't load trackers" with tonal "Try again" | UI-06 | match |
| Spoken labels | "Stress, level 3 of 5"; "One less Caffeine"; "One more Caffeine"; "Caffeine, 2"; switch reads the tracker name | A11Y-03 | match |
| Motion | Counter number ticks, cross-fade when reduced; level selection cross-fades, ring appears, no morph | DS 7, A11Y-06 | match |

## 3. Icons

No icon was delivered. The brief expected none and the frames use `ic_stress`, `ic_exercise`,
`ic_caffeine`, `ic_alcohol`, `ic_water`, `ic_add`, `ic_remove` from earlier sets.

One thing is drawn inline and is not in any icon set: the **rising-bars glyph** on each level button
(a 28 x 20 box of five rounded bars, `rx` 1.5, with the first N bars tall). It is not a 24 x 24 icon, is
not delivered as SVG or XML, and uses filled rectangles. DS 8.5 forbids icons drawn inline and the brief
said to name and deliver any new icon. See b1.

## 4. Lists

### (a) Code should follow the design

| # | Item |
|---|---|
| a1 | Counter: minus disabled at 0; the count and the name are one spoken string ("Caffeine, 2"); steps have their own labels |
| a2 | Switches on the trackers screen save at once; no Save button (once b5 is answered) |
| a3 | Chips wrap to more rows rather than scroll, including at 200% (brief part 4) |
| a4 | Tracker names and icons come from data, so a new tracker needs no new screen (SPEC B4 done-when); the inputs are components keyed by input style |
| a5 | Counter text uses tabular figures, which the theme already sets |

### (b) Owner decisions

| # | Item | Design | Recommendation |
|---|---|---|---|
| b1 | The stress level glyph is a new graphic that is neither an icon nor delivered | Five bar variants drawn as `rect`s | Draw it in code as a small Canvas composable (rectangles), like the severity shapes (DS 8.4: shapes generated in code). Then no SVG or XML is needed. Alternative: deliver `ic_stress_level_1` to `_5` as five drawables, which cannot colour the unlit bars separately. Recommend code |
| b2 | Stress scale (Q2): neutral 1 to 5, no star shapes, no warm ramp; tap again clears | As drawn | Accept. Stress is not severity (DS 3.3, 3.4). It uses the same five 56dp buttons and ring as sleep, so the row looks familiar. Record "clears on second tap" as the clear action |
| b3 | Counter chip is 48dp high with 40dp step buttons (deviations 2, 3): the steps fail A11Y-01 | 40 wide | Give each tracker its own full-width row (icon, name, minus, count, plus, each step 48 x 48) instead of three chips side by side. This breaks the "chips wrap" idea but meets A11Y-01 with no exception. If the owner wants chips, grant an exception like the snackbar's, with a test |
| b4 | Counter chip height 48 against the 32dp chip token (deviation 2) | 48 | Accept 48 for a chip that holds two controls; add a "counter chip" row to DS 11 |
| b5 | Where trackers are switched on (Q3) and saving (Q4) | In Settings, per active person; switches save at once | Accept. Brief 16 (settings) must add the entry. SPEC B4 says "enabled per person" |
| b6 | Drinks and trackers are one record (Q5): a drink logged with a meal adds to that day's Caffeine, Alcohol or Water count | Proposed, not drawn | Accept. It avoids double counting. Brief 8 (meals) must use the same store. A data decision as much as a design one |
| b7 | Stress chip and stress tracker are the same (Q6): the check-in shows the level scale instead of a "Stress" chip when the tracker is on | Proposed | Accept. Add: when the tracker is off the quick chip stays, as SPEC B1 lists it, and records stress without a level. Decide whether the chip should then also ask for a level |
| b8 | Overlays (Q7): not answered; SPEC B4 says every tracker is an overlay in Patterns, D1 lists only four overlays | Left to briefs 13 and 14 | Keep it open. It is a SPEC conflict, not a design issue |
| b9 | 200% shown at 150% (deviation 4) | Context section at 150% | Ask for a real 200% frame, or confirm it in the check-in brief, which owns the sheet width |
| b10 | The sample toggle tracker "Fasting" is invented | Sample only | Accept as sample. No core tracker uses a toggle, so the component can wait for the first tracker that does |

### (c) New components

| # | Component | Proposed owner |
|---|---|---|
| c1 | Level scale (5 buttons, neutral glyph, ring) | The trackers commit, before the check-in uses it |
| c2 | Counter chip or counter row (per b3) | The trackers commit |
| c3 | Duration chips (shared with the Duration metric input of brief 4) | The metric-inputs commit from brief 4 |
| c4 | Trackers on and off screen | The settings feature commit |

No new icon.

## 5. Questions

The designer answered brief Q1 to Q6 and passed Q7 on to briefs 13 and 14. Open or new:

- **N1.** The Duration "Other" input is not drawn here either (see illness-profiles N1).
- **N2.** Frame exports (PNG or PDF) are owed.
- **N3.** The trackers screen needs right-to-left and 200% frames if the brief's acceptance list holds.

Invented, not in SPEC: the "Calm" and "Very stressed" end labels, the "Sam's trackers" title and its
intro line, the duration presets (15, 30, 60 min), and "tap again clears". All are short and neutral.

## 6. Not verified

- No frame was rendered; right-to-left and larger-text layouts are unchecked for clipping.
- The Arabic is a machine draft.
- Dark frames were checked by token scan only.

## 7. Owner decisions (2026-11-30)

The owner took every recommendation on 2026-11-30 ("go with your recommendations on the design
decisions"). IDs are written `05-bN` in the project documents. Outcomes:

- b1: the rising-bars glyph is drawn in code, not delivered as drawables. DS 11 (level scale).
- b2: a neutral 1 to 5 scale, no star shapes or warm ramp; tapping the selected level again clears
  it. DS 11 and SPEC B4.
- b3: one full-width counter row per tracker with 48 x 48dp steps, instead of chips side by side; no
  touch-target exception. DS 11 (counter row).
- b4: the 48dp height applies to that counter row (b3 replaces the counter chip). DS 11.
- b5: trackers are switched in Settings per active person; switches save at once. SPEC B4.
- b6: a drink logged with a meal and the drink trackers are one record. SPEC B2.
- b7: with the Stress tracker on, the check-in shows its level scale and no chip; with it off, the
  Stress chip stays (decided once with 06-b2). SPEC B1.
- b8: closed by 13-b8 and 14-b5: the D1 four are the overlays in P1, and SPEC B4 is amended.
- b9: a real 200% frame is asked for (design follow-up).
- b10: "Fasting" is a sample; the toggle is built when a tracker needs it.

Still open for the owner:

- b7: whether the Stress chip asks for a level when the Stress tracker is off (recommended: a flag
  without a level).

N3 (right-to-left and 200% frames of the trackers screen) is a design follow-up.

Design follow-ups (`docs/designs/FOLLOW-UPS.md`): real 200% frames (F13), the Duration "Other"
input (F7), exports (F14).
