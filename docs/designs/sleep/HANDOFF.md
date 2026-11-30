# Flaremap sleep: hand-off (brief 9 of 17)

Date: 2026-11-30. Frames are on the "09 Sleep" page of the design canvas and, as static HTML, in
`frames/`. Sample data only. Built on briefs 1 to 8.

## 0. Summary

- Drawn: the "Last night" card (morning, confirmed, empty), the sleep editor (new, editing, saving,
  failed, across time zones, the whole scroll), naps (new, editing), delete with undo, plus a medium
  dialog, right-to-left cards and a 200% card.
- Four new icons in `icons/`: `ic_nap`, `ic_waking`, `ic_bedtime`, `ic_wake_time`.
- Everything in section 3 is a proposal until the owner answers it.

## 1. Frames

| Sheet (`frames/<name>.html`) | Frames on it |
|---|---|
| `sleep-phone-light`, `-dark` | `sleepcard-morning`, `-confirmed`, `-empty`; `sleep-new`, `-editing`, `-saving`, `-failed`, `-timezone`, `-editing-full`; `nap-new`, `nap-editing`; `sleep-deleted` |
| `sleep-wide-rtl-200-light` | `sleep-editing-light-medium`, `sleepcard-morning-light-rtl`, `sleepcard-confirmed-light-rtl`, `sleepcard-morning-light-200` |

## 2. Screens

| Part | Spec |
|---|---|
| Card, morning | 2 x 1 bento. "Last night" in `bodySmall`, the duration in `headlineSmall`, "11:10 PM to 6:30 AM" in `bodySmall`, a tonal "Confirm" with `ic_check`. Beneath: five 48dp moon buttons |
| Card, confirmed | The same head with an edit button in place of "Confirm"; a 32dp moon, "Good · 4" in `titleMedium`, and "2 wakings" with `ic_waking` |
| Card, empty | The empty-state shape and tonal "Log sleep" |
| Editor | The check-in's sheet with pinned "Save" (and tonal "Delete" when editing) |
| Dial | A 248dp, 24-hour ring: 12 AM at the top, 6 AM at the right, 12 PM at the bottom, 6 PM at the left. Track 28dp in `surfaceContainerHigh`; the night is a `primaryContainer` arc; two 48dp `primary` handles carry `ic_bedtime` and `ic_wake_time`. The centre shows the duration in `headlineSmall` and "asleep" |
| Time fields | "Bed" and "Wake" as two plain fields under the dial, always present, for screen readers and keyboards |
| Quality | The five moons; the selected one has a 3dp `primary` ring and "4 · Good" is written beneath |
| Extras | "Wakings": the brief 4 count input. "Woke because of": a chip per illness. "Before bed": chips Late meal, Screens, Caffeine |
| Nap | A short sheet: `ic_nap`, "Started" (defaults to now) and "How long" chips: 20 min, 30 min, 45 min, 1 h, Other |

A night belongs to the date of waking. Moons, the dial and its clock labels never mirror.

## 3. Questions and proposals (brief part 9)

1. **One tap.** "Confirm" saves the times alone. Quality is optional and can be added on the card
   before or after.
2. **Dial.** A 24-hour ring with two handles, plus the two plain time fields.
3. **Time zones.** The editor shows each time as the clock read where the person was, and one line:
   "Bed time was in another time zone. The duration counts the real hours slept."
4. **Nap.** A start time and a length.
5. **Card size.** 2 x 1 on phone.
6. **When the card shows.** Proposed: the morning form from the person's usual wake time until it is
   confirmed or the day ends; the confirmed form for the rest of that day.
7. **Deleting a night.** Undo by snackbar.
8. **Regularity.** Not shown on the card. Proposed for Insights (brief 14) in plain words such as
   "Bed time varied by about 40 minutes".

## 4. Deviations

| # | Where | This design | Reason |
|---|---|---|---|
| 1 | Moons on the card and in the editor | 48dp buttons with a 36dp moon | Five 56dp buttons do not fit the card beside its padding; the target stays 48dp |
| 2 | Dial | Sizes in section 2 | New component |
| 3 | Expanded window | Not drawn again | It is the check-in's supporting pane |

## 5. Spoken labels, motion, taps

| Control | Spoken label |
|---|---|
| Dial handles | "Bed time, 11:10 PM"; "Wake time, 6:30 AM". Each is adjustable in 5-minute steps |
| Moon button | "Sleep quality 4 of 5, Good" |
| Card edit button | "Edit last night" |
| Wakings steppers | One fewer; One more |

| Moment | Motion | Reduced motion |
|---|---|---|
| Confirm | The card settles into its confirmed form with the confirm morph | Cross-fade |
| Dial | Handles follow the finger and settle on the fast spatial spring | No overshoot |

The default morning is one tap: "Confirm".

## 6. Not verified

- The artboards were published without being opened or rendered. The dial ring was rendered once
  on its own to check the arc.
- The four icons pass the DS 8 script checks; none was loaded in Android Studio or Compose.
- The Arabic is a machine draft.
