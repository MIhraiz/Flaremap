# Design reviews 03 to 07: owner decisions in one place

- Date: 2026-11-30. Report only; no code changed.
- Source: the five reviews in `docs/designs/app-shell/`, `illness-profiles/`, `context-trackers/`,
  `check-in/` and `onboarding-people/` (each `REVIEW.md`). Item numbers below are theirs. Answer by
  number, for example "03 b3: accept".
- Differences caused only by the briefs' Inter font and 4dp grid (DS revision 3 uses Atkinson
  Hyperlegible Next and 2dp) are not listed; the designer used Atkinson Hyperlegible Next.
- Every area still owes PNG or PDF exports of its frames (HTML only so far), and the missing frames
  named in each review.

## 03 App shell (`app-shell/REVIEW.md`)

| # | Decision | Recommendation |
|---|---|---|
| b1 | Rail sizes not in DS 9.3 (80dp floating, 220dp docked, 32dp corners, 56 x 32 indicator, 56dp items) | Accept; add to DS 9.3 |
| b2 | Extended FAB "Log", 56dp high (DS says 64) | Accept 56 and "Log" |
| b3 | Desktop navigation follows window size class (DS 9.3 says always docked) | Accept; amend DS 9.3 (UI-09) |
| b4 | Top-bar avatar drawn 40dp in a 48dp button | Use 48 |
| b5 | "Today" chip to leave a past day | Accept |
| b6 | Switcher status dot: "Logged today" / "Not yet today" | Accept; define as an entry dated today |
| b7 | Switcher on wider windows: 320dp menu under the avatar | Accept (level 2 shadow per DS) |
| b8 | Range picker with no entries | Accept |
| b9 | 4% row tint on the active person | Drop it |
| b10 | "Add entry" on past days; SPEC leaves older than 30 days open | Show within 30 days, hide beyond |
| b11 | Expressive options: progress ring, travelling indicator | Ship the travelling indicator; skip the ring |
| b12 | Shortcuts: Ctrl or Cmd with 1, 2, 3, and N for quick log | Accept |
| b13 | Hidden people: no hint in the switcher | Accept |
| b14 | Three destinations only | Accept |
| b15 | Frames grouped on sheets | Accept |

## 04 Illness profiles (`illness-profiles/REVIEW.md`)

| # | Decision | Recommendation |
|---|---|---|
| b1 | Identity shape for illnesses (DS 15.2): four-shape picker drawn | Adopt a picker without a circle (circle is severity band 1) |
| b2 | 38 body regions drawn; SPEC says about 30 | Use 30: merge hands into forearms and feet into lower legs; freeze ids first |
| b3 | Bristol buttons 40 x 64 fail the 48dp target | Two rows (4 and 3) |
| b4 | Archived illnesses under an "Archived" heading, read-only editor with "Restore" | Accept |
| b5 | Direction only for Scale, Count, Duration; Count has a unit; body-area severity always on | Accept; store direction as not applicable for the rest |
| b6 | `ic_flip` delivered but unused | Do not import |
| b7 | Camera panel `#0F0E09` in both themes | Accept |
| b8 | New sizes: 40dp list shape, 72dp row, 72dp shutter | Accept; add to DS 6 |
| b9 | Failed-save banner (`errorContainer`) is a new component | Accept |
| b10 | Q2, Q3, Q5, Q8 to Q15 as answered in the hand-off (list content, template preview, explanatory line, chips, Bristol glyph and number, desktop file picker, privacy line, 560dp dialog, no confirm on photo discard, tonal "Add illness") | Accept all |
| b11 | Bristol has no words, only the number | Ask whether a one-word help line is wanted |

## 05 Context trackers (`context-trackers/REVIEW.md`)

