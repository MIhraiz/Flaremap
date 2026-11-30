# Flaremap treatments and meds: hand-off (brief 10 of 17)

Date: 2026-11-30. Frames are on the "10 Treatments" page of the design canvas and, as static HTML,
in `frames/`. Sample data only; the treatment names are generic examples. Built on briefs 1 to 9.

## 0. Summary

- Drawn: the treatments list (content, empty, loading, error), the editor (new, editing, saving,
  failed, delete confirmation, reminders not available), the Next treatment card in five states,
  as-needed use, the reminder notification, plus a medium dialog, right-to-left and 200% font.
- Six new icons in `icons/`: `ic_skip`, `ic_snooze`, `ic_cream`, `ic_supplement`, `ic_therapy`,
  `ic_as_needed`.
- Everything in section 3 is a proposal until the owner answers it.

## 1. Frames

| Sheet (`frames/<name>.html`) | Frames on it |
|---|---|
| `treatments-phone-light`, `-dark` | `treatments-content`, `-empty`, `-loading`, `-error`; `treatment-new`, `-editing`, `-saving`, `-failed`, `-confirm`, `-no-notifications`; `asneeded-entry`, `asneeded-saved`; `medcard-due`, `-taken`, `-skipped`, `-nothing`, `-none`; `notification-locked`, `notification-unlocked` |
| `treatments-wide-rtl-200-light` | `treatment-editing-light-medium`, `medcard-due-light-rtl`, `weekdays-light-rtl`, `medcard-due-light-200` |

## 2. Screens

| Part | Spec |
|---|---|
| Treatments list | `ic_back`, "Treatments". A 72dp-minimum card per treatment: a kind icon in a 40dp `surface` disc, name in `titleMedium`, "Cream · 8:00 AM, 8:00 PM" in `bodyMedium`, a status dot with "Active" or "Stopped", `ic_forward`. A filled "Add treatment" in a bottom bar |
| Kind icons | Med `ic_medication`, Cream `ic_cream`, Supplement `ic_supplement`, Therapy `ic_therapy`; an as-needed treatment shows `ic_as_needed` |
| Editor | `ic_close`, title; name field; "Kind" chips with icons; "Schedule": segmented tabs "At set times" and "As needed", time chips with "Add time", weekday chips Mon to Sun; dose note field; start and stop date chips; a "Remind me" row with `ic_reminder` and a switch; tonal "Delete treatment" when editing; "Save" in the bottom bar |
| Next treatment card | 2 x 1 bento: "Next treatment", the time in `titleLarge`, the name in `titleMedium`, the dose note in `bodySmall`, then tonal "Taken" (`ic_check`) and "Skip" (`ic_skip`) |
| Card, after | "Taken 8:04 PM" with a `primary` check, or "Skipped" with `ic_skip`, each with a text "Undo" |
| Card, other | "Nothing due today" as one line; with no treatments, the empty-state shape and tonal "Add treatment" |
| As-needed use | A short sheet: `ic_as_needed`, the treatment name, a "Now" time chip, a "Reason" field, "Save" |
| Notification | The system layout: app name and time, a title and one line. Locked: "Treatment reminder", "8:00 PM. Open Flaremap to mark it." Unlocked: the treatment name and "8:00 PM · Thin layer, both arms" |

## 3. Questions and proposals (brief part 9)

1. **Whose treatment.** One treatment can be linked to one or more illnesses and appears on each
   one's Treatments tab. The list here is the person-wide view. Linking is not drawn.
2. **Reminders per treatment.** Yes: the "Remind me" switch in the editor.
3. **Delete or stop.** Both. Deleting asks first and says the logged doses go too; the dialog points
   to a stop date as the way to keep them.
4. **Nothing due.** The card stays, with the one line "Nothing due today".
5. **As-needed use.** From the treatment's row (its detail) and from the card when the next item is
   as-needed.
6. **Notifications on desktop.** The switch is shown disabled with "Reminders are not available on
   this device."
7. **Naming the medicine.** On the lock screen the notification does not name it. Once unlocked it
   shows the name and dose note.
8. **Action buttons.** None in P1. A tap opens Today, where the card has "Taken" and "Skip". Snooze
   is therefore not reachable in P1; `ic_snooze` is delivered for when it is.
9. **Primary action.** "Taken" is tonal, as proposed. "Add treatment" is filled on the treatments
   list, which is a pushed screen without the quick-log button.

## 4. Deviations

| # | Where | This design | Reason |
|---|---|---|---|
| 1 | Kind | Chips with icons, not segmented tabs | Four labels at 200% do not fit one row |
| 2 | `ic_skip` | An arc that jumps over a dot | Not a media glyph, so it reads the same unflipped |
| 3 | Notification | A neutral card, not a platform mock | No fake system chrome (brief 2 rules) |
| 4 | Card title | "Next treatment", not "Next med" | It also covers creams, supplements and therapy |
| 5 | Expanded window | Not drawn | The editor uses the detail pane; it is the same dialog content |

## 5. Spoken labels, motion, taps

| Control | Spoken label |
|---|---|
| Card buttons | "Taken, Hydrocortisone cream, 8:00 PM"; "Skip, Hydrocortisone cream" |
| Treatment row | "Hydrocortisone cream, cream, 8:00 AM and 8:00 PM, active" |
| Weekday chip | The full day name with its state: "Monday, selected" |
| Reminder switch | "Remind me" |

| Moment | Motion | Reduced motion |
|---|---|---|
| "Taken" | The confirm morph on the button and a confirm haptic; the card changes to its taken form | Cross-fade |

Logging a dose is one tap: "Taken" on the card.

## 6. Not verified

- The artboards were published without being opened or rendered.
- The six icons pass the DS 8 script checks; none was loaded in Android Studio or Compose.
- The Arabic is a machine draft.
