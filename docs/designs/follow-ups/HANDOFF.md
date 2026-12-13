# Flaremap follow-up screens F1 to F11: hand-off (brief 22)

Date: 2026-12-13. Frames are on the "22 Follow-ups" page of the design canvas (one artboard per
item and theme), as static HTML in `frames/`, and as PNG in `png/` (one file per frame, 352
files). The redrawn icon is in `icons/`, the fourth shape in `shapes/`. Invented sample data only
(Sam, Alex, Noor, Dana; Eczema, Migraine; Hydrocortisone cream, Antihistamine). No real health
data, names or secrets.

Each item extends a screen an earlier step delivered; nothing here redesigns one. Where the brief
is silent I did not decide behaviour: each gap is a numbered question in section 4, with the
proposal the frames draw.

## 0. Summary

- **352 frames**: every frame in the part 3 tables at its sizes, in phone 360 x 800 (Default
  density) and desktop 1280 x 800 (Compact density, docked rail), light and dark, right to left
  and 200% text where the Sizes column asks.
- **Toasts follow DS 11**, not the coloured step 17 results: Undo and Info are neutral
  (`surfaceContainerHighest`, 2dp `outline` border), Error is `errorContainer` with a 2dp `error`
  border, Confirmation is `primaryContainer`. No green, blue or yellow family.
- **No "Send crash reports" switch** anywhere (F2); onboarding step 3 has the reminder only.
- **F11 proposal: a diamond.** A square standing on its corner, with soft tips, filling the box.
  It cannot be read as a circle or an oval, and it has four points where the severity stars have
  eight. Numbers are in 3.11 and `shapes/identity-fourth.svg`.
- **`ic_crash_report` is redrawn as a bug** (SVG, vector drawable XML, preview sheet).
- Three things to look at first:
  1. **Avatar contrast in the light theme [Q26].** The avatar is the shape in the accent
     *container* (DS 11). In light, every accent container is about 1.2:1 against `surface`, so
     the outline of any of the four shapes is faint. This is true of the three existing shapes
     too; it is not caused by the diamond. Illness marks use the accent itself (4.0:1 to 4.9:1)
     and are fine.
  2. **A failed tap on a setting [Q20].** The brief decides it for F6 (the moon stays chosen). I
     applied the same rule to the radio rows and switches, and that is a proposal.
  3. **Forms on the desktop [Q23].** I drew the nap, the as-needed use, the treatment editor and
     the illness and person editors as the 400dp supporting pane, as the check-in is; previews and
     records (the report, the episode) as a 480 dialog.
- The owner's screenshot of the three existing shapes (MISSING.txt) was not in the folder. As the
  brief allows, square, arch and pill are stand-ins drawn from its words only and are marked
  "stand-in, built in code".

## 1. Frames

Names are `f<N>-<screen>-<state>-<theme>-<phone|desktop>[-rtl|-200]`. Counts: F1 17, F2 57, F3 23,
F4 41, F5 28, F6 24, F7 52, F8 36, F9 30, F10 22, F11 22. By size: phone light 83, phone dark 80,
desktop light 79, desktop dark 28, right to left 21 + 21, 200% 20 + 20.

Where the names add to the brief's:

- F4 `settings-list-flare-row` is two frames per size, `-off` and `-on`.
- F7 frames end in the place: `-nap`, `-exercise`, `-metric`.
- F9 `card-asneeded-a` is `-a-one` and `-a-two`.
- F5 has three extra stills, `f5-toast-motion-closed`, `-mid`, `-open` (part 5 asks for them).
- A phone frame at 200% text that scrolls is drawn at its full height (taller than 800), so
  nothing is cut; the caption says so. The same for `f11-shape-sheet`, `f11-avatars` and
  `f11-spec` on the phone, which are sheets of specimens, not screens.
- `f6-today-with-card` and `f6-lastnight-morning` are the same picture on the desktop; the brief
  lists both.

In the table, the number is how many files the frame has, followed by their endings.

**F1**

| Frame (files): endings | What it shows |
|---|---|
| `f1-appearance-motion-system` (8): light-phone, dark-phone, light-desktop, dark-desktop, light-phone-rtl, light-desktop-rtl, light-phone-200, light-desktop-200 | Three radio groups, Motion on System |
| `f1-appearance-motion-reduced` (3): light-phone, dark-phone, light-desktop | Motion on Reduced |
| `f1-appearance-motion-full` (3): light-phone, dark-phone, light-desktop | Motion on Full |
| `f1-appearance-motion-save-failed` (3): light-phone, dark-phone, light-desktop | The choice did not save: the Error toast names it and offers Try again. The row keeps the choice while the toast is open [Q20] |

**F2**

| Frame (files): endings | What it shows |
|---|---|
| `f2-settings-list-logs-row` (6): light-phone, dark-phone, light-desktop, dark-desktop, light-phone-rtl, light-desktop-rtl | The row "Logs and reports" with the redrawn ic_crash_report [Q3] |
| `f2-logs-on` (8): light-phone, dark-phone, light-desktop, dark-desktop, light-phone-rtl, light-desktop-rtl, light-phone-200, light-desktop-200 | "Keep a local log" on (the default); "Report a problem" opens the preview |
| `f2-logs-off` (3): light-phone, dark-phone, light-desktop | Switch off. "Report a problem" stays and opens f2-report-empty [Q4] |
| `f2-report-preview` (8): light-phone, dark-phone, light-desktop, dark-desktop, light-phone-rtl, light-desktop-rtl, light-phone-200, light-desktop-200 | The redacted text, then "Open the issue page" and "Cancel" |
| `f2-report-loading` (3): light-phone, dark-phone, light-desktop | The log is being read: the indicator shows only after a short delay; the main button waits |
| `f2-report-empty` (3): light-phone, dark-phone, light-desktop | No log: one shape, one line, one action |
| `f2-report-unreadable` (3): light-phone, dark-phone, light-desktop | The log cannot be read: its own message and Try again |
| `f2-report-cannot-open` (3): light-phone, dark-phone, light-desktop | No browser can open the page: the banner offers Copy address; the preview stays [Q21] |
| `f2-offer-pending` (8): light-phone, dark-phone, light-desktop, dark-desktop, light-phone-rtl, light-desktop-rtl, light-phone-200, light-desktop-200 | Next start after a crash, the log on: a dialog over Today. "View report" opens the preview [Q6] |
| `f2-offer-declined` (3): light-phone, dark-phone, light-desktop | After Dismiss: the record is deleted and Today shows nothing about it |
| `f2-switch-save-failed` (3): light-phone, dark-phone, light-desktop | The switch change did not save: the Error toast with Try again. The switch keeps the choice while the toast is open [Q20] |
| `f2-onboarding3-no-crash-switch` (4): light-phone, dark-phone, light-desktop, dark-desktop | Step 3 with no crash row: the reminder choice only |
| `f2-icon-crash-report` (2): light-phone, dark-phone | The redrawn ic_crash_report at 24 and 48, on light and dark, and in the Settings row |

