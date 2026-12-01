# Quick check-in design: review against the brief and the design system

- Date: 2026-11-30.
- Design: brief 6, `docs/designs/briefs/2026-11-29-check-in.md`, answered by `HANDOFF.md` in this
  folder (dated 2026-11-30; "brief 6 of 17").
- Compared against: `DESIGN_SYSTEM.md` revision 3, `SPEC.md` (B1, E2, B4), `standards.md` (UI-*,
  A11Y-*), the foundation review. The designer's brief said Inter and 4dp; DS revision 3 says Atkinson
  Hyperlegible Next and 2dp. The frames use Atkinson Hyperlegible Next. Not deviations.
- Status: report only. No code changed. Every (b) item needs the owner before code follows it (PROC-01,
  UI-13).

Classes: **(a)** code should follow the design; **(b)** owner decides; **(c)** a new component or icon
and its owning commit. "Q" is the hand-off's question (section 4), equal to brief part 9.

## 1. What was delivered

| Brief deliverable | Delivered | Gap |
|---|---|---|
| Sheet states: content (one illness, several, prefilled, first ever), saving, failed, no illnesses, loading | `checkin-content`, `-several`, `-first`, `-saving`, `-failed`, `-empty`, `-loading`, `-content-full`, light and dark | none |
| Tap walk-through | `walk-1-open`, `walk-2-adjust`, `walk-3-save`, light and dark; walk-through text in `HANDOFF.md` section 6 | none |
| Backfill picker: now, past, limit | `backfill-past`, `backfill-limit`, light and dark | the "now" state is the sheet's own chip |
| New product: name, created, stop | `product-name`, `product-created`, `product-stop`, light and dark | none |
| Edit and delete an entry | `entry-edit`, `entry-deleted` (snackbar with Undo), light and dark | none |
| Medium, expanded | `checkin-content-light-medium` (560dp dialog), `-expanded` (supporting pane) | no 1440 x 900 frame |
| Right-to-left, 200% | `checkin-content-light-rtl`, `-200` (light only) | none |
| PNG or PDF export | none; HTML only | owed |
| Icons: four, SVG, XML, preview | all four, `preview.png` | see section 3 |
| Deviations, questions, spoken labels, motion, taps | `HANDOFF.md` sections 5, 4, 6 | no chart in this brief |

Copied here: `HANDOFF.md`, `icons/svg` (4), `icons/xml` (4), `icons/preview.png`. Not copied: the zip.

HTML artboards found: `checkin-phone-light` (754 KB), `checkin-phone-dark` (751 KB),
`checkin-wide-rtl-200-light` (162 KB). None has a script, an event handler, an image or an iframe. The
only external URL in each is a Google Fonts stylesheet. They were not opened in a browser; text and
inline styles were read by script. Off-token colours are disabled and state-layer blends (for example
`#A5A29C`, `onSurface` at 38% over the surface).

## 2. Comparison

| Topic | Design | DS / SPEC / standard | Class |
|---|---|---|---|
| Sheet | `surfaceContainerLow`, 32dp top corners, 36 x 4 handle in `outlineVariant`, scrim 35% light and 55% dark; stops 40dp below the top; content scrolls, the footer does not | DS 11, 3.2; DS 10 | match; the 40dp top gap is b6 |
| Title | "How is Sam?" or "How are you?" in `headlineSmall` | Brief part 2 wording rule | match |
| Illness chips | Unselected `surfaceContainerHigh` with an accent dot; selected: the accent container pair, `ic_check` and a 2dp accent outline; several can be on | DS 3.6 (container pair for labelled chips); DS 11 chip selected `primaryContainer` | b5 |
| Per illness | Name in `titleSmall`, tonal "Same as last time" with `ic_repeat`, each required metric with "From the last entry" in `bodySmall` and its brief 4 input | SPEC B1 | match; b1 |
| Time and context | Chips "Now" (`ic_time`), "New product" (`ic_product`), "Travel" (`ic_travel`); then the Context section from brief 5; then the note | SPEC B1 | b3 |
| Footer | "Save" filled, 56dp, full width, above a 1dp `outlineVariant` line | DS 6 (56 in a sheet), UI-10 | match |
| Saving and failure | Disabled "Saving"; `errorContainer` banner at the top, values kept | Brief part 2; banner is new (see illness-profiles b9) | match |
| No illnesses, first entry | Empty-state shape, "No illnesses yet", filled "Add illness"; first entry has empty inputs and no "Same as last time" | Brief 3.1 | match |
| Backfill picker | 328dp dialog, "Entry time", time in `headlineSmall`, Date and Time tabs, one month; days over 30 days back disabled, previous-month button disabled at the limit, no warning text; "Now" resets | DS 11 date-and-time picker (one dialog, 328dp, 40dp cells); SPEC B1 (30 days) | match |
| New product | 312dp dialog: name field, "Started" with a "Today" chip, "Cancel", filled "Add"; the chip then shows the product name selected | SPEC B1, E2 (pulled forward) | match; b4 |
| Stop product | Tap the product chip, dialog with start date and tonal "Stop today" | Brief Q5 | b4 |
| Edit and delete | "Edit check-in" title, tonal "Delete" with `ic_delete` beside "Save"; delete is immediate with a snackbar "Undo" | UI-11 (undo is State), A11Y-01 exception for "Undo" | b7 |
| Medium and expanded | 560dp centred dialog; 400dp supporting pane on the trailing side | DS 10 (560 matches; pane width is new) | match; b9 |
| Right-to-left, 200% | Lowest value on the right; chips wrap; severity input keeps its size and only text grows | DS 12, DS 6 | match |
| Motion | Button morphs into the sheet; shape morph and tick; save morphs to a circle with `ic_check`, a confirm haptic, then closes; each with a reduced-motion form | DS 7 | match |
| Spoken labels | "Eczema, selected", "Entry time, now", "New moisturiser, started 30 Nov", "Saved" | A11Y-03 | match |
| Taps | A: button, plus, Save (3). B: button, "Same as last time", Save (3). Product: chip, Add (2); stop: chip, "Stop today" (2). Choosing a band's upper value from scratch is 4 | SPEC B1 "three taps or fewer" | b1, b8 |

