# Smart reminders design: review

- Date: 2026-11-30.
- Design: brief 15, `docs/designs/briefs/2026-11-29-reminders.md`, answered by `HANDOFF.md` in this
  folder (dated 2026-11-30).
- Compared against: `DESIGN_SYSTEM.md` revision 3, `SPEC.md` (B10, A3, Platforms table, I2),
  `standards.md` (UI-*, A11Y-*, UI-11) and the foundation review with its owner answers. There is no code
  yet, so "(a)" means "consistent with the design system, the code follows".
- Status: report only. Item IDs are `15-bN`; `docs/designs/REVIEWS-13-17.md` repeats them with a
  recommendation.

Classification: **(a)** consistent, the code follows; **(b)** the owner decides; **(c)** a new component or
icon and which commit owns it. The frames already use Atkinson Hyperlegible Next, the 2dp grid and the 6dp
step; the briefs said Inter and 4dp, so those are expected differences, not deviations.

## 1. What the design pack holds

Folder `15-reminders/results`: `HANDOFF.md`, 3 HTML sheets in `frames/`, `icons/` (2 SVG, 2 XML,
`preview.png`) and a zip (not copied).

| Brief deliverable | Delivered | Missing or partial |
|---|---|---|
| Phone frames, light and dark, every state | `reminders-content`, `-meals-none`, `-meals-edited`, `-loading`, `-error`, `-denied`, `-unavailable`, `notifications` (three notification cards), in both themes | The time picker for the time chip and for quiet hours (reuse the foundation's picker). No undo or confirm for removing a meal time (15-b4) |
| Tablet and desktop | `reminders-content-light-expanded`: the detail side of Settings at 1024 x 768 | 1440 x 900 (same layout). Medium keeps one pane |
| Right-to-left with draft Arabic | `reminders-content-light-rtl`, fully translated, with the four rows | The meal-time list is left out (hand-off deviation 4) |
| 200% font | `reminders-content-light-200`: sizes scale (28 and 32sp appear), the time chip moves under the label | None found |
| Interaction notes | `HANDOFF.md` section 5 (switch motion, spoken labels) | None needed |
| Frame export | None. HTML only (X1) | PNG or PDF exports owed |
| `icons/` | `ic_quiet_hours`, `ic_notification` (SVG, XML, preview) | Both used (13 and 6 uses). See 15-b3 |
| Deviation list, question list, spoken labels | Present. Four deviations | One more found: the 10% disabled container (a5) |

HTML check (3 sheets read by script, not opened): no `<script>`, no handlers, no images. The only external
URL is the Google Fonts stylesheet (the right-to-left sheet adds the two Arabic families). Atkinson
Hyperlegible Mono is for frame captions only. Non-token colours: only the disabled colours `#E2DFD8`
(`onSurface` at 10% on `surface`), `#DEDBD4` (12%) and `#A5A29C` (38%); see a5.

Artboards found: `reminders-phone-light.html`, `reminders-phone-dark.html`,
`reminders-wide-rtl-200-light.html`.

## 2. Frame by frame

- **Screen:** `ic_back`, "Sam's reminders" and one line, "At most three a day, and none for what is
  already logged." (this is B10's rule, as one line).
- **Rows** (each: icon in a 40dp `surfaceContainerHigh` disc, `titleMedium` name, `bodyMedium` line, a
  time chip with `ic_time`, a switch): Morning, "How did you sleep?", 7:30 AM; Evening, "How was today?",
  8:00 PM; Meals, "Near the usual meal times", a switch; Quiet hours, "10:00 PM to 7:00 AM", a switch.
- **Usual meal times** under Meals: Breakfast 7:45 AM, Lunch 12:30 PM, Dinner 7:00 PM, each with edit and
  remove icon buttons, then an "Add time" chip. "edited" marks a hand-set time. Before any are learned:
  "Flaremap learns the usual times from the meals logged. Add one to start now."
- **Not allowed:** a `surfaceContainerHigh` note "Notifications are off for Flaremap on this phone." with a
  tonal "Allow notifications"; rows disabled. **Not available:** "Reminders are not available on this
  device."; rows disabled.
- **Notifications:** neutral cards (not platform chrome) "Morning / How did you sleep?", "Evening / How was
  today?", "Lunch / Log a meal?".
- **Navigation inside Settings (expanded frame):** the list there shows People, Reminders, Trackers, App
  lock, Export. Brief 16's list is different (see a6).

## 3. Comparison

### (a) The design agrees; the code follows it

| # | What | Rule |
|---|---|---|
| a1 | Phases through `ScreenStateLayout`: loading, error, content, plus the two permission and platform notes. No offline frame needed | UI-06 |
| a2 | Copy is 1 to 3 words plus one short line, with no guilt wording ("Log a meal?", "How was today?") | UI-14, SPEC H3 |
| a3 | The not-allowed and not-available forms are neutral notes, with the rows disabled, as the Platforms rule asks | SPEC Platforms |
| a4 | The time chip is 32dp high; give it a 48dp touch target in code. Edit and remove are 48dp icon buttons with spoken labels "Change Lunch time" and "Remove Lunch time". Switches have spoken labels | A11Y-01, 03 |
| a5 | The disabled time chip and disabled buttons use `onSurface` at 10% for the container (`#E2DFD8`). DS 11 (owner answer b6) says 12%, and the design's own switch track is 12% (`#DEDBD4`). Use 12% and 38% for the label | DS 11 |
| a6 | The Settings list in the expanded frame (People, Reminders, Trackers, App lock, Export) differs from brief 16's list (Appearance, Haptics, Reminders, Trackers, People, Privacy and lock, What is stored, Crash reporting, About). Brief 16's list is the one to build; this frame only shows the detail pane | |
| a7 | At 200% font the time chip moves under the label; rows grow (UI-15). Keep a minimum height, never a fixed one | UI-15, A11Y-05 |
| a8 | In Arabic the times use the locale's AM and PM words; digits stay Western | DS 4.2 |

### (b) Owner decisions

| # | Item | Design | Recommendation |
|---|---|---|---|
| 15-b1 | **Where it lives** (brief Q1). Settings, then Reminders, for the active person | Settings row | Accept. Brief 16's list has the row |
| 15-b2 | **Permission** (Q2). Asked when the first reminder is turned on (in onboarding, on "Start"). If refused, this screen shows the note and a button that opens system settings. SPEC does not say when | On first turn-on | Accept: ask at the moment a reminder is switched on, never at first launch. Confirm with the onboarding design that "Start" is that moment |
| 15-b3 | **Notification icons** (Q5). The hand-off says use the brand `ic_stat_flaremap` for the status bar and deliver `ic_notification` (a bell with a dot) for in-app use and as a fallback. The brand plan says `ic_stat_flaremap.xml` is not imported yet and comes with the first plan that needs it. A status-bar icon is a shell resource, not a `composeResources` drawable. `ic_quiet_hours` (a bell with a slash) may be read as "notifications off", which is the denied state | Both delivered | Do not import `ic_notification`: `ic_reminder` is the in-app bell, and the Android status-bar icon is `ic_stat_flaremap` in the Android shell. Import `ic_quiet_hours` for the quiet-hours row only, and never use it for the denied note |
| 15-b4 | **Removing a usual meal time.** `ic_delete` removes a learned time at once, with no confirmation or undo drawn | None | Offer Undo through the toast (brief 17, Undo kind). No dialog. UI-11 requires one of the two |
| 15-b5 | **Usual meal times are a list the design invented**: names Breakfast, Lunch, Dinner, an "Add time" chip, an "edited" word. SPEC says only "learned from history, user-editable" | As drawn | Accept the three-row form for P1. Owner decides whether "Add time" can create a fourth time and what happens to a learned time after a hand edit (kept, per the "edited" word) |
| 15-b6 | **Row height 72dp** (deviation 2). DS has a 64dp minimum row. A two-line row is 24 + 20 dp of text plus 8dp padding top and bottom, which is 60dp and fits inside 64 | 72 | Use the 64dp minimum; the row grows with its content (UI-15) |
| 15-b7 | **Desktop** (Q3). Reminders are "not available in P1" on desktop, with the neutral note. SPEC lists desktop notifications as open | Not available | Accept for P1, and record desktop notifications as an open item |
| 15-b8 | **Notification text** (Q4). No illness, person or medicine is named | Neutral text | Accept. It also keeps discreet mode (I2, P2) free |
| 15-b9 | **Onboarding's reminder** (Q6). It sets the Evening reminder; Morning and Meals start off. SPEC A3 says "set a reminder time" | Evening | Accept |
| 15-b10 | **Tapping a notification** opens the matching flow (sleep card, check-in, meal log) (brief 3.2, proposed) | Proposal | Accept, and write it into the plan for the notification service |
| 15-b11 | **Right-to-left frame omits the meal-time list** (deviation 4) | Omitted | Accept; prove with the UI-07 preview in the build |

### (c) New components and icons

| # | Component or icon | Proposed owner |
|---|---|---|
| c1 | Settings list row with an icon disc, two text lines and a trailing control (switch, chip, forward arrow). Also used by brief 16 | Settings or this screen, whichever lands first. One row component |
| c2 | Time chip (button with `ic_time`) and "Add time" chip | The reminders commit |
| c3 | Neutral note card (`surfaceContainerHigh`) with a tonal action. Also used by brief 16 | A design-system commit with the first screen that needs it |
| c4 | Notification card (mock only; the real notification is a platform surface) | Not a component; use only in the design |
| c5 | Icons `ic_quiet_hours` (and `ic_notification`, see 15-b3). XML copies are in `icons/xml/` | An icon commit with this screen |

## 4. Icons

Checked by script on the copies in `icons/`:

- 24 x 24, `#000000`, presentation attributes, `path` only, at most two decimals, inside the central
  20 x 20. XML `pathData` identical to the SVG, `#FF000000`. No mismatches. Not loaded in Android Studio;
  `checkDrawables` not run.
- `ic_notification` draws its dot as `M19 5.5h0.01`, a zero-length stroke with a round cap. Vector drawables
  render it as a dot, but check it on a device before importing (it may not be imported at all, 15-b3).
- The frames use `ic_time` (the time chip), which this pack does not hold. Brief 6 (check-in) owns it.

## 5. Questions

| Brief Q | Answer in the design | Where |
|---|---|---|
| 1 Where it lives | Settings, Reminders | 15-b1 |
| 2 Permission | When the first reminder is turned on | 15-b2 |
| 3 Desktop | Not available in P1 | 15-b7 |
| 4 Naming | Names nothing | 15-b8 |
| 5 Small icon | Brand `ic_stat_flaremap`, with `ic_notification` as a fallback | 15-b3 |
| 6 Onboarding's reminder | Sets Evening | 15-b9 |

## 6. Invented, not supported by SPEC

- The meal-time names and "Add time" (15-b5).
- The permission timing (15-b2) and the tap-to-open flow (15-b10).
- "Reminders are not available on this device." as the wording for desktop (15-b7).

## 7. Not verified

- No frame was rendered; the 200% and right-to-left frames were read by script only.
- The hand-off says the brand pack was not opened to confirm `ic_stat_flaremap`. This review found it named
  only in `docs/plans/2026-11-26-brand.md` and not imported.
- Arabic is a machine draft. Icons not loaded in Android Studio.

## 8. Owner decisions (2026-11-30)

The owner took every recommendation on 2026-11-30 ("go with your recommendations on the design
decisions"). Outcomes:

- 15-b1: Reminders lives in Settings, per person. SPEC B10.
- 15-b2: the permission is asked when the first reminder is switched on (onboarding's "Start"),
  never at first launch. SPEC B10 and A3.
- 15-b3: `ic_notification` is not imported; `ic_reminder` is the in-app bell and the status-bar icon
  is the Android shell's `ic_stat_flaremap`; `ic_quiet_hours` is imported for its row only, never
  for the denied note. DS 8.6.
- 15-b4: removing a usual meal time offers Undo through the toast (UI-11). SPEC B10.
- 15-b5: the three-row meal-time form for P1. SPEC B10.
- 15-b6: the 64dp minimum row, growing with its content. DS 6.
- 15-b7: not available on desktop in P1; desktop notifications stay open after P1. SPEC Platforms
  table and B10.
- 15-b8: notification text names no illness, person or medicine. SPEC B10.
- 15-b9: onboarding sets Evening; Morning and Meals start off. SPEC B10 and A3.
- 15-b10: a notification tap opens the matching flow; to be written into the notification plan.
  SPEC B10.
- 15-b11: the right-to-left meal-time list is proven by the UI-07 preview.

Still open for the owner:

- 15-b5: whether "Add time" can create a fourth meal time, and what happens to a learned time after
  a hand edit (kept, per the "edited" word, as drawn).

Design follow-ups: none for this area beyond exports (`docs/designs/FOLLOW-UPS.md`, F14). Icon:
`ic_notification` not imported.
