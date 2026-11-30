# Flaremap flare mode and episodes: hand-off (brief 11 of 17)

Date: 2026-11-30. Frames are on the "11 Flare mode" page of the design canvas and, as static HTML,
in `frames/`. Sample data only. Built on briefs 1 to 10.

## 0. Summary

- Drawn: the flare-mode suggestion (shown, dismissed, accepted), the flare screen (content, saving,
  saved, failed), the auto-exit notice, the episode record (ongoing, ended, manual, edited, editing),
  the flare threshold (with and without a baseline), plus a medium window, right-to-left and 200%.
- Two new icons in `icons/`: `ic_flare_exit`, `ic_threshold`.
- The flare form in section 2 is a deviation from the standard severity input, as the brief asks.
- Everything in section 3 is a proposal until the owner answers it.

## 1. Frames

| Sheet (`frames/<name>.html`) | Frames on it |
|---|---|
| `flare-phone-light`, `-dark` | `flare-suggested`, `-dismissed`, `-content`, `-saving`, `-saved`, `-failed`, `-autoexit`; `episode-ongoing`, `-ended`, `-manual`, `-edited`, `-editing`; `threshold-content`, `threshold-nobaseline` |
| `flare-wide-rtl-200-light` | `flare-content-light-medium`, `flare-content-light-rtl`, `flare-content-light-200` |

## 2. Screens

| Part | Spec |
|---|---|
| Suggestion | A 2 x 1 card on Today in `secondaryContainer` / `onSecondaryContainer`: `ic_flare`, "Rough day?", one line, "Turn on" (tonal on `surface`) and "Not now" (text). Never the `error` roles |
| Flare screen | Replaces Today while flare mode is on. Head: `ic_flare`, "Flare mode", the person's avatar. One line: "Notifications are paused, except treatment reminders." Then one question at a time |
| Flare form | The question in `headlineSmall` ("Itch right now?") with "1 of 2". Six full-width buttons, 64dp minimum, `extraLarge` corners, `surfaceContainer`: "None", "1–2", "3–4", "5–6", "7–8", "9–10" in `headlineSmall`, each with its 48dp severity shape. A tap saves that metric and shows the next question |
| Saved | A 72dp `primary` disc with `ic_check`, "Saved", the values logged, tonal "Log again" |
| Exit | A tonal "Exit flare mode" with `ic_flare_exit`, full width, at the bottom of every flare frame. No confirmation |
| Auto-exit | A snackbar on Today: "Flare mode turned off after 3 calmer days", with "Turn on" |
| Episode | A bottom sheet: `ic_flare`, "Eczema flare"; the peak as a 72dp severity shape with its number; the dates (or "Ongoing"); the duration; one line saying where it came from; tonal "Edit dates" and "Not a flare" |
| Episode edit | "Start" and "End" fields, "Cancel" and a filled "Save". Manual dates replace detected ones |
| Threshold | `ic_back`, "Flare threshold"; one line; the severity input showing the value; tonal "Reset to baseline" with `ic_threshold` |

Flare mode shows no morphs and no springs, whatever the system setting.

## 3. Questions and proposals (brief part 9)

1. **"Rough day".** The suggestion card on Today, and a "Rough day" item in the check-in sheet's
   context chips. Only the card is drawn.
2. **Essential metrics.** The required metrics of each illness, one question each.
3. **Flare form.** One tap per metric: a band button saves the band's lower value (1, 3, 5, 7, 9)
   at once and moves on. With two required metrics a full flare check-in is two taps. Exact even
   values are not reachable in flare mode; the entry can be edited later.
4. **Flare bar.** Not used. The flare screen has no navigation pill; "Exit flare mode" is its way
   out.
5. **Auto-exit.** After 3 days in a row with every logged value under the threshold. A day with no
   entry does not count either way.
6. **Where episodes are seen.** On the illness timeline (brief 13) as a band; a tap opens this
   sheet. Flare frequency belongs to brief 14.
7. **Removing an episode.** "Not a flare" removes it and stops detection from marking those days
   again. A snackbar offers undo.
8. **Where the threshold is set.** Per illness, from the illness editor and from Settings.

## 4. Deviations

| # | Where | This design | Reason |
|---|---|---|---|
| 1 | Severity entry in flare mode | Six one-tap band buttons, lower value saved | The two-tap limit (question 3) |
| 2 | Flare buttons | 64dp minimum, not 56 | "Preferably larger" |
| 3 | Shell | No pill or FAB in flare mode | One job on the screen (question 4) |
| 4 | Saved copy | "Saved" and the values only | No encouragement wording was specified, so none is added |

## 5. Spoken labels, motion, taps

| Control | Spoken label |
|---|---|
| Band button | "Itch 5 to 6, saves at once" |
| Exit | "Exit flare mode" |
| Peak shape | "Peak severity 8 of 10" |

Entering, leaving and every change in flare mode is a cross-fade. Walk-through: tap a value for
Itch, tap a value for Redness. Two taps.

## 6. Not verified

- The artboards were published without being opened or rendered.
- The two icons pass the DS 8 script checks; neither was loaded in Android Studio or Compose.
- The Arabic is a machine draft.