**F3**

| Frame (files): endings | What it shows |
|---|---|
| `f3-privacy-lock-on-hidden` (4): light-phone, dark-phone, light-desktop, dark-desktop | The lock on and Noor hidden: where the dialog starts |
| `f3-lock-off-dialog` (8): light-phone, dark-phone, light-desktop, dark-desktop, light-phone-rtl, light-desktop-rtl, light-phone-200, light-desktop-200 | Turning the lock off asks first, in the ordinary roles: no data is lost [Q7] |
| `f3-lock-off-dialog-several` (3): light-phone, dark-phone, light-desktop | Two hidden people: the line names both |
| `f3-privacy-lock-off-after` (3): light-phone, dark-phone, light-desktop | After "Turn off lock": the lock off, the hidden switches gone, everyone visible |
| `f3-privacy-cancelled` (3): light-phone, dark-phone, light-desktop | After "Keep lock on": the switch is on again and Noor stays hidden |
| `f3-lock-off-no-hidden` (2): light-phone, dark-phone | Nobody hidden: the tap turns the lock off at once, with no dialog; the result is f3-privacy-lock-off-after [Q8] |

**F4**

| Frame (files): endings | What it shows |
|---|---|
| `f4-checkin-rough-day-chip` (8): light-phone, dark-phone, light-desktop, dark-desktop, light-phone-rtl, light-desktop-rtl, light-phone-200, light-desktop-200 | "Rough day" sits last in the context row |
| `f4-checkin-rough-day-states` (3): light-phone, dark-phone, light-desktop | The chip at rest, pressed or hovered, focused and disabled |
| `f4-checkin-several-illnesses` (3): light-phone, dark-phone, light-desktop | Two illnesses: the chip acts for the illness the sheet is on and adds its name [Q11] |
| `f4-checkin-chip-flare-on` (2): light-phone, dark-phone | Flare mode already on: the sheet opens only to edit an earlier entry, and the chip is not shown [Q11] |
| `f4-after-tap` (3): light-phone, dark-phone, light-desktop | After the tap: the sheet closes, what was entered is saved as a check-in, the flare screen opens. No morph, no spring [Q11] |
| `f4-settings-list-flare-row-off` (8): light-phone, dark-phone, light-desktop, dark-desktop, light-phone-rtl, light-desktop-rtl, light-phone-200, light-desktop-200 | The "Flare mode" row, off |
| `f4-settings-list-flare-row-on` (8): light-phone, dark-phone, light-desktop, dark-desktop, light-phone-rtl, light-desktop-rtl, light-phone-200, light-desktop-200 | The "Flare mode" row, on |
| `f4-settings-flare-row-opened` (3): light-phone, dark-phone, light-desktop | The row opens a short screen: one switch per illness and the way to its threshold [Q12] |
| `f4-settings-flare-start-failed` (3): light-phone, dark-phone, light-desktop | Flare mode could not be turned on: the Error toast with Try again [Q20] |

**F5**

| Frame (files): endings | What it shows |
|---|---|
| `f5-episode-record` (4): light-phone, dark-phone, light-desktop, dark-desktop | The record, opened from the flare band, with tonal "Edit dates" and "Not a flare" |
| `f5-timeline-undo-toast` (8): light-phone, dark-phone, light-desktop, dark-desktop, light-phone-rtl, light-desktop-rtl, light-phone-200, light-desktop-200 | After "Not a flare": the band is gone and the Undo toast stays until it is used or closed |
| `f5-timeline-undone` (3): light-phone, dark-phone, light-desktop | After Undo: the band is back with its dates; the toast has gone |
| `f5-timeline-dismissed` (3): light-phone, dark-phone, light-desktop | After the close button (Escape on the desktop): the band stays gone |
| `f5-undo-toast-over-two-panes` (1): light-desktop | One toast host per window: centred on the window, not on the detail pane. Drawn: "Undo" hovered; the dashed line is a guide, not part of the design |
| `f5-remove-failed` (3): light-phone, dark-phone, light-desktop | Removing did not work: the band stays, the Error toast offers Try again |
| `f5-undo-failed` (3): light-phone, dark-phone, light-desktop | Undo did not work: the band stays gone, the Error toast offers Try again |
| `f5-toast-motion-closed` (1): light-phone | Toast motion, 1: before it shows |
| `f5-toast-motion-mid` (1): light-phone | Toast motion, 2: it fades in while rising 8dp. Reduced motion: a cross-fade, no rise |
| `f5-toast-motion-open` (1): light-phone | Toast motion, 3: shown. Leaving is the same in reverse |

**F6**

