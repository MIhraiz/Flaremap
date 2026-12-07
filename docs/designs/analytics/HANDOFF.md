# Flaremap Insights: hand-off (brief 14 of 17)

Date: 2026-11-30. Frames are on the "14 Insights" page of the design canvas and, as static HTML,
in `frames/`. Sample data only; every number is invented. Built on briefs 1 to 13.

## 0. Summary

- Drawn: Insights in every state, the "All" view, the overlay picker, plus list and chart side by
  side, right-to-left and 200% font.
- Two new icons in `icons/`: `ic_chart`, `ic_completeness`.
- No AI: the screen shows computed numbers. Owner, 2026-12-07 (plan section 12): the visible summary sentence is removed; each card shows numbers only. The screen-reader text summary stays (A11Y-03) and reads out the card's numbers. Written summaries are planned only for when the user turns on a future local AI coach. Wherever this hand-off shows a visible summary line, show the numbers instead.
- Everything in section 3 is a proposal until the owner answers it.

## 1. Frames

| Sheet (`frames/<name>.html`) | Frames on it |
|---|---|
| `insights-phone-light`, `-dark` | `insights-content`, `-all`, `-notenough`, `-loading`, `-empty`, `-error`, `-refreshing`; `overlays-none`, `overlays-some` |
| `insights-wide-rtl-200-light` | `insights-content-light-expanded`, `-rtl`, `-200` |

## 2. The screen

| Part | Spec |
|---|---|
| Head | "Insights" in `headlineSmall`; filter chips All, Eczema, Migraine, IBS (one selected); the range selector |
| Severity over time | A card titled with the illness and metric ("Eczema · Itch") and `ic_chart`. A line chart: 2.5dp line in the illness accent, round joins; days without entries break the line; a dashed `outlineVariant` baseline at 0 and dotted guides at 5 and 10 with their numbers. An "Overlays" chip with the count of active ones opens the picker |
| Overlays on the chart | Short sleep: `primary` dots under the days it applies to. A treatment start: a 1.5dp vertical line in `onSurfaceVariant`. A legend names each. Never `tertiary` |
| Flares | "2 flares · 10 days" in `titleLarge` and a 16dp track across the range with a `secondary` band per episode |
| By weekday, by time of day | Brief 13's bar cards |
| Days with entries | "27 of 30 days" in `titleLarge` and an 8dp meter, `primary` on `outlineVariant`. Neutral wording |
| Summaries | The visible summary line is removed (owner, 2026-12-07): numbers only. The spoken text stays and reads out the numbers; see section 5 |
| Overlay picker | A bottom sheet: Sleep, Stress, "A food tag", "A treatment start", each a row with a switch. The last two show chips to pick one when on. Tonal "Done" |

States: with too little data each chart is replaced by "Not enough entries in this range yet."; with
no entries at all the screen shows the empty-state shape, "No entries yet" and tonal "Check in".

## 3. Questions and proposals (brief part 9)

1. **"All".** One chart per illness, stacked, each in its own accent with its name. Not one chart
   with every line.
2. **Expanded layout.** A list of the charts on the leading side and the chosen chart large beside
   it.
3. **Line colour.** The illness accent, with the illness name in the card title. Severity colours
   are not used on the line.
4. **Several scale metrics.** The chart shows the first required scale metric, named in the title.
   A metric chip row to switch is the next step; not drawn.
5. **Overlays.** The four in D1: Sleep, Stress, a food tag, a treatment start.

## 4. Deviations

| # | Where | This design | Reason |
|---|---|---|---|
| 1 | Chart guides | Dotted lines at 5 and 10 besides the dashed baseline | A 0 to 10 scale needs reference points |
| 2 | Flare track | Bands on a 16dp track | New, small chart |
| 3 | Time direction in Arabic | The Arabic frame runs right to left; brief 13's ran left to right | Both are to be shown until decided (DS 12) |
| 4 | Axis labels at 200% | They keep their size; the numbers shown and the spoken readout carry the meaning (the visible summary line is removed, owner 2026-12-07) | The numbers and the screen-reader text carry the meaning |

## 5. Chart summaries and spoken labels

Owner, 2026-12-07 (plan section 12): the visible summary sentence is removed; each card shows numbers only. The screen-reader text summary stays (A11Y-03) and reads out the card's numbers. Written summaries are planned only for when the user turns on a future local AI coach. The lines below are the old drafts of the spoken text; each is to be replaced by a numbers readout.

| Chart | Summary |
|---|---|
| Severity over time | "Mostly 2 to 4. A peak of 8 on 23 Nov. Three days without an entry." (to be replaced by a numbers readout) |
| Flares | "9 to 12 Nov (4 days, peak 6) and 21 to 26 Nov (6 days, peak 8)." (to be replaced by a numbers readout) |
| By weekday | "Higher on Saturdays and Sundays." (to be replaced by a numbers readout) |
| By time of day | "Highest in the evening." (to be replaced by a numbers readout) |
| Days with entries | "27 of 30 days have entries" (to be replaced by a numbers readout) |

Filter chips read "Eczema, selected". The overlay chip reads "Overlays, 2 on".

## 6. Motion

A range or overlay change cross-fades the chart; the line may draw in from the start. With reduced
motion it only cross-fades.

## 7. Not verified

- The artboards were published without being opened or rendered.
- The two icons pass the DS 8 script checks; neither was loaded in Android Studio or Compose.
- The Arabic is a machine draft.
