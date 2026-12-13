# Flaremap design brief: follow-up screens F1 to F11 (step 22)

Eleven screens and frames whose behaviour the owner has already decided but that no earlier design
step drew. Each is a small extension of a screen the earlier steps delivered, so this brief gives
the decided behaviour, the earlier result to build on and the frames to add. Nothing in it
redesigns a screen the earlier steps delivered.

## How to use this brief

- This brief is self-contained. It holds the decided behaviour, the frames to draw, the open
  questions and the design-system reference at the end. Paste it whole, or upload the zip.
- Attach the earlier results listed in `BRIEF-NOTES.txt`, and run it in the same design project as
  the earlier steps, so it can see their screens, icons and components. Where the attached results
  and this brief disagree, this brief wins (see part 2, "Toasts" and "Known differences").
- Use invented sample data only: sample names (for example "Sam" and "Alex"), sample illnesses
  (Eczema, Migraine), sample treatments ("Hydrocortisone cream", "Antihistamine") and sample
  values. Never real health data, real names or secrets. There is no person called "Me": the first
  person is an ordinary person with a name the user typed, and the wording for someone cared for
  differs only in the title ("How are you?" and "How is Sam?").
- Where this brief is silent or two rules seem to conflict, do not invent behaviour. Add a
  question to the question list (part 9) and design the rest. Parts that depend on an open
  question are marked `[Qn]`, and each one has a proposal you may draw until the owner answers.
- Tags such as `[B6]` show the feature in the product spec, `[16-b1]` the design-review item the
  decision came from, and `[DS 6.1]` a section of the design-system reference at the end.
- The sections F1 to F11 are independent. Draw them in any order; their numbers are the owner's
  and are used in every frame name.

## Part 1. Product context

Flaremap is an illness and diet tracker for people living with a long-term condition such as
eczema, IBS, migraine, asthma or acne, and for people who care for someone with one. It runs on
Android and iOS phones and on desktop (Windows, macOS, Linux). It is local-only and offline-first
(no accounts, no sync), has minimal text (labels of 1 to 3 words, one-line messages), and is
available in English and Arabic: every screen supports right-to-left.

Fixed product rules that shape every screen:

- Not medical advice and no diagnosis. Never guilt, failure or loss wording about missed logging
  [H3]. Missed days are neutral gaps.
- Data hierarchy: Person, then Illness, then Metrics. Every screen shows only the active person's
  data.
- Severity is a 0 to 10 scale shown as a shape and a number; sleep quality is a separate 1 to 5
  scale of moons. A severity circle means band 1, so no identity shape is ever a circle.
- A destructive action asks for confirmation or offers Undo. An Undo offer is a toast that stays
  until the user acts on it, closes it, switches person, or a newer undo offer replaces it.
- The flare screen has no navigation pill and no quick-log button, always reduces motion, and
  finishes a flare check-in in two taps or fewer.

What the earlier steps already delivered, and where each F item sits in it:

| F | Screen it extends | Earlier step |
|---|---|---|
| F1 | Settings, Appearance | 16 settings |
| F2 | Settings, crash reporting and logs; onboarding step 3 | 16 settings, 07 onboarding and people |
| F3 | Settings, Privacy and lock | 16 settings |
| F4 | Check-in sheet; Settings list; flare mode | 06 check-in, 16 settings, 11 flare mode |
| F5 | Episode record; illness timeline; the toast | 11 flare mode, 13 illness detail, 17 toasts |
| F6 | Last night card on Today | 09 sleep |
| F7 | Nap sheet; Exercise tracker; Duration metric input | 09 sleep, 05 context trackers, 04 illness profiles |
| F8 | Treatment editor; illness detail, Treatments tab | 10 treatments, 13 illness detail |
| F9 | Next treatment card on Today | 10 treatments |
| F10 | Flare screen | 11 flare mode |
| F11 | Identity shapes: illness editor, person editor, avatars | 04 illness profiles, 07 onboarding and people |

## Part 2. Rules for every frame

These apply to every frame in this brief. They are the current rules of the project (owner,
2026-12-03 and later), so they replace the older wording in the earlier briefs.

Sizes and sets. Every frame is named
`f<N>-<screen>-<state>-<theme>-<phone|desktop>[-rtl|-200]`, for example
`f6-lastnight-moon-tapped-light-phone`. Each frame table in part 3 has a "Sizes" column with
these codes:

| Code | Frames |
|---|---|
| P | Phone, 360 x 800, Default density, light and dark |
| D | Desktop, 1280 x 800, Compact density, light and dark [DS 6.1] |
| Dl | Desktop, 1280 x 800, Compact density, light only |
| R | Right to left, phone and desktop, light, with draft Arabic marked "draft translation" |
| Z | 200% text, phone and desktop, light |

Desktop frames use the Compact density values of [DS 6.1] (40 x 40dp targets, hover and focus
states, visible focus rings, tooltips on icon-only controls, scroll bars where content overflows).
Where a screen is a sheet on a phone, draw it as the dialog or pane the earlier results use at
1280 x 800. Other window sizes follow the earlier results and are not drawn here.

States. Every screen has these phases where it loads or can fail, and each shown phase needs a
frame: loading (only after a short delay, with the shared progress indicator, or its reduced-motion
form [DS 7]); empty (one shape and one action, no guilt wording); error (a short message and a
fitting action); content. While content refreshes it stays visible.

Failures. Every failure a frame shows has its own wording and an action that fits it (UI-16: the
message names that failure, and the action is the one that helps: Try again, Open settings, Cancel).
A generic "Something went wrong" is only for a failure the app has no kind for. Draw each failure
this brief lists once, write its final wording, and list it in the hand-off. A failed save keeps
what was typed. The app never crashes on a failure: it shows a message and, where useful, a Retry.

Actions and input:

- One primary action per screen: one filled `primary` button; every other button is tonal. On Today
  the quick-log button is that action, so buttons on its cards are tonal.
- A destructive action asks first (a dialog in the `error` roles) or offers Undo (the toast).
- Every interactive element has a 48 x 48dp target at Default density and 40 x 40dp at Compact
  density, even when it looks smaller. The one exception is the toast's "Undo" action at 40dp high
  [DS 11].

Toasts. The snackbar of the early briefs is replaced by the toast [DS 11]. This brief states its
values in the reference; they win over the attached 17-toasts results, whose coloured families
(green, blue, yellow) the owner did not accept. The toast uses existing roles only: Confirmation
`primaryContainer`, Warning `secondaryContainer`, Error `errorContainer`; Info, Offline and Undo are
neutral `surfaceContainerHighest` with a 2dp `outline` border. Placement: on phones 8dp above the
floating navigation pill; on larger windows centred on the window, 24dp from the bottom (16dp with
no navigation bar), above a sheet's or dialog's scrim.

Copy [H3, UI-14]:

- Labels of 1 to 3 words, one-line messages. Propose English copy in the frames and draft Arabic
  for the right-to-left frames, marked "draft translation".
- Never guilt, failure or loss wording about missed logging.

Layout:

- Everything on the 2dp grid, using the spacing tokens only. Start and end, never left and right.
- No fixed height on any container that holds text; use a minimum height where a target needs one.
- Every frame works at 200% text: text wraps, layouts reflow, nothing is clipped.
- Light and dark for every frame, except where the Sizes code says light only.

Accessibility [J3]:

- Text 4.5:1, large text and meaningful graphics 3:1. Never colour alone.
- Every icon-only control has a spoken label; list them in the hand-off.
- Reduced motion removes morphs and springs and leaves cross-fades.

Platforms. A platform capability (notifications, device lock, haptics, camera, opening a web page)
can be missing. Where a frame uses one, draw the "not available" form: the control hides, or a
short neutral note replaces it. Desktop has no haptics.

Known differences between the sources (do not resolve them; each is in part 9):

- Where a source says "the phone's" setting, the app's copy for desktop says "the device's" [Q1].
- The product spec says the app lock is not available on desktop in P1; a later owner answer says
  desktop uses system unlock where possible [Q9].

## Part 3. The eleven items

The first lines of each section quote the owner's follow-up row unchanged.

### F1. The Motion setting [H4] [16-b1]

> The Motion setting in Settings, Appearance: a radio group System, Reduced, Full, default System,
> with the helper line "Follows the phone's reduce-motion setting; flare mode always reduces
> motion". If the owner does not want to wait, it is built as a second radio group with the same
> row.

Decided:

- Settings > Appearance has three radio groups with the same radio row [DS 11]: Theme (System,
  Light, Dark), Display size (Automatic, Compact, Default) and Motion (System, Reduced, Full), in
  the order of the 19 results. Each defaults to its first choice.
- Motion: System follows the device's reduce-motion setting; Reduced and Full override it. Flare
  mode always reduces motion, whatever the choice. One helper line sits under the group, in the
  words of the row above.
- Display size is decided (owner, 2026-12-02): Automatic picks the density from the input type
  (pointer or touch) once, when the window opens; Compact and Default override it; it changes
  sizes only, never layout. Draw it as the settings frames of the 19 desktop density results do, those frames also show a Large size, which is not decided, so draw three
  choices.

Extends: `appearance-system`, `-light`, `-dark` in the 16 settings frames, and `density-settings-light`
and `-dark` in the 19 desktop density results.

| Frame | Sizes |
|---|---|
| `f1-appearance-motion-system`: the whole Appearance screen with all three groups, Motion on System | P, D, R, Z |
| `f1-appearance-motion-reduced`, `f1-appearance-motion-full`: the same with that choice selected | P, Dl |
| `f1-appearance-motion-save-failed`: a choice that did not save, with its own message and Retry | P, Dl |

At desktop width the Settings list and Appearance are list and detail, as in the 16 results. The
Display size group is a decision of its own: show it on phone and desktop alike, and answer [Q2].
Open: the helper line on desktop [Q1], whether the phone shows Display size [Q2].

### F2. The logs and crash screen [ADR 0008] [16-b2, 07-b2]

> The crash and log screen as ADR 0008 has it: a "keep a local log" switch (on), "Report a
> problem" with the redacted preview and the issue page, and the next-launch offer of a pending
> crash record. No "Send crash reports" switch, here or on onboarding step 3.

Decided (ADR 0008, "Confirmed for the screens", owner, 2026-11-30):

- A switch "Keep a local log", on by default. The log is redacted before it is written. The app
  sends nothing itself: "Report a problem" shows the redacted text first, and the user submits it
  in the browser on the project's public issue page.
- "Report a problem" shows the redacted text in the platform's monospace face on a
  `surfaceContainer` block, then "Open the issue page" and "Cancel", and the line "Opens
  [ISSUE PAGE ADDRESS] in your browser." (the address is a placeholder until it is decided [Q3]).
- The next-launch offer: when the app closed because of a crash and the log is on, the next start
  offers the one stored crash record for reporting, with the same redacted preview. Dismissing the
  offer clears the record. If the log is off, no offer is shown and the record is deleted
  unseen. There is at most one record.
- There is no "Send crash reports" switch anywhere, until a reporting SDK is approved. The
  onboarding step 3 frame therefore has the reminder choice only.
- The Settings row for this screen uses `ic_crash_report`. The owner asked for a redraw (07-b3): a
  bug or a warning picture, not the pulse in a square of step 7, which suggests health data. Draw
  it in this step (see part 6).

