# Flare mode design: review against the brief and the design system

- Date: 2026-11-30.
- Design: brief 11, `docs/designs/briefs/2026-11-29-flare-mode.md`, answered by `HANDOFF.md` in this
  folder (dated 2026-11-30; "brief 11 of 17").
- Compared against: `DESIGN_SYSTEM.md` revision 3 (DS), `SPEC.md` (B6, D3, D8, C1), `standards.md`
  (UI-*, A11Y-*), the foundation review. The brief said Inter and 4dp; DS revision 3 says Atkinson
  Hyperlegible Next and 2dp. The frames use Atkinson Hyperlegible Next and the 6dp step. Those two
  are not deviations.
- Status: report only. No code has changed. Every (b) item needs the owner before code follows it
  (PROC-01, UI-13).

Classes (a), (b) and (c) are used as in `docs/designs/foundation/REVIEW.md`. "Q1" to "Q8" are the
hand-off's section 3, equal to brief part 9.

## 1. What the design pack holds

The pack is `11-flare-mode/results`: 9 files. The results zip repeats them byte for byte.

| Kind | Delivered | Copied here |
|---|---|---|
| Hand-off | `HANDOFF.md` (screens, answers Q1 to Q8, 4 deviations, spoken labels, motion) | Yes, unchanged |
| Frames | 3 static HTML sheets. No PNG or PDF export | No (listed below) |
| Icon masters | 2 SVG: `ic_flare_exit`, `ic_threshold` | Yes, `icons/svg/` |
| Vector drawables | 2 XML | Yes, `icons/xml/` |
| Preview sheet | `icons/preview.png` (24 and 48px, light and dark, default and active) | Yes |
| Archive | `11-flare-mode-results.zip` | No |

HTML artboards found:

- `flare-phone-light.html` and `flare-phone-dark.html`: 14 frames each, identical text: `flare-suggested`,
  `-dismissed`, `-content`, `-saving`, `-saved`, `-failed`, `-autoexit`; `episode-ongoing`, `-ended`,
  `-manual`, `-edited`, `-editing`; `threshold-content`, `threshold-nobaseline`.
- `flare-wide-rtl-200-light.html`: `flare-content-light-medium`, `flare-content-light-rtl`,
  `flare-content-light-200`.

No script, event handler, iframe, image, `@import` or `url()` in any file. Each has one `<link>` to
Google Fonts only. Nothing was opened in a browser.

### Delivered against the brief's deliverables

| Brief item | Status |
|---|---|
| Every screen and state, phone, light and dark | Suggestion (shown, dismissed, accepted), flare screen (content, saving, saved, failed), auto-exit notice, episode (ongoing, ended, manual, edited, editing), threshold (with and without a baseline) |
| Not drawn although part 3 implies it | The **manual** way in: only the suggestion card is drawn, and the "Rough day" chip in the check-in sheet is "proposed, not drawn" (b4). The undo snackbar after "Not a flare" (b7). An episode that was removed |
| Medium, expanded, large | Flare screen as a medium window only. No expanded or desktop frame |
| Right-to-left | The flare screen only. **Not drawn:** episode sheet, threshold screen, suggestion card |
| 200% font | The flare screen only. Its buttons grow to 88dp. **Not drawn:** episode sheet, threshold, suggestion card |
| Walk-through | Captions: tap 1 a value for Itch, tap 2 a value for Redness; two taps. This holds for two required metrics (b1) |
| Icons, preview, deviations, questions, spoken labels | Delivered |

## 2. Comparison

### 2.1 Tokens

- **Colours.** DS values only, apart from derived disabled tints (the "saving" frame's buttons:
  `#9F9B93`, `#E2DFD8`, `#A5A29C` in light; `#6C6961`, `#292823`, `#65625B` in dark): about 10% and
  38% of `onSurface`. DS says 12% (foundation b6). The suggestion card uses `secondaryContainer` and
  `onSecondaryContainer`, never `error`, as the brief asks (DS 3.3).
- **Type, shape, spacing.** DS roles and values (sizes 11 to 44 and 40; radii 4, 8, 12, 16, 20, 28,
  32, `full`). Flare button labels are `headlineSmall` as the brief asks.
