# Flaremap context trackers: hand-off (brief 5 of 17)

Date: 2026-11-30. Frames are on the "05 Context trackers" page of the design canvas and, as static
HTML, in `frames/`. Sample data only. No new icon.

## 0. Summary

- Drawn: the four tracker input styles (empty, set, disabled), the trackers on and off screen
  (content, loading, error) and the "Context" section as it appears in the check-in, also in
  right-to-left and with larger text.
- The inputs are components; brief 6 places them in the check-in sheet.
- Everything in section 3 is a proposal until the owner answers it.

## 1. Frames

| Sheet (`frames/<name>.html`) | Holds |
|---|---|
| `trackers-inputs-light`, `-dark` | Level scale, counter chips, duration chips, toggle: empty, set, disabled. The Context section: all five trackers, right-to-left, larger text |
| `trackers-phone-light`, `-dark` | `trackers-content`, `trackers-loading`, `trackers-error` |

## 2. Components

| Style | Used by | Spec |
|---|---|---|
| Level scale | Stress | Five 56 x 56 buttons, `large` corners, each a rising-bars glyph over its number (1 to 5). Unselected `surfaceContainerHigh`; selected `primaryContainer` with a 3dp `primary` ring. "Calm" and "Very stressed" under the two ends in `bodySmall` |
| Counter chip | Caffeine, Alcohol, Water | A 48dp-high pill: `ic_remove`, the tracker icon (20dp), name in `labelLarge`, count in `titleMedium` with tabular figures, `ic_add`. At 0: `surfaceContainerHigh`, minus disabled. Above 0: `primaryContainer` / `onPrimaryContainer`. Chips wrap |
| Duration chips | Exercise | Chips 15 min, 30 min, 60 min, Other (the brief 4 duration input with these presets) |
| Toggle | None in the core set | A label and the foundation switch |

Each tracker is headed by its icon and a 1 to 3 word name in `titleMedium`. `ic_exercise` mirrors in
right-to-left; plus and minus keep their meaning and swap sides with the layout.

Trackers on and off: a screen titled with the person ("Sam's trackers"), one row per tracker with
icon, name and switch. No Save button.

## 3. Questions and proposals (brief part 9)

1. **Input style per tracker.** As the brief proposes: Stress level scale, Caffeine, Alcohol and
   Water counter chips, Exercise duration chips.
2. **Stress scale.** A neutral scale of its own, 1 to 5, drawn as rising bars. It uses neither the
   severity star shapes nor the warm ramp, so stress is never read as severity. Tapping the selected
   level again clears it.
3. **Where trackers are turned on.** In Settings, for the active person.
4. **Saving.** Switches save at once.
5. **Drinks and trackers.** Proposed as one record: a drink logged with a meal adds to the same
   Caffeine, Alcohol or Water count for that day. Not drawn; brief 8 owns the meal log.
6. **Stress chip and stress tracker.** Proposed as the same thing: when the Stress tracker is on,
   the check-in shows the level scale and no separate "Stress" chip.
7. **Overlays.** Not answered here; it belongs to briefs 13 and 14.

## 4. Deviations

| # | Where | This design | Reason |
|---|---|---|---|
| 1 | "Shape scale" | A bar-glyph level scale, 1 to 5 | Question 2 |
| 2 | Counter chip | 48dp high, not the 32dp chip | It holds two 48dp-high step buttons |
| 3 | Counter step buttons | 40dp wide | Three chips must fit 328dp in two rows; under the 48dp target width |
| 4 | 200% font | Shown at 150% on the sheet | The Context section at 200% needs the check-in sheet's full width; brief 6 shows it there |

## 5. Spoken labels and motion

| Control | Spoken label |
|---|---|
| Level button | "Level 3 of 5", with the tracker name: "Stress, level 3 of 5" |
| Counter steps | "One less Caffeine"; "One more Caffeine"; the chip reads "Caffeine, 2" |
| Tracker switch | The tracker's name |

| Moment | Motion | Reduced motion |
|---|---|---|
| Counter change | The number ticks up or down | The number swaps with a cross-fade |
| Level selection | The container cross-fades and the ring appears; no shape morph | Colour change only |

## 6. Not verified

- The artboards were published without being opened or rendered.
- The Arabic is a machine draft.
