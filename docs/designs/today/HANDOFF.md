# Flaremap Today: hand-off (brief 12 of 17)

Date: 2026-11-30. Frames are on the "12 Today" page of the design canvas and, as static HTML, in
`frames/`. Sample data only. Built on briefs 1 to 11, whose cards it places.

## 0. Summary

- Drawn: Today in every state, the whole scroll, the suspect card and its evidence screen, the
  insight line, edit cards, tablet and desktop in light and dark, right-to-left and 200% font.
- Three new icons in `icons/`: `ic_suspect`, `ic_insight_line`, `ic_hide`.
- This replaces the placeholder Today content used in briefs 3 to 11.
- Everything in section 3 is a proposal until the owner answers it.

## 1. Frames

| Sheet (`frames/<name>.html`) | Frames on it |
|---|---|
| `today-phone-light`, `-dark` | `today-content`, `-content-full`, `-nosuspect`, `-loading`, `-empty`, `-error`, `-refreshing`, `-pastday`, `-flare`; `evidence-content`, `-loading`, `-error`; `editcards-editing`; `suspect-insight-cards` |
| `today-wide-rtl-200-light` | `today-content-light-medium`, `-rtl`, `-200`, `-expanded`, `-large` |
| `today-wide-dark` | `today-content-dark-medium`, `today-content-dark-large` |

## 2. The dashboard

Card order on phone, two columns, 8dp gaps, 16dp margins:

| # | Card | Size | Owner |
|---|---|---|---|
| 1 | Today ring ("Check-ins", 3/4) | 1 x 1 | brief 2 |
| 2 to 4 | Illness pulse, one per illness | 1 x 1 each | brief 2 |
| 5 | Sleep ("Last night") | 2 x 1 | brief 9 |
| 6 | Next treatment | 2 x 1 | brief 10 |
| 7 | Meals today | 2 x 1 | brief 8 |
| 8 | Possible link (suspect) | 2 x 1 | this brief |
| 9 | Insight | 2 x 1 | this brief |

The top bar is brief 3's. The navigation pill and the quick-log button float over the grid, and the
grid has bottom padding so the last card clears them. No card has a filled button.

| Part | Spec |
|---|---|
| Suspect card | `ic_suspect` in `secondary` with "Possible link" in `bodySmall`; the suspect in `titleLarge` ("Dairy"); "Often before worse Eczema days" in `bodySmall`; the confidence bar with its word; `ic_forward`. The whole card is one button |
| Tracker suspect | The same card: "Stress 4 or more", "Often before worse Migraine days" |
| Insight card | `ic_insight_line`, the line in `titleMedium`, the confidence bar with its word. Not a button |
| Evidence screen | `ic_back`, "Dairy and Eczema"; the confidence bar and "Compared with Sam's usual level of 3"; two tiles, "After dairy" and "Without", each a 56dp severity shape with its number and the count of days; "How soon after": three rows (0 to 6 hours, 6 to 24 hours, 24 to 72 hours) with "9 of 12" and a `secondary` bar, the strongest outlined; then `ic_info` and "This shows a pattern, not a cause. It is not medical advice." |
| Edit cards | `ic_close`, "Edit Today"; a row per card with `ic_drag_handle`, its name and a show switch (`ic_hide` marks a hidden one); tonal "Done" |
| Refreshing | The content stays. A small "Updating" pill with the reduced progress indicator sits under the top bar |

States: loading only on first launch; a new person with no illnesses gets the empty-state shape,
"Nothing to track yet" and tonal "Add illness"; an illness not logged today shows "–" and "No entry
yet"; a sparkline breaks at days without an entry.

Below its data gate the suspect card is simply absent (`today-nosuspect`), and so is the insight.

## 3. Questions and proposals (brief part 9)

1. **Today ring.** Check-ins done out of those expected today: one per illness plus one per
   scheduled treatment time, shown as "3/4".
2. **Hiding and reordering.** An "Edit Today" screen, reached from the top bar's Settings and by a
   long press on any card.
3. **Flare mode.** The flare screen from brief 11 replaces Today.
4. **Suspect wording.** "{Suspect}" then "Often before worse {illness} days". For a tracker, the
   level that matters is in the name: "Stress 4 or more". Never "causes" or "triggers".
5. **Evidence.** Section 2.
6. **Refreshing.** Shown while the insight and suspect calculations rerun after new entries.
7. **200% font.** A 1 x 1 tile becomes 2 x 1 (one column) and grows taller. That breaks the "tiles
   keep their aspect" rule on purpose; the rule that text never clips wins.

## 4. Deviations

| # | Where | This design | Reason |
|---|---|---|---|
| 1 | 200% font | Tiles change from 1 x 1 to 2 x 1 and lose their aspect | Question 7 |
| 2 | Evidence bars | A plain `secondary` bar on `outlineVariant`, 8dp | New, small chart |
| 3 | Suspect icon | Two linked rings | The logo is a magnifier with a star; this must look different |
| 4 | "Updating" pill | `surfaceContainerHighest`, `labelMedium` | New |
| 5 | Sleep card on wide windows | Stays 2 x 1 | It holds five moon buttons in the morning |

## 5. Spoken labels and chart summaries

| Control or graphic | Spoken text |
|---|---|
| Suspect card | "Possible link: dairy, often before worse Eczema days, confidence medium. Opens the evidence" |
| Insight card | The line, then "confidence medium" |
| Evidence row | "6 to 24 hours: a worse day followed 9 of 12 times" |
| Edit row | "Reorder Sleep"; "Show Sleep, on" |
| Pulse sparkline | "Eczema, last 7 days, between 2 and 5, now 4" |
| Today ring | "3 of 4 check-ins done" |

## 6. Motion

| Moment | Motion | Reduced motion |
|---|---|---|
| Reorder | The dragged row lifts one tier; others make room on a spring | Cross-fade |
| Pulse value change | The severity shape morphs | Instant |
| Ring | The arc grows to its new length | Instant |

## 7. Not verified

- The artboards were published without being opened or rendered.
- The three icons pass the DS 8 script checks; none was loaded in Android Studio or Compose.
- The Arabic is a machine draft. The evidence numbers are invented samples.