- **Elevation.** The pill and quick-log button only. The flare screen itself has no pill.
- **Icon tints.** `onSurface`, `onSurfaceVariant`, `onPrimaryContainer`, `onPrimary` (the check in the
  saved disc), `onSecondaryContainer` (`ic_flare` on the suggestion card), `onErrorContainer`. No
  exception to DS 8.5.
- **Touch targets.** The six flare buttons are 64 or more, and 88 at 200%. The only action under 48 is
  the 40dp snackbar action ("Turn on" in the auto-exit notice), the owner's exception.
- **Motion.** The hand-off says every change is a cross-fade, whatever the system setting (DS 7,
  A11Y-06). Static frames cannot show it.

### 2.2 Screens

| Part | Design | Reference | Class |
|---|---|---|---|
| Suggestion | 2 x 1 card on Today in `secondaryContainer`: `ic_flare`, "Rough day?", one line, tonal "Turn on", text "Not now" | Brief 3.1, DS 3.3 | b4, b10 |
| Flare screen | Replaces Today: `ic_flare`, "Flare mode", the avatar; "Notifications are paused, except treatment reminders."; one question at a time, with "1 of 2" | Brief 3.2 | b2, b5, b6 |
| Flare form | Six full-width buttons (None, 1–2 to 9–10), 64dp minimum, `extraLarge` corners, each with a 48dp severity shape; a tap saves the band's lower value and shows the next question | Brief 3.2, Q3, SPEC B6 | b1, b11 |
| Saved | A 72dp `primary` disc with `ic_check`, "Saved", the values logged, tonal "Log again" | Brief 3.2 | match |
| Exit | Tonal "Exit flare mode" with `ic_flare_exit`, full width, no confirmation | Brief 3.3 | b13 |
| Auto-exit | Snackbar on Today: "Flare mode turned off after 3 calmer days", "Turn on" | Brief 3.3, Q5 | b3 |
| Episode | Sheet: `ic_flare`, "Eczema flare", peak as a 72dp shape with its number, dates or "Ongoing", duration, a source line ("Detected from your entries", "Marked by you", "Edited by you"), tonal "Edit dates" and "Not a flare" | Brief 3.4, SPEC D3 | b7, b9 |
| Episode edit | "Start" and "End" fields, "Cancel", filled "Save" | Brief 3.4 | match |
| Threshold | `ic_back`, "Flare threshold", one line, the severity input showing the value, tonal "Reset to baseline" with `ic_threshold`; without a baseline: "Not enough entries yet for a personal baseline. This is a plain value until there are." | Brief 3.5, SPEC D8 | b8 |
| Copy | "Rough day?", "Eczema is above Sam's usual." No alarm or failure wording | UI-14, brief 7 | match |

## 3. The lists

### (a) Follow the design system, standards or brief

| # | Item |
|---|---|
| a1 | The disabled container in the "saving" frame is about 10%. Build 12% and 38% (DS 11, foundation b6). |
| a2 | Reduced motion is always on in flare mode: no morphs, no springs, cross-fades only, for entering, leaving and every change (DS 7, A11Y-06). The severity shapes on the buttons do not morph. |
| a3 | The flare buttons use a minimum height, not a fixed one, so they grow at 200% (UI-15). The frame shows 88dp at 200%. |
| a4 | The spoken label of a band button is "Itch 5 to 6, saves at once"; the peak shape is "Peak severity 8 of 10" (A11Y-03). |
| a5 | "Turn on" in the auto-exit notice is a snackbar action and may be 40dp high (DS 12, owner exception). The "Turn on" on the suggestion card is 48. |
| a6 | Section 2.1 colours: tints come from tokens, not raw values. |
| a7 | `threshold-nobaseline` draws "Reset to baseline" disabled, which is right: there is no baseline yet (SPEC D8). Keep it disabled until one exists. |

### (b) Needs the owner

