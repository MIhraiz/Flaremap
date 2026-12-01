# Treatments design: review against the brief and the design system

- Date: 2026-11-30.
- Design: brief 10, `docs/designs/briefs/2026-11-29-treatments.md`, answered by `HANDOFF.md` in this
  folder (dated 2026-11-30; "brief 10 of 17").
- Compared against: `DESIGN_SYSTEM.md` revision 3 (DS), `SPEC.md` (B5, B6, B10, C1), `standards.md`
  (UI-*, A11Y-*), the foundation review. The brief said Inter and 4dp; DS revision 3 says Atkinson
  Hyperlegible Next and 2dp. The frames use Atkinson Hyperlegible Next and the 6dp step. Those two
  are not deviations.
- Status: report only. No code has changed. Every (b) item needs the owner before code follows it
  (PROC-01, UI-13).

Classes (a), (b) and (c) are used as in `docs/designs/foundation/REVIEW.md`. "Q1" to "Q9" are the
hand-off's section 3, equal to brief part 9.

## 1. What the design pack holds

The pack is `10-treatments/results`: 17 files. The results zip repeats them byte for byte.

| Kind | Delivered | Copied here |
|---|---|---|
| Hand-off | `HANDOFF.md` (screens, answers Q1 to Q9, 5 deviations, spoken labels, motion) | Yes, unchanged |
| Frames | 3 static HTML sheets. No PNG or PDF export | No (listed below) |
| Icon masters | 6 SVG: `ic_skip`, `ic_snooze`, `ic_cream`, `ic_supplement`, `ic_therapy`, `ic_as_needed` | Yes, `icons/svg/` |
| Vector drawables | 6 XML | Yes, `icons/xml/` |
| Preview sheet | `icons/preview.png` (24 and 48px, light and dark, default and active) | Yes |
| Archive | `10-treatments-results.zip` | No |

HTML artboards found:

- `treatments-phone-light.html` and `treatments-phone-dark.html`: 19 frames each, identical text:
  `treatments-content`, `-empty`, `-loading`, `-error`; `treatment-new`, `-editing`, `-saving`,
  `-failed`, `-confirm`, `-no-notifications`; `asneeded-entry`, `-saved`; `medcard-due`, `-taken`,
  `-skipped`, `-nothing`, `-none`; `notification-locked`, `-unlocked`.
- `treatments-wide-rtl-200-light.html`: `treatment-editing-light-medium`, `medcard-due-light-rtl`,
  `weekdays-light-rtl`, `medcard-due-light-200`.

No script, event handler, iframe, image, `@import` or `url()` in any file. Each has one `<link>` to
Google Fonts only. Nothing was opened in a browser.

### Delivered against the brief's deliverables

| Brief item | Status |
|---|---|
| Every screen and state, phone, light and dark | Complete for what part 3 lists: list (content, empty, loading, error), editor (new, editing, saving, failed, delete confirm, reminders not available), Next treatment card (due, taken, skipped, nothing due, none), as-needed (entry, saved), notification (locked, unlocked) |
| Not drawn although part 3 implies it | The editor with "As needed" selected; a stop date set; the time and date pickers; the card when the next item is as-needed (Q5); the link from a treatment to illnesses (b4) |
| Medium, expanded, large | The editor as a medium dialog only. Expanded not drawn (deviation 5). No desktop frame |
| Right-to-left | The card and the weekday chips only. **Not drawn:** the list, the editor, the as-needed sheet |
| 200% font | The card only. **Not drawn:** the list, the editor. The brief says weekday chips stack in two rows at 200%; that is not shown |
| Tap count | "Logging a dose is one tap: Taken on the card" |
| Icons, preview, deviations, questions, spoken labels | Delivered. `ic_snooze` is delivered and used in no frame (b1) |

## 2. Comparison

### 2.1 Tokens

- **Colours.** DS values only, apart from derived disabled tints: the disabled "Remind me" switch and
  buttons (`#E2DFD8`, `#A5A29C`, `#DEDBD4` in light; `#292823`, `#65625B`, `#2E2C27` in dark). They
  are `onSurface` at about 10% and 38%; DS says 12% (foundation b6).