| # | Decision | Recommendation |
|---|---|---|
| b1 | Stress level glyph (rising bars) is drawn inline and not delivered | Draw it in code, like severity shapes (DS 8.4) |
| b2 | Stress scale: neutral 1 to 5, no star shapes, tap again clears | Accept |
| b3 | Counter step buttons 40dp wide fail the 48dp target | One full-width row per tracker with 48 x 48 steps, or grant an exception with a test |
| b4 | Counter chip 48dp high against the 32dp chip token | Accept 48; add to DS 11 |
| b5 | Trackers are switched in Settings per active person; switches save at once | Accept |
| b6 | Drinks logged with a meal and the Caffeine, Alcohol and Water trackers are one record | Accept |
| b7 | Stress chip and Stress tracker are the same; the frames show no chip | Accept, but keep the quick chip as a levelless flag when the tracker is off (SPEC B1). Decide once with check-in b2 |
| b8 | Overlays for trackers: SPEC B4 and D1 disagree | Keep open; SPEC conflict, for briefs 13 and 14 |
| b9 | 200% frame is at 150% | Ask for a real 200% frame, or confirm it in check-in |
| b10 | Sample "Fasting" toggle tracker | Accept as sample; build the toggle when a tracker needs it |

## 06 Check-in (`check-in/REVIEW.md`)

| # | Decision | Recommendation |
|---|---|---|
| b1 | "Same as last time" does nothing next to prefilled values; SPEC B1 asks for both | Keep it, shown only when a value differs from the last entry |
| b2 | No Stress chip in the frames | Accept, with the tracker-off exception (05 b7) |
| b3 | "Now" chip as the time control | Accept |
| b4 | Products: stop from the chip, start date today, stop date today only | Accept for now; a product list and backdated stop belong to the products feature |
| b5 | Selected illness chip uses the accent pair, check and 2dp accent outline (DS 11 says `primaryContainer`) | Accept |
| b6 | Sheet stops 40dp below the top edge | Accept; add to DS 6 |
| b7 | Delete in the sheet is tonal with undo, not `error` | Accept; the undo offer must be State (UI-11) |
| b8 | Required metrics may stay empty; "Save" always enabled; band upper value takes four taps | Accept; disable "Save" when no illness is selected |
| b9 | 400dp supporting pane on expanded windows | Accept; add to DS 10 |
| b10 | One illness preselected; sheet closes after save; empty state with "Add illness" | Accept |

## 07 Onboarding and people (`onboarding-people/REVIEW.md`)

