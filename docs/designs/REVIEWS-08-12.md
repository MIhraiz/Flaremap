# Design reviews 08 to 12: owner decisions in one place

- Date: 2026-11-30. Report only; no code changed.
- Source: the five reviews in `docs/designs/meals/`, `sleep/`, `treatments/`, `flare-mode/` and
  `today/` (each `REVIEW.md`). Item numbers are theirs, prefixed by the brief number. Answer by
  number, for example "11 b3: accept".
- Each area lists first what needs a decision, then what is recommended as drawn ("accept as
  proposed"). Reply "accept all recommendations" to take every recommendation as written.
- Differences caused only by the briefs' Inter font and 4dp grid (DS revision 3 uses Atkinson
  Hyperlegible Next and 2dp) are not listed; the designer used Atkinson Hyperlegible Next.
- Every area still owes PNG or PDF exports of its frames (HTML only so far) and the missing frames
  named in each review (mainly right-to-left and 200% frames of every screen except the primary one).
  The 08 to 12 frames were not rendered by the designer or by this review.

## 08 Meals (`meals/REVIEW.md`)

Needs a decision:

| # | Decision | Recommendation |
|---|---|---|
| 08 b1 | Entry points: the Diet card, and a "Meal" choice from the quick-log button (needs the FAB menu; SPEC says quick log opens the check-in) | P1: the Diet card only. Revisit the quick-log choice when the FAB menu is decided |
| 08 b2 | A usual meal logs at once with an Undo snackbar (two taps in all). What it saves is not drawn | Accept. Save the meal's name, tags and portion, time now, for the active person; Undo stays until used or dismissed |
| 08 b3 | "Who ate": a meal for several people is saved once per selected person | Accept: one record per person, each editable alone |
| 08 b6 | Tag chips with counts on the Diet card are buttons in the markup; no action is drawn | Make them non-interactive labels |

Accept as proposed: b4 (removing or renaming a used tag changes past meals, with the count shown), b5
(filter field in the tag list), b7 (48dp usual-meal pill, add to DS 11), b8 (`ic_favorite` is a
bookmark), b9 (photo states and the file-picker fallback), b10 (sheet, dialog, pane), b11 (optional
name, 30-day backfill, drinks and trackers one record).

## 09 Sleep (`sleep/REVIEW.md`)

Needs a decision:

| # | Decision | Recommendation |
|---|---|---|
| 09 b1 | One tap: "Confirm" saves times only and the moon is a second tap; SPEC B3 says one tap "confirms and sets quality" | A moon tap also confirms with that quality; "Confirm" stays for times only |
| 09 b2 | Moon buttons are 48dp with a 36dp moon; DS 11 says 56dp | 56dp in the editor (five fit: 296dp); accept 48dp on the card; add "compact moon button" to DS 11 |
| 09 b9 | `ic_waking` is an eye, and `ic_hide` (12) is the same eye with a slash | Keep `ic_hide`; ask for a distinct `ic_waking`. Low priority |

Accept as proposed: b3 (24-hour dial with two handles and plain time fields; add sizes to DS), b4 (card
shows from the usual wake time until confirmed or the day ends), b5 (time-zone behaviour; shorten the
sentence), b6 (delete with Undo), b7 (regularity goes to Insights, in neutral words), b8 (nap as start
and length; ask for the "Other" frame), b10 (card 2 x 1).

## 10 Treatments (`treatments/REVIEW.md`)

Needs a decision:

| # | Decision | Recommendation |
|---|---|---|
| 10 b1 | Snooze cannot be reached in P1 (no notification buttons), but SPEC B5 says reminders support snooze. `ic_snooze` is delivered and unused | Amend SPEC B5: snooze arrives with notification buttons (B9, P2). Keep "skip if taken" in P1. Do not import `ic_snooze` yet |
| 10 b3 | The "Taken" check is drawn in `primary`; DS 8.5 allows only `onSurfaceVariant`, `onSurface` and on-container colours | Allow `primary` for a completion check and amend DS 8.5 (see 12 b2 for the same question) |
| 10 b4 | A treatment links to one or more illnesses (drawn nowhere) | Per illness, one or more, optional; D7 needs it. Ask for the editor's "For" row |
| 10 b6 | The card is "Next treatment", SPEC says "Next med" | Accept; update SPEC B5 and C1 |
| 10 b7 | A reminder tap opens Today, whose card holds "Taken" and "Skip" | Decide together with 11 b5 (flare mode hides that card) |

Accept as proposed: b2 (delete asks first and says the doses go too; a stop date keeps them), b5
(reminders per treatment; disabled with a note on desktop; no medicine name on the lock screen), b8
(as-needed from the row and the card; ask for the card frame), b9 (filled "Add treatment", tonal "Taken"
and "Skip"), b10 (kind as chips with icons), b11 (`ic_skip`, always with its label), b12 (neutral
notification card).

## 11 Flare mode (`flare-mode/REVIEW.md`)

Needs a decision:

| # | Decision | Recommendation |
|---|---|---|
| 11 b1 | The flare form saves the band's lower value (1, 3, 5, 7, 9); even values are unreachable; two taps hold only for two required metrics | Accept; mark such entries as band entries, allow an exact edit later, and ask at most two questions in flare mode |
| 11 b2 | Which metrics, and how with several illnesses | One illness: its required metrics. Several: flare mode per illness, the triggering one first |
| 11 b3 | Auto-exit after 3 days with every value under the threshold; SPEC B6 says "N symptom-free days" | Keep "under the threshold", N = 3 and adjustable; amend SPEC B6 |
| 11 b4 | The manual "Rough day" entry is not drawn; only the suggestion card is | Ask the designer to draw it: a chip in the check-in sheet and a row in Settings |
| 11 b5 | The flare screen replaces Today and has no pill, so "Taken" and "Skip" are not reachable while it is on | Show a one-line "Taken" for a dose that is due on the flare screen; a reminder tap opens it |
| 11 b8 | Where the threshold is set: illness editor and Settings | The illness editor only; Settings links to it |
| 11 b13 | `ic_flare_exit` does not mirror, but its arrow points left into a door on the right | Mirror it in right-to-left; add it to DS 8.6 |

Accept as proposed: b6 (no pill or FAB in flare mode), b7 ("Not a flare" removes an episode, with Undo;
ask for the frame), b9 (episodes on the illness timeline), b10 ("Not now" returns once a day at most),
b11 (shapes at 56dp if they fit at 200%), b12 ("Saved" and the values only).

## 12 Today (`today/REVIEW.md`)

Needs a decision:

| # | Decision | Recommendation |
|---|---|---|
| 12 b1 | The Today ring counts illnesses with an entry plus scheduled treatment times ("3/4") | Count illnesses with an entry today only; doses stay on the Next treatment card |
| 12 b2 | `ic_suspect` is drawn in `secondary`; DS 8.5 does not allow it | Allow `secondary` for `ic_suspect` and the confidence bar; amend DS 8.5 (same kind as 10 b3) |
| 12 b3 | Edit Today is reached by long press and from Settings (the top bar has no room) | Accept the long press; add an "Edit Today" row in Settings |
| 12 b4 | Any card, including the ring, can be hidden | Allow all, but keep at least one card on |

Accept as proposed: b5 (suspect and insight wording), b6 (evidence screen), b7 ("Updating" pill, add to
DS 11), b8 (evidence bars), b9 (chain-link suspect icon), b10 (Sleep card stays 2 x 1), b11 (flare
screen replaces Today), b12 (one column at 200%, already in DS 10).

## Follow the design system (no decision needed)

The (a) lists in each review hold what the code must do whatever the owner answers. The recurring
ones:

- Disabled containers are drawn at about 10%; build 12% and 38% (DS 11, foundation b6).
- Chips and switches are drawn under 48dp; give each a 48 x 48 touch target.
- The extended FAB in the docked rail (12 a2) has no shadow.
- Edit Today: reordering needs a non-drag way, and "Done" is a filled button.
- The counter step buttons (08 a2) follow 05 b3.
- All times, dial labels and weekday order come from the locale (UI-03).

## Dependencies on other lanes

Used by these frames but not delivered here and not in DS 8.6: `ic_time` and `ic_repeat` (brief 6),
`ic_drag_handle` (brief 4). The counters (brief 5), the severity input (brief 6), photo capture (brief
4), the pickers and the rail (brief 3) and the illness timeline (brief 13) are also needed.

## Owner decisions (2026-11-30)

The owner answered on 2026-11-30: "go with your recommendations on the design decisions". Every item
above is decided as its Recommendation column says, and every "accept as proposed" item is accepted.
Each area's `REVIEW.md` lists the outcomes in its section 7. Points settled together:

- **Reminders during flare mode (10-b7 with 11-b5):** the flare screen shows a due dose as one line
  with "Taken", and a reminder tap opens it.
- **Icon colours (10-b3 with 12-b2):** `primary` for a completion check, `secondary` for `ic_suspect`
  and the confidence bar; DS 8.5 amended.
- **Quick-log menu (08-b1):** not decided; meals come from the Diet card in P1 and the FAB menu is
  revisited later.

Still open for the owner: none of these (b) items. The areas' own new questions (n-items in each
review's section 4) remain open.

Design follow-ups are in `FOLLOW-UPS.md`: the moon tap (09-b1), the Duration "Other" input (09-b8),
a distinct `ic_waking` (09-b9), the treatment "For" row (10-b4), the as-needed card (10-b8), the
manual flare entry (11-b4), the "Not a flare" Undo (11-b7), the due-dose line (11-b5), 200% and
right-to-left frames, exports. `ic_snooze` is not imported until B9 (10-b1).

Documents changed (each change carries "(owner, 2026-11-30; design review <ID>)"):

- `DESIGN_SYSTEM.md`: 3.4 flare-button shapes (11-b11); 8.5 icon colours (10-b3, 12-b2); 8.6
  `ic_flare_exit` mirrors, `ic_snooze` later (11-b13, 10-b1); 9.2 options (08-b1, 11-b6); 11 sleep
  input compact form (09-b2), sleep dial (09-b3), usual-meal item (08-b7), evidence bar (12-b8),
  updating pill (12-b7); 15.6 partly decided.
- `SPEC.md`: B2 (08-b1, 08-b2, 08-b3, 08-b11), B3 (09-b1), B5 (10-b1, 10-b2, 10-b4, 10-b5, 10-b6),
  B6 (11-b1 to 11-b5, 11-b7, 11-b8, 11-b10, 10-b7), C1 (10-b6, 12-b1, 12-b3, 12-b4, 12-b11),
  navigation section (11-b6, 12-b11), Platforms table (10-b5).
- `UNVERIFIED.md`: owner tests DR1 (09-b1, 09-b2), DR3 (11-b11), DR9 (12-b9), DR10 (10-b11).