## 3. Icons (checked)

Checked by script and by eye: each SVG is 24 x 24, one `#000000` colour, one `path` with presentation
attributes only (stroke width 2, round caps and joins), no forbidden element, at most two decimals. Each
XML has 24dp size and viewport, `#FF000000` stroke, literal values only, no `autoMirrored`, `tint`, group
or clip path.

**Result: all four XML `pathData` strings equal their SVG `d`; stroke width, cap and join match. No
mismatch.** Artwork bounds (central 20 x 20) were read from `preview.png`, not computed. `checkDrawables`
has not been run.

| Icon | Meaning | Note |
|---|---|---|
| `ic_product` | New product chip | A bottle. Reads as a medicine or lotion bottle, which suits "product" |
| `ic_travel` | Travel chip | A suitcase |
| `ic_repeat` | Same as last time | Two arrows in a loop. Near `ic_retry` (try again): `ic_retry` is one circular arrow, so they differ, but the pair should be viewed together |
| `ic_time` | Entry time | A clock. Does not mirror |

None mirrors. All four are used by the frames.

## 4. Lists

### (a) Code should follow the design

| # | Item |
|---|---|
| a1 | Sheet footer: "Save" 56dp, filled; content scrolls, footer fixed (brief part 4) |
| a2 | Backfill limit is 30 days: older days and the previous-month button are disabled and nothing explains why (SPEC B1, no warning wording, UI-14) |
| a3 | Severity input keeps its fixed sizes at 200%; text around it grows and wraps (deviation 5, DS 6, UI-15) |
| a4 | Sheet content scrolls when taller than the window; "Save" stays reachable (brief part 4) |
| a5 | After a failed save every value is kept, and the error banner sits at the top |
| a6 | Saving plays one confirm morph and one confirm haptic; no haptic on desktop; every motion has a reduced form (DS 7, A11Y-06) |
| a7 | The product the user creates is stored as a product record with a start date of today (Q9) |

### (b) Owner decisions