| Frame (files): endings | What it shows |
|---|---|
| `f6-lastnight-morning` (8): light-phone, dark-phone, light-desktop, dark-desktop, light-phone-rtl, light-desktop-rtl, light-phone-200, light-desktop-200 | The moons are the main control: one tap confirms the night with that quality. "Confirm" is the smaller, tonal one |
| `f6-lastnight-moon-hover-focus` (1): light-desktop | A hovered moon with its name as a tooltip ("Good"), and keyboard focus on another |
| `f6-lastnight-moon-tapped` (3): light-phone, dark-phone, light-desktop | The moment after the tap: the moon has its ring and its word, the others wait. Moon tap motion, 2 of 3 (1 is f6-lastnight-morning, 3 is f6-lastnight-confirmed-quality) |
| `f6-lastnight-confirmed-quality` (4): light-phone, dark-phone, light-desktop, dark-desktop | Confirmed with a quality: the existing confirmed form |
| `f6-lastnight-confirmed-times-only` (3): light-phone, dark-phone, light-desktop | Confirmed with "Confirm" and no quality: the moons stay and can still be tapped [Q14] |
| `f6-lastnight-save-failed` (3): light-phone, dark-phone, light-desktop | The tap did not save: the moon stays chosen; the Error toast offers Try again |
| `f6-today-with-card` (2): light-desktop, dark-desktop | Today at 1280 wide, six columns: the card is 2 x 1 among the others |

**F7**

| Frame (files): endings | What it shows |
|---|---|
| `f7-duration-other-open-nap` (8): light-phone, dark-phone, light-desktop, dark-desktop, light-phone-rtl, light-desktop-rtl, light-phone-200, light-desktop-200 | "Other" opens two number fields under the chips, focus in Hours |
| `f7-duration-other-filled-nap` (3): light-phone, dark-phone, light-desktop | A value entered: the fields close and the chip reads "1 h 20 min" |
| `f7-duration-other-editing-nap` (3): light-phone, dark-phone, light-desktop | The chip tapped again: the fields open with the value |
| `f7-duration-other-invalid-nap` (3): light-phone, dark-phone, light-desktop | Minutes over 59: the field's own message; Save waits |
| `f7-duration-other-open-exercise` (8): light-phone, dark-phone, light-desktop, dark-desktop, light-phone-rtl, light-desktop-rtl, light-phone-200, light-desktop-200 | "Other" opens two number fields under the chips, focus in Hours |
| `f7-duration-other-filled-exercise` (3): light-phone, dark-phone, light-desktop | A value entered: the fields close and the chip reads "1 h 20 min" |
| `f7-duration-other-editing-exercise` (3): light-phone, dark-phone, light-desktop | The chip tapped again: the fields open with the value |
| `f7-duration-other-invalid-exercise` (3): light-phone, dark-phone, light-desktop | Minutes over 59: the field's own message; Save waits |
| `f7-duration-other-open-metric` (8): light-phone, dark-phone, light-desktop, dark-desktop, light-phone-rtl, light-desktop-rtl, light-phone-200, light-desktop-200 | "Other" opens two number fields under the chips, focus in Hours |
| `f7-duration-other-filled-metric` (3): light-phone, dark-phone, light-desktop | A value entered: the fields close and the chip reads "1 h 20 min" |
| `f7-duration-other-editing-metric` (3): light-phone, dark-phone, light-desktop | The chip tapped again: the fields open with the value |
| `f7-duration-other-invalid-metric` (3): light-phone, dark-phone, light-desktop | Minutes over 59: the field's own message; Save waits |
| `f7-duration-keyboard` (1): light-desktop | Typed entry on the desktop: the focused field has its 2dp primary border; Tab moves on, Enter keeps the value |

**F8**

| Frame (files): endings | What it shows |
|---|---|
| `f8-editor-for-none` (8): light-phone, dark-phone, light-desktop, dark-desktop, light-phone-rtl, light-desktop-rtl, light-phone-200, light-desktop-200 | The "For" row after Kind: one chip per illness, nothing selected, so the treatment is unlinked |
| `f8-editor-for-one` (3): light-phone, dark-phone, light-desktop | One illness selected: its accent container, ic_check and a 2dp accent outline, with the name |
| `f8-editor-for-several` (3): light-phone, dark-phone, light-desktop | Several selected |
| `f8-editor-for-no-illness` (3): light-phone, dark-phone, light-desktop | A person with no illness yet: the row is not shown [Q16] |
| `f8-editor-for-many` (2): light-phone-200, light-desktop-200 | Seven illnesses wrap onto more rows |
| `f8-illness-treatments-tab` (8): light-phone, dark-phone, light-desktop, dark-desktop, light-phone-rtl, light-desktop-rtl, light-phone-200, light-desktop-200 | Eczema's Treatments tab lists the treatments linked to it. "Add treatment" here links the new one to Eczema [Q16] |
| `f8-illness-treatments-tab-empty` (3): light-phone, dark-phone, light-desktop | Nothing linked: one shape, one line, one action |
| `f8-person-list-linked` (3): light-phone, dark-phone, light-desktop | The person-wide list shows every treatment; each row names its illnesses, or says it is not linked [Q16] |
| `f8-editor-save-failed` (3): light-phone, dark-phone, light-desktop | The save did not work: the banner names it and the link is kept |

**F9**

| Frame (files): endings | What it shows |
|---|---|
| `f9-card-asneeded-a-one` (8): light-phone, dark-phone, light-desktop, dark-desktop, light-phone-rtl, light-desktop-rtl, light-phone-200, light-desktop-200 | Proposal A, one as-needed treatment: shown only when no scheduled dose remains [Q17] |
| `f9-card-asneeded-a-two` (8): light-phone, dark-phone, light-desktop, dark-desktop, light-phone-rtl, light-desktop-rtl, light-phone-200, light-desktop-200 | Proposal A, two as-needed treatments: one row each [Q17] |
| `f9-card-asneeded-b` (4): light-phone, dark-phone, light-desktop, dark-desktop | Proposal B: an as-needed row under the scheduled dose [Q17] |
| `f9-card-asneeded-logged` (3): light-phone, dark-phone, light-desktop | After a use: the row shows its time, "Log use" stays (no limit per day) and the toast offers Undo [Q17] |
| `f9-asneeded-sheet-from-card` (4): light-phone, dark-phone, light-desktop, dark-desktop | "Log use" opens the as-needed form: the time (now) and an optional reason |
| `f9-card-asneeded-save-failed` (3): light-phone, dark-phone, light-desktop | The use did not save: the banner in the form, with Try again; the input is kept |

