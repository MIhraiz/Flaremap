# Flaremap onboarding and people: hand-off (brief 7 of 17)

Date: 2026-11-30. Frames are on the "07 Onboarding and people" page of the design canvas and, as
static HTML, in `frames/`. Sample data only. Built on briefs 1 to 6.

## 0. Summary

- Drawn: the three onboarding steps with their states, the walk-through to the first check-in, the
  person editor, the people list, the two wordings, plus a medium window, a dialog on an expanded
  window, and right-to-left.
- One new icon in `icons/`: `ic_crash_report` (SVG and XML).
- Everything in section 3 is a proposal until the owner answers it.

## 1. Frames

| Sheet (`frames/<name>.html`) | Frames on it |
|---|---|
| `onboarding-phone-light`, `-dark` | `onboarding1-content`, `-picked`, `-loading`, `-error`, `-logo`; `onboarding2-content`; `onboarding3-content`, `-desktop`; `onboarding-first-checkin`; `wording-care`; `person-new`, `-editing`, `-saving`, `-failed`, `-last`, `-confirm`; `people-one`, `-several`, `-loading`, `-error` |
| `onboarding-wide-rtl-light` | `onboarding1-picked-light-medium`, `person-editing-light-expanded`, `onboarding1-picked-light-rtl`, `person-editing-light-rtl` |

## 2. Screens

| Screen | Spec |
|---|---|
| Every onboarding step | Top: three progress marks (the current one is a 24 x 8 `primary` bar, the others 8dp `outlineVariant` dots) with "1 of 3" in `labelLarge`. Title in `headlineLarge`, one line in `bodyMedium`. Bottom: tonal "Skip" and filled "Next", equal width, 24dp margins |
| Step 1 | "What do you want to track?" Six 56dp rows, `largeIncreased` corners: Eczema, IBS, Migraine, Asthma, Acne, Other. Selected: `primaryContainer` and `ic_check`. Several can be selected |
| Step 2 | "Confirm what to log". Per chosen illness, its metric rows from brief 4 without the drag handle: name, type, "Required" switch |
| Step 3 | "When should we remind you?" The time picker's header at 8:00 PM, one line about the notification prompt, and a "Send crash reports" row with `ic_crash_report` and a switch that is off. The button reads "Start" |
| First check-in | "Start" opens Today with the check-in sheet already open, empty, titled "How are you?" |
| Person editor | `ic_close`, title; name field; colour chips (the seven accents, each named); "Who is this?" segmented tabs, "Me" and "Someone I care for"; "Delete person" (tonal, `ic_delete`) when editing; "Save" in a bottom bar, disabled while the name is empty |
| Delete person | A dialog: "Delete Sam and all their data?", "This removes Sam's illnesses, entries and photos from this device. It can't be undone.", "Cancel" and "Delete" in `error` / `onError` |
| People list | `ic_back`, "People"; a row per person with avatar, name and flag; tonal "Add person" |
| Wording | "How are you?" for "me", "How is Sam?" for someone cared for |

No name, birth date, account or sign-in is asked. "Me" is created silently.

## 3. Questions and proposals (brief part 9)

1. **"Other" in step 1.** Shown as the sixth row; it opens a blank illness after onboarding. With no
   selection, "Next" behaves like "Skip": no illness is created and the first check-in shows the
   "No illnesses yet" state from brief 6.
2. **Default reminder.** One reminder, 8:00 PM.
3. **Notification permission.** The system prompt appears when the user taps "Start" with a
   reminder set, never earlier. Skipping step 3 sets no reminder and shows no prompt.
4. **Crash reporting.** A switch row on step 3, off by default, on phones only. Desktop shows step
   3 without it (`onboarding3-desktop`).
5. **Logo.** Not on the default screens. `onboarding1-logo` shows the option: the horizontal lockup
   above the title. It is a labelled placeholder; I did not open or redraw the masters in `brand/`.
6. **Person colour.** The seven illness accents.
7. **Person shape.** Not shown; identity shapes are undecided (brief 2, question 2).
8. **Last person.** Cannot be deleted: the button is disabled with "Flaremap needs at least one
   person."
9. **Managing people.** From the switcher's "Add person" and from Settings, which opens the people
   list.

## 4. Deviations

| # | Where | This design | Reason |
|---|---|---|---|
| 1 | Progress indicator | A bar for the current step, dots for the others, with "1 of 3" | Dots alone are not enough |
| 2 | Template rows | 56dp rows, not chips | Larger targets on a first screen |
| 3 | Step 3 | Shows the time picker's header only | Tapping a box opens the dial from brief 2 |
| 4 | Logo | A labelled placeholder | Question 5 |
| 5 | A person and an illness can share an accent | No rule drawn | Question 6 leaves it open |

## 5. Spoken labels, motion, taps

| Control | Spoken label |
|---|---|
| Progress marks | "Step 1 of 3" |
| Template row | "Eczema, selected" |
| Crash-report switch | "Send crash reports" |

| Moment | Motion | Reduced motion |
|---|---|---|
| Step change | A horizontal slide in the reading direction, mirrored in right-to-left | Cross-fade |
| Template selection | The row's fill cross-fades | Colour change |

Walk-through, first launch to the first saved check-in: tap Eczema, "Next", "Next", "Start", set a
value, "Save". Six taps, well inside 90 seconds.

## 6. Not verified

- The artboards were published without being opened or rendered.
- `ic_crash_report` passes the DS 8 script checks; it was not loaded in Android Studio or Compose.
- The Arabic is a machine draft.