- **Type, shape, spacing.** DS roles and values only (sizes 11 to 44; radii 4, 8, 12, 16, 20, 28, 32,
  `full`; spacing 2, 4, 6, 8, 12, 16, 24, 32, 48, 112). The 2dp value is not a token. The card
  value is `titleLarge`, the name `titleMedium`, the dose note `bodySmall`, as the brief asks.
- **Elevation.** The pill and the quick-log button have the level 3 shadow. The two notification
  mock cards also have it; they stand for system notifications, not app surfaces, so DS 6 does not
  apply to them.
- **Icon tints.** `onSurface`, `onSurfaceVariant`, `onPrimaryContainer`, `onPrimary`,
  `onErrorContainer`, with one exception: the check in the taken card is drawn in `primary` (b3).
- **Touch targets.** Buttons are 48 or more, except 32dp chips (a3), the 52 x 32 "Remind me" switch
  (a2), and the 40dp "Undo".
- **Fixed heights.** None on text containers; the fixed heights found are artboard wrappers and
  avatars. The list row is a 72dp minimum.

### 2.2 Screens

| Part | Design | Reference | Class |
|---|---|---|---|
| List | `ic_back`, "Treatments"; a 72dp-minimum row with a kind icon in a 40dp disc, name, "Cream · 8:00 AM, 8:00 PM", a status dot with "Active" or "Stopped", `ic_forward`; a filled "Add treatment" in a bottom bar | Brief 3.1, UI-10 | b9, c2 |
| Editor | `ic_close`, name, "Kind" chips with icons, "Schedule" tabs (At set times, As needed), time chips and "Add time", weekday chips, dose note, start and stop date chips, "Remind me" switch, tonal "Delete treatment", "Save" | Brief 3.2, SPEC B5 | b4, b10 |
| Delete | Dialog "Delete Hydrocortisone cream?", "Its logged doses are removed too. To keep them, set a stop date instead." | Brief Q3, UI-11 | b2 |
| Next treatment card | 2 x 1: time in `titleLarge`, name, dose note, tonal "Taken" (`ic_check`) and "Skip" (`ic_skip`) | Brief 3.3, UI-10 | b6, b7 |
| Card states | Taken shows "Taken 8:04 PM" with Undo; skipped shows "Skipped" with Undo; nothing due is one line; none is the dashed shape and "Add treatment" | Brief 3.3, H3 | match |
| As-needed | Sheet: `ic_as_needed`, name, "Now" chip, "Reason" field, "Save"; then "Reliever inhaler logged" with Undo | Brief 3.4 | b8 |
| Notification | A neutral card. Locked: "Treatment reminder", "8:00 PM. Open Flaremap to mark it." Unlocked: the treatment name and "8:00 PM · Thin layer, both arms". No buttons | Brief 3.5, Q7, Q8 | b1, b5 |
| No notifications | The switch is disabled with "Reminders are not available on this device." | Brief Q6, platform rule | b5 |
| Copy | No guilt or loss wording; "Skipped" is neutral | UI-14, H3 | match |

## 3. The lists

### (a) Follow the design system, standards or brief

| # | Item |
|---|---|
| a1 | The disabled container is drawn at about 10%. Build 12% and 38% for the label (DS 11, foundation b6). |
| a2 | The "Remind me" switch is drawn 52 x 32 and needs a 48 x 48 target (A11Y-01, DS 6). Material's switch gives it through its minimum size; keep that. |
| a3 | Chips (kind, time, weekday, date) are drawn 32 high; the code gives each a 48dp touch area (DS 6). |
| a4 | The weekday chips follow the locale's first day of the week and start from the right in Arabic (brief part 4). The frames draw Monday first in English; the code reads the locale. |
| a5 | Every string, including the notification title and body, comes from resources (UI-03); the notification times from the formatter. The notification text is not named on the lock screen (b5). |
| a6 | The weekday chip's spoken label is the full day name with its state ("Monday, selected"); the switch is "Remind me" with its state (A11Y-03). |
| a7 | The Undo states on the card ("Taken 8:04 PM", "Skipped") live in State, not in an Effect (UI-11). |

### (b) Needs the owner