**F10**

| Frame (files): endings | What it shows |
|---|---|
| `f10-flare-due-dose` (8): light-phone, dark-phone, light-desktop, dark-desktop, light-phone-rtl, light-desktop-rtl, light-phone-200, light-desktop-200 | One line for the due dose, under the header and above the question; "Taken" is one tap, with no navigation [Q18] |
| `f10-flare-due-dose-two` (3): light-phone, dark-phone, light-desktop | Two doses due at once: one line each, two at most [Q18] |
| `f10-flare-due-dose-taken` (3): light-phone, dark-phone, light-desktop | After "Taken": the line keeps its place and shows the time, so nothing under it moves |
| `f10-flare-due-dose-saving` (3): light-phone, dark-phone, light-desktop | Saving: the button waits; the answers stay usable |
| `f10-flare-due-dose-failed` (3): light-phone, dark-phone, light-desktop | The mark did not save: the line is unchanged; the Error toast sits above "Exit flare mode" |
| `f10-flare-no-due-dose` (2): light-phone, dark-phone | Nothing due: the screen as it is today |

**F11**

| Frame (files): endings | What it shows |
|---|---|
| `f11-shape-sheet` (3): light-phone, dark-phone, light-desktop | The four shapes. Square, arch and pill are stand-ins drawn from the brief's words; the diamond is the proposal [Q19] |
| `f11-illness-editor-shape-row` (8): light-phone, dark-phone, light-desktop, dark-desktop, light-phone-rtl, light-desktop-rtl, light-phone-200, light-desktop-200 | The shape picker with four shapes, the circle removed; the chosen one has an outline, a check badge and its name |
| `f11-person-editor-shape-row` (6): light-phone, dark-phone, light-desktop, dark-desktop, light-phone-rtl, light-desktop-rtl | Proposal: the same picker under the colour chips, drawn as the avatar with the initial [Q19] |
| `f11-avatars` (3): light-phone, dark-phone, light-desktop | The avatar in the switcher, the people list and list rows, each shape |
| `f11-spec` (2): light-phone, dark-phone | The outline as a path and as RoundedPolygon numbers, its bounding box, its rounding and its spoken name |

## 2. Failures: the final wording

Every failure a frame shows, its message and its action. None is generic.