Extends: `crash-off`, `-on`, `-preview`, `-nolog` in the 16 results (they draw a "Send crash
reports" switch the owner did not keep), and `onboarding3-content`, `-desktop` in the 07 results
(they draw the same switch). The debug crash banner and record dialog of steps 20 and 21 are
developer-only and never ship; use them only as a style reference for the offer's dialog.

| Frame | Sizes |
|---|---|
| `f2-settings-list-logs-row`: the Settings list with the row, its icon and the title [Q3] | P, D, R |
| `f2-logs-on`: "Keep a local log" on, "Report a problem" below | P, D, R, Z |
| `f2-logs-off`: switch off, and what "Report a problem" shows then [Q4] | P, Dl |
| `f2-report-preview`: the redacted log, "Open the issue page", "Cancel" | P, D, R, Z |
| `f2-report-loading`, `f2-report-empty` ("There is no log to share yet.") | P, Dl |
| `f2-report-unreadable`: the log cannot be read | P, Dl |
| `f2-report-cannot-open`: the issue page cannot be opened on this device, with an action that fits | P, Dl |
| `f2-offer-pending`: the next-launch offer over Today, with the preview one tap away [Q6] | P, D, R, Z |
| `f2-offer-declined`: after declining, Today with nothing shown | P, Dl |
| `f2-switch-save-failed`: the switch change did not save | P, Dl |
| `f2-onboarding3-no-crash-switch`: step 3 without the crash row; on desktop the short neutral note of 07-b4 [Q5] | P, D |
| `f2-icon-crash-report`: the redrawn `ic_crash_report` at 24 and 48px, light and dark, and in the Settings row | P |

Open: the title and copy [Q3], the off state [Q4], desktop step 3 [Q5], where the offer shows
[Q6], the issue page address [Q3].

### F3. Turning the lock off [I1] [16-b3]

> The confirmation dialog for turning the lock off, which unhides every hidden person.

Decided (SPEC I1; owner, 2026-11-30; 2026-12-10):

- With the lock on, Privacy and lock lists one switch per person, "Hidden people". A hidden person
  is left out of the switcher and Today until the app is unlocked in that session.
- Turning the lock off unhides every hidden person, after a confirmation. The dialog says so
  plainly, once, in one or two lines.
- A hidden person's reminders still fire while the app is locked, and their text names no one. The
  dialog does not need to mention it.

Extends: `privacy-on` and `privacy-off` in the 16 results.

| Frame | Sizes |
|---|---|
| `f3-privacy-lock-on-hidden`: Privacy and lock with the lock on and one person hidden (the dialog's starting point) | P, D |
| `f3-lock-off-dialog`: the confirmation, with Cancel and its confirm button [Q7] | P, D, R, Z |
| `f3-lock-off-dialog-several`: the same with two hidden people, if the wording changes with the count | P, Dl |
| `f3-privacy-lock-off-after`: after confirming: lock off, the hidden switches gone, everyone visible | P, Dl |
| `f3-privacy-cancelled`: after Cancel: the lock switch back on and the hidden people unchanged | P, Dl |
| `f3-lock-off-no-hidden`: turning the lock off when nobody is hidden [Q8] | P |

Open: whether the dialog uses the `error` roles [Q7], whether it is shown when nobody is hidden
[Q8], whether the device is asked to unlock first [Q10]; the lock on desktop [Q9].

### F4. The manual way into flare mode [B6] [11-b4]

> The manual way into flare mode: a "Rough day" chip in the check-in sheet's context row, and a
> "Flare mode" row in Settings.

Decided (SPEC B6; owner, 2026-11-30):

- Flare mode is entered manually ("rough day") or suggested when severity passes the illness's
  threshold. The two manual ways in are a "Rough day" chip in the check-in sheet's context row and
  a "Flare mode" row in Settings. The top bar has no room.
- Flare mode is per illness: with several illnesses, the one that triggered it comes first.
- Entering flare mode marks the start of a flare episode. It exits by tap ("Exit flare mode",
  no confirmation) or automatically after N days in a row under the threshold (N is 3 and
  adjustable per illness in its editor).
- The threshold is set per illness in the illness editor; Settings links there.
- The suggestion card on Today ("Rough day?", "Turn on", "Not now") is drawn and stays as it is.

Extends: `checkin-content` and the chips "Now", "New product", "Travel" in the 06 results; the
Settings list in the 16 results; `flare-content`, `episode-manual` and `threshold-content` in the
11 results.

| Frame | Sizes |
|---|---|
| `f4-checkin-rough-day-chip`: the check-in sheet with the chip beside the others (at 1280 wide the check-in is a 400dp pane) | P, D, R, Z |
| `f4-checkin-rough-day-states`: the chip at rest, pressed or hovered, focused, and disabled if it can be | P, Dl |
| `f4-checkin-several-illnesses`: a person with two illnesses, and how the chip says which one [Q11] | P, Dl |
| `f4-checkin-chip-flare-on`: the check-in while flare mode is already on, if the sheet can be opened then [Q11] | P |
| `f4-after-tap`: the flare screen reached from the chip (the sheet closes; what carries over is in [Q11]) | P, Dl |
| `f4-settings-list-flare-row`: the Settings list with the "Flare mode" row, off and on | P, D, R, Z |
| `f4-settings-flare-row-opened`: what the row opens or does [Q12] | P, Dl |
| `f4-settings-flare-start-failed`: flare mode could not be turned on, with its own message and action | P, Dl |

Open: which illness [Q11]; the Settings row's form, and how it relates to the threshold link
[Q12].

### F5. The Undo toast after "Not a flare" [B6, D3] [11-b7]

> The Undo toast after "Not a flare" removes an episode.

Decided (SPEC B6 and D3; owner, 2026-11-30; DS 11 toast; ADR 0011):

- "Not a flare" in the episode record removes the episode and stops detection marking those days
  again. A toast offers Undo; Undo brings the episode back with its dates [Q13].
- The toast is the Undo kind: neutral `surfaceContainerHighest` with a 2dp `outline` border,
  `medium` corners, message in `bodyMedium`, a text action "Undo" 40dp high, a 48dp close button,
  icon "the action's icon or none" [Q13]. It has no timer: it stays until Undo, the close button
  (or Escape on desktop), a person switch, or a newer undo offer. A swipe does not dismiss it.
  Moving between screens does not end it. A screen reader announces it politely.
- It shows 8dp above the navigation pill on a phone; centred on the window, 24dp from the bottom,
  on larger windows.

Extends: `episode-ended`, `episode-manual`, `episode-edited` and `flare-suggested` in the 11
results; the timeline's flare band in `timeline-content` in the 13 results; the Undo toast kinds
(`toast-undo-delete`, `-undo-archive`, `-undo-stop`) in the 17 results, for anatomy only, with the
colours of part 2.

| Frame | Sizes |
|---|---|
| `f5-episode-record`: the record with its tonal "Edit dates" and "Not a flare", as the starting point | P, D |
| `f5-timeline-undo-toast`: the timeline after removal: the flare band gone, the toast shown | P, D, R, Z |
| `f5-timeline-undone`: after Undo: the band back, the toast gone | P, Dl |
| `f5-timeline-dismissed`: after the close button: the band stays gone | P, Dl |
| `f5-undo-toast-over-two-panes`: the toast on the wide layout, centred on the window | Dl |
| `f5-remove-failed`: removing did not work, with its own message and action | P, Dl |
| `f5-undo-failed`: Undo did not work, with its own message and action | P, Dl |

Open: the wording and icon [Q13].

### F6. The moon tap on the Last night card [B3] [09-b1]

> The moon tap as the primary path on the Last night card (one tap confirms the night with that
> quality).

Decided (SPEC B3; owner, 2026-11-30; 2026-12-09):

- The morning card "Last night" shows the typical bed and wake times prefilled (the median of the
  person's last 14 logged nights of the same kind, or 23:00 to 07:00 until three exist), the
  duration, and five moons for quality 1 to 5 (Very poor, Poor, Fair, Good, Great).
- One tap on a moon confirms the night with its prefilled times and that quality, in one step.
  "Confirm" stays, for confirming the times without a quality. A dial in the editor adjusts times.
- The card shows from the usual wake time until it is confirmed or the day ends; then a neutral
  gap. It is a 2 x 1 card. The moons on the card are 48dp buttons with a 36dp moon [DS 11] (owner test DR1
  checks them); the editor's moons are 56dp. No Compact size is set for them: keep the 40 x 40dp
  target and answer [Q14].
- The default case is one tap.

Extends: `sleepcard-morning`, `-confirmed`, `-empty`, `sleep-editing` in the 09 results, and Today
in the 12 results.

| Frame | Sizes |
|---|---|
| `f6-lastnight-morning`: the card with the moons as the main control and "Confirm" as the smaller one | P, D, R, Z |
| `f6-lastnight-moon-hover-focus`: a moon hovered or focused, with its name | Dl |
| `f6-lastnight-moon-tapped`: the moment after a tap: the chosen moon selected, saving | P, Dl |
| `f6-lastnight-confirmed-quality`: confirmed with quality (the existing confirmed form) | P, D |
| `f6-lastnight-confirmed-times-only`: confirmed with "Confirm" and no quality, and how quality can still be set [Q14] | P, Dl |
| `f6-lastnight-save-failed`: the tap did not save, with its own message and action; the moon stays chosen | P, Dl |
| `f6-today-with-card`: Today with the card among the others (6 columns at 1280) | D |

Open: the confirmed-without-quality state [Q14].

### F7. The Duration "Other" input [B3, B4] [09-b8, 04-N1, 05-N1]

> The Duration "Other" input (hours and minutes) for the nap, the Exercise tracker and the
> Duration metric.

Decided:

- A duration is entered as hours and minutes. Three places use a row of duration chips with
  "Other" last: the nap's "How long" (20 min, 30 min, 45 min, 1 h, Other; a nap is a start and a
  length), the Exercise tracker (15 min, 30 min, 60 min, Other) and a Duration metric in the
  check-in (15 min, 30 min, 1 h, 2 h, Other).
- Choosing "Other" opens the input; the chosen value is then shown on the chip, for example
  "1 h 20 min". The presets differ per use, as drawn.
- One input serves all three, with the foundation's time picker as the starting point [Q15].

Extends: `nap-new`, `nap-editing` in the 09 results; the Duration chips in `trackers-inputs-light`
and `-dark` in the 05 results; the Duration input in `illness-inputs-light` and `-dark` in the 04
results; the check-in sheet in the 06 results.

| Frame | Sizes |
|---|---|
| `f7-duration-other-open`: the input opened from "Other", empty or at its start value, for each of the three places | P, D, R, Z |
| `f7-duration-other-filled`: a value entered, the chip showing it, in each place | P, Dl |
| `f7-duration-other-editing`: an existing "Other" value opened again | P, Dl |
| `f7-duration-other-invalid`: a value the input cannot accept, with its own message [Q15] | P, Dl |
| `f7-duration-keyboard`: desktop with typed entry and keyboard focus | Dl |

Hours and minutes read the same in both directions (Western digits always). Open: the form and
the limits [Q15].

### F8. The treatment's "For" row [B5] [10-b4]

> The treatment editor's "For" row (chips of the person's illnesses, optional) and the illness side
> of the link on the Treatments tab.

Decided (SPEC B5; owner, 2026-11-30):

- A treatment may be linked to one or more illnesses, and the link is optional. A treatment shows
  on the Treatments tab of each illness it is linked to. An unlinked treatment belongs to the
  person only. The person-wide Treatments list shows all of the person's treatments.
- The editor's "For" row is a row of chips, one per illness of the active person, several can be
  selected; none selected means unlinked. Deleting an illness removes the link only.

Extends: `treatment-new`, `treatment-editing` in the 10 results; `treatments-content` in the 13
results (the illness's Treatments tab); `treatments-content` in the 10 results (the person-wide
list).

| Frame | Sizes |
|---|---|
| `f8-editor-for-none`: the editor with the "For" row, nothing selected | P, D, R, Z |
| `f8-editor-for-one`, `f8-editor-for-several`: one and several chips selected | P, Dl |
| `f8-editor-for-no-illness`: a person with no illness yet [Q16] | P, Dl |
| `f8-editor-for-many`: seven illnesses wrapping, at 200% | Z |
| `f8-illness-treatments-tab`: an illness's Treatments tab listing its linked treatments | P, D, R, Z |
| `f8-illness-treatments-tab-empty`: nothing linked, with its one action [Q16] | P, Dl |
| `f8-person-list-linked`: the person-wide list, if a linked treatment shows its illness [Q16] | P, Dl |
| `f8-editor-save-failed`: the save did not work, with the link kept | P, Dl |

Open: what an unlinked treatment shows where, and whether "Add treatment" from an illness links it
[Q16].

### F9. The Next treatment card for an as-needed item [B5] [10-b8]

> The Next treatment card when the next item is as-needed.

Decided:

- A treatment can be "As needed": it has no times, weekdays or reminder. Its use is logged from
  the treatment's row and from the card; the use logs the time (default now) and an optional
  reason, kept on the device only. There is no limit on uses per day.
- Today's Next treatment card is named "Next treatment". For scheduled doses it shows the time,
  the name and the dose, with tonal "Taken" and "Skip"; an unmarked dose stays with its time and
  no overdue wording; doses that share a time are one row each; "Nothing due today" is one line.
- The card for an as-needed item is the frame to draw. Until the owner decides when the card shows
  an as-needed item, draw both proposals [Q17]: (A) only when no scheduled dose remains, the card
  offers the person's as-needed treatments; (B) an as-needed row sits under the scheduled rows.

Extends: `medcard-due`, `-taken`, `-skipped`, `-nothing`, `-none`, `asneeded-entry`,
`asneeded-saved` in the 10 results, and Today in the 12 results.

| Frame | Sizes |
|---|---|
| `f9-card-asneeded-a`: proposal A, with one as-needed treatment and with two | P, D, R, Z |
| `f9-card-asneeded-b`: proposal B, a scheduled dose and an as-needed row together | P, D |
| `f9-card-asneeded-logged`: after a use is logged, and whether Undo is offered [Q17] | P, Dl |
| `f9-asneeded-sheet-from-card`: the as-needed sheet opened from the card (time, optional reason) | P, D |
| `f9-card-asneeded-save-failed`: the use did not save, with its own message and Retry | P, Dl |

Open: when the card shows an as-needed item [Q17].

### F10. The due dose on the flare screen [B6] [11-b5]

> The flare screen's one-line due dose with "Taken".

Decided (SPEC B6; owner, 2026-11-30; 2026-12-09):

- When a treatment dose is due, the flare screen shows one line, for example "Hydrocortisone
  cream, 8:00 PM", with "Taken". One tap, no navigation. A treatment reminder tapped while flare
  mode is on opens the flare screen, where this line is.
- Treatment reminders are the only notifications flare mode keeps. The flare screen's one line
  about it stays.
- The line must not add a tap or a question to the flare check-in (two taps or fewer), must not
  crowd the 64dp answer buttons, and must hold at 200% text and in right-to-left.
- The decision names "Taken" only. Whether the line also offers "Skip" is not decided [Q18].

Extends: `flare-content`, `-saving`, `-saved`, `-failed` in the 11 results; the Next treatment
card in the 10 results.

| Frame | Sizes |
|---|---|
| `f10-flare-due-dose`: the flare screen with the line, where it sits [Q18] | P, D, R, Z |
| `f10-flare-due-dose-two`: two doses due [Q18] | P, Dl |
| `f10-flare-due-dose-taken`: after "Taken", the line gone or showing the time | P, Dl |
| `f10-flare-due-dose-saving`, `f10-flare-due-dose-failed`: saving and a failed mark with its own message and Retry | P, Dl |
| `f10-flare-no-due-dose`: nothing due, the screen as it is today | P |

Open: several doses due, and where the line sits [Q18].

### F11. The fourth identity shape [A1, A2] [04-b1, 07-b8]

> The fourth identity shape (square, arch and pill are drawn; never a circle), for illnesses and
> people.

Decided (DS 5.3; owner, 2026-11-30; 2026-12-10, 2026-12-11):

- Every illness and every person has an identity shape the user picks, beside the colour. The
  three shapes drawn so far are Material's rounded square, the arch (round top, flat base) and an
  upright pill (0.6 as wide as high). They are built in code (`RoundedPolygon`), and their outlines
  are the owner's; do not redraw them.
- Never a circle: a circle is severity band 1. Nothing that reads as a broad oval either (a turned
  pill did), and nothing from the severity star family.
- A person's avatar is their shape in their accent container with their initial in `onContainer`:
  40dp (28dp at Compact density). The default shape is the rounded square. A person and an
  illness may share an accent.

What to draw: only the fourth shape. Propose one outline that, with the other three, is told apart
at 28dp and 40dp in all seven accents, in light and dark, with an initial in it (centred, readable
at 4.5:1 text contrast on the accent container). Give it as a unit-box SVG path or as
`RoundedPolygon` vertices with their corner rounding, so it can be built in code the same way; it
should be symmetric left to right so it never needs mirroring. Describe the three drawn shapes in
words only, from this brief, and show them as faithful stand-ins marked "stand-in, built in code".
The owner attaches a screenshot of the avatar preview, which shows the three drawn shapes.

Extends: `editor-shape` in the 04 results (it drew a circle, which is removed, and a fourth
placeholder); `person-editing` in the 07 results (it has the colour chips and no shape picker, so
the person row here is a proposal [Q19]); the avatars in the 03 and 07 results.

| Frame | Sizes |
|---|---|
| `f11-shape-sheet`: the four shapes at 112, 56, 40 and 28dp, in the seven accents, with initial and without, beside a severity circle and a star to show the difference | P, Dl |
| `f11-illness-editor-shape-row`: the illness editor's shape picker with the four shapes (circle removed), the selected one marked without colour alone | P, D, R, Z |
| `f11-person-editor-shape-row`: the person editor with a shape picker below the colour chips [Q19] | P, D, R |
| `f11-avatars`: the avatar in the switcher, the people list and a list row, each shape | P, Dl |
| `f11-spec`: the outline as a path, its bounding box, its corner rounding and its spoken name | P |

Open: the shape's name, its place in the picker order, the status of the owner's approval of the
other three [Q19].

## Part 4. Layout

- Phone: one pane, push to detail. At 1280 x 800 and wider the earlier results' layouts apply:
  Settings is a list and a detail beside the docked rail; Today is six columns; the check-in is a
  400dp pane; the person-wide Treatments list and an illness's tabs fill the content area.
- Rows have minimum heights; at 200% labels wrap and switches stay aligned to the end.
- The Undo toast is one host per window (centred on the window, not on a pane).

## Part 5. Motion

- Choosing a Settings radio row: the dot moves, with its spring (cross-fade when reduced).
- The toast enters and leaves with its fade and short rise; reduced motion: a cross-fade [DS 7].
- A moon tap: the chosen moon fills, then the card cross-fades to its confirmed form. Reduced
  motion: the same without the morph.
- The flare screen shows no morphs and no springs at all, whatever the setting, including F10.
- Show motion as stills (closed, mid, open) only for the toast and the moon tap, and list the
  reduced-motion form of each in the hand-off.

## Part 6. Icons

Reuse, from the earlier results and the starter inventory [DS 8.6]: `ic_settings`, `ic_theme`,
`ic_privacy`, `ic_lock`, `ic_hidden`, `ic_biometric`, `ic_flare`, `ic_flare_exit`, `ic_threshold`,
`ic_check`, `ic_close`, `ic_info`, `ic_warning`, `ic_retry`, `ic_back`, `ic_forward`,
`ic_medication`, `ic_as_needed`, `ic_skip`, `ic_sleep`, `ic_time`, `ic_add`, `ic_delete`,
`ic_archive`, `ic_export`.

Redraw, owned by this brief:

| Name | Meaning | Ask | Mirrors in RTL |
|---|---|---|---|
| `ic_crash_report` | The Settings row for logs and crash reporting (F2) | A bug or a warning picture instead of a pulse in a square | no |

No other icon is new. If a frame needs one that is not in the inventory, use the nearest existing
icon and add a question. Deliver the redrawn icon as `icons/svg/ic_crash_report.svg` and
`icons/xml/ic_crash_report.xml`, with a preview sheet at the top of `icons/` (24 and 48px, light
and dark surface, default and active colour), all files meeting [DS 8.2].

## Part 7. Tokens and components

- Radio rows [DS 11]; list row; switch; chips and the illness chip [DS 11]; segmented tabs; dialog
  and the `error`-roles dialog; buttons; the toast [DS 11]; the sleep moons; the severity shapes;
  the avatar and identity shapes [DS 5.3, DS 11]; the failed-save banner.
- Counts and times in tabular figures. Compact values from [DS 6.1] on desktop.
- Every colour, type style, corner, spacing and size is a token from the reference. A value the
  reference lacks is a deviation, with its reason.

## Part 8. Not in this step

- F12 to F18 and the icon redraw `ic_waking` (separate follow-ups).
- Any screen the earlier steps delivered, other than the extensions listed here.
- A "Send crash reports" switch, a reporting SDK, discreet mode, an import screen, snooze.
- A Large display size, tablet frames, and desktop widths other than 1280 x 800.
- Coach, and every later-phase feature.

## Part 9. Open questions

Answer each with a proposal; the owner decides. Number any new question after these. Everything
below is also listed in `BRIEF-NOTES.txt` for the owner.

1. **F1, helper line on desktop.** The row quotes "the phone's reduce-motion setting". Desktop copy
   does not say "your phone" (07-b4). Proposal: "the device's" everywhere, or the phone wording on
   phones only.
   Decided (owner, 2026-12-13): "the device's" on every platform.
2. **F1, Display size on phones.** The decision (owner, 2026-12-02) puts it in Appearance without
   a platform. Does the phone show it?
   Decided (owner, 2026-12-13): the Display size row shows on phones as well as on desktop.
3. **F2, title and address.** The screen and its Settings row need a title (proposal: "Logs and
   reports", or "Problems and logs"), and the copy is approved with the screen. The issue page
   address is not decided; use `[ISSUE PAGE ADDRESS]`.
   Decided (owner, 2026-12-13): "Report a problem" opens an email draft, with the report attached, addressed to `mohammad.a.ihraiz@gmail.com` (the owner gave this address for this purpose). This replaces the issue page address. Decided (owner, 2026-12-13): the screen and its Settings row are called "Logs and reports".
4. **F2, the log off.** With "Keep a local log" off there may be no log. Proposal: "Report a
   problem" stays and shows "There is no log to share yet." Does the screen also offer "Delete
   log"? It is not decided, so it is not drawn.
   Decided (owner, 2026-12-13): turning the log off keeps the saved log (with Q27). A separate "Delete log" row deletes it. The log row's value reads "On" or "Off", not "Log on" or "Log off".
5. **F2, desktop onboarding step 3.** A short neutral note and no time picker, or skip the step
   (07-b4; the owner has not chosen).
   Decided (owner, 2026-12-13): step 3 is always shown, with a note when there is nothing to set, so the count stays "3 of 3".
6. **F2, when the offer shows.** The offer comes at the next start, once the setting is known.
   Over Today, as a dialog or as a sheet? Proposal: a dialog on phone and desktop.
   Decided (owner, 2026-12-13): accepted as drawn: the lock-on dialog over Today, on both platforms.
7. **F3, wording and roles.** Does the dialog use the `error` roles, though no data is lost?
   Proposal: a dialog with a filled `primary` confirm "Turn off lock" and "Keep lock on".
   Decided (owner, 2026-12-13): accepted as drawn: "Turn off lock" and "Keep lock on" with ordinary button roles.
8. **F3, when nobody is hidden.** Proposal: no dialog, the lock turns off at once.
   Decided (owner, 2026-12-13): accepted as drawn: no dialog when nobody is hidden.
9. **F3 and desktop, the lock.** The product spec says the lock is not available on desktop in P1;
   a later owner answer says desktop uses system unlock where possible. Draw F3 on desktop as the
   proposal, and say if it is not needed.
   Decided (owner, 2026-12-13): the app lock is on desktop in P1, using the OS unlock (Windows Hello or Touch ID where available). Where that is not available, including on Linux, it asks for the OS account password through the OS's own prompt. The app holds no secret of its own.
10. **F3, authentication.** Does turning the lock off first ask for the device unlock, before or
    after the dialog?
   Decided (owner, 2026-12-13): turning off the lock asks for the device unlock after "Turn off lock" is pressed in the dialog. If the unlock fails or is cancelled, the lock stays on.
11. **F4, which illness.** With several illnesses, does "Rough day" start flare mode for all of
    them, for the one the sheet is on, or ask? What happens to a check-in already started in the
    sheet? Is the chip shown while flare mode is on? Does it confirm, or start at once (proposal:
    at once, like "Exit flare mode")?
   Decided (owner, 2026-12-13): flare mode starts at once for the illness the sheet is on. The entry being filled in is saved as a check-in, and the chip is hidden while flare mode is on.
12. **F4, the Settings row.** A switch that turns flare mode on and off, or a row that opens a
    screen (per illness, with the threshold link)? Proposal: a row that opens a short screen with
    one switch per illness and a link to its threshold.
   Decided (owner, 2026-12-13): accepted as drawn: a row opens a per-illness switch screen with a threshold link.
13. **F5, wording and icon.** Message wording (proposal: "Episode removed") and the Undo icon: the
    action's icon or none. Confirm that Undo also lets detection mark those days again.
   Decided (owner, 2026-12-13): accepted as drawn: "Episode removed", with Undo restoring detection.
14. **F6, confirmed without quality.** What the card shows after "Confirm" with no quality, and
    whether a moon can be tapped later to set it. Proposal: the confirmed form with empty moons
    that stay tappable. Also, the size of the card's moons at Compact density.
   Decided (owner, 2026-12-13): accepted as drawn: "Confirmed · tap a moon to add how it was", with 40dp moons at Compact.
15. **F7, the input.** Two plain fields (hours, minutes) inline, or the time picker as a sheet or
    dialog? Its limits (largest duration, minute steps), and the error when it is empty or zero.
    The decision says "hours and minutes"; the form is open.
   Decided (owner, 2026-12-13): custom duration uses two inline number fields: hours 0 to 23 and minutes 0 to 59, at least 1 minute.
16. **F8, unlinked treatments.** Where does an unlinked treatment show: only in the person-wide
    list, or also on every illness's Treatments tab? Does "Add treatment" from an illness link it
    to that illness? Is a person with no illness shown the "For" row at all? Does the person-wide
    list show the linked illnesses on each row?
   Decided (owner, 2026-12-13): accepted as drawn: unlinked treatments show only in the person-wide list. "Add treatment" from an illness preselects that illness, the row is hidden when there is no illness, and the list names its illnesses.
17. **F9, the as-needed card.** The Next treatment rule never lists an as-needed item today, so
    the owner decides when the card shows one: proposal A (only when nothing scheduled remains) or
    B (a row under the scheduled ones). After a use, does the card show it and offer Undo?
   Decided (owner, 2026-12-13): layout A, with Undo after marking a dose used.
18. **F10, several doses, Skip and place.** The decision says "one line", and two treatments can be
    due at once (the Today card shows one row each). Proposal: one line per due dose. Is there a
    limit, and does the line offer "Skip" as well as "Taken"? Where does it sit: above the
    questions, or below them?
   Decided (owner, 2026-12-13): accepted as drawn: one line per due dose, two at most, no Skip, placed above the check-in question.
19. **F11, the shape.** Its name (proposal: a plain English word), its place in the picker order,
    the person picker as a proposal (the owner decided "user picks", the editor frames had none),
    whether a person and an illness may share a shape as they may share an accent, and the status of
    the owner's approval of the other three outlines (`UNVERIFIED.md`, DR19, is still open although
    the plan records them as approved).
   Decided (owner, 2026-12-13): the fourth shape is "Diamond", fourth in the picker, and shapes may be shared. The person picker is accepted. DR19 stays open: the screenshot of the three existing outlines is still missing (`UNVERIFIED.md`).

### New questions (the designer's, `HANDOFF.md` section 4)

20. **A failed tap on a setting.** Decided (owner, 2026-12-13): when saving a setting fails, the control keeps the user's choice while the Error toast (with Try again) is open, then shows the stored value.
21. **F2, "Copy address".** Decided (owner, 2026-12-13): replaced by the email decision (point 3). If no mail app can open the draft, a banner says so and offers "Copy address" and "Share report" (the system share sheet).
22. **Radio row at Compact.** Integrator's choice (2026-12-13; for the owner to review): the designer's values as drawn (S538).
23. **Forms on the desktop.** Integrator's choice (2026-12-13; for the owner to review): as drawn, 400 pane (S538).
24. **Person editor, "Who is this?".** Decided (owner, 2026-12-13, reversing the same day's earlier answer): the question is restored. The person editor shows the choice "Me" or "Someone I care for", as in the 07 results, and it sets `relation` (S539). It supersedes the answer that dropped it.
25. **Flare answers at Compact.** Integrator's choice (2026-12-13; for the owner to review): they stay 64, as drawn (S538).
26. **Avatar contrast in light.** Decided (owner, 2026-12-13): avatars get a 1.5dp accent outline.
27. **F2, turning the log off.** Decided (owner, 2026-12-13): it keeps the saved log (see point 4).
28. **Confirmation toast border.** Integrator's choice (2026-12-13; for the owner to review): `primary`, as drawn (S538; DS section 11).
29. **The pill on illness detail.** Decided (owner, 2026-12-13): the Log pill shows on illness detail, and toasts sit 8dp above it (S551).
30. **Line colour of the due dose row.** Decided (owner, 2026-12-13): `outlineVariant` for its 1dp border, as drawn (S552).

## Part 10. Deliverables and acceptance

Window sizes:

| Name | Frame (dp) | Density |
|---|---|---|
| Phone | 360 x 800 | Default |
| Desktop | 1280 x 800 | Compact |

Frames to deliver: every frame in the part 3 tables, with the sizes of its Sizes column, named as
in part 2.

Files to deliver:

- An export of the frames (PNG as well as the canvas), named as in part 2.
- `HANDOFF.md`, as the earlier steps: a summary, the frame list, the spec of each item (the values
  used), the failure wording table (every failure, its message and its action), the answers to
  part 9 as questions with proposals, the deviations, the spoken labels for icon-only controls and
  toasts, and what is not verified.
- `icons/svg/ic_crash_report.svg`, `icons/xml/ic_crash_report.xml` and the preview sheet.
- For F11, the fourth shape as `shapes/identity-fourth.svg` (unit-box path) and its numbers in the
  hand-off.
- A deviation list: every place the design departs from this brief or the reference, with its
  reason. A question list: every gap or conflict you found, numbered after part 9.

Acceptance:

- Every colour, type style, corner, spacing and size is a token or a Compact value from the
  reference, or is in the deviation list.
- Every state in part 3 has a frame at its sizes, and every failure has its own message and action.
- Every interactive element meets 48 x 48dp at Default and 40 x 40dp at Compact (except "Undo" at
  40dp high).
- The toasts use existing roles only: no green, blue or yellow family.
- The right-to-left and 200% frames show nothing clipped, overlapped or misordered.
- The flare screen (F4 after tap, F10) shows no morph and no spring, and F10 keeps a flare
  check-in at two taps or fewer.
- The fourth shape is not a circle or near-circle and is told apart from the other three and from
  the severity shapes at 28dp.
- No icon other than the redrawn `ic_crash_report` is new.

## Reference: the Flaremap design system

This block is the same in every brief, refreshed from the design system as of 2026-12-12: its
third revision (2026-11-30), the desktop density rules (2026-12-02), the toast and the owner's
decisions of 2026-12-03 and the identity shapes (section 5.3, 2026-12-11). Its headings are
numbered as in the project's design-system document, and "DS 3.4" anywhere in this brief means the
heading DS 3.4 below. Use these names and values exactly; a design that needs a value not listed
here records it as a deviation.

### DS 1 Principles

1. **Number, shape, colour, then words.** A screen is readable from its numbers and shapes alone.
   Labels are 1 to 3 words; insights are one line.
2. **Calm paper, quiet chrome.** Warm neutral surfaces in flat tonal layers. Content never casts a
   shadow. Only surfaces that float over scrolling content without a scrim do; section 6 lists them.
3. **Severity is a shape first.** Spikier means worse. Colour reinforces the shape and is never the
   only signal.
4. **Each key colour has one job.** Teal is action and completion. Clay is caution. Violet is the
   Coach. The warm ramp is severity.
5. **Gaps are neutral.** Missing data is drawn as absence, never as failure.
6. **One primary action per screen**, reachable with a thumb.
7. **Arabic is a first-class language.** Every screen is designed for right-to-left as well as
   left-to-right.

### DS 3 Colour

### DS 3.1 Material roles

| Role | Light | Dark | Source |
|---|---|---|---|
| `primary` | `#2C6B66` | `#7ED3C9` | original |
| `onPrimary` | `#FFFFFF` | `#003733` | light added, dark original |
| `primaryContainer` | `#BDEBE5` | `#1C4D49` | original |
| `onPrimaryContainer` | `#00201E` | `#BDEBE5` | original |
| `secondary` | `#8C5A45` | `#E5B8A3` | original |
| `onSecondary` | `#FFFFFF` | `#492818` | added |
| `secondaryContainer` | `#F2DDD2` | `#4A2F22` | original |
| `onSecondaryContainer` | `#3A1F12` | `#F2DDD2` | original |
| `tertiary` | `#655A9E` | `#CCBEFF` | original |
| `onTertiary` | `#FFFFFF` | `#322666` | added |
| `tertiaryContainer` | `#E6DEFF` | `#3E3375` | original |
| `onTertiaryContainer` | `#1F1745` | `#E6DEFF` | original |
| `error` | `#BA1A1A` | `#FFB4AB` | added |
| `onError` | `#FFFFFF` | `#690005` | added |
| `errorContainer` | `#FFDAD6` | `#93000A` | added |
| `onErrorContainer` | `#410002` | `#FFDAD6` | added |
| `background` | `#F8F5EE` | `#14130F` | original |
| `onBackground` | `#1D1B16` | `#E9E3D7` | original |
| `surface` | `#F8F5EE` | `#14130F` | original |
| `onSurface` | `#1D1B16` | `#E9E3D7` | original |
| `surfaceVariant` | `#E9E2D2` | `#4A473B` | added |
| `onSurfaceVariant` | `#5E5A4E` | `#C9C3B4` | original |
| `surfaceDim` | `#DCD7CE` | `#14130F` | light added, dark original |
| `surfaceBright` | `#F8F5EE` | `#3B3933` | light original, dark added |
| `surfaceContainerLowest` | `#FFFFFF` | `#0F0E09` | added |
| `surfaceContainerLow` | `#F6F0E7` | `#1A1814` | light added, dark original |
| `surfaceContainer` | `#EFEAE0` | `#201E19` | original |
| `surfaceContainerHigh` | `#EAE5DC` | `#2A2823` | light added, dark original |
| `surfaceContainerHighest` | `#E4DFD6` | `#34322C` | added |
| `outline` | `#7B7769` | `#969082` | added |
| `outlineVariant` | `#D6CFBF` | `#3A3730` | original |
| `inverseSurface` | `#32302A` | `#E9E3D7` | light added, dark original |
| `inverseOnSurface` | `#F6F0E7` | `#32302A` | added |
| `inversePrimary` | `#7ED3C9` | `#2C6B66` | added |
| `scrim` | `#000000` | `#000000` | added |
| `surfaceTint` | `#2C6B66` | `#7ED3C9` | added |

The prototype's "Outline" swatch (`#D6CFBF` / `#3A3730`) is kept and
drawn wherever the prototype drew it: ring tracks, dividers, the sheet handle. In Compose that
slot is named `outlineVariant`. Compose's `outline` slot is used by components the prototype does
not show (text-field borders, unchecked boxes), which need 3:1, so it gets an added, stronger
value.

Fixed roles (same in both themes, added):

| Role | Value |
|---|---|
| `primaryFixed` | `#A8F0E8` |
| `primaryFixedDim` | `#8CD3CC` |
| `onPrimaryFixed` | `#00201E` |
| `onPrimaryFixedVariant` | `#00504B` |
| `secondaryFixed` | `#FFDBCC` |
| `secondaryFixedDim` | `#F1BBA3` |
| `onSecondaryFixed` | `#301306` |
| `onSecondaryFixedVariant` | `#633D2C` |
| `tertiaryFixed` | `#E6DEFF` |
| `tertiaryFixedDim` | `#CABEFF` |
| `onTertiaryFixed` | `#1C0D50` |
| `onTertiaryFixedVariant` | `#483D7E` |

Theme-independent ground (added; owner, 2026-11-30; design review 04-b7, 13-b12): the camera
panel and the full-screen photo viewer sit on one fixed dark ground, `#0F0E09` (the dark
`surfaceContainerLowest`) in both themes, provided as its own token, never by picking the dark
theme's role. A colour drawn on it gets its contrast row in the test before use (A11Y-02).

### DS 3.2 Which surface goes where

| Element | Role |
|---|---|
| Screen background | `surface` |
| Card (bento tile) | `surfaceContainer` |
| Chip or control sitting on a card | `surface` |
| Unselected control sitting on the screen | `surfaceContainer` |
| Bottom sheet, dialog, side pane | `surfaceContainerLow` |
| Unselected control inside a sheet | `surfaceContainerHigh` |
| Floating navigation bar and rail | `surfaceContainerHighest` |
| Menu | `surfaceContainerHighest` |
| Selected control, active navigation item | `primaryContainer` with `onPrimaryContainer` |
| Divider, ring track, sheet handle | `outlineVariant` |
| Input border, unchecked box | `outline` |
| Scrim behind sheets | `scrim` at 35% in light, 55% in dark. Dialogs: the platform's scrim (proof slice `REVIEW.md` d30) |

### DS 3.3 What each key colour means

| Colour | Use it for | Never for |
|---|---|---|
| Primary (teal) | The main action, completion (rings, done dots), selection, sleep quality | Severity |
| Secondary (clay) | Caution: suspects, "worse than usual", experiments in progress | Errors, destructive actions |
| Tertiary (violet) | Coach and anything written by the model | Any non-AI feature |
| Error (red, added) | Destructive confirmation, failed actions, the static "seek care" card | Severity values |

### DS 3.4 Severity, 0 to 10

Each value has its own colour. The six original ramp colours anchor values 0, 1, 3, 5, 7 and 9;
each even value sits halfway to the next anchor, so 2 is a little deeper than 1, 4 a little deeper
than 3, and so on. In light theme the ramp darkens as severity rises; in dark theme it brightens.

Shape comes from the band: the five original shapes cover two values each, and colour separates
the two values inside a band.

| Value | Band | Shape | Light fill | Light text | Dark fill | Dark text | Source |
|---|---|---|---|---|---|---|---|
| 0 | 0 | Circle with stroke | `#E4DDCC` | `#1D1B16` | `#2B2822` | `#E9E3D7` | original |
| 1 | 1 | Circle | `#F3D9A6` | `#1D1B16` | `#5A4A2A` | `#E9E3D7` | original |
| 2 | 1 | Circle | `#F0C685` | `#1D1B16` | `#735A2E` | `#E9E3D7` | added |
| 3 | 2 | Star, ratio 0.87 | `#EDB267` | `#1D1B16` | `#8F6A33` | `#E9E3D7` | original |
| 4 | 2 | Star, ratio 0.87 | `#E59855` | `#1D1B16` | `#AB7A3C` | `#14130F` | added |
| 5 | 3 | Star, ratio 0.73 | `#DB7F4B` | `#1D1B16` | `#C98A47` | `#14130F` | original |
| 6 | 3 | Star, ratio 0.73 | `#CB683C` | `#1D1B16` | `#DB9454` | `#14130F` | added |
| 7 | 4 | Star, ratio 0.60 | `#B9512F` | `#FFFFFF` | `#EE9E63` | `#14130F` | original |
| 8 | 4 | Star, ratio 0.60 | `#9B3D25` | `#FFFFFF` | `#F7AA77` | `#14130F` | added |
| 9 | 5 | Star, ratio 0.47 | `#7E2A1B` | `#FFFFFF` | `#FFB68A` | `#14130F` | original |
| 10 | 5 | Star, ratio 0.47 | `#5C1E15` | `#FFFFFF` | `#FFD4BB` | `#14130F` | added |

- Band from value: 0 is band 0; otherwise `(value + 1) / 2` in integer arithmetic.
- Shape geometry: one 8-point rounded star family. The inner-to-outer radius ratio is 1.00 for the
  circle, then 0.87, 0.73, 0.60 and 0.47, with corner rounding of about 13% of the outer radius.
  Build it with `RoundedPolygon.star` and animate the ratio when the band changes; with reduced
  motion, switch without animating. After rounding, scale each shape so its rounded tips reach the
  full box (owner, 2026-11-30); without that, values 7 to 10 look up to 30% smaller than 0 to 2.
- Sizes: 56dp on buttons and cards, 144dp as the large shape in the check-in (owner, 2026-11-30).
  Also 112dp as the status shape on Illness detail and 40dp in list and timeline rows (owner,
  2026-11-30; design review 04-b8, 13-b2). On the flare-mode buttons 56dp if a button still
  holds it at 200% font; otherwise 48dp (owner, 2026-11-30; design review 11-b11).
- `RoundedPolygon` is in common code, but its path conversion helpers are Android-only in
  `graphics-shapes`. Check what the chosen `material3` version offers for other targets before
  writing a converter.
- Stroke: any severity shape or heatmap cell whose fill has less than 3:1 contrast with its parent
  gets a 1.5dp stroke in `severity.stroke` (light `#90682C`, dark
  `#C98A47`). That is values 0 to 5 in light and 0 to 2 in dark, on a card.
- Text on a fill uses that value's text colour and must be large (24sp or more, or 18.66sp bold).
  All eleven values then pass 3:1. Small text never sits on a severity fill.
- The value is always shown as a number with the shape.
- No data is not value 0. A gap is an empty cell with a dashed `outlineVariant` border, or a break
  in a line chart.

### DS 3.5 Sleep quality, 1 to 5

Sleep quality is higher-is-better, so it has its own scale and never uses the star shapes or the
warm ramp. The glyph is a moon that fills as quality rises; the colour is the primary hue,
ending on the original primary.

| Quality | Word | Glyph | Light | Dark | Source |
|---|---|---|---|---|---|
| 1 | Very poor | Thin crescent | `#C5DCD8` | `#3A4F4D` | added |
| 2 | Poor | Crescent | `#98BDB9` | `#4C6F6B` | added |
| 3 | Fair | Half | `#6E9F9A` | `#5C8F8A` | added |
| 4 | Good | Gibbous | `#4A837E` | `#6CB2AB` | added |
| 5 | Great | Full | `#2C6B66` | `#7ED3C9` | original primary |

- The unlit part of the moon is `surface`, with a 1.5dp outline in `primary`, so the glyph reads
  on a card at every step.
- The word and the number accompany the glyph; the glyph is never the only signal.
- Moons do not mirror in right-to-left layouts.

### DS 3.6 Illness accents

The seven original accents, unchanged except light Mustard (below). The container pairs are added,
for labelled chips.

| Name | Light | Light container | On light container | Dark | Dark container | On dark container |
|---|---|---|---|---|---|---|
| Terracotta | `#B4583E` | `#FFDBD1` | `#44180C` | `#F0A08A` | `#653527` | `#FFDBD1` |
| Olive | `#6B7D2A` | `#E0E6BF` | `#202900` | `#C9D56F` | `#3C4618` | `#E0E6BF` |
| Violet | `#7A5BB0` | `#EBDDFB` | `#2D1D47` | `#C2A6F2` | `#4A3B63` | `#EBDDFB` |
| Blue | `#3F6FB5` | `#D7E3FC` | `#09264A` | `#8FB5F0` | `#2D4365` | `#D7E3FC` |
| Rose | `#B8527A` | `#FFD9E3` | `#421728` | `#F0A3C0` | `#623444` | `#FFD9E3` |
| Mustard | `#9C7312` | `#F8DFB6` | `#332300` | `#E3C25C` | `#553E0A` | `#F8DFB6` |
| Sea green | `#3E8068` | `#CBE9DA` | `#002C1F` | `#8ED3B5` | `#154B39` | `#CBE9DA` |

- Light Mustard changed (owner, 2026-11-29): `#A07612` became `#9C7312`, the same hue made
  slightly darker, because the original reached only 2.9:1 on `surfaceDim`; it now passes 3:1 on
  every surface tier.
- Accents are for graphics: shapes, sparklines, headers. They pass 3:1 on every surface. Do not
  set body text in an accent; use the container pair.
- Terracotta and Mustard sit close to the severity ramp, Violet to the Coach colour and Sea green
  to primary. An accent therefore never appears without the illness name beside it, and never
  signals a state on its own.

### DS 3.7 Contrast summary

| Check | Result |
|---|---|
| `onSurface` on every surface tier | 12.9:1 or better in light, 10.0:1 or better in dark |
| `onSurfaceVariant` on every surface tier | 5.1:1 or better in light, 7.2:1 or better in dark |
| Key colours as text on `surface` | 5.2:1 or better in light, 10.3:1 or better in dark |
| On-colours on their key colour and container | 5.7:1 or better in light, 7.2:1 or better in dark |
| Added `outline` on every surface tier | 3.3:1 or better in light, 4.0:1 or better in dark |
| Large number on its severity fill, all 11 values | 4.5:1 or better in light, 3.8:1 or better in dark |
| Severity and sleep strokes on cards and sheets | 4.1:1 or better |
| Accents on surface, cards and sheets | 3.4:1 or better in light, 7.9:1 or better in dark |
| Accent container text | 11.7:1 or better in light, 7.7:1 or better in dark |

### DS 4.1 Latin

Bricolage Grotesque (weight 700) for numbers and titles, Atkinson Hyperlegible Next (400, 500, 600)
for everything else. Atkinson Hyperlegible Next replaced the prototype's Inter (owner, 2026-11-30):
it fits the app and keeps easily confused characters apart (I, l and 1; 0 and O). Both are under
the SIL Open Font License and are bundled in `core:designsystem` (ADR 0007), never loaded from the
network.

| Role | Family | Weight | Size / line (sp) | Used for |
|---|---|---|---|---|
| `displayLarge` | Bricolage Grotesque | 700 | 56 / 60 | Current status number on Illness detail |
| `displayMedium` | Bricolage Grotesque | 700 | 44 / 48 | Value on an illness pulse card |
| `displaySmall` | Bricolage Grotesque | 700 | 40 / 44 | Value inside the check-in shape |
| `headlineLarge` | Bricolage Grotesque | 700 | 32 / 36 | Large section titles |
| `headlineMedium` | Bricolage Grotesque | 700 | 28 / 32 | Ring value |
| `headlineSmall` | Bricolage Grotesque | 700 | 24 / 28 | Screen title, sleep duration |
| `titleLarge` | Bricolage Grotesque | 700 | 22 / 28 | Card value (Suspect, stat tiles) |
| `titleMedium` | Atkinson Hyperlegible Next | 600 | 16 / 24 | Metric name, row title |
| `titleSmall` | Atkinson Hyperlegible Next | 600 | 14 / 20 | Small titles |
| `bodyLarge` | Atkinson Hyperlegible Next | 400 | 16 / 24 | Long text (Coach, notes) |
| `bodyMedium` | Atkinson Hyperlegible Next | 400 | 14 / 20 | Default body |
| `bodySmall` | Atkinson Hyperlegible Next | 400 | 12 / 16 | Captions, card labels |
| `labelLarge` | Atkinson Hyperlegible Next | 600 | 14 / 20 | Buttons, active navigation label |
| `labelMedium` | Atkinson Hyperlegible Next | 500 | 12 / 16 | Chips, tabs, rail labels |
| `labelSmall` | Atkinson Hyperlegible Next | 500 | 11 / 16 | Dense annotations only |

- No further family is bundled. Monospaced text (the redacted log preview) uses the platform's
  monospace (`FontFamily.Monospace`) (owner, 2026-11-30; design review 16-b13).
- Use tabular figures for any number that updates or sits in a column. The theme sets them on every
  role (`tnum`); the Latin families and Alexandria have them, IBM Plex Sans Arabic does not.
- No letter spacing on any role (owner, 2026-11-30, from the foundation design).
- All sizes are in sp and must hold at 200% font scale: text wraps or the layout reflows; nothing
  is clipped.

### DS 4.2 Arabic

Neither Latin family contains Arabic glyphs, so the Arabic locale swaps both families. The pairing
is decided (owner, 2026-11-30); both are under the SIL Open Font License, bundled, and contain Latin
glyphs for mixed text:

| Replaces | Arabic family | Weights | Why |
|---|---|---|---|
| Bricolage Grotesque | Alexandria | 700 | Variable from Thin to Black, sturdy at display sizes, includes Arabic-Indic digits |
| Atkinson Hyperlegible Next | IBM Plex Sans Arabic | 400, 500, 600 | Neutral text face with matching weights; static files from 100 to 700 |

Rules for Arabic text:

- Same type roles and sizes, with line height increased by about 20% and no letter spacing.
- Minimum size 12sp; `labelSmall` is not used in Arabic.
- Never use all caps, italics or letter-spaced labels as the only emphasis; use weight.
- Numbers, dates and durations come from the locale-aware formatter, never from string
  concatenation. Month and weekday names follow the app language, the first day of the week and the
  12 or 24 hour clock the device (`SPEC.md` J4; ADR 0012).
- Digits are always Western, 0 to 9, in Arabic too; never Eastern Arabic (Arabic-Indic) digits
  (owner, 2026-11-30). A number a platform formatter wrote passes through `withWesternDigits()` in
  `core:ui` before it is shown.
- Mixed-direction strings (a Latin medicine name inside Arabic text, times, units) are wrapped in
  bidirectional isolates so punctuation and numbers stay in place.

### DS 5.1 Corners

| Token | Radius (dp) | Used for |
|---|---|---|
| `small` | 8 | Heatmap cells |
| `medium` | 12 | Menus, tooltips |
| `large` | 16 | Swatches, small tiles |
| `largeIncreased` | 20 | Quick-log FAB |
| `extraLarge` | 28 | Cards |
| `extraLargeIncreased` | 32 | Bottom sheet top corners, dialogs |
| `full` | 50% | Buttons, chips, navigation pill (avatars take their identity shape, section 5.3) |

Token names follow the Material 3 Expressive shape scale; confirm them against the `material3`
version in use.

### DS 5.3 Identity shapes

The spec gives every illness and person "a shape". The prototype does not show one. Decided
(owner, 2026-11-30; design review 04-b1, 07-b8): the illness editor has a shape picker beside the
accent, drawn in the accent, with fixed identity shapes separate from the severity family. Three
for now (owner, 2026-12-10, "Three now"; F11 may add a fourth): Material's rounded square and arch
(round top, flat base) and an upright pill (owner, 2026-12-11; S144), built as `AppIdentityShape` and awaiting the
owner's approval in the avatar preview (`UNVERIFIED.md`, DR19). No circle, because a circle is
severity band 1 (section 3.4). A person's shape follows the same rule, and a person's avatar is
their shape in their accent container with their initial (section 11). A person and an illness
may share an accent, since a name always accompanies it (section 3.6).

### DS 6 Spacing, size and elevation

The prototype's palette and tokens are kept; pixel spacing and sizes are normalised to the
project's 2dp grid (4dp until 2026-11-30) and 48dp target rule. Section 14 lists each change.

- Grid: 2dp (owner, 2026-11-30; it was 4dp). Spacing tokens: 4, 6, 8, 12, 16, 20, 24, 32, 48. The
  6dp step separates an icon from its label in chips, tabs and badges.
- Screen margin: 16 (compact), 24 (medium), 32 (expanded and larger).
- Gap between cards: 8 (compact), 12 (medium), 16 (expanded and larger). Card padding: 16.
- Minimum touch target: 48 x 48dp, including for chips and icon buttons that look smaller; at Compact density (chosen automatically with a pointer, or by the Display size setting) the minimum is 40 x 40dp; at Default it is 48 x 48dp (section 6.1).

| Component | Visual size (dp) |
|---|---|
| Button | 48 high; 56 high for the sheet's primary and secondary actions |
| Chip | 32 high |
| Icon button, avatar | 48 |
| Severity button | 56 |
| Quick-log FAB | 64 |
| Extended FAB in the docked rail | 56 high, label "Log", spoken "Quick log" (owner, 2026-11-30; design review 03-b2) |
| Floating navigation pill | 64 high |
| Bottom-sheet drag handle | 36 x 4 |
| Bottom sheet, maximum height | Stops 40 below the window's top edge (owner, 2026-11-30; design review 06-b6) |
| Code block, scroll bar | At Compact density (the desktop), a 6dp `outline` thumb with full rounding on the right edge and another on the bottom edge, 4dp from the edge and 8dp from the ends of the block, each only while the text overflows that way; they stay right and at the bottom in both layout directions because the trace reads left to right. The thumb shows the place and takes no input: wheel, trackpad and keyboard scroll. None at Default (touch). Material 3 has no scroll bar, so it is drawn over the block (proof slice `REVIEW.md` a7, d41; `HANDOFF-21.md` 3.1, 3.5) |
| Code block, maximum height | 208: 12 lines of 16 and its 12dp padding, as the frames draw it; it replaces `HANDOFF.md` section 2.5's "at most about half the window height" (owner, 2026-12-05; proof slice `REVIEW.md` d31). Built as `AppCodeBlock` |
| Large severity shape (check-in) | 144 |
| Status shape (Illness detail header) | 112 (owner, 2026-11-30; design review 13-b2) |
| Severity shape in a list or timeline row | 40 (owner, 2026-11-30; design review 04-b8, 13-b2) |
| Illness list card | 72 minimum height (owner, 2026-11-30; design review 04-b8) |
| Settings-style list row (Settings, Reminders) | 64 minimum height; it grows with its content (owner, 2026-11-30; design review 15-b6) |
| Reorder drag handle | 48 (owner, 2026-11-30; design review 04-b8) |
| Camera shutter | 72 (owner, 2026-11-30; design review 04-b8) |
| Heatmap cell | 32 by default; 40 in the month grid of Illness detail, so a month fills the card (owner, 2026-11-30; design review 13-b2) |
| Icon | 24; 18 in a selected chip or segment and in card titles (owner, 2026-11-30; design review 14-b10); 48 heading a screen state. The delta icon in the Illness detail header is 18 or 24, not 20 (owner, 2026-11-30; design review 13-b2) |
| Empty-state picture | 96 |
| Focus ring | 2 line, 2 from the control's edge |
| Toast "Undo" action | 40 high (owner exception to the 48 target, section 12) |
| Sleep dial | 248 ring, 28 track, 48 handles (owner, 2026-11-30; design review 09-b3) |

- Elevation is tonal. A shadow is used only where a surface floats over scrolling content with no
  scrim and no docked edge: the floating navigation pill and floating rail and the FAB beside the
  pill (Material level 3), and menus (level 2). The docked rail, a FAB inside a rail, sheets,
  dialogs, pickers, the side pane, the toast and all content have no shadow. A shadow is never
  the only separator: every floating surface also uses `surfaceContainerHighest`. Interaction
  changes the state layer, not the shadow (owner, 2026-11-30; sources: Material's
  m3.material.io/styles/elevation/applying-elevation and /tokens).

### DS 6.1 Desktop density

Two independent axes: the window size class picks the layout, the density picks the sizes. Layout
never reads the density. Density is Default (phone values, touch) or Compact (desktop values,
pointer). It follows the input type, decided once when the window opens, and the Display size
setting (Settings > Appearance: Automatic, Compact, Default) overrides it; Large is a later option.
Input type and the setting are read only at the window root and inside `core:designsystem`, which provides the density; feature code never reads them (UI-09). Do not get the effect by lowering
`LocalDensity`: it would move the window-size-class breakpoints. Source and frames:
`docs/designs/desktop-density/`. Accepted values (owner, 2026-12-02; desktop density review b1,
b3, b4, b9); the owner's changes to the design follow the tables.

**Type, sp (size / line).** Families and weights unchanged; nothing below 11sp.

| Role | Phone | Desktop |
|---|---|---|
| displayLarge / Medium / Small | 56 / 60, 44 / 48, 40 / 44 | 44 / 48, 36 / 40, 32 / 36 |
| headlineLarge / Medium / Small | 32 / 36, 28 / 32, 24 / 28 | 26 / 32, 24 / 28, 20 / 24 |
| titleLarge | 22 / 28 | 18 / 24 |
| titleMedium | 16 / 24 | 14 / 20 |
| titleSmall | 14 / 20 | 13 / 18 |
| bodyLarge | 16 / 24 | 14 / 20 |
| bodyMedium | 14 / 20 | 13 / 18 |
| bodySmall, labelMedium | 12 / 16 | 12 / 16 |
| labelLarge | 14 / 20 | 13 / 18 |
| labelSmall | 11 / 16 | 11 / 16 |

**Controls and rows, dp.** These are minimum heights; at 200% text they grow (UI-15).

| Item | Phone | Desktop |
|---|---|---|
| Button | 48 (side padding 24) | 36 (16) |
| Sheet and dialog action | 56 | 40 |
| Chip | 32 | 28 |
| Icon button | 48 (icon 24) | 36 (icon 20) |
| Avatar button | 48 (avatar 40) | 36 (avatar 28) |
| Severity button | 56 | 40 |
| Large severity shape (check-in) | 144 | 96 |
| Quick-log button | 64 (corner 20) | 48 (corner 16) |
| Extended "Log" | 56 | 40 |
| Floating pill | 64 | 64 (owner, 2026-12-07: "64dp on desktop too"; Material's toolbar keeps its 64 minimum) |
| List row, one line / two lines | 64 min | 44 / 52 |
| Illness card | 72 min | 56 |
| Bento row (Today) | 168 (tile min width 176) | 128 (144) |
| Text field | 56 | 40 (label stays above) |
| Switch row | 48 | 36 |
| Switch | 52 x 32 | 40 x 24 |
| Segmented control | 48 | 32 |
| Icon / small icon | 24 / 18 | 20 / 16 |
| Top bar | 64 | 48 |
| Menu item | 48 | 32 |
| Heat-map cell | 32 | 24 |
| Minimum target (A11Y-01) | 48 x 48 at Default | 40 x 40 at Compact (automatic with a pointer, or by the Display size setting) |
| Icon in screen states | 48 | 40 |
| Extended "Log" corner | per phone | 12 |
| Menu vertical padding | per phone | 4 top and bottom |
| Tooltip | n/a | 24 high, 8 side padding, 4 from the control |
| Toast (owner, 2026-12-03; proof slice step 21 review n8) | 56 min; action 48 ("Undo" 40, section 12); close 48; icon 24; text 14 / 20 | 44 min; action and close 36 (target 40); icon 20; text 13 / 18; start padding 12 |
| "Copy" in the crash record (debug builds; same source) | 56 high, 96 minimum width | 40 high, 84 minimum width, so "Copied" does not resize it. A failed copy reads "Couldn't copy" for 2 s (owner, 2026-12-05). Built as `AppCopyButton` on Material 3's tonal button: `surfaceContainerHigh`, `onSurface` `labelLarge`, side padding 24 (16 at Compact), as wide as its widest label in the language shown, one polite live region read as its current label |

Spacing: the same tokens, each use one step down. Screen margin 12 / 16 / 24 (compact / medium /
expanded and larger); card gap 8 / 8 / 12; card padding 12; icon-to-text gap 12; section gap in a
pane 16; dialog width 480; settings list pane 280. Card corners stay 28.

Spacing tokens (owner, 2026-12-06, S16; C34 step 38; proof slice `REVIEW.md` d39). The steps `x1` to `x12`
are sizes and keep their value at both densities. A distance with a role has a role-named token in `AppSpacing`
with one value per density, which a screen reads through `AppTheme.spacing` and never through the density
(UI-09): the screen margin and the card gap by window size, the card padding, `paneInset` (a pane's content from its
edge), `textGap` (a name to its text), `contentTopGap` (the content under a top bar), `blockGap` (blocks stacked
in a pane), `rowGap`, `sectionPadding` and `sectionGap`, the list pane's width and the pane gap.

| Token | Default | Compact |
|---|---|---|
| `screenMargin` (compact / medium / expanded and larger) | 16 / 24 / 32 | 12 / 16 / 24 |
| `cardGap` (the same) | 8 / 12 / 16 | 8 / 8 / 12 |
| `cardPadding` | 16 | 12 |
| `listPaneWidth`, `paneGap` | 320, 16 | 280, 12 |
| `paneInset` | 16 | 12 |
| `textGap` | 8 | 6 |
| `contentTopGap` | 8 | 4 |
| `blockGap` | 8 | 8 |
| `rowGap` (between list rows) | 4 | 4 |
| `sectionPadding`, `sectionGap` (a placeholder in a pane) | 24, 16 | 24, 16 |

**Navigation.** Floating rail (Medium and Expanded): 72 wide (owner, 2026-12-07), indicator 48 x 28, label
`labelSmall`. Docked rail (Large, from 1200dp): 200 wide, items 36. Top bar 48, title
`headlineSmall` at 20sp. Rail at 150% text and up drops its labels and uses tooltips. The person
switcher is a menu under the avatar from Medium up (rows 40, avatar 24, tick on the current person,
"Manage people" last) and a bottom sheet below that, chosen by window size class, not by pointer.

**Hover, tooltips, cursor.** State layers 8% hover, 10% focus, 10% pressed, 16% dragged. Cards and
rows take the 8% layer whole; no lift or shadow. A tooltip on every icon-only button and every rail
item without a label: after 500 ms of hover, at once on keyboard focus; `inverseSurface`,
`bodySmall`, 24 high, 4dp corners. Cursor: arrow on controls, hand only on links, I-beam in text
fields. No hover-only actions. Built as `AppTooltip` on Material 3's plain tooltip, at Compact density only
(on the phone it is n/a): above the control when there is room, else below (S2); one shown by keyboard focus
hides after Material's ~1.5 s, one shown by hover stays until the pointer leaves (S3); screen readers announce
it, and its control gets a "Show tooltip" long-press action, as Material does (S4). `AppIconButton` at Compact
is a 36dp circle with a 20dp icon in a 40dp target, its label also its tooltip; every `AppIcon` is one step
smaller (16, 20, 40). A mouse click in the 2dp between the circle and the target misses, as on Material's own
icon button; a touch there lands. Proof slice `REVIEW.md` d37.

**Owner changes to the design (2026-12-02).**
- The minimum target at Compact density is 40 x 40dp, not the designer's 32 (the owner was told
  "40dp, close to Material's guidance"). Controls drawn below 40dp (for example 36dp buttons, icon
  buttons and avatar buttons, the 24dp switch, 32dp menu items and segmented controls, 28dp chips,
  24dp heat-map cells) are padded to a 40dp target (desktop density review b2).
- The 1280 x 800 window is Large: docked rail, not the floating rail the frames draw (b4).
- Today keeps 6 columns at most and content at most 1200dp wide (section 10); the frames' 7 and 8
  columns are not used (b7).
- Check-in keeps the 400dp supporting pane at Expanded and larger, not a centred dialog (b8).
- Compact applies at any window size; only the drawing of Compact in a narrow window is pending
  (F16). Right-click menus are later (F17) (b10).

### DS 7 Motion and haptics

- Use the Expressive motion scheme (spring-based) for spatial movement and the standard scheme for
  colour and opacity.
- Signature moments: the severity shape morphs when the band changes and its colour steps on
  every value; the FAB morphs into the check-in sheet; saving plays one confirm morph.
- Reduced motion: no morphs, no spatial springs; cross-fade only. Flare mode also reduces motion.
  Reduced motion is on when the app's motion setting is Reduced, or when it is System (the default)
  and the device asks for reduced motion (owner, 2026-11-30; SPEC H4).
- Loading (owner, 2026-11-29, "Expressive + pulse"): the indeterminate progress indicator is
  Material's Expressive loading indicator, a shape morph, with full motion. With reduced motion it
  is a still `primary` circle whose opacity pulses (from 35% to full and back, 900 ms each way), so
  nothing moves in space.
- The indeterminate indicator uses Material's own default shape sequence; no custom shapes (owner,
  2026-11-30).
- Accepted for the components (owner, 2026-11-30, from the foundation hand-off, section 7; the
  durations are approximate, because colour and opacity use the standard scheme's springs):

  | Moment | Motion | Reduced motion |
  |---|---|---|
  | Severity shape | The ratio morphs to the new band on the default spatial spring; the fill steps to each value's colour (about 200 ms) | The shape changes at once; the colour cross-fades (about 150 ms) |
  | Button press | The state layer fades in (about 100 ms); the corners ease from `full` towards `large` on the fast spatial spring and back | Colour change only |
  | Chip selection | The container cross-fades to `primaryContainer`; the check scales in on the fast spatial spring. Built (DS3a, S114): the check comes in as Material's `FilterChip` brings it, expanding on the fast spatial spring while fading, since `FilterChip` has no parameter for its icon's entrance (a UI-17 gap) | Colour change; the check appears |
  | Sheet | Rises from the bottom edge on the default spatial spring; the scrim fades in (about 200 ms); closing reverses (about 150 ms for the scrim) | Sheet and scrim fade (about 200 ms); with Material's sheet (`AppBottomSheet`), the sheet jumps into place and the scrim fades (owner, 2026-12-04; proof slice `REVIEW.md` d26) |
  | Dialog | The platform dialog's own transition and scrim (owner, 2026-12-04, proof slice `REVIEW.md` d30); replaces `HANDOFF.md`'s 200 ms fade | The same |
  | Detail pane, wide windows (owner, 2026-11-30) | Opening, the detail enters from the end edge on the default spatial spring while fading in; closing reverses it; the list stays put. The placeholder shown while no item is open moves exactly as a detail does (owner, 2026-12-03, proof slice review d12), and a sliding detail is clipped at the window edge, not at its pane's, so it runs through the margin (owner, 2026-12-03, d13) | The detail, and the placeholder, cross-fade in place |
  | Supporting pane, expanded and larger (check-in; DS2, S96, S97) | Opening, the pane enters from the end edge on the default spatial spring while fading in, clipped at the window edge, and the screen beside it narrows at once; closing reverses it, and the screen widens once the pane has gone. A plain screen keeps its place. Beside a list and its detail, the list leaves and the detail moves to the start at once, without motion, and the list comes back at once on close | The pane cross-fades; the screen changes as with full motion |
  | Confirm on save | The primary button's label cross-fades to `ic_check` while the button morphs to a circle, holds about 600 ms, then the sheet closes | The label cross-fades to `ic_check` (about 200 ms) |
  | Push between screens, one pane (owner, 2026-11-30; ADR 0004, built in C23) | Full width on the default spatial spring: the new screen enters from the end edge while the old one leaves past the start edge; back and predictive back reverse it; start and end follow the layout direction | Cross-fade both ways |

- Escape (desktop and hardware keyboards): on two panes Escape closes the open detail wherever focus is, unless the
  focused control uses Escape itself (proof slice L6; ADR 0004, 2026-12-04 amendment). On one pane Escape goes back one
  screen and does nothing on the first, as Compose does on desktop (owner, 2026-12-04, "Keep it (Recommended)"; asked:
  "Desktop, narrow window (one pane): Compose already makes Escape act as Back, so pressing Escape on any screen goes back one screen (does nothing on the first screen). No document asks for this. Keep it?").
- Haptics (phones only): a light tick on each severity value, a confirm on save.
- Design briefs: a brief for a screen asks for motion where it improves the screen and suits it,
  without overdoing it. Every animation still needs its reduced-motion form.
- Every screen brief written from 2026-12-03 includes desktop Compact-density frames (section 6.1)
  beside the phone and tablet frames (owner, 2026-12-03).

### DS 8.2 Rules every SVG must meet

| Rule | Requirement |
|---|---|
| File | One icon per file, `ic_<name>.svg`, lowercase snake case, no spaces |
| Canvas | `viewBox="0 0 24 24"`, width and height 24, artwork inside the central 20 x 20 |
| Colour | One colour, `#000000`; icons are tinted in code. No `currentColor` |
| Styling | Presentation attributes only (`fill`, `stroke`, `stroke-width`, `stroke-linecap`, `stroke-linejoin`). No `<style>` blocks, classes or inline `style=` |
| Elements | `path` preferred; basic shapes are acceptable. Transforms flattened before export |
| Text | None. Convert any lettering to outlines |
| Not allowed | Raster images, gradients, patterns, masks, clip paths, filters, blur, shadows, dashed strokes, blend modes, group opacity, `<use>` and symbols, scripts, animation |
| Numbers | Plain px units, at most two decimals, no percentages |
| Fill rule | Non-zero by default; set even-odd explicitly on the path that needs it |

Those limits come from the vector drawable format: it has no dashed strokes, blur, shadows,
patterns, masks, group opacity or embedded bitmaps.

### DS 8.6 Starter inventory

The owner approved importing the first icon set on 2026-11-30: all 42 icons below. The vector
drawables live only in `core/designsystem/src/commonMain/composeResources/drawable/`, and `AppIcons`
holds one entry per drawable. `docs/designs/icons/` holds the SVG masters (`svg/`), the preview
sheet (`preview.png`, `preview@2x.png`) and the designer's hand-off notes (`HANDOFF.md`).

The colour of an active or selected icon is teal (owner, 2026-11-30): on screens it is
`onPrimaryContainer` on the `primaryContainer` pill (section 3.2), as the foundation frames draw it.
The orange alternative is dropped: it was `severity.fill.7` in both themes, which section 3.3
forbids. The icon files are tinted in code.

The foundation design added six component icons (owner, 2026-11-30); their masters and preview are
in `docs/designs/foundation/icons/`.

The screen designs (briefs 4 to 17) deliver more icons, imported with the screens that use them.
When `ic_flare_exit` is imported it mirrors in right-to-left, because its arrow points into the
door (owner, 2026-11-30; design review 11-b13). Not imported: `ic_flip`, `ic_timeline` and
`ic_notification` (owner, 2026-11-30; design review 04-b6, 13-b1, 15-b3), and `ic_snooze` not
until notification action buttons arrive with B9 in P2 (owner, 2026-11-30; design review
10-b1). The list for the
next design round is in `docs/designs/FOLLOW-UPS.md`.

| Name | Used for | Mirrors in RTL |
|---|---|---|
| `ic_today` | Today destination | no |
| `ic_illnesses` | Illnesses destination | no |
| `ic_insights` | Insights destination | no |
| `ic_coach` | Coach destination | yes |
| `ic_add` | Quick log, add meal | no |
| `ic_settings` | Settings | no |
| `ic_check` | Mark taken, done | no |
| `ic_close` | Dismiss | no |
| `ic_back` | Back | yes |
| `ic_forward` | Next, disclosure | yes |
| `ic_more` | Overflow menu | no |
| `ic_edit` | Edit entry | no |
| `ic_delete` | Delete | no |
| `ic_calendar` | Go to date | no |
| `ic_date_range` | Custom range | no |
| `ic_person` | Person | no |
| `ic_people` | Switcher, household | no |
| `ic_meal` | Meals | no |
| `ic_drink` | Drinks | no |
| `ic_sleep` | Sleep | no |
| `ic_medication` | Treatments | no |
| `ic_flare` | Flare mode | no |
| `ic_stress` | Stress tracker | no |
| `ic_exercise` | Exercise tracker | yes |
| `ic_caffeine` | Caffeine tracker | no |
| `ic_alcohol` | Alcohol tracker | no |
| `ic_water` | Water tracker | no |
| `ic_note` | Note | no |
| `ic_reminder` | Reminders | no |
| `ic_lock` | App lock | no |
| `ic_export` | Export, share | no |
| `ic_archive` | Archive illness | no |
| `ic_camera` | Photo | no |
| `ic_filter` | Overlays, filters | no |
| `ic_info` | Information | no |
| `ic_warning` | Seek-care card; screen error state (owner, 2026-11-30) | no |
| `ic_retry` | Try again, in the screen error and offline states (owner, 2026-11-30) | no |
| `ic_offline` | No connection, in the offline state (owner, 2026-11-30) | no |
| `ic_today_filled` | Today, active navigation item | no |
| `ic_illnesses_filled` | Illnesses, active navigation item | no |
| `ic_insights_filled` | Insights, active navigation item | no |
| `ic_coach_filled` | Coach, active navigation item | yes |
| `ic_remove` | Minus stepper on the severity input | no |
| `ic_sleep_quality_1` to `ic_sleep_quality_5` | The lit part of each sleep moon, drawn over a `surface` disc in code | no |

### DS 9.1 Phone (compact width)

A floating pill with a separate FAB beside it, anchored bottom-centre.

| Part | Spec |
|---|---|
| Pill | 64dp high at both densities (owner, 2026-12-07), `full` corners, `surfaceContainerHighest`, level 3 shadow, 8dp inner padding, 4dp between items |
| Inactive item | Icon only, `onSurfaceVariant` (the Coach icon uses `tertiary`), in a target of at least 48 |
| Active item | Indicator with icon and label in `labelLarge`; `primaryContainer` / `onPrimaryContainer`; Coach uses `tertiaryContainer` / `onTertiaryContainer`. Items are Material's `ShortNavigationBarItem` with the icon at the start, so the indicator is 40dp high, 36 at Compact (owner, 2026-12-07: "Material item, 40dp") |
| FAB | 64 x 64dp, `largeIncreased` corners, `primary` / `onPrimary`, 8dp from the pill on the trailing side |
| Position | 12dp above the system navigation inset, at least 16dp from each side edge |
| Content inset | Scrolling content gets bottom padding equal to the pill height plus offsets, so the last item is never covered |

- Semantics: the pill is a tab list; each item is a tab with a selected state and a label, even
  when the label is not drawn.
- At 200% font scale, fall back to icon-only with the active pill still drawn, and keep the label
  in semantics.
- In right-to-left the item order reverses and the FAB moves to the left side.
- Material's floating toolbar is specified for actions, not navigation. This bar reuses its
  geometry but is a project component with navigation semantics. That is a deliberate deviation.

### DS 9.3 Larger windows

| Window width | Navigation | Quick log |
|---|---|---|
| Compact, under 600dp | Floating pill, bottom-centre | FAB beside the pill |
| Medium, 600 to 839dp | Floating vertical rail on the leading edge, icons with labels beneath | FAB at the top of the rail |
| Expanded, 840 to 1199dp | Same floating rail | FAB at the top of the rail |
| Large, 1200dp and up | Docked rail with labels beside icons | Extended FAB at the top of the rail |

Navigation follows the window size class on every platform, desktop included, as UI-09 requires:
a desktop window at the 400 x 600dp minimum shows the pill, at medium and expanded widths the
floating rail, and from 1200dp the docked rail (owner, 2026-11-30; design review 03-b3; this
replaces "on desktop the rail is always docked").
The default 1280 x 800 desktop window is Large, so it shows the docked rail (owner, 2026-12-02;
desktop density review b4).

Rail sizes (owner, 2026-11-30; design review 03-b1):

| Part | Spec |
|---|---|
| Floating rail | 80dp wide (72 at Compact density: owner, 2026-12-07, because Material keeps 20dp beside an item and the indicator stays 48 x 28), 16dp from the leading and top edges, 32dp corners, `surfaceContainerHighest`, level 3 shadow; 56 x 32dp active indicator; label in `labelMedium` beneath the icon; FAB on top |
| Docked rail | 220dp wide, full height, no shadow; 56dp-high items with the icon and a `labelLarge` label beside it; the extended FAB (section 6) on top, with no shadow |

### DS 10 Adaptive layout

Layouts are driven by window size class, never by device type, and pane behaviour comes from
Navigation 3 scenes, all the project's own in `core:designsystem` (ADR 0004): the list-detail scene, built on
Material's list-detail scaffold, a single-pane scene for every other screen, and the form scenes. An entry marked
`AppModalRole.form()` and drawn with `AppModalForm` opens as a sheet, a dialog or a supporting pane by size class, as
the Check-in row says; the pane is beside the screen in the screen's own scene, so `NavDisplay` runs no transition
(DS2; decisions S94 to S99 in `DECISIONS-TO-REVIEW.md`). On a window with a vertical hinge the pane fills the side
after the fold instead of 400dp, and the screen ends at the hinge (owner, 2026-12-10, "Split at the hinge").

| Screen | Compact | Medium | Expanded and larger |
|---|---|---|---|
| Today | Bento, 2 columns | Bento, 4 columns | Bento, 6 columns, max content width 1200dp |
| Illnesses and Illness detail | One pane, push to detail | One pane | List and detail side by side |
| Insights | One pane | One pane | List and chart side by side |
| Check-in | Modal bottom sheet | Centred dialog, max width 560dp | Supporting pane beside the current screen, 400dp wide on the trailing side (owner, 2026-11-30; design review 06-b9) |
| Date range picker | Full-screen modal | Dialog | Dialog |
| Coach | One pane | One pane | Thread list and conversation |
| Settings | One pane | One pane | List and detail |

- Foldables: never place a control across the hinge; with two panes, split at the hinge.
- Desktop adds hover and focus states on every control, visible focus rings, keyboard shortcuts
  for the four destinations and Quick log, scroll bars, and a minimum window of 400 x 600dp. The
  shortcuts are Ctrl (Cmd on macOS) with 1, 2 and 3 for Today, Illnesses and Insights, and with N
  for Quick log (owner, 2026-11-30; design review 03-b12).
- Desktop window: it opens 1280 x 800dp, centred on the screen, and cannot be resized below the
  400 x 600dp minimum (owner, 2026-12-02 for "1280 x 800, centred"; Compose's default of 800 x 600
  was too small). Main-session choice, 2026-12-02, for the owner to confirm: on a screen whose usable
  area (without the taskbar) is smaller, the window opens at that area's size instead, and the minimum
  is capped to that area too (a usable height of 580dp gives a 580dp minimum height), so the title
  bar and the window stay on screen. The
  sizes are `AppWindowDefaults` in `core:designsystem` (UI-01); `:desktopApp` only reads them and
  the screen's usable bounds, and the layout still follows the window size class (UI-09). The
  window does not remember its size or place between launches yet.
- A detail's text card is at most 720dp wide, at the start of its pane, at every window width, so
  lines stay readable (owner, 2026-12-03; proof slice step 21 review n3).
- Bento tiles keep their aspect and reflow; they never stretch into wide strips. When two columns do
  not fit, for example at 200% font on a phone, the grid falls to one column (owner, 2026-11-30).

### DS 11 Components

| Component | Notes |
|---|---|
| Bento card | `surfaceContainer`, `extraLarge` corners, 16dp padding, answers one question, no shadow |
| Today ring | Track `outlineVariant`, progress `primary`, round caps, value in `headlineMedium` |
| Illness pulse card | Label, current severity shape in the illness accent, value in `displayMedium`, 7-day sparkline in accent |
| Sparkline and charts | 2.5dp stroke, round joins; gaps break the line; baseline is dashed `outlineVariant`; every chart has a text summary. Severity charts add dotted guides at 5 and 10 with their numbers (owner, 2026-11-30; design review 14-b6). Axis labels are text in sp and scale at 200% font; where they do not fit, fewer ticks are shown or the labels move below (owner, 2026-11-30; design review 14-b7) |
| Heatmap cell | `small` corners, severity fill by value, stroke rule from section 3.4, dashed empty cell for no data |
| Chip | 32dp high, `full` corners; selected uses `primaryContainer` and adds `ic_check` at 18dp; status dot plus label, never dot alone. Exception: a selected illness chip (check-in) uses the illness's accent container pair, `ic_check` and a 2dp accent outline, always with the name (owner, 2026-11-30; design review 06-b5). Built as `AppChip` and `AppIllnessChip` on Material's `FilterChip` (DS3a; S111 to S114), 32dp high and 28dp at Compact density |
| Severity input, 0 to 10 | Large shape with the number, and five 56dp shape buttons. First tap on a button sets the band's lower value (1, 3, 5, 7, 9); a second tap sets the upper (2, 4, 6, 8, 10). A "None" chip sets 0. Minus (`ic_remove`) and plus (`ic_add`) steppers on the large 144dp shape reach any value. Selected button has a 3dp `primary` ring. An unselected button shows its band's lower-value colour, the selected one the chosen value's colour, with "1–2" to "9–10" under each. With nothing selected the shape is a dashed circle with "–" and the minus stepper is disabled (owner, 2026-11-30) |
| Sleep quality input, 1 to 5 | Five 56dp moon buttons from section 3.5, with the word under the selected one. On the Last night card it is the compact form: 48dp buttons with a 36dp moon; the editor keeps 56dp (owner, 2026-11-30; design review 09-b2) |
| Sleep dial | A 248dp 24-hour ring, 12 AM at the top, a 28dp track in `surfaceContainerHigh`, a `primaryContainer` arc and two 48dp `primary` handles, the duration in the centre; the plain Bed and Wake time fields always stay beside it; labels from the locale formatter; the dial does not mirror (owner, 2026-11-30; design review 09-b3) |
| Level scale (Stress) | Five 56dp buttons with `large` corners, levels 1 to 5, a rising-bars glyph drawn in code (like the severity shapes, section 8.4) over the number; selected `primaryContainer` with a 3dp `primary` ring; neutral, never the star shapes or the warm ramp; tapping the selected level again clears it (owner, 2026-11-30; design review 05-b1, 05-b2) |
| Counter row | One full-width row per counted tracker (Caffeine, Alcohol, Water): icon, name, minus, count, plus, each step 48 x 48dp, 48dp minimum height; minus disabled at 0 (owner, 2026-11-30; design review 05-b3, 05-b4) |
| Usual-meal item | 48dp-high pill holding a saved, favourite or recent meal; one tap logs it (owner, 2026-11-30; design review 08-b7) |
| Bristol input | Seven buttons, glyph over number, in two rows of four and three, each 48dp or more (owner, 2026-11-30; design review 04-b3) |
| Range selector | Chips: 7, 30, 90, All, Custom. Custom opens the date range picker; the chosen range then shows in the chip (for example "1 Sep to 23 Nov") |
| Date range picker | Material date range picker bounded by the first entry and today; selected days `primaryContainer`, endpoints `primary`; week start and month names from the locale |
| Go-to-date | A calendar action on Today and on the Timeline that opens a single-date picker and shows that day's entries |
| Segmented tabs | Connected button group, 48dp high, 1dp `outline` border, `full` corners; labels in `labelMedium` (owner, 2026-11-30); selected `primaryContainer` with `ic_check`. Built as `AppSegmentedTabs` on Material's single-choice segmented button row (DS3b; S115, S116), 48dp high and 32dp at Compact density |
| Top bar | Optional Back, then the title in `headlineSmall` (a heading), then the actions; 64dp minimum height, growing to the title's height when it wraps, with no space above or below it then; the title 16dp from the start, Back 12dp from the start with the title 8dp after it, the last action 16dp from the end, 4dp between the title and the actions; no fill of its own, title and icons `onSurface`; one group for screen readers (owner, 2026-12-05; proof slice `REVIEW.md` d33). At Compact density: 48dp minimum, title 20 / 24, Back's 36dp circle 8dp from the start with the title 6dp after it, the last action 12dp from the end; without Back the title starts 16dp in, Material's smallest inset, not the frame's 12 (S1; `REVIEW.md` d37). Built as `AppTopBar` on Material 3's `TopAppBar` |
| List row | A row that opens something (`AppListRow`, `LetterAppListRow`): 64dp minimum height with one line or two, growing with its text; 16dp side padding, 8dp top and bottom (an implementation choice on the spacing token, within what the frames allow; proof slice review, after d11), 16dp between its parts; the name in `titleMedium` `onSurface`, an optional second line in `bodyMedium` `onSurfaceVariant`, `ic_forward` at the end in `onSurfaceVariant` (mirrors). The whole row is one button. Selected (the item open beside the list): a `primaryContainer` pill behind the whole row with `extraLargeIncreased` corners, its content in `onPrimaryContainer`, read as "selected". Rows sit 4dp apart. Leading rounded-square letter mark (a4; the avatar's mark with neutral colours, merged on 2026-12-10 by the owner, S142): 40dp, 28dp at Compact, the name's first letter in `titleMedium`; `surfaceContainerHigh` with an `onSurfaceVariant` letter, and in a selected row `onPrimaryContainer` at 12% over the pill with an `onPrimaryContainer` letter (owner, 2026-12-03, "Follow the frames"; proof slice review d11); screen readers skip it. The pill's corner is proof slice review d2. Built as `AppListRow` on Material 3's `ListItem`: the selected pill fades in and out with Material's colour motion (about 0.1 to 0.2s), reduced motion included (owner, 2026-12-05; proof slice `REVIEW.md` d34). At Compact density (section 6.1; `REVIEW.md` d38): 44dp minimum with one line and 52dp with two, 12dp side padding, 6dp top and bottom, 12dp between its parts, the 28dp letter mark (S142), a 20dp forward icon, Material's 8% hover layer over the whole row |
| Radio row | 64dp-minimum row with a 24dp radio (2dp ring, 12dp dot), a label and an optional helper line; used for Appearance, Display size and the Motion choice in Settings instead of segmented tabs (owner, 2026-11-30; design review 16-b11). Built as `AppRadioRow` in an `AppRadioGroup` on Material's single-selection `ListItem` and `RadioButton` (DS3c; S117, S118); Material's ring is 20dp (`UNVERIFIED.md`, DR18c) |
| Buttons | Filled `primary` for the one main action; tonal `surfaceContainer` tier for the rest, label in `onSurface`; on a card the tonal button is `surface` (section 3.2), built as `OnCardAppButton` (C27); `secondaryContainer` for "Test" on a suspect. An optional leading icon (16dp before it, 24dp after the label). Disabled: container `onSurface` at 12%, label at 38%: Material's values, which also match the switch and text field and separate a disabled button from the surface more clearly for people with low vision (plan choice, delegated by the owner, 2026-11-30) |
| Text field | Material's outlined field with its floating label inside, Material's 56dp minimum height and 4dp corners; border `outline`, 2dp `primary` when focused, `error` on error; an error message under it in `bodySmall` `error` after `ic_warning` (owner, 2026-11-30) |
| Toast (replaces the snackbar) | Owner, 2026-11-30; design review 17-b1 to 17-b12. It replaces the earlier `inverseSurface` snackbar, and the 40dp "Undo" exception (sections 6 and 12, A11Y-01, CR2) is now the toast's. A card with `medium` corners, the window width less 16dp (at most 480dp on larger windows), a 2dp border (`error` for the Error kind, owner, 2026-12-03, proof slice step 21 review n7; the colour for the Confirmation and Warning kinds is open for the owner), no shadow; an icon, the message in `bodyMedium`, an optional text action in `labelLarge` ("Undo" 40dp high) and a 48dp close button. Kinds and colours use existing roles only, no new colours: Confirmation `primaryContainer` / `onPrimaryContainer` with `ic_check`; Warning `secondaryContainer` / `onSecondaryContainer` and Error `errorContainer` / `onErrorContainer`, both with `ic_warning`; Info (`ic_info`), Offline (`ic_offline`) and Undo neutral in `surfaceContainerHighest` with a 2dp `outline` border. The action takes the message's colour (`primary` on the neutral kinds). Timing: 4 s without an action, 10 s with one, longer when the platform's accessibility timeout is longer and as the text grows; Error and Undo stay; the timer pauses on press, hover, focus and screen-reader reading. The close button is on every toast with an action or that stays, and on every toast at Compact density: "always on desktop" (owner, 2026-12-07), an exception to UI-09. Swipe dismisses plain toasts only; Undo and Error close only with the close button (Escape on desktop). Queue: one plain toast shown and three waiting; a plain toast may show above an open action toast (two visible at most); a newer action toast takes the place; an older action toast returns later, but an older undo offer ends and its removal stands (17-b6 with 17-b3). Every kind is a polite live region. Placement: at the bottom, 8dp above the pill (16dp from the bottom on a compact window with no navigation bar; owner, 2026-12-03, step 21 review n8); on medium and larger windows centred 24dp from the bottom; above the keyboard, above the scrim of a sheet or dialog (without taking its focus), above "Exit flare mode"; it never pushes content. Superseded by the owner, 2026-12-04, for sheets and dialogs: they are Material 3's own layers, so a toast sits under an open sheet's or dialog's scrim (proof slice `REVIEW.md` d21). Reduced motion: cross-fade only. One `ToastHost` per window renders it; the undo offer is State (UI-11), held above the screens because it outlives a screen change; which store owns it is decided in the toast host's plan (PROC-03) |
| Divider | 1dp of `outlineVariant` across the whole width it is given, with no inset of its own, as the proof slice frame draws it between two crash records (`proof-banner-count-details-light-desktop.png`: one 1px row of `#D6CFBF` spanning the dialog's content). Screen readers skip it. Built as `AppDivider` on Material 3's `HorizontalDivider` |
| Dialog | `surfaceContainerLow`, `extraLargeIncreased` corners, 312dp wide, no shadow (the scrim separates it); the destructive form confirms with `error` / `onError`. Built as `AppDialog` on Material 3's `BasicAlertDialog` with a Material `Surface` (owner, 2026-12-04; UI-17): the crash record's dialog is 480dp wide at both densities (proof slice `REVIEW.md` b7), with 16dp padding at both densities and a Close button in its title row, a 36dp circle in a 40dp target at Compact density, placed as in the bottom sheet (`REVIEW.md` d40). As a Material modal it is its own layer above the window, the banner and toasts included (d21); its scrim and motion are the platform dialog's (owner, 2026-12-04, d30) |
| Date and time pickers | 328dp wide, 40dp day cells, 256dp clock dial; the date-and-time picker is one dialog with Date and Time tabs (owner, 2026-11-30) |
| Confidence bar | Three segments, filled in `secondary`, with the word (Low, Medium, High) beside it |
| Evidence bar | An 8dp `secondary` bar on `outlineVariant`, one per lag window on the evidence screen, with its text summary (owner, 2026-11-30; design review 12-b8) |
| Flare track | A 16dp track across the chart's range with a `secondary` band per flare episode (owner, 2026-11-30; design review 14-b9) |
| Updating pill | A small `surfaceContainerHighest` pill with the progress indicator under the top bar while content stays visible: the refreshing state (owner, 2026-11-30; design review 12-b7). Built as `AppUpdatingPill`: `full` corners, 32dp minimum height and a 20dp indicator at both densities (proof slice review a6; Compact checked in C34 step 37), the label ("Updating") in `labelMedium`. Values taken from the proof slice frames, which no document gave (C34 step 7): 8dp before the indicator, 6dp between it and the label, 12dp after the label, and the label in `onSurface`. The pill is one node that carries the label and is marked as a polite live region; the indicator inside it is silent |
| Failed-save banner | `errorContainer` / `onErrorContainer`, `large` corners, `ic_warning` in the on-container colour, at the top of the form; the input is kept (owner, 2026-11-30; design review 04-b9). At Compact density (`REVIEW.md` d41; `HANDOFF-21.md` 3.4): padding 12, a 20dp icon, the title in 14 / 20 and the line in 13 / 18 (the type scale), 12 between the icon and the text, Dismiss a 36dp circle 8 from the top and end edges in a 40dp target, "Details" 40 high, 12 before the action and 12 between it and Dismiss's circle; 62dp high on one row with a line, 560 at most |
| Person switcher | A bottom sheet "People" on compact windows; a 320dp menu under the avatar on wider ones (a menu: level 2 shadow, `surfaceContainerHighest`). The active person has a 3dp `primary` ring and `ic_check`, with no row tint. Each person has a status dot with its label, "Logged today" (at least one entry dated today) or "Not yet today" (owner, 2026-11-30; design review 03-b6, 03-b7, 03-b9) |
| Onboarding progress | A 24 x 8dp `primary` bar for the current step, 8dp `outlineVariant` dots for the others, always with "N of 3" (owner, 2026-11-30; design review 07-b6). Built as `AppOnboardingProgress`; the caller gives the visible and spoken text (DS3e; S139) |
| Onboarding template row | 56dp-minimum row with `large` corners; selected `primaryContainer` with `ic_check` (owner, 2026-11-30; design review 07-b7). Built as `AppTemplateRow` on Material's checkable `ListItem`, `surfaceContainer` when not chosen and the check at the end; 44dp at Compact (DS3e; S140, S141) |
| Avatar | A person's identity shape (section 5.3) in their accent `container` with their initial in `onContainer`, 40dp, 28dp at Compact density; as a button, 40dp in a 48dp target, or 28dp in a 36dp button with a 40dp target at Compact (owner, 2026-12-10). Built as `AppAvatar` and `AppAvatarButton`; the list row's letter mark is the same mark with neutral colours in the rounded square (DS3f; S142 to S145) |
| Bottom sheet | At Compact density Close is a 36dp circle in a 40dp target, in the place the 48dp one has at Default, and the title row is 40dp tall; the padding stays 16 (`HANDOFF-21.md` 3.5; `REVIEW.md` d40). `surfaceContainerLow`, `extraLargeIncreased` top corners, drag handle `outlineVariant`. The crash record sheet also has an `ic_close` button (spoken "Close") in its title row on every platform and density, phone included; a control never appears or disappears by density (UI-09), except the toast close button, which shows on every toast at Compact density (owner, 2026-12-07) (owner, 2026-12-03; proof slice step 21 review n4). Built as `AppBottomSheet` on Material 3's `ModalBottomSheet` (owner, 2026-12-04; UI-17): the sheet stops 40dp below the window's top edge, the scrim is `scrim` at 35% in light and 55% in dark, and its drag handle is a 36 x 4 Material `Surface` in Material's handle slot, 12dp below the sheet's top (owner, 2026-12-04; proof slice `REVIEW.md` d25). With reduced motion the sheet jumps into place while its scrim fades (owner, 2026-12-04; d26). As a Material modal it is its own layer above the window, the banner and toasts included (proof slice `REVIEW.md` d21) |
| Coach surfaces | `tertiaryContainer` bubbles and chips; "data used" chips outlined; a "generated" label on model text |
| Seek-care card | `errorContainer` / `onErrorContainer`, static text, never styled as Coach output |
| Empty state | One picture, one line in `titleMedium` and one tonal action; no guilt copy. The picture is the screen's illustration (themed, section 8.3); until it exists, a 96dp dashed square with `extraLarge` corners in `outlineVariant` stands in (owner, 2026-11-30). Built as `EmptyState` in `core:ui` |
| Error state | `ic_warning` (or `ic_offline`) at 48dp in `onSurfaceVariant`, the message in `titleMedium`, and a tonal action. Each failure the user can see has its own message: the message names that failure and the action fits it ("Try again" with `ic_retry` where retrying can help, "Back" for a removed item, proof slice step 21 review, section 2; owner n6) (owner, 2026-12-03, proof slice review b5, quoted there). The generic message is only for an unknown failure, one the code has no kind for, such as an unexpected exception (reviewer's wording of the owner's direction, owner confirmed, 2026-12-03; UI-16). A state where nothing failed, such as an item that was removed, uses `ic_info` instead of `ic_warning` (owner, 2026-12-03; proof slice step 21 review n1) |
| Progress indicator | Indeterminate, 48dp, `primary`; Expressive loading indicator with Material's default shapes, or the opacity pulse with reduced motion (section 7) |

Every screen defines loading, empty, error and offline states. This app is local-first, so
"offline" only changes the features that fetch: weather (E5) and model download (G1).

### DS 12 Accessibility and right-to-left

- Text contrast 4.5:1, large text and meaningful graphics 3:1; every pair sections 3.2 to 3.7
  name is verified by the contrast test (see the note at the top of this document).
- Never colour alone: severity has shape and number, sleep has a glyph and a word, selection has a
  ring or pill, status dots have labels.
- 48dp touch targets; 40dp at Compact density (section 6.1); content descriptions on icon-only controls; charts carry a text summary. One
  owner exception (2026-11-30): the toast's "Undo" action is 40dp high.
- Focus ring: every control that takes keyboard focus draws a 2dp `onSurface` ring 2dp outside its
  edge, following its shape (owner, 2026-11-30). A text field shows focus with its 2dp `primary`
  border instead.
- 200% font scale and the largest display size must work on every P1 screen.
- Reduced motion and flare mode remove morphs.

Right-to-left (Arabic):

- Layouts use start and end, never left and right. Rows, the navigation pill, tabs, chips and the
  rail all reverse; the FAB sits on the trailing side.
- The severity and sleep button rows run from the leading edge, so the lowest value is on the
  right in Arabic.
- Directional icons mirror (section 8.6). Clocks, moons, media-style controls, check marks and
  the severity shapes do not.
- Text aligns to the start; numbers inside Arabic text keep their own direction.
- Time-series charts and sparklines do not mirror: time runs left to right in Arabic too, digits
  stay Western and both axis end labels are shown (owner, 2026-11-30; design review X4, 14-b11;
  closes open decision 5).
- Every screen ships previews in light, dark, 200% font and Arabic right-to-left.