| # | Item | Design | Recommendation |
|---|---|---|---|
| b1 | Snooze (Q8) | No notification buttons in P1; a tap opens Today. So snooze cannot be reached in P1, yet SPEC B5 says "local reminders support snooze and skip-if-taken". `ic_snooze` is delivered but used in no frame | Amend SPEC B5: snooze arrives with notification action buttons (B9, P2); P1 reminders open Today, and "skip if taken" stays in P1 as a rule with no screen. Do not import `ic_snooze` until then. The alternative is a third card button, "Later", which costs space on a 2 x 1 card |
| b2 | Delete and stop (Q3) | Both. Deleting asks first and says the logged doses go too; a stop date keeps them | Accept. Deleting also removes the history D7 (treatment effect) would use; the dialog already says it. Keep the pointer to a stop date |
| b3 | Icon colours outside DS 8.5 | The taken check is `primary` (a completion mark) | Allow `primary` for a completion check and amend DS 8.5 (DS 3.3 already gives primary "completion"). Otherwise draw it in `onSurface`. Same question for `ic_suspect` in `secondary` (12 b2) |
| b4 | Whose treatment (Q1) | One treatment may link to one or more illnesses and appears on each one's Treatments tab; this list is person-wide. The link control is not drawn | Per-illness, one or more, optional. D7 needs the association. Ask the designer for the editor's "For" row (chips of illnesses) and the illness-side view in brief 13 |
| b5 | Reminders (Q2, Q6, Q7) | Per treatment with a switch; disabled with a note where notifications do not exist (desktop); the lock screen names no medicine, the unlocked one does | Accept all three. Implement the locked text as the platform's public version of the notification; I2 (discreet mode, P2) extends it |
| b6 | The card's title (deviation 4) | "Next treatment", not "Next med" | Accept; update SPEC B5 and C1 wording to "Next treatment" because it also covers creams, supplements and therapies |
| b7 | A reminder opens Today (Q8) | "Taken" and "Skip" are on the Today card | While flare mode is on, the flare screen replaces Today and has no such card (11 b5). Decide there where the reminder lands |
| b8 | As-needed use (Q5) | From the treatment's row and from the card when the next item is as-needed. The card case is not drawn; "Reason" is free text | Accept. Ask for the card frame. Keep reason optional and local only |
| b9 | "Add treatment" filled (Q9) | Filled on the list, a pushed screen; "Taken" and "Skip" are tonal on Today | Accept. Matches UI-10 and the brief's rule for Today |
| b10 | Kind as chips with icons (deviation 1) | Not segmented tabs, so four labels fit at 200% | Accept; the brief allowed either |
| b11 | `ic_skip` (deviation 2) | An arc that jumps over a dot; close in outline to `ic_retry` and `ic_repeat` | Accept, always with the "Skip" label next to it. Check the three at 24px together |
| b12 | The notification is a neutral card (deviation 3) | No platform chrome | Accept; the real layout is the system's |

### (c) New components and icons

| # | Item | Proposed owner |
|---|---|---|
| c1 | `ic_skip`, `ic_snooze`, `ic_cream`, `ic_supplement`, `ic_therapy`, `ic_as_needed`. One path each, 24 x 24, `#000000`, round caps, inside the central 20 x 20; XML equals SVG for all six. `ic_skip` ends with a 0.01dp dot (see 6). `ic_snooze` is unused | One icon commit, as foundation c8, without `ic_snooze` until b1; run `checkDrawables` (UI-04) |
| c2 | Treatment row (72dp card, 40dp kind disc, status dot and label); kind chips with icons; time chips and "Add time"; weekday chips; start and stop date chips; switch row "Remind me"; editor bottom bar; as-needed sheet; the Next treatment card in five states; the notification text | The treatments commit (B5). The card is placed by the Today commit (12) |
| c3 | Dependencies, not copied: `ic_time`, `ic_calendar`, `ic_reminder` (starter set and brief 6), the date and time pickers (brief 3), the switch (foundation) | Their own lanes |

## 4. Questions: the design's answers and new questions