| # | Item | Design | Recommendation |
|---|---|---|---|
| b1 | The flare form saves the band's lower value (Q3, deviation 1) | A tap on "5–6" saves 5; even values (2, 4, 6, 8, 10) are unreachable in flare mode; the entry can be edited later. Two taps hold only with two required metrics | Accept the deviation the brief asked for, with two changes. Mark such entries as band entries, so analytics can treat them as a range, and let "Log again" or the editor set an exact value. Ask at most two questions in flare mode (the two most essential required metrics), so the two-tap limit holds |
| b2 | Essential metrics (Q2) | The illness's required metrics, one question each. With several illnesses a person with two illnesses and two metrics each would need four taps | Accept for one illness. Decide for several: recommend flare mode per illness, with the illness that triggered it first |
| b3 | Auto-exit (Q5) | After 3 days in a row with every logged value under the threshold; a day with no entry counts neither way. SPEC B6 says "N symptom-free days" | Keep "under the threshold", because "symptom-free" is rare in chronic illness, with N = 3 and N adjustable. Amend SPEC B6. The alternative is a true zero, which exits almost never |
| b4 | Entering manually (Q1) | The suggestion card is drawn. The "Rough day" chip in the check-in sheet is proposed in the hand-off but not drawn. SPEC B6 says "entered manually ('rough day')" | Ask the designer to draw the manual entry. Recommend the check-in sheet's context row and a "Flare mode" row in Settings (brief 16). The top bar has no room |
| b5 | Treatments in flare mode (cross-area with 10 b7) | The flare screen replaces Today and has no pill; a treatment reminder tap opens Today, whose "Taken" and "Skip" card is not on the flare screen. SPEC B6 keeps med reminders on | Add one line to the flare screen when a dose is due: "Hydrocortisone cream, 8:00 PM" with "Taken", and open that on a reminder tap. One tap, no navigation |
| b6 | No pill or FAB in flare mode (Q4, deviation 3) | "Exit flare mode" is the only way out | Accept (SPEC and DS 9.2 make the collapse optional). It also removes the way to Illnesses and Insights while on |
| b7 | "Not a flare" (Q7) | Removes the episode and stops detection marking those days again; a snackbar offers Undo (not drawn) | Accept. It is "manual edits override detection" (SPEC D3) applied to a removal. Ask for the Undo frame |
| b8 | Where the threshold is set (Q8) | Per illness, from the illness editor and from Settings | Pick one place: the illness editor (brief 4), with Settings linking to it. The threshold is per illness, so it belongs there |
| b9 | Episodes (Q6) | Seen on the illness timeline as a band; a tap opens the sheet; frequency belongs to brief 14 | Accept; depends on brief 13 |
| b10 | The suggestion and "Not now" | "Not now" dismisses the card; nothing says when it returns | Accept. State the rule: once per day, and not again for the same run of days |
| b11 | Severity shapes on the buttons are 48dp (not drawn at DS 3.4's 56dp) | The buttons are 64dp high | Use 56dp if the button still holds it at 200%; otherwise accept 48 and add it to DS 3.4 |
| b12 | Saved copy (deviation 4) | "Saved" and the values only, no encouragement | Accept |
| b13 | `ic_flare_exit` does not mirror (brief) but its arrow points left into a door on the right | Material's logout icon mirrors | Mirror it in right-to-left and add it to the directional list in DS 8.6 |

### (c) New components and icons

| # | Item | Proposed owner |
|---|---|---|
| c1 | `ic_flare_exit` (a door with an arrow) and `ic_threshold` (a line with a rising trace across it). One path each, 24 x 24, `#000000`, round caps, inside the central 20 x 20; XML equals SVG for both. `ic_threshold` is not easy to read at 24px (preview) | One icon commit, as foundation c8; run `checkDrawables` (UI-04) |
| c2 | Flare form (six band buttons, shape and label); flare screen; saved state with the 72dp disc; the suggestion card; the episode sheet with the 72dp peak shape; episode date edit; threshold screen (reuses the check-in severity input); the auto-exit snackbar | The flare-mode commit (B6, D3, D8). The suggestion card is placed by the Today commit (12) |
| c3 | Dependencies, not copied: the severity input (brief 6), `ic_flare`, the date picker, the illness timeline (brief 13) | Their own lanes |

## 4. Questions: the design's answers and new questions

| Brief Q | Design's answer | Class |
|---|---|---|
| Q1 "Rough day" | Suggestion card on Today; a chip in the check-in sheet (not drawn) | b4 |
| Q2 essential metrics | The required metrics, one question each | b2 |
| Q3 two taps | One tap per metric, band lower value | b1 |
| Q4 flare bar | Not used | b6 |
| Q5 auto-exit | 3 calmer days, under the threshold | b3 |
| Q6 where episodes are seen | Illness timeline | b9 |
| Q7 removing an episode | "Not a flare", with Undo | b7 |
| Q8 threshold | Per illness, illness editor and Settings | b8 |

New questions:

- **n1.** The suggestion's "Not now": how long before it is offered again (b10)?
- **n2.** Does a flare episode end when flare mode exits, or by the episode's own detection (the
  episode ended, flare mode still on)?