| # | Decision | Recommendation |
|---|---|---|
| b1 | "Other" row; no selection makes "Next" act as "Skip", leaving no illness | Accept; "Add illness" in the empty state is the way in |
| b2 | Crash-reporting switch on step 3 with the line "Off unless you turn it on. No health data." | Accept placement; rewrite the line to say who receives reports and what they hold, after checking what Crashlytics collects |
| b3 | `ic_crash_report` is a pulse in a square, which suggests health data | Ask for a bug or warning picture, or keep and name it in text |
| b4 | One 8:00 PM reminder; permission asked on "Start"; desktop copy still says "Your phone" and SPEC leaves desktop notifications open | Accept timing; fix desktop copy; decide desktop notifications; step 3 sets the evening prompt time (B10) |
| b5 | Skip on step 3 sets no reminder (SPEC A3 says "sensible defaults") | Accept |
| b6 | Progress marks: bar for the current step, dots for the others, "1 of 3" | Accept |
| b7 | Template rows 56dp with 20dp corners (`largeIncreased` is the FAB's) | Accept 56dp; use `large` (16) corners |
| b8 | Person colour from the seven accents; no person shape; sharing an accent with an illness | Accept; shape follows illness-profiles b1 |
| b9 | The last person cannot be deleted | Accept; confirm that "Me" can be deleted while others remain |
| b10 | People managed from the switcher and from Settings | Accept |
| b11 | No logo on onboarding (placeholder option only) | Accept |
| b12 | First-check-in frame lists Migraine after only Eczema was picked | Frame error; ignore |

## Cross-area decisions to make once

- **Stress chip when the tracker is off:** 05 b7, 06 b2.
- **Identity shapes:** 04 b1 (illnesses) then 07 b8 (people); DS 15.2.
- **Touch-target failures:** 04 b3 (Bristol), 05 b3 (counter steps). Both recommended to be fixed in the
  layout, not by exception.
- **New DS 6, 9.3 and 10 values** to record once accepted: 03 b1, b2, 04 b8, 05 b4, 06 b6, b9.

## Owner decisions (2026-11-30)

The owner answered on 2026-11-30: "go with your recommendations on the design decisions". Every item
above is decided as its Recommendation column says. Each area's `REVIEW.md` lists the outcomes in its
section 7. The project documents write the IDs as `03-b1`. Points settled once for several areas:

- **Stress chip:** with the Stress tracker on, the level scale replaces the chip; with it off, the
  chip stays (05-b7, 06-b2); whether it then asks for a level is open (below).
- **Two-form recommendations:** the lead form is taken: the counter rows (05-b3), the
  `ic_crash_report` redraw (07-b3).
- **Identity shapes:** a picker without a circle, for illnesses and people (04-b1, 07-b8); the fourth
  shape is still to be drawn.
- **Touch targets:** fixed in the layout, not by exception: Bristol in two rows (04-b3), one counter
  row per tracker with 48dp steps (05-b3); the 48dp height of 05-b4 applies to that row.
- **Overlays (05-b8):** closed by 13-b8 and 14-b5: the D1 four in P1.
- **Crash reporting (07-b2):** the placement is accepted, but no switch appears until a reporting SDK
  is approved, because 16-b2 keeps ADR 0008's model.

Still open for the owner:

- 04-b11: whether Bristol gets a one-word help line.
- 05-b7: whether the Stress chip asks for a level when the Stress tracker is off (recommended: a
  flag without a level).
- 07-b2: the crash-reporting line, once an SDK is approved and the owner has checked what it collects.
- 07-b9: whether "Me" can be deleted while other people remain (recommended: yes).
- 07-b4: on desktop, whether onboarding step 3 shows a neutral note or is skipped.

Design follow-ups (frames and icons for the next round) are in `FOLLOW-UPS.md`: from these areas the
fourth identity shape, the Duration "Other" input, real 200% frames (05-b9 and the missing ones),
the crash and log screen, the `ic_crash_report` redraw (07-b3) and exports. `ic_flip` is not
imported (04-b6).

Documents changed (each change carries "(owner, 2026-11-30; design review <ID>)"):

- `DESIGN_SYSTEM.md`: 3.1 theme-independent ground (04-b7); 3.4 sizes (04-b8); 5.3 identity shapes
  (04-b1, 07-b8); 6 sizes (03-b2, 04-b8, 06-b6); 8.6 not imported (04-b6); 9.2 options (03-b11);
  9.3 desktop navigation and rail sizes (03-b1, 03-b3); 10 check-in pane and shortcuts (06-b9,
  03-b12); 11 chip exception (06-b5), level scale (05-b1, 05-b2), counter row (05-b3, 05-b4), Bristol
  input (04-b3), failed-save banner (04-b9), person switcher (03-b6, 03-b7, 03-b9), onboarding
  progress and template row (07-b6, 07-b7); 15.2 and 15.7 closed (04-b1, 07-b8, 03-b14).
- `SPEC.md`: A1 (07-b8, 07-b9), A2 (04-b1, 04-b3, 04-b5), A3 (07-b1, 07-b4, 07-b5), B1 (05-b7,
  06-b1, 06-b2, 06-b8), B2 (05-b6), B4 (05-b2, 05-b5, 05-b8), C3 (03-b6, 03-b13), C4 (03-b10), E1
  (04-b2), E2 (06-b4), navigation section (03-b14), locked decision (07-b2), open items.
- `adr/0008-logging-and-crash-report.md`: "Confirmed for the screens" (07-b2 with 16-b2).
- `UNVERIFIED.md`: owner tests DR2 (04-b3, 05-b3), DR11 (03-b12), DR12 (03-b4).