| Brief Q | Design's answer | Class |
|---|---|---|
| Q1 whose treatment | Linked to one or more illnesses; person-wide list | b4 |
| Q2 reminders per treatment | A switch in the editor | b5 |
| Q3 delete or stop | Both | b2 |
| Q4 nothing due | The card stays: "Nothing due today" | accept |
| Q5 as-needed | From the row and the card | b8 |
| Q6 desktop notifications | Switch disabled with a note | b5 |
| Q7 naming the medicine | Not on the lock screen | b5 |
| Q8 action buttons | None in P1 | b1, b7 |
| Q9 primary action | "Taken" tonal | b9 |

New questions:

- **n1.** What "skip-if-taken" does visibly: no reminder fires when a dose is already marked. Is a
  dose "taken" within a window of the scheduled time, and how wide?
- **n2.** A dose due at 8:00 PM and not marked: does the card keep showing it after 8:00 PM, and until
  when? The brief forbids failure wording; the card's overdue form is not drawn.
- **n3.** Does "Skip" ask for a reason? The design says no.

## 5. Invented beyond SPEC

Nothing contradicts SPEC. Beyond it:

- The delete dialog's promise that logged doses go too.
- "Reason" as a free-text field for as-needed use (SPEC says "reason").
- The lock-screen and unlocked notification texts.
- The "Undo" on the card after "Taken" or "Skipped".
- The person-wide list view and the link to illnesses (b4).

## 6. Not verified

- **No frame was rendered.** The hand-off says the artboards were published without being opened.
  Clipping, overlap and order in the RTL and 200% frames are not confirmed.
- **The 200% frame is partly scaled.** In `medcard-due-light-200` the time goes from 22 to 44sp and
  the name from 16 to 32sp, but the frame shows the card only. The weekday chips at 200% (two rows,
  per the brief) are not drawn.
- **Icons** were read by eye and by script; `checkDrawables` and Android Studio were not run.
  `ic_skip` draws a dot as a 0.01dp round-capped line; confirm the converter keeps it.
- **Sample names** ("Hydrocortisone cream", "Antihistamine", "Reliever inhaler") are generic and
  invented; no real person's data.
- **Arabic** is a machine draft.
- No PNG or PDF export of the frames exists; those are still owed.

## 7. Owner decisions (2026-11-30)

The owner took every recommendation on 2026-11-30 ("go with your recommendations on the design
decisions"), including every "accept as proposed" item. Outcomes:

- 10-b1: snooze moves to P2 with notification action buttons (B9); P1 reminders open Today; "skip if
  taken" stays in P1 as a rule. `ic_snooze` is not imported yet. SPEC B5, DS 8.6.
- 10-b2: delete asks first and says the doses go too; a stop date keeps them. SPEC B5.
- 10-b3: `primary` is allowed for a completion check. DS 8.5.
- 10-b4: a treatment links to one or more illnesses, optional; unlinked it belongs to the person
  (with 13-b6). The data model is set in the treatments plan; the editor's "For" row is asked for.
  SPEC B5.
- 10-b5: reminders per treatment; disabled with a note where notifications do not exist (desktop in
  P1); no medicine name on the lock screen, built as the platform's public version of the
  notification. SPEC B5 and the Platforms table.
- 10-b6: "Next treatment", not "Next med". SPEC B5 and C1.
- 10-b7: decided with 11-b5: a reminder tap opens the flare screen while flare mode is on, where a due
  dose shows one line with "Taken". SPEC B6.
- 10-b8: as-needed use from the row and the card; reason optional and local only; the card frame is
  asked for.
- 10-b9: filled "Add treatment", tonal "Taken" and "Skip".
- 10-b10: kind as chips with icons.
- 10-b11: `ic_skip`, always with its label (owner test DR10).
- 10-b12: the notification is a neutral card in the design.

Still open: none of the (b) items. The section 4 questions n1 to n3 (the skip-if-taken window, an
unmarked dose after its time, a reason for "Skip") remain open.

Design follow-ups (`docs/designs/FOLLOW-UPS.md`): the "For" row (F8), the card for an as-needed item
(F9), the list and editor at 200% and in right-to-left (F13), exports (F14). Icon: `ic_snooze` not
imported until B9.