- **n3.** "Log again" saves a second entry the same day. Is a second entry the intended outcome?

## 5. Invented beyond SPEC

- The flare form's one tap per question, and "1 of 2".
- "Not a flare" as the way to remove an episode, and its effect on detection (b7).
- "Auto-exit after 3 calmer days", the 3, and "calmer" (b3).
- "Log again" on the saved state.
- The source line on an episode ("Detected", "Marked by you", "Edited by you").
- The threshold's location (b8).

SPEC B6 asks for huge one-tap buttons, only essential metrics, reduced animation, notifications paused
except meds, a manual or suggested start, and an exit by tap or after N symptom-free days. All are
drawn except the manual start, and N symptom-free days is changed (b3, b4).

## 6. Not verified

- **No frame was rendered.** The hand-off says the artboards were published without being opened.
  Clipping, overlap and order in the RTL and 200% frames are not confirmed.
- **The 200% frame** shows the flare screen only, with the button labels at 48sp. The episode,
  threshold and suggestion card at 200% are not drawn.
- **Icons** were read by eye and by script; `checkDrawables` and Android Studio were not run.
- **Arabic** is a machine draft.
- Motion in flare mode cannot be seen in static frames.
- No PNG or PDF export of the frames exists; those are still owed.

## 7. Owner decisions (2026-11-30)

The owner took every recommendation on 2026-11-30 ("go with your recommendations on the design
decisions"), including every "accept as proposed" item. Outcomes:

- 11-b1: one tap saves the band's lower value; such entries are marked as band entries and can be
  set exactly later; at most two questions in flare mode. SPEC B6.
- 11-b2: flare mode per illness; with several, the triggering one first. SPEC B6.
- 11-b3: automatic exit after N days in a row under the threshold, N = 3 and adjustable, instead of
  "N symptom-free days". SPEC B6.
- 11-b4: the manual way in is a chip in the check-in sheet's context row and a "Flare mode" row in
  Settings; the designer is asked to draw it. SPEC B6.
- 11-b5: a due dose shows one line with "Taken" on the flare screen, and a reminder tap opens it.
  SPEC B6.
- 11-b6: no pill or FAB in flare mode. SPEC navigation section, DS 9.2.
- 11-b7: "Not a flare" removes an episode with Undo; the Undo frame is asked for. SPEC B6.
- 11-b8: the threshold is set in the illness editor only; Settings links to it. SPEC B6.
- 11-b9: episodes on the illness timeline.
- 11-b10: "Not now" returns once a day at most. SPEC B6.
- 11-b11: 56dp shapes on the buttons if they fit at 200%, otherwise 48dp. DS 3.4; owner test DR3.
- 11-b12: "Saved" and the values only.
- 11-b13: `ic_flare_exit` mirrors in right-to-left. DS 8.6.

Still open: none of the (b) items. The section 4 questions n2 (does an episode end when flare mode
exits) and n3 (is "Log again" a second entry) remain open; n1 is answered by b10.

Design follow-ups (`docs/designs/FOLLOW-UPS.md`): the manual entry (F4), the "Not a flare" Undo
(F5), the due-dose line (F10), the episode, threshold and suggestion card at 200% and in
right-to-left (F13), exports (F14).