| # | Item (Q) | Design | Recommendation |
|---|---|---|---|
| b1 | "Same as last time" next to prefilled values (the designer's extra question): prefill already puts the last values in, so on a fresh sheet the button does nothing. SPEC B1 asks for both | Shown always | Keep it, as SPEC B1 requires, but show it only once a value differs from the last entry (otherwise hide it or disable it). That makes it an undo-to-last-values control and removes the dead button. Alternative: drop it and rely on prefill, with an amended SPEC |
| b2 | Stress chip (Q2): same as the Stress tracker; "Travel" is a plain flag. The frames show no Stress chip anywhere | No stress chip | Accept, with the same caveat as context-trackers b7: SPEC B1 lists a Stress quick chip, so when the Stress tracker is off the chip should still appear, as a flag with no level. Decide that once for both briefs |
| b3 | "Now" chip as the time control (deviation 3) | A chip in the context row | Accept. The brief gave no control for time |
| b4 | Products (Q5, Q9): stop from the product's own chip ("Stop today"), start date today; the stop date is today only | As drawn | Accept for the check-in. A product list and a backdated stop belong to the later products feature (SPEC E2). Note that "Stop today" cannot record a stop that happened earlier |
| b5 | Selected illness chip: accent container pair, `ic_check` and a 2dp accent outline (deviation 2). DS 11 says selected chips use `primaryContainer` | Accent pair | Accept. The brief itself asks for the accent pair; the check and outline keep it from being colour alone (A11Y-04) and accents pass 3:1. Terracotta and Mustard sit near the severity ramp, so the name must always show, as drawn |
| b6 | The sheet stops 40dp below the top edge (deviation 1) | Fixed gap | Accept as a value for the maximum sheet height. Add to DS 6 |
| b7 | Delete in the sheet is a tonal "Delete" with undo, not an `error` button (deviation 4, Q6) | As drawn | Accept. It satisfies UI-11 only if the pending-undo offer is State, not an Effect. The snackbar action stays at the owner's 40dp exception |
| b8 | Required metrics may be left empty; "Save" is always enabled; an empty metric is a neutral gap (Q7). The three-tap target holds for a one-step change and for "Same as last time", and a band's upper value takes four (Q8) | As drawn | Accept both. SPEC B1 says the sheet shows "required" metrics, so required means shown, not compulsory. Decide one edge: "Save" with no illness selected should be disabled |
| b9 | Expanded supporting pane is 400dp on the trailing side | New value | Accept; add to DS 10 |
| b10 | Q1 (one illness preselected), Q3 (sheet closes and the user returns), Q4 (empty state with "Add illness") | As described | Accept all |

### (c) New components and icons

| # | Item | Proposed owner |
|---|---|---|
| c1 | Check-in sheet and its illness chips; the dialog and supporting-pane variants | The check-in commit (brief 6), after the metric inputs (brief 4), tracker inputs (brief 5) and severity input (foundation c1) exist |
| c2 | Backfill picker | The date and time picker commit (foundation c4) |
| c3 | New-product and stop-product dialogs | The check-in commit; the product record with it (E2 pulled forward) |
| c4 | Edit and delete: the "Edit check-in" form and the undo snackbar | The check-in commit; snackbar from the design-system commit (foundation c2) |
| c5 | Four icons `ic_product`, `ic_travel`, `ic_repeat`, `ic_time` | One icon commit: add the XML to `composeResources/drawable/`, add `AppIcons` entries, run `checkDrawables` (UI-04) |

## 5. Questions

The designer answered brief Q1 to Q9 and added one question (b1). New from this review:

- **N1.** Frame exports (PNG or PDF) are owed.
- **N2.** No 1440 x 900 frame. The expanded pane may be enough; confirm.
- **N3.** Whether "Save" is enabled when no illness is selected (b8).
- **N4.** Whether the Stress chip survives when the Stress tracker is off (b2).

Invented, not in SPEC: the title wording, "From the last entry", "Stop today", the 400dp pane, the 40dp
top gap, and the product chip text. All are short and neutral and proposed above.

## 6. Not verified

- No frame was rendered; right-to-left and 200% layouts are unchecked for clipping or overlap.
- The Arabic is a machine draft.
- Icon bounds were not computed and `checkDrawables` was not run.
- Dark frames were checked by token scan only.
- The three-tap claim is the designer's count; it was not tested.

## 7. Owner decisions (2026-11-30)

The owner took every recommendation on 2026-11-30 ("go with your recommendations on the design
decisions"). IDs are written `06-bN` in the project documents. Outcomes:

- b1: "Same as last time" stays, shown only once a value differs from the last entry. SPEC B1.
- b2: no Stress chip while the Stress tracker is on; with the tracker off the chip stays (with 05-b7);
  whether it then asks for a level is open (context-trackers section 7). SPEC B1.
- b3: the "Now" chip is the time control.
- b4: for now a product starts today and stops today only, from its own chip; a product list and an
  earlier stop come with the P2 products feature. SPEC E2.
- b5: the selected illness chip uses the accent container pair, `ic_check` and a 2dp accent outline.
  DS 11 (chip exception).
- b6: the sheet stops 40dp below the top edge. DS 6.
- b7: delete in the sheet is tonal, immediate, with Undo; the offer is State (UI-11, as clarified by
  17-b3).
- b8: required metrics may stay empty; "Save" is enabled, except when no illness is selected
  (closes N3). SPEC B1.
- b9: the expanded supporting pane is 400dp on the trailing side. DS 10.
- b10: one illness preselected, the sheet closes after saving, the empty state with "Add illness".

Still open: none of the (b) items. N2 (whether a 1440 x 900 frame is needed) and N1 (exports) remain;
N4 is answered by b2.

Design follow-ups (`docs/designs/FOLLOW-UPS.md`): exports (F14).
