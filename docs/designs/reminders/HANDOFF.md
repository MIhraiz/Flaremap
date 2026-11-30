# Flaremap smart reminders: hand-off (brief 15 of 17)

Date: 2026-11-30. Frames are on the "15 Reminders" page of the design canvas and, as static HTML,
in `frames/`. Sample data only. Built on briefs 1 to 14.

## 0. Summary

- Drawn: reminder settings in every state, the three forms of usual meal times, the three reminder
  notifications, plus the Settings detail pane, right-to-left and 200% font.
- Two new icons in `icons/`: `ic_quiet_hours`, `ic_notification`.
- Everything in section 3 is a proposal until the owner answers it.

## 1. Frames

| Sheet (`frames/<name>.html`) | Frames on it |
|---|---|
| `reminders-phone-light`, `-dark` | `reminders-content`, `-meals-none`, `-meals-edited`, `-loading`, `-error`, `-denied`, `-unavailable`; `notifications` |
| `reminders-wide-rtl-200-light` | `reminders-content-light-expanded`, `-rtl`, `-200` |

## 2. Screens

| Part | Spec |
|---|---|
| Screen | `ic_back`, "Sam's reminders". One line: "At most three a day, and none for what is already logged." |
| Row | 72dp minimum: an icon in a 40dp `surfaceContainerHigh` disc, the name in `titleMedium`, one line in `bodyMedium`, a time chip with `ic_time`, a switch |
| Morning | `ic_sleep`, "How did you sleep?", 7:30 AM |
| Evening | `ic_reminder`, "How was today?", 8:00 PM |
| Meals | `ic_meal`, "Near the usual meal times", a switch. Under it the usual meal times: a name, a time, and edit and remove buttons per row, then an "Add time" chip |
| Quiet hours | `ic_quiet_hours`, "10:00 PM to 7:00 AM", a switch; a tap sets start and end with the time picker |
| Not allowed | A `surfaceContainerHigh` note, "Notifications are off for Flaremap on this phone.", with tonal "Allow notifications". The rows are disabled |
| Not available | "Reminders are not available on this device." The rows are disabled |
| Notifications | App name and time, a title of 1 to 3 words, one short line: "Morning" / "How did you sleep?", "Evening" / "How was today?", "Lunch" / "Log a meal?" |

Usual meal times: before any are learned, the line "Flaremap learns the usual times from the meals
logged. Add one to start now."; an edited time carries the word "edited".

## 3. Questions and proposals (brief part 9)

1. **Where it lives.** Settings, then Reminders, for the active person.
2. **Permission.** Asked when the first reminder is turned on (in onboarding, on "Start"). If it
   was refused, this screen shows the note and the button, which opens the system setting.
3. **Desktop.** Not available in P1: the neutral note.
4. **Naming.** Reminder notifications name no illness, person or medicine.
5. **Small icon.** Yes, a one-colour icon. The brand pack already has `ic_stat_flaremap` (the mark
   in white); use that as the status-bar icon. `ic_notification`, a bell with a dot, is delivered
   for use inside the app and as a fallback.
6. **Onboarding's reminder.** It sets the Evening reminder. Morning starts off, Meals starts off.

## 4. Deviations

| # | Where | This design | Reason |
|---|---|---|---|
| 1 | Notification | A neutral card, not a platform mock | No fake system chrome |
| 2 | Row height | 72dp minimum | Two lines of text and a switch |
| 3 | 200% font | The time chip moves under the label | Brief part 4 |
| 4 | Right-to-left frame | Shows the four rows without the meal-time list | The list's layout is the same, mirrored |

## 5. Spoken labels and motion

| Control | Spoken label |
|---|---|
| Row switch | "Morning reminder", "Evening reminder", "Meal reminders", "Quiet hours" |
| Time chip | "Morning reminder time, 7:30 AM" |
| Meal-time buttons | "Change Lunch time"; "Remove Lunch time" |

Switches use the standard motion; with reduced motion they change at once.

## 6. Not verified

- The artboards were published without being opened or rendered.
- The two icons pass the DS 8 script checks; neither was loaded in Android Studio or Compose.
- The Arabic is a machine draft. I did not open the brand pack to confirm `ic_stat_flaremap`; the
  name comes from the earlier brand work.
