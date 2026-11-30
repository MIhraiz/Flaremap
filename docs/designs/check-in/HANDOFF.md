# Flaremap quick check-in: hand-off (brief 6 of 17)

Date: 2026-11-30. Frames are on the "06 Check-in" page of the design canvas and, as static HTML,
in `frames/`. Sample data only. Built on briefs 1 to 5.

## 0. Summary

- Drawn: the check-in sheet in every state, the tap walk-through, the backfill time picker, new
  product (create and stop), editing and deleting an entry, plus the medium dialog, the expanded
  supporting pane, right-to-left and 200% font.
- Four new icons in `icons/`: `ic_product`, `ic_travel`, `ic_repeat`, `ic_time` (SVG and XML).
- Everything in section 4 is a proposal until the owner answers it.

## 1. Frames

| Sheet (`frames/<name>.html`) | Frames on it |
|---|---|
| `checkin-phone-light`, `-dark` | `checkin-content`, `-several`, `-first`, `-saving`, `-failed`, `-empty`, `-loading`, `-content-full` (the whole scroll); `walk-1-open`, `walk-2-adjust`, `walk-3-save`; `backfill-past`, `backfill-limit`; `product-name`, `product-created`, `product-stop`; `entry-edit`, `entry-deleted` |
| `checkin-wide-rtl-200-light` | `checkin-content-light-medium` (560dp dialog), `-expanded` (supporting pane), `-rtl`, `-200` |

## 2. The sheet, top to bottom

| Part | Spec |
|---|---|
| Sheet | `surfaceContainerLow`, 32dp top corners, 36 x 4 handle in `outlineVariant`, scrim 35% light and 55% dark. It stops 40dp below the top edge. Content scrolls; the footer does not |
| Title | "How is Sam?" for someone cared for, "How are you?" for "me", in `headlineSmall` |
| Illness chips | Unselected: `surfaceContainerHigh` with the accent as a dot. Selected: the accent `container` / `onContainer` pair, `ic_check`, and a 2dp outline in the accent. Several can be selected |
| Per selected illness | The illness name in `titleSmall`, a tonal "Same as last time" button with `ic_repeat`, then each required metric: its name in `titleMedium`, "From the last entry" in `bodySmall` when prefilled, and its input from brief 4 |
| Time and quick context | Chips: "Now" with `ic_time` (opens the backfill picker), "New product" with `ic_product`, "Travel" with `ic_travel` |
| Trackers | The Context section from brief 5, for the trackers that are on |
| Note | The brief 4 note input |
| Footer | "Save", filled, 56dp, full width, above a 1dp `outlineVariant` line |

States: saving shows the disabled button with "Saving". A failed save shows an `errorContainer`
banner at the top and keeps every value. With no illnesses the sheet shows the empty-state shape,
"No illnesses yet" and a filled "Add illness". The first ever entry has empty inputs and no "Same
as last time".

## 3. Other parts

| Part | Spec |
|---|---|
| Backfill picker | A 328dp dialog: "Entry time", the chosen time in `headlineSmall`, Date and Time tabs, one month. Days more than 30 days back are disabled and the previous-month button is disabled at the limit; no warning text. "Now" resets it |
| New product | A 312dp dialog: name field, "Started" with a "Today" chip, "Cancel" and a filled "Add". Afterwards the chip shows the product name, selected |
| Stop a product | Tapping the product's chip opens a dialog with its start date and a tonal "Stop today" |
| Edit an entry | The same sheet titled "Edit check-in", with a tonal "Delete" (with `ic_delete`) beside "Save" |
| Delete | The entry goes at once and a snackbar offers "Undo" |
| Medium | The sheet content in a centred 560dp dialog |
| Expanded and larger | A 400dp supporting pane on the trailing side; the screen stays visible beside it |

## 4. Questions and proposals (brief part 9)

1. **One illness.** Its chip is preselected and its metrics show at once.
2. **Stress chip.** The same thing as the Stress tracker (brief 5, question 6): no separate chip.
   "Travel" is a plain flag on the entry.
3. **After saving.** The sheet closes and the user is back where they were.
4. **No illnesses.** Section 2.
5. **Stopping a product.** From its chip in the check-in: tap the chip, tap "Stop today". A product
   list belongs to the later products feature.
6. **Delete.** Undo by snackbar, no confirmation.
7. **Required metrics.** Proposed: they may be left empty. "Save" is always enabled; an empty
   metric is a neutral gap.
8. **Three-tap target.** It holds when the value moves by one step: quick-log button, plus or
   minus, "Save". Choosing a band's upper value from scratch takes four (button, band, band,
   "Save"). Because values are prefilled, saving an unchanged day takes two.
9. **Product start date.** Today.

One more: with prefilled values, "Same as last time" changes nothing on a fresh sheet. It earns its
place only after the user has changed something and wants the last values back. Keep it, or drop
it and rely on prefill?

## 5. Deviations

| # | Where | This design | Reason |
|---|---|---|---|
| 1 | Sheet height | Fixed 40dp gap above the sheet | The content is long; "Save" must stay reachable |
| 2 | Selected illness chip | Accent container pair, check and a 2dp accent outline | Never colour alone |
| 3 | Time | A "Now" chip in the context row | The brief gives no control for it |
| 4 | Delete in the sheet | A tonal button, not the `error` roles | It offers undo, so it needs no confirmation |
| 5 | 200% frame | The severity input keeps its size; only text grows | The shape and buttons are fixed sizes (DS 6) |

## 6. Spoken labels, motion, taps

| Control | Spoken label |
|---|---|
| Illness chip | "Eczema, selected" |
| "Now" chip | "Entry time, now" |
| Product chip | "New product", or "New moisturiser, started 30 Nov" |
| Severity steppers and bands | As in brief 2 |
| Saved mark | "Saved" |

| Moment | Motion | Reduced motion |
|---|---|---|
| Open | The quick-log button morphs into the sheet | The sheet fades in |
| Value change | The shape morphs between bands and steps colour on every value, with a light tick | Instant shape change; no haptic on desktop |
| Save | "Save" morphs to a circle with `ic_check`, a confirm haptic, then the sheet closes | The label cross-fades to the check |

Walk-through A (adjust): quick-log button, plus, "Save": 3 taps. Walk-through B: quick-log button,
"Same as last time", "Save": 3 taps. Starting a product: chip, "Add" (name typed): 2 taps. Stopping
one: chip, "Stop today": 2 taps.

## 7. Not verified

- The artboards were published without being opened or rendered.
- The four icons pass the DS 8 script checks; none was loaded in Android Studio or Compose.
- The Arabic is a machine draft.