| Item | Failure | Message | Action | Shown as |
|---|---|---|---|---|
| F1 | A Motion choice did not save | "Motion did not change to Reduced" (the choice's name) | "Try again" | Error toast |
| F2 | The log switch did not save | "The log setting did not save" | "Try again" | Error toast |
| F2 | The log cannot be read | "The log could not be read" | "Try again"; "Cancel" stays | Error state in the preview |
| F2 | The issue page cannot be opened | "The issue page did not open" / "No browser was found on this device." | "Copy address" [Q21] | Failed-save banner in the preview; the text stays |
| F4 | Flare mode could not be turned on | "Flare mode did not turn on for Eczema" | "Try again" | Error toast |
| F5 | Removing the episode did not work | "The episode was not removed" | "Try again" | Error toast; the band stays |
| F5 | Undo did not work | "The episode did not come back" | "Try again" | Error toast; the band stays gone |
| F6 | The moon tap did not save | "Last night did not save"; the card reads "Good · not saved" | "Try again" | Error toast; the moon stays chosen |
| F7 | Minutes over 59 | "Minutes go from 0 to 59" | Correct the field; Save waits | Under the fields, in `error` |
| F7 | Hours over 23 (not drawn) | "Hours go from 0 to 23" | The same | The same |
| F7 | Empty or zero (not drawn) | "Enter 1 minute or more" | The same | The same |
| F8 | The treatment did not save | "The treatment did not save" / "Your changes are still here." | "Save" again | Failed-save banner at the top of the form |
| F9 | The use did not save | "The use did not save" / "The time and the reason are still here." | "Try again" | Failed-save banner in the form |
| F10 | "Taken" did not save | "The dose was not marked as taken" | "Try again" | Error toast above "Exit flare mode" |

Not failures: "There is no log to share yet." (empty state, action "Close") and "No treatments
linked to Eczema" (empty state, action "Add treatment").

## 3. Spec

Common to all items. Phone: Default density, margin 16. Desktop: Compact values of DS 6.1 (type
13 / 18 body, button 36, sheet and dialog action 40, chip 28, icon button 36 with a 20 icon in a
40 target, switch 40 x 24, list row 44 / 52, text field 40 with its label above, top bar 48),
margin 24, card gap 12, docked rail 200 wide with 36 items, list pane 280. Hover 8%, focus and
pressed 10%; focus ring 2dp `onSurface`, 2dp out. Tonal buttons are `surfaceContainer` on a
screen, `surface` on a card, `surfaceContainerHigh` in a sheet, dialog or pane. Exactly one filled
`primary` button on a screen that has a main action.

**Toast (DS 11, DS 6.1).** `medium` corners (12), 2dp border, no shadow; window width less 16, at
most 480. Default: 56 minimum, icon 24, message `bodyMedium`, action 48 high ("Undo" 40), close
48. Compact: 44 minimum, action and close 36 in a 40 target, icon 20, start padding 12. Undo: no
icon, `surfaceContainerHighest`, 2dp `outline`, message `onSurface`, "Undo" in `primary`. Error:
`ic_warning`, `errorContainer` / `onErrorContainer`, 2dp `error`. Confirmation: `ic_check`,
`primaryContainer` / `onPrimaryContainer`, 2dp `primary` [Q28]. Place: 8 above the pill on a phone
screen that has it; 16 from the bottom on a phone screen without it; 8 above "Exit flare mode";
on the desktop centred on the window, 24 from the bottom. At 200% on the phone the action wraps
under the message.

### 3.1 F1 The Motion setting

- Three radio groups in this order: Theme (System, Light, Dark), Display size (Automatic,
  Compact, Default), Motion (System, Reduced, Full). Group heading `titleSmall`
  `onSurfaceVariant`.
- Radio row: 64 minimum, 24 radio (2 ring, 12 dot), label `titleMedium`, optional line
  `bodyMedium` `onSurfaceVariant`. At Compact: 44, or 52 with a second line, and a 20 radio (10
  dot) [Q22].
- Lines: System "Follows the phone's setting" (desktop: "the device's"); Automatic "Compact with a
  mouse, Default with touch".
- Helper under Motion, `bodySmall` `onSurfaceVariant`: phone "Follows the phone's reduce-motion
  setting; flare mode always reduces motion"; desktop the same with "the device's" [Q1].
- Desktop: Settings list (280) and the detail as a `surfaceContainerLow` card with 28 corners,
  640 at most, as the 16 and 19 results. At 200% both panes scroll, each with its 6dp scroll bar.
- On the phone all three groups fit 800 without scrolling.

### 3.2 F2 Logs and reports

- Settings row: "Logs and reports", `ic_crash_report`, value "Log on" or "Log off" [Q3].
- Screen: a switch row "Keep a local log" (on: "Stays on this phone. Personal details are removed
  before it is written."; off: "Off: nothing is written"), a row "Report a problem" ("See the text
  before you send it"), and the line "Flaremap sends nothing by itself."
- Preview: a bottom sheet on the phone, a 480 dialog on the desktop. Title "Report a problem";
  line "This is everything that will be shared. You send it yourself."; the redacted text in the
  platform's monospace, 12 / 16, on a `surfaceContainer` block with `small` corners and 12
  padding, 208 high at most; "Opens [ISSUE PAGE ADDRESS] in your browser." in `bodySmall`; filled
  "Open the issue page" and tonal "Cancel" (56 high, 40 at Compact). On the desktop the block has
  its 6dp scroll bars while it overflows. The log text reads left to right in Arabic too.
- States: loading (the indicator in the block's place, the main button waiting), empty, the log
  unreadable, the page not opening.
- Offer at the next start: a dialog over Today, 312 wide (480 on the desktop). Title "Flaremap
  closed unexpectedly"; body "A record of the problem is saved on this phone. You can read it
  before you send anything. Dismissing deletes it." (desktop: "this device"); filled "View
  report", tonal "Dismiss".
- Onboarding step 3: the phone has the reminder time and "Start" only. The desktop has the title
  "Reminders", the note "Reminders are not available on this device." and "Start" [Q5].
- `ic_crash_report`: a bug (body, head line, four legs, two feelers), 2dp round strokes inside the
  central 20 x 20, one path, `#000000`. It does not mirror.

### 3.3 F3 Turning the lock off

- Privacy and lock with the lock on: "App lock" with its switch, "Lock after" chips, "Mask the app
  preview" (phone only: the desktop has no such capability, so the row hides), then "Hidden
  people" with one switch per person and the word "Hidden" with `ic_hidden` on a hidden one.
- Dialog, ordinary roles [Q7]: "Turn off the lock?" / "Noor will show again in the switcher and
  on Today." / filled "Turn off lock", tonal "Keep lock on". With two hidden people: "Alex and
  Noor will show again in the switcher and on Today." With three or more I propose "3 people will
  show again in the switcher and on Today." (not drawn).
- On the phone's 312 dialog the two actions stack, the main one on top, because they do not fit
  side by side at 56 high.
- Desktop: drawn as a proposal [Q9]; the lock row's line reads "The device's own unlock".

### 3.4 F4 The manual way into flare mode

- The chip "Rough day" with `ic_flare`, last in the check-in's context row after "Now", "New
  product" and "Travel". 32 high in a 48 target (28 in 40 at Compact), `surfaceContainerHigh` on
  the sheet. It is not a toggle: one tap starts flare mode.
- With two or more illnesses the chip reads "Rough day: Eczema", the illness the sheet is on
  [Q11].
- After the tap: the sheet closes, what was entered is saved as a normal check-in (Confirmation
  toast "Check-in saved"), and the flare screen opens. No morph, no spring.
- Settings list: "Flare mode" with `ic_flare`, value "Off" or "On · Eczema". It opens a screen
  with, per illness, a switch row "Flare mode" and a row "Threshold" ("Suggested at 7 or higher")
  that goes to the illness editor [Q12]. Top line: "One simple screen for a rough day.
  Notifications pause, except treatment reminders."
- Desktop: the check-in is the 400 pane beside Today; Today narrows to four columns.

### 3.5 F5 The Undo toast

- The record (phone sheet, desktop 480 dialog): "Eczema flare", peak shape, "28 Nov to 3 Dec",
  "6 days", "Detected from your entries", tonal "Edit dates" and "Not a flare".
- After "Not a flare": the `secondaryContainer` band "Flare started" leaves the timeline and the
  Undo toast "Episode removed" / "Undo" shows, with no icon [Q13]. It has no timer.
- One toast host per window: on the desktop the toast is centred on the 1280 window, not on the
  detail pane (`f5-undo-toast-over-two-panes`, where the dashed line is only a guide).
- At 200% on the phone the tabs sit two by two and "Go to date" moves into "More actions", so the
  title has room.

### 3.6 F6 The moon tap

- Card: "Last night", "7 h 20 min" (`headlineSmall`), "11:10 PM to 6:30 AM", then five moon
  buttons in a row, 48 with a 36 moon, 8 apart, and the line "Tap a moon to confirm". "Confirm" is
  a tonal button (`surface` on the card) at the end of the header.
- Compact: 40 buttons with a 28 moon, 4 apart [Q14].
- Tapped: the chosen moon has a 3dp `primary` ring and the line reads "Good · saving"; the other
  moons are at 38% and do not take a tap; "Confirm" is disabled.
- Confirmed with a quality: the existing form (moon, "Good · 4", the edit button).
- Confirmed with "Confirm" only: the five moons stay and the line reads "Confirmed · tap a moon
  to add how it was" [Q14].
- Hover and focus on the desktop: an 8% layer and the tooltip with the word ("Good"); the 2dp
  focus ring.

### 3.7 F7 The Duration "Other" input

- One input for the three places: the preset chips with "Other" last. Choosing "Other" opens two
  outlined number fields under the chips, "Hours" and "Minutes", 112 wide each, 8 apart, focus in
  Hours [Q15]. At 200% the fields stack at full width.
- When focus leaves the fields with a valid value they close and the chip reads the value, "1 h
  20 min", selected. Tapping that chip opens them again with the value.
- Limits proposed: hours 0 to 23, minutes 0 to 59, whole minutes, at least 1 minute.
- Western digits in both directions; in Arabic the fields run from the right, Hours first.
- Desktop: Tab moves between the fields, Enter keeps the value; the focused field has its 2dp
  `primary` border.

### 3.8 F8 The "For" row

- In the editor, after "Kind" and before "Schedule": the heading "For" with "Optional" beside it,
  then one illness chip per illness of the active person. Unselected: the neutral chip with the
  illness's accent dot. Selected: the accent container pair, `ic_check` and a 2dp accent outline
  (DS 11, the illness chip). Several can be selected; none means unlinked.
- A person with no illness: the row is not shown [Q16].
- An illness's Treatments tab lists the treatments linked to it, then tonal "Add treatment".
  Empty: "No treatments linked to Eczema" and "Add treatment".
- The person-wide list adds a line to each row: the linked illnesses, each with its mark, or "Not
  linked to an illness".
- Desktop: the editor is the 400 pane beside the Treatments list [Q23]; it scrolls when the
  window is 800 high.

### 3.9 F9 Next treatment, as-needed

- An as-needed row: `ic_as_needed`, the name in `titleMedium`, "As needed" in `bodySmall`, and a
  tonal "Log use" (`surface` on the card).
- Proposal A: when no scheduled dose remains the card reads "Nothing due today" and lists the
  as-needed treatments, one row each. Proposal B: the as-needed row sits under the scheduled dose,
  after a 1dp `outlineVariant` divider.
- "Log use" opens the form (phone sheet, desktop pane): the treatment's name with "As needed", the
  chip "Now" for the time, the field "Reason" with the placeholder "Optional", and filled "Log
  use".
- After a use: the row reads "Used 2:10 PM" with `ic_check`, "Log use" stays, and the Undo toast
  "Use logged" / "Undo" shows [Q17].

### 3.10 F10 The due dose on the flare screen

- The line sits under the header and the notifications line, above the question [Q18]. A row with
  `large` corners and a 1dp `outlineVariant` border, 64 minimum (52 at Compact): `ic_medication`,
  "Hydrocortisone cream, 8:00 PM" in `titleMedium`, and a tonal "Taken" with `ic_check`.
- After "Taken" the row keeps its place and height and reads "Hydrocortisone cream, taken 8:02
  PM" with `ic_check`, so no answer moves under the thumb. It leaves when the screen is next
  opened.
- Two doses due: two rows. I propose two at most; a third waits and takes the place of one that
  is marked.
- No "Skip" on this screen [Q18]. The flare check-in is unchanged: still two taps or fewer.
- At 200% "Taken" wraps under the text. With one line or two the phone screen still fits 800.
- Desktop: no rail, a 560 column in the middle; the answers stay 64 high [Q25].

### 3.11 F11 The fourth identity shape: the diamond

- Name and spoken name: **Diamond**. Place: fourth, after Square, Arch and Pill.
- Build: `RoundedPolygon(numVertices = 4, radius = 0.558f, rounding = CornerRounding(0.14f),
  centerX = 0.5f, centerY = 0.5f)` in a unit box. With four vertices the first one is at 0
  degrees, so the polygon is already a diamond and needs no rotation.
- Vertices before rounding: (1.058, 0.5), (0.5, 1.058), (-0.058, 0.5), (0.5, -0.058). The radius
  is 0.5 plus 0.4142 x 0.14, so the rounded tips touch the middle of each side of the box, as the
  severity shapes are scaled to reach their box.
- Corner rounding: 0.14 of the box on every vertex (5.6 at 40dp, 3.9 at 28dp), no smoothing.
- Unit-box path (also in `shapes/identity-fourth.svg`):
  `M0.401 0.041A0.14 0.14 0 0 1 0.599 0.041L0.959 0.401A0.14 0.14 0 0 1 0.959 0.599L0.599 0.959A0.14 0.14 0 0 1 0.401 0.959L0.041 0.599A0.14 0.14 0 0 1 0.041 0.401Z`
- Room for the initial: a centred square 0.558 of the box (22.3 at 40dp, 15.6 at 28dp). The
  initial is centred; it is `titleMedium` at 40 and `labelLarge` at 28.
- Symmetric left to right and top to bottom, so it never mirrors.
- Why this one: it is the outline furthest from a circle that still holds a letter. A rounded
  hexagon or pentagon was the other candidate; at 28dp it reads close to a circle and close to the
  band 2 severity shape, so I did not propose it.
- Picker: four options, each a 56 button (40 at Compact) with `large` corners and the shape at 40
  (28). The chosen one has a 2dp `primary` outline, a 16dp check badge and its name in a heavier
  weight under it, so it is never marked by colour alone. In the illness editor the shapes are
  filled with the illness's accent; in the person editor they are the avatar, with the initial.
- Stand-ins used for the other three (from the brief's words only): square with 0.3 corners; arch
  with a half-circle top and 0.14 bottom corners; pill 0.6 wide with full rounding.

## 4. Questions and proposals

### The brief's questions (part 9)

1. **F1, helper line on desktop.** Drawn: the owner's wording with "the phone's" on the phone and
   "the device's" on the desktop. Proposal: "the device's" everywhere. It is one string for both
   platforms and it is also right on a tablet.
2. **F1, Display size on phones.** Drawn on both. Proposal: show it on phones too. A phone can
   have a mouse or a keyboard case, and a tablet build will need it.
3. **F2, title and address.** Proposal: "Logs and reports" for the row and the screen. The
   address stays `[ISSUE PAGE ADDRESS]`.
4. **F2, the log off.** Drawn: "Report a problem" stays and opens the empty state "There is no
   log to share yet." No "Delete log". See also [Q27].
5. **F2, desktop onboarding step 3.** Drawn: the step stays, with a short neutral note and no time
   picker. Proposal: keep the step rather than skip it, so the count "3 of 3" is the same on every
   platform.
6. **F2, when the offer shows.** Drawn: a dialog on phone and desktop, over Today, once the
   setting is known. "Dismiss" deletes the record and the dialog says so.
7. **F3, wording and roles.** Drawn: ordinary roles, filled `primary` "Turn off lock" and tonal
   "Keep lock on". No data is lost, so the `error` roles would overstate it.
8. **F3, when nobody is hidden.** Drawn: no dialog; the lock turns off at once.
9. **F3 and desktop, the lock.** Drawn as a proposal. If the lock is not on the desktop in P1,
   the four desktop frames of F3 are not needed.
10. **F3, authentication.** Proposal: ask for the device unlock after the dialog's "Turn off
    lock", as the last step, so that cancelling the system prompt leaves everything as it was. Not
    drawn: the prompt is the platform's.
11. **F4, which illness.** Proposals: the chip acts for the illness the sheet is on, and says so
    when there are several; it starts at once, without a confirmation, like "Exit flare mode";
    what was already entered is saved as a normal check-in, not discarded and not asked about;
    while flare mode is on, the sheet opens only to edit an earlier entry and the chip is not
    shown.
12. **F4, the Settings row.** Drawn: a row that opens a short screen with one switch per illness
    and a row to its threshold.
13. **F5, wording and icon.** Proposal: "Episode removed", no icon. "Not a flare" has no icon of
    its own, and `ic_delete` would say more than happened. Yes: Undo also lets detection mark
    those days again, since it restores the state before the tap.
14. **F6, confirmed without quality.** Drawn: the confirmed form with the five moons still there
    and tappable. Compact: a 40 button with a 28 moon.
15. **F7, the input.** Proposal: two plain number fields inline, not the time picker. A clock dial
    says "time of day", fields are faster to type, and they work with a keyboard. Limits and
    messages are in 3.7 and section 2.
16. **F8, unlinked treatments.** Proposals: an unlinked treatment shows only in the person-wide
    list; "Add treatment" from an illness opens the editor with that illness already selected; a
    person with no illness is not shown the row; the person-wide list names the linked illnesses
    on each row.
17. **F9, the as-needed card.** Both drawn. My recommendation is A: the card's title is "Next
    treatment", and an as-needed item is never "next" while a scheduled dose is. After a use the
    row shows its time and the toast offers Undo.
18. **F10, several doses, Skip and place.** Proposals: one line per due dose, two at most; no
    "Skip" (the decision names "Taken" only, and Today still offers Skip); above the question, so
    someone who arrives from a reminder sees it first, and it stays in view at 200% text.
19. **F11, the shape.** Name "Diamond"; fourth in the picker; the person picker is drawn under the
    colour chips as a proposal; a person and an illness may share a shape as they may share an
    accent, since a name always goes with it. I have no view of the three existing outlines: the
    screenshot was not in the folder, so DR19 stays open.

### New questions

20. **A failed tap on a setting.** While its Error toast is open, the radio row or switch keeps
    the user's choice, as the moon does in F6. Proposal for the rest: "Try again" saves it;
    closing the toast returns the control to the stored value. The other way is to return it at
    once. Applies to F1, F2 and F4.
21. **F2, "Copy address".** When no browser can open the issue page, the fitting action I could
    find is to copy its address. Is copying allowed there, and should "Copy log" be offered too?
22. **Radio row at Compact.** The reference gives 64 and a 24 radio and no Compact value. Drawn:
    the list row's 44 / 52 and a 20 radio.
23. **Forms on the desktop.** Drawn as the 400 supporting pane: nap, as-needed use, treatment
    editor, illness editor, person editor. Drawn as a 480 dialog: the report preview and the
    episode record. Beside a list and its detail the list leaves, as DS 7 says for the check-in.
24. **Person editor, "Who is this?".** The 07 results have the choice "Me" / "Someone I care for".
    This brief says there is no person called "Me". I left the row as it was. Should the first
    option be reworded?
25. **Flare answers at Compact.** No Compact value is given. Drawn at 64, as on the phone.
26. **Avatar contrast in light.** Accent containers are 1.18:1 to 1.19:1 against `surface` (1.84:1
    to 1.86:1 in dark). The initial is fine (11.7:1 or more in light, 7.7:1 or more in dark), but
    the shape's edge is below 3:1. Proposal: a 1.5dp outline in the accent on avatars (3.96:1 to
    4.88:1 in light). Not drawn.
27. **F2, turning the log off.** Does it delete what is already written? The frames assume it
    does not say, and show only the switch and its line.
28. **Confirmation toast border.** Open in DS 11. Drawn: `primary`, as Error has `error`.
29. **The pill on illness detail.** My detail frames have no pill, so the toast is 16 from the
    bottom. If the pill shows there, the toast is 8 above it.
30. **Line colour of the due dose row.** Its 1dp border is `outlineVariant` (1.4:1 on `surface`).
    It is not the only cue, but `outline` (4.1:1) would be firmer.

## 5. Deviations

| # | What | Why |
|---|---|---|
| 1 | Radio row at Compact: 44 / 52 and a 20 radio | The reference has no Compact value [Q22] |
| 2 | Moons at Compact: 40 button, 28 moon | The brief asks for a proposal [Q14] |
| 3 | Flare answers stay 64 at Compact | No Compact value [Q25] |
| 4 | Confirmation toast border `primary` | Open in DS 11 [Q28] |
| 5 | The supporting pane's own values: 12 from the window's top, bottom and end, 28 corners, 16 padding, `surfaceContainerLow` | The reference gives its width and side only |
| 6 | Dialog actions stack on the phone | Two 56-high actions with these labels do not fit 264 |
| 7 | Phone frames at 200% and three F11 sheets are taller than 800 | To show everything unclipped |
| 8 | Frame names with `-off`/`-on`, `-nap`/`-exercise`/`-metric`, `-one`/`-two`, and three extra F5 stills | One name per picture |
| 9 | Desktop Settings detail is a card with its title, not a second top bar | The brief points to the 16 and 19 results for it |
| 10 | At 200% on the phone, illness detail's tabs are two by two and "Go to date" is in "More actions" | So the title and the tabs are not cut |
| 11 | The illness mark in a top bar, a row or a pulse card on Today is the illness's shape in its accent, where the earlier results drew a 16dp dot or nothing | DS 5.3 gives every illness a shape; a dot is a circle |
| 12 | Timeline rows show other sample days than the 13 results | Sample data only; the layout is the same |
| 13 | The identity-shape stand-ins | Drawn from words, not from the app |

## 6. Spoken labels

Icon-only controls: "Back"; "Close" (editors, panes, toasts); "Go to date"; "Settings"; "More
actions"; "Switch person" (the avatar button); "Edit last night"; "Lower" and "Raise" (severity);
"Less Caffeine", "More Caffeine", "Less Water", "More Water"; rail items by their names.

Controls whose spoken label says more than they show:

- Moon buttons: "Sleep quality 4 of 5, Good" (each with its number and word), pressed or not.
- "Rough day" chip: "Rough day, starts flare mode for Eczema".
- "Other" chip: "Other duration"; when set, "Other duration, 1 hour 20 minutes".
- "Log use": "Log use, Antihistamine". "Taken" on the flare screen: "Taken, Hydrocortisone
  cream".
- The flare band: "Flare started, opens the episode".
- Switches: "Keep a local log", "App lock", "Mask the app preview", "Hide Sam" (per person),
  "Flare mode, Eczema" (per illness), "Remind me", "Haptics".
- Shape options, a radio group "Shape": "Square", "Arch", "Pill", "Diamond", with "selected".
- Illness chips in "For": the illness's name, with "selected".
- Avatars and illness marks are skipped; the name beside them is read.

Toasts, announced politely: "Episode removed. Undo."; "Use logged. Undo."; "Check-in saved."; and
each Error toast as its message followed by "Try again".

## 7. Motion

- Radio row: the dot moves on its spring; reduced motion: a cross-fade.
- Toast: fades in while rising 8dp (`f5-toast-motion-closed`, `-mid`, `-open`) and leaves the same
  way in reverse; reduced motion: a cross-fade with no rise.
- Moon tap: `f6-lastnight-morning`, `f6-lastnight-moon-tapped`, `f6-lastnight-confirmed-quality`
  are its three stills. The chosen moon fills, then the card cross-fades to its confirmed form;
  reduced motion: the moon switches at once, then the same cross-fade.
- Flare screen (F4 after the tap, F10): no morph and no spring, whatever the setting. The due
  dose row changes its content in place; the toast cross-fades.

## 8. Acceptance, checked against the brief

| Acceptance point | Result |
|---|---|
| Every colour, type style, corner, spacing and size is a token, a Compact value or a deviation | Yes, with the 13 deviations above |
| Every state in part 3 has a frame at its sizes; every failure has its own message and action | Yes: 352 frames; section 2 |
| 48 x 48 at Default and 40 x 40 at Compact, except "Undo" at 40 high | By construction: chips, switches, icon buttons and moons are wrapped in a target of that size. Not measured on the renders |
| Toasts use existing roles only | Yes |
| Right to left and 200%: nothing clipped, overlapped or misordered | Checked by eye on the phone frames; see section 9 for what was not looked at. At 200% on the desktop, panes that are taller than the window scroll |
| Flare screen has no morph and no spring; F10 keeps two taps or fewer | Yes |
| The fourth shape is not a circle or near-circle and is told apart at 28dp | Yes for the outline. But see [Q26] for avatars in light |
| No new icon except `ic_crash_report` | Yes |

## 9. Verified and not verified

Verified:

- All 352 frames were rendered to PNG with headless Chrome from the same HTML as the canvas
  artboards. Web fonts loaded.
- I looked at reduced contact sheets of the phone frames of every item (for F2 and F7, the first
  of their two sheets), of the desktop frames of F5, F8, F9 and F11 (the first sheet of each), one
  F2 desktop sheet and the whole F1 dark artboard. I fixed what I saw: a clipped dialog title,
  tabs cut at 200%, a value over its title in the Settings list at 200%, a button over its text on
  the flare screen and on the Next treatment card at 200%, and English values left in Arabic
  fields.
- Contrast, computed from the tokens: Undo toast message 13.0:1 light and 10.0:1 dark; "Undo"
  7.4:1 dark and 4.65:1 light; Error toast text 13.3:1 and 7.2:1; helper text 6.1:1 or more; field
  error text 5.7:1 or more; `outline` border on `surface` 4.1:1 and 5.9:1; avatar initials 11.7:1
  or more in light and 7.7:1 or more in dark; illness marks 3.96:1 to 4.88:1 in light.
- The icon files pass the DS 8.2 checks my export runs (one path, no style or transform, two
  decimals, inside the central 20 x 20, SVG and XML path data equal).
- The canvas index was read and compared before each publish; it had not changed under me.

Not verified:

- The canvas page itself was published and not opened.
- After the fixes I re-rendered every frame they touched, and looked again only at the frames I
  had changed. The desktop frames of F3, F4, F6, F7 and F10, and the second sheets named above,
  were seen only as samples while building, not one by one.
- Target sizes and the 2dp grid were not measured on the renders.
- The Arabic is a machine draft and no Arabic reader checked it. Weekday letters and the names of
  colours and shapes need a translator.
- The three existing identity shapes: I did not see the app's own outlines.
- Nothing here was built or run in the app, and no screen reader or keyboard was used on it.

## 10. Files

- `HANDOFF.md`: this file.
- `frames/`: 22 static HTML artboards, `followups-f01-light.html` to `followups-f11-dark.html`.
- `png/`: 352 frames.
- `icons/svg/ic_crash_report.svg`, `icons/xml/ic_crash_report.xml`, `icons/preview.png`.
- `shapes/identity-fourth.svg`: the diamond as a unit-box path.
