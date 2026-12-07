# Flaremap illness detail: hand-off (brief 13 of 17)

Date: 2026-11-30. Frames are on the "13 Illness detail" page of the design canvas and, as static
HTML, in `frames/`. Sample data only. Built on briefs 1 to 12.

## 0. Summary

- Drawn: the header (with and without a baseline), the Timeline, Patterns, Treatments and Photos
  tabs in their states, a photo full screen and its delete confirmation, the good-day setting, plus
  list and detail side by side, right-to-left and 200% font.
- Four new icons in `icons/`: `ic_baseline`, `ic_good_day`, `ic_heatmap`, `ic_timeline`.
- Everything in section 3 is a proposal until the owner answers it.

## 1. Frames

| Sheet (`frames/<name>.html`) | Frames on it |
|---|---|
| `detail-phone-light`, `-dark` | `timeline-content`, `-loading`, `-empty`, `-error`; `header-nobaseline`; `patterns-content`, `-weekly`, `-loading`, `-notenough`; `treatments-content`; `photos-content`, `-empty`, `-loading`, `-error`; `photo-open`, `photo-delete`; `goodday-entry` |
| `detail-wide-rtl-200-light` | `timeline-content-light-expanded`, `patterns-content-light-rtl`, `timeline-content-light-200` |

## 2. Screens

| Part | Spec |
|---|---|
| Top bar | `ic_back`, a 16dp dot in the illness accent, the name in `headlineSmall`, `ic_calendar` (go to date), `ic_more` |
| Status | A 112dp severity shape for the latest value with its number in `displayLarge`. Beside it: "Now" in `bodySmall`, "+2 vs usual" in `titleMedium` with `ic_baseline`, "Usual 4" in `bodySmall`. Without a baseline: "No usual level yet" and no delta |
| Range | The range selector, applied to every tab |
| Tabs | Four connected segments: Timeline, Patterns, Treatments, Photos, 48dp high, labels in `labelMedium` at 600 weight; the selected one in `primaryContainer` |
| Timeline | Day headings in `titleSmall` ("Today · Mon 30 Nov"). Rows: a check-in (40dp severity shape, time and metric, value in `titleLarge`), a treatment, a meal, a night. A flare start is a `secondaryContainer` band with `ic_flare`. Days without entries are one dashed, neutral line: "26 and 27 Nov · no entries". Every row opens its editor |
| Patterns | Overlay chips; a card "Itch by day" with a month of 40dp heatmap cells, Monday first; "By weekday" and "By time of day" as bar cards in the illness accent with the value above each bar. Each card ends with a one-line summary (the visible line is removed and replaced by numbers only, owner 2026-12-07; the spoken text stays) |
| Overlay | A selected overlay marks its days with an 8dp `onSurface` dot in the cell corner, explained by a legend line |
| Long ranges | Beyond 90 days one cell is a week's median; beyond a year, a month's |
| Treatments | Brief 10's rows for this illness and a tonal "Add treatment" |
| Photos | A three-column grid of 104dp tiles with the date beneath; a tap opens the photo full screen on a dark ground with its date and `ic_delete` |
| Good day | A short sheet: `ic_good_day`, "Sam's good day", one line, the severity input, "Save" |

## 3. Questions and proposals (brief part 9)

1. **Delta wording.** "+2 vs usual" and "-1 vs usual", signed as the number moved. No colour and no
   "better" or "worse": for a higher-is-better metric the same wording stays true.
2. **Treatments and illnesses.** Linked (brief 10, question 1); this tab filters by the link.
3. **Good day.** One value per illness: "A good day is Itch at or under 2". Set from the More menu.
4. **Backfill from the timeline.** Days older than 30 days are read-and-edit; no "add" there.
5. **Which metric.** The first required scale metric in the illness's order. The heatmap's title
   names it ("Itch by day").
6. **Overlays.** Drawn with four: Short sleep, Stress, a food tag (Dairy), Treatment start, the D1
   list. Exercise, caffeine, alcohol and water are left out until the owner decides.

## 4. Deviations

| # | Where | This design | Reason |
|---|---|---|---|
| 1 | Tab labels | `labelMedium` at 600 weight, not `labelLarge` | Four labels must fit 328dp |
| 2 | Heatmap cell | 40dp on this screen (32dp in brief 2) | A month fills the card width |
| 3 | Bar charts | 6dp-cornered bars in the illness accent, value above | DS 11 defines only line charts |
| 4 | Photo viewer | A fixed dark ground `#0F0E09` in both themes | Photos read best on dark |
| 5 | Charts in right-to-left | Left-to-right in the Arabic frame | Direction is undecided (DS 12) |

## 5. Spoken labels and chart summaries

Owner, 2026-12-07 (plan section 12): the visible summary sentence is removed; each card shows numbers only. The screen-reader text summary stays (A11Y-03) and reads out the card's numbers. Written summaries are planned only for when the user turns on a future local AI coach. The weekday and time-of-day lines in the table below are old drafts, each to be replaced by a numbers readout.

| Control or graphic | Spoken text |
|---|---|
| Status shape | "Itch now 6 of 10, 2 above usual" |
| Timeline row | "Check-in, 7:30 AM, Itch 6. Opens for editing" |
| Photo tile | "Photo, 23 Nov" |
| Heatmap | "Itch by day, November: mostly 2 to 4, a rise to 8 on the 23rd, three days without an entry" |
| Weekday chart | "Higher on Saturdays and Sundays" (to be replaced by a numbers readout) |
| Time-of-day chart | "Highest in the evening" (to be replaced by a numbers readout) |

## 6. Motion

| Moment | Motion | Reduced motion |
|---|---|---|
| Tab change | Cross-fade, with an optional slide in the reading direction | Cross-fade |
| Range change | Charts cross-fade to the new range | The same |

## 7. Not verified

- The artboards were published without being opened or rendered.
- The four icons pass the DS 8 script checks; none was loaded in Android Studio or Compose.
- The Arabic is a machine draft.
