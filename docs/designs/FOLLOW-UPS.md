# Design follow-ups for the next design round

- Date: 2026-11-30. Source: the owner's decisions on the design reviews of steps 3 to 17
  (`REVIEWS-03-07.md`, `REVIEWS-08-12.md`, `REVIEWS-13-17.md`; each area's `REVIEW.md`, section
  "Owner decisions (2026-11-30)").
- F1 to F11 are written up as one brief, step 22 (`briefs/2026-12-12-follow-ups.md`; in the design pack,
  folder `22-follow-ups`), with each item's frames, states and open points (2026-12-12).
- What to ask the design tool for next. The behaviour behind each item is already decided; only the
  frame or the drawing is missing. IDs are `<area>-bN`.
- The "Desktop density" section is decided (owner, 2026-12-02) and lists what is still to draw.
- Areas 13 to 17 need no re-run for their partial right-to-left and 200% frames: the build previews
  (UI-07) are the proof (X2, X3, 13-b13, 15-b11).

## Frames to draw

| # | What to ask for | From |
|---|---|---|
| F1 | The Motion setting in Settings, Appearance: a radio group System, Reduced, Full, default System, with the helper line "Follows the phone's reduce-motion setting; flare mode always reduces motion". If the owner does not want to wait, it is built as a second radio group with the same row | 16-b1; brief 22, F1 |
| F2 | The crash and log screen as ADR 0008 has it: a "keep a local log" switch (on), "Report a problem" with the redacted preview and the issue page, and the next-launch offer of a pending crash record. No "Send crash reports" switch, here or on onboarding step 3 | 16-b2, 07-b2; brief 22, F2 |
| F3 | The confirmation dialog for turning the lock off, which unhides every hidden person | 16-b3; brief 22, F3 |
| F4 | The manual way into flare mode: a "Rough day" chip in the check-in sheet's context row, and a "Flare mode" row in Settings | 11-b4; brief 22, F4 |
| F5 | The Undo toast after "Not a flare" removes an episode | 11-b7; brief 22, F5 |
| F6 | The moon tap as the primary path on the Last night card (one tap confirms the night with that quality) | 09-b1; brief 22, F6 |
| F7 | The Duration "Other" input (hours and minutes) for the nap, the Exercise tracker and the Duration metric | 09-b8, and illness-profiles and context-trackers N1; brief 22, F7 |
| F8 | The treatment editor's "For" row (chips of the person's illnesses, optional) and the illness side of the link on the Treatments tab | 10-b4; brief 22, F8 |
| F9 | The Next treatment card when the next item is as-needed | 10-b8; brief 22, F9 |
| F10 | The flare screen's one-line due dose with "Taken" | 11-b5; brief 22, F10 |
| F11 | The fourth identity shape (square, arch and pill are drawn; never a circle), for illnesses and people | 04-b1, 07-b8; brief 22, F11 |
| F12 | The toast spec sheet redrawn with existing roles only: Confirmation `primaryContainer`, Warning `secondaryContainer`, Error `errorContainer`, Info, Offline and Undo neutral (`surfaceContainerHighest` with a 2dp `outline` border); no green, blue or yellow families | 17-b1 |
| F13 | Real 200% frames where the frames were scaled only in part or are missing: the context section (05), onboarding and people (07), the illness list and editor (04), the meals tags screen and Diet card (08), the sleep editor (09), the treatments list and editor (10), the flare episode, threshold and suggestion card (11) | 05-b9, and each review's not-verified section |
| F14 | PNG or PDF exports of every frame (every area delivered HTML only) | X1, each review |

## Desktop density

Done (owner, 2026-12-02; desktop density review b1 to b10): the design round ran
(`docs/designs/desktop-density/`), the owner decided, and the values are in `DESIGN_SYSTEM.md`
section 6.1. Open item 10 in section 15 is closed. Still to draw or build later:

| # | What | From |
|---|---|---|
| F15 | A "Large" display size (Default at 115% text), once the text-scale axis is worth testing on top of 200% | b5 |
| F16 | A drawing of Compact density in a narrow (Compact or Medium) window, before any code | b10 |
| F17 | Right-click opening a row's More menu; no hover-only actions meanwhile | b10 |
| F18 | Redraw of the 1280 x 800 frames with the docked rail, Today at 6 columns and Check-in with the 400dp pane, if the owner wants them as a reference | b4, b7, b8 |

## Icons

Redraw:

| # | Icon | Ask | From |
|---|---|---|---|
| I1 | `ic_crash_report` | A bug or a warning picture instead of a pulse in a square, which suggests health data. The Settings row for crash reporting and logs uses it (F2) | 07-b3; redrawn in brief 22 (F2) |
| I2 | `ic_waking` | A distinct picture (for example a bed with a raised head); today it is the eye of `ic_hide` without the slash. Low priority | 09-b9 |

Not imported (no request to the design tool):

| Icon | Why | From |
|---|---|---|
| `ic_flip` | No frame uses it; the Front and Back tabs replace it | 04-b6 |
| `ic_timeline` | No frame uses it; the tabs are text only | 13-b1 |
| `ic_notification` | `ic_reminder` is the in-app bell; the status-bar icon is the Android shell's `ic_stat_flaremap` | 15-b3 |
| `ic_snooze` | Not yet: snooze comes with notification action buttons (B9, P2); import it then | 10-b1 |

Kept as delivered, with a note for the import: `ic_flare_exit` mirrors in right-to-left (11-b13);
`ic_quiet_hours` is used for the quiet-hours row only, never for the notifications-denied note
(15-b3); `ic_heatmap` comes with the Insights screen (13-b1).
