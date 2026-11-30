# Flaremap meals and drinks: hand-off (brief 8 of 17)

Date: 2026-11-30. Frames are on the "08 Meals" page of the design canvas and, as static HTML, in
`frames/`. Sample data only. Built on briefs 1 to 7.

## 0. Summary

- Drawn: the log-meal sheet in every state, the two-tap repeat, ingredient tags (list, rename,
  remove), usual meals and favorites, the meal photo states, the Diet snapshot card, plus a medium
  dialog, right-to-left and 200% font.
- Four new icons in `icons/`: `ic_favorite`, `ic_eating_out`, `ic_tag`, `ic_usual_meal`.
- Everything in section 3 is a proposal until the owner answers it.

## 1. Frames

| Sheet (`frames/<name>.html`) | Frames on it |
|---|---|
| `meals-phone-light`, `-dark` | `meal-content`, `-first`, `-filled`, `-saving`, `-failed`, `-loading`, `-error`, `-content-full`; `usual-saved`, `usual-removed`; `photo-attached`, `photo-unavailable`; `tags-content`, `-empty`, `-error`, `-confirm`, `-rename`; `dietcard-content`, `dietcard-empty` |
| `meals-wide-rtl-200-light` | `meal-filled-light-medium`, `meal-content-light-rtl`, `meal-content-light-200` |

## 2. Screens

| Part | Spec |
|---|---|
| Log a meal | The check-in's sheet: `surfaceContainerLow`, 32dp top corners, handle, pinned 56dp "Save" |
| Usual meals | First in the sheet. 48dp pills with an icon and the meal name: `ic_favorite` for a favorite, `ic_usual_meal` for a saved usual meal, `ic_repeat` for a recent one. A tap logs that meal at once |
| New meal | Name field (optional); "Ingredients": tag chips that wrap, selected ones in `primaryContainer` with a check, and an "Add tag" chip; "Portion": S, M, L segmented tabs; a chip row with "Now" (`ic_time`), "Eating out" (`ic_eating_out`), "Photo" (`ic_camera`); "Who ate": a chip per person, several can be selected; "Drinks": the counter chips from brief 5; chips "Save as usual meal" and "Favorite" |
| Meal photo | The brief 4 capture. Attached: a 72dp thumbnail, "Photo attached", "Kept inside Flaremap." and a remove button. No camera: "Choose a photo file" |
| Ingredient tags | `ic_back`, "Ingredient tags"; a filter field; a row per tag with `ic_tag`, name, "12 meals", and rename and remove buttons; tonal "Add tag" |
| Remove a tag | Dialog: "Remove Dairy?", "12 meals use it. They keep their other tags.", "Remove" in `error` |
| Rename a tag | Dialog with one field; renaming applies to past meals |
| Diet snapshot card | 2 x 1 bento: "Meals today", "3 meals · 5 drinks" in `titleLarge`, "Latest: Chicken and rice, 12:40 PM", and tag chips with counts. Empty: the empty-state shape and tonal "Log meal" |

## 3. Questions and proposals (brief part 9)

1. **Entry points.** The Diet snapshot card on Today and, from the quick-log button, a "Meal"
   choice. The second depends on the FAB-menu option in brief 3; without it, only the card.
2. **Meal name.** Optional. A meal with no name is listed by its tags.
3. **Backfill.** 30 days, the same picker as the check-in.
4. **Drinks and trackers.** One record (brief 5, question 5): the counters here and the Caffeine,
   Alcohol and Water trackers show the same daily counts.
5. **Tag search.** A filter field above the list.
6. **Removing a used tag.** It is removed from those meals, which keep their other tags. The
   dialog says how many meals use it.
7. **Diet snapshot card.** Section 2.
8. **Sheet or full screen.** A bottom sheet, like the check-in; a 560dp dialog at medium width; a
   supporting pane from expanded width.
9. **Tapping a usual or recent meal.** It logs at once and a snackbar offers "Undo". That is the
   two-tap repeat: open the sheet, tap the meal.
10. **Several people.** "Who ate" chips, with the active person preselected. The meal is saved once
    per selected person.

## 4. Deviations

| # | Where | This design | Reason |
|---|---|---|---|
| 1 | `ic_favorite` | A bookmark, not a star | Star shapes are reserved for severity |
| 2 | Usual-meal pills | 48dp high | A one-tap log deserves a full target |
| 3 | Tag list | Ten of the starter tags are drawn | The full set of about 40 is content, not layout |
| 4 | Expanded window | Not drawn again | It is the check-in's supporting pane |

## 5. Spoken labels, motion, taps

| Control | Spoken label |
|---|---|
| Usual-meal pill | "Log Porridge, favorite" |
| Tag chip | "Dairy, selected" |
| Tag row buttons | "Rename Dairy"; "Remove Dairy" |
| Photo remove | "Remove photo" |
| Drink counters | As in brief 5 |

| Moment | Motion | Reduced motion |
|---|---|---|
| Tapping a usual meal | The pill shows the confirm morph, the sheet closes, the snackbar appears | Cross-fade |
| Save | The confirm morph and haptic from brief 2 | Cross-fade to a check |

Repeat a usual meal: open the sheet, tap the meal. Two taps.

## 6. Not verified

- The artboards were published without being opened or rendered.
- The four icons pass the DS 8 script checks; none was loaded in Android Studio or Compose.
- The Arabic is a machine draft.
