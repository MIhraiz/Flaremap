# Settings, privacy and stored data design: review

- Date: 2026-11-30.
- Design: brief 16, `docs/designs/briefs/2026-11-29-settings.md`, answered by `HANDOFF.md` in this
  folder (dated 2026-11-30).
- Compared against: `DESIGN_SYSTEM.md` revision 3, `SPEC.md` (H4, I1, I3, Platforms table, open items),
  `standards.md` (UI-*, A11Y-*, SEC-01, SEC-02, UI-11), ADR 0008 (logging and the crash report) and the
  foundation review with its owner answers. There is no code for this screen yet, so "(a)" means
  "consistent with the design system, the code follows".
- Status: report only. Item IDs are `16-bN`; `docs/designs/REVIEWS-13-17.md` repeats them with a
  recommendation.

Classification: **(a)** consistent, the code follows; **(b)** the owner decides; **(c)** a new component or
icon and which commit owns it. The frames already use Atkinson Hyperlegible Next, the 2dp grid and the 6dp
step; the briefs said Inter and 4dp, so those are expected differences, not deviations.

## 1. What the design pack holds

Folder `16-settings/results`: `HANDOFF.md`, 3 HTML sheets in `frames/`, `icons/` (7 SVG, 7 XML,
`preview.png`) and a zip (not copied). The input folder also held `brand/` (logo masters); the results do
not use them.

| Brief deliverable | Delivered | Missing or partial |
|---|---|---|
| Phone frames, light and dark, every state | Settings list: content, loading, error. Appearance: system, light, dark. About. Privacy and lock: off, on, enrolling, unavailable. Lock screen: waiting, prompt, failed, masked. What is stored: content, loading, exporting, done, failed, confirm, deleting, deleted, iOS wording. Crash reporting: off, on, preview, no log. Both themes | **The Motion setting** (System, Reduced, Full) is not drawn or mentioned (brief 3.2, SPEC H4, DS 7). The confirmation for "turning the lock off unhides everyone" (16-b3). The crash report offered at the next launch (16-b2). Crash reporting on desktop (hand-off deviation 7) |
| Tablet and desktop | `stored-content-light-expanded`: list and detail side by side, no Haptics row | Only What is stored as the detail (deviation 6). 1440 x 900 absent |
| Right-to-left with draft Arabic | `settings-content-light-rtl`, `stored-content-light-rtl` | Current values left off the Settings rows and the JSON and CSV line left off What is stored (deviation 5) |
| 200% font | `settings-content-light-200`: labels wrap, switches stay at the end | Only the Settings list |
| Interaction notes | `HANDOFF.md` section 5 | None |
| Frame export | None. HTML only (X1) | PNG or PDF exports owed |
| `icons/` | `ic_theme`, `ic_haptics`, `ic_privacy`, `ic_hidden`, `ic_mask`, `ic_storage`, `ic_biometric` (SVG, XML, preview). All seven are used | |
| Deviation list, question list, spoken labels | Present. Seven deviations | A few more found (section 3) |

HTML check (all 3 sheets read by script, not opened): no `<script>`, no handlers, no images. The only
external URL is the Google Fonts stylesheet (the right-to-left sheet adds the two Arabic families).
Atkinson Hyperlegible Mono is used for the frame captions and also for the redacted log block (16-b13).
Non-token colours: only the disabled colours `#E2DFD8` (10%) and `#A5A29C` (38%) of `onSurface`.

Artboards found: `settings-phone-light.html`, `settings-phone-dark.html`,
`settings-wide-rtl-200-light.html`.

## 2. Frame by frame

- **Settings list:** `ic_back`, "Settings", rows of 64dp minimum (icon in a 40dp `surfaceContainerHigh`
  disc, `titleMedium` name, `bodyMedium` value, `ic_forward`): Appearance, Haptics (a switch, no screen),
  Reminders, Trackers, People, Privacy and lock, What is stored, Crash reporting, About.
- **Appearance:** three radio rows, System ("Follows the phone's setting"), Light, Dark. A 24dp radio with a
  2dp ring and a 12dp dot. Theme only.
- **Privacy and lock:** "App lock" and "Mask the app preview" switches. With lock on: "Lock after" chips
  (At once, 1 min, 5 min, 15 min) and "Hidden people", one row per person with a switch. Enrolling shows a
  scrim and a placeholder for the system prompt. Not available is a neutral note in place of the switch.
- **Lock screen:** `ic_lock` at 48dp, "Flaremap" in `headlineLarge`, a filled "Unlock" with `ic_biometric`;
  failed adds "Not recognised. Try again."; masked shows only the app name.
- **What is stored:** 56dp rows with icon, name and a count in `titleLarge`, the where-data-lives line,
  tonal "Export everything" and "Delete everything", then "The export is one JSON file and a set of CSV
  files." Exporting and deleting show a progress line and disable both buttons. Done is the old snackbar
  ("Export saved", "Open"). Failed is a note with "Try again". Confirm is a dialog in the `error` roles.
- **Crash reporting:** a "Send crash reports" switch ("Off unless you turn it on. No health data.") and a
  tonal "Report a problem", which previews the redacted log and offers "Open the issue page".
- **About:** name, version placeholder, the not-medical-advice line, "Open-source licences".

## 3. Comparison

### (a) The design agrees; the code follows it

| # | What | Rule |
|---|---|---|
| a1 | Phases through `ScreenStateLayout` for the list and What is stored; "Exporting", "Deleting" as progress with both buttons disabled | UI-06 |
| a2 | The only filled buttons are "Unlock" and the dialog's destructive confirm; export and delete are tonal | UI-10 |
| a3 | The delete dialog: plain words, `error` / `onError` confirm, text "Cancel", states that exported files are not deleted. One dialog, no typed confirmation | UI-11, DS 11 |
| a4 | Where-data-lives lines per platform. They follow the owner's recorded decisions (SPEC open items, 2026-11-28 and 2026-11-29): on Android the data is not part of any cloud backup; on iOS it is included in iCloud and computer backups. The phrase "nothing leaves the device" is not used | SPEC open items, SEC-02 |
| a5 | Disabled buttons use `onSurface` at 10% (`#E2DFD8`) and 38%; DS 11 (owner answer b6) says 12% | DS 11 |
| a6 | "Export done" and "Open" use the old 40dp snackbar. Under brief 17 it is an Info toast with an action; use the toast | Brief 17 |
| a7 | Haptics row hidden on desktop; the lock and Crash reporting switches follow the "not available" results. Each capability has an explicit not-available form | SPEC Platforms, ARCH-02 |
| a8 | Counts use `titleLarge` with tabular figures and the locale formatter ("2,100" in the sample); digits stay Western in Arabic | DS 4.1, 4.2 |
| a9 | Spoken labels: "Haptics", "App lock", "Hide Noor", "Check-ins, 412", and a radio group "Theme" | A11Y-03 |
| a10 | Lock screen: waiting, prompt, failed, masked preview. Hidden people never appear while locked. The biometric prompt is the system's, not drawn | SPEC I1 |

### (b) Owner decisions

| # | Item | Design | Recommendation |
|---|---|---|---|
| 16-b1 | **Motion setting is missing.** The brief (3.2), SPEC H4 (owner, 2026-11-30) and DS 7 ask for Motion: System, Reduced, Full, default System, one helper line. Appearance shows theme only; the word "motion" does not appear in any frame, and the hand-off does not list the omission | Not drawn | Ask the designer for one more frame (the same radio group, helper line "Follows the phone's reduce-motion setting; flare mode always reduces motion"). If the owner prefers not to wait, build it as a second radio group under Appearance with the same row component |
| 16-b2 | **Crash reporting does not match ADR 0008.** The design has a "Send crash reports" opt-in switch, off by default. ADR 0008 (accepted, amended 2026-11-28) has a redacted local log that is on by default with a Settings switch, a crash record offered for reporting at the next launch only if that setting is on, no Firebase now, and a previewed GitHub issue the user submits. The brief itself (3.7) described an opt-in SDK-style switch | One "send" switch plus "Report a problem" | Build ADR 0008's model: a "Keep a local log" switch, on by default, and "Report a problem" with the preview. Draw the next-launch offer (the pending crash record, with the preview). Do not show "Send crash reports" until the owner approves a reporting SDK (ADR 0008, later module). Re-title the screen "Problems and logs" or similar. Needs an owner answer because the brief and the ADR disagree |
| 16-b3 | **Hidden people** (brief Q5). A hidden person is left out of the switcher, Today and notifications until the app is unlocked in that session; turning the lock off unhides everyone after a confirmation (not drawn). SPEC I1 says "hidden people behind unlock" and "never appear while locked". The "unhide on lock off" rule is not in SPEC | Switch per person, only with lock on | Accept the behaviour and draw the confirmation dialog. Say whether a hidden person's reminders still fire while locked (they name no person, so they can) |
| 16-b4 | **Lock timeout** (Q4). At once, 1, 5, 15 minutes; default 1 | | Accept |
| 16-b5 | **Desktop lock** (Q6). Not available in P1 (neutral note). SPEC lists the desktop mechanism as open | | Accept for P1; keep it on the open list |
| 16-b6 | **Mask the app preview** reads "Hides Flaremap in the app switcher and blocks screenshots". iOS cannot block screenshots, only hide the switcher preview; desktop has neither | One wording | Per platform: Android "Hides Flaremap in the app switcher and blocks screenshots"; iOS "Hides Flaremap in the app switcher"; desktop: hide the row |
| 16-b7 | **Where data lives** (Q10), Android line "Stored only on this phone. It is not part of any cloud backup." True only if C25's backup rules hold (`allowBackup` with extraction rules, in `UNVERIFIED.md`). It omits Android's device-to-device transfer to a new phone, which the privacy policy must state (SPEC open items) | Per platform lines | Accept the lines. Keep the transfer in the privacy policy, not the line. The line is only true after the device check already listed in `UNVERIFIED.md` |
| 16-b8 | **Re-import** (Q13). The design has no import action in P1. SPEC I3 says "Done when: an export can be fully re-imported" | No import UI | Accept: no import screen in P1, and cover re-import with a data test of the export format. Say so in the plan so the Done-when is met |
| 16-b9 | **Haptics switch** (Q1). One switch in the list, default on, hidden on desktop. SPEC H4 requires haptics, not a setting | Switch | Accept |
| 16-b10 | **About** (Q3). A short screen: version, "Flaremap is a personal tracker. It is not medical advice and does not diagnose.", "Open-source licences". Not in SPEC | Added | Accept. The licences row is needed anyway for the OFL fonts and libraries; the screen behind it can come later |
| 16-b11 | **Appearance as radio rows** (deviation 1), not segmented tabs (DS 11 names segmented tabs for choices). A radio row holds the helper line "Follows the phone's setting" | Radio rows | Accept, and use the same row for the Motion choice. It is a new component (c2) |
| 16-b12 | **Lock screen without the mark** (Q7). `ic_lock` and the app name; the brand masters were not opened | Name only | Accept for P1. The brand rules allow the mark on `surface` at 16dp or more if wanted later |
| 16-b13 | **A new monospace font** for the redacted log: Atkinson Hyperlegible Mono. DS 4 has two Latin families and an Arabic pair; the foundation answer bundles only those | Mono | Do not bundle a fifth family. Use the platform monospace (`FontFamily.Monospace`) for the log block, or the body font with tabular figures |
| 16-b14 | **Data categories** (Q8): People, Illnesses, Check-ins, Meals, Sleep, Treatments, Photos; tracker entries counted in Check-ins | | Accept |
| 16-b15 | **Delete everything** (Q9): after deletion the app returns to the first onboarding screen (brief 7, proposed) | | Accept |

### (c) New components and icons

| # | Component or icon | Proposed owner |
|---|---|---|
| c1 | Settings list row (also brief 15's row) | The first settings screen commit |
| c2 | Radio row (24dp ring, 12dp dot, 64dp row) | Settings commit; reused for Motion |
| c3 | Neutral note card with a tonal action (also brief 15) | A design-system commit |
| c4 | Lock screen layout and the masked preview | The app-lock commit (needs the biometric capability, ARCH-02) |
| c5 | Count row, progress line with two disabled buttons, redacted-log block | What is stored and the logging screen commits |
| c6 | Icons `ic_theme`, `ic_haptics`, `ic_privacy`, `ic_hidden`, `ic_mask`, `ic_storage`, `ic_biometric`. XML copies are in `icons/xml/` | One icon commit per screen that uses them |

## 4. Icons

Checked by script on the copies in `icons/`, and the preview sheet viewed:

- 24 x 24, `#000000`, presentation attributes, `path` only, at most two decimals, artwork inside the central
  20 x 20 with stroke. XML `pathData` identical to the SVG, `#FF000000`, no references. No mismatches.
  Not loaded in Android Studio; `checkDrawables` not run.
- All seven are used in the frames (counts: `ic_biometric` 10, `ic_mask` 8, `ic_theme` 5, `ic_privacy` 5,
  `ic_storage` 5, `ic_hidden` 4, `ic_haptics` 4).
- `ic_hidden` (a person with a slash) and `ic_quiet_hours` (a bell with a slash, brief 15) both use a
  diagonal slash. `ic_mask` (a hatched square) is not self-explanatory without its label. Fine in a labelled
  row.
- The frames use `ic_crash_report` (brief 7 owns it) and the lock screen's `ic_lock` (starter set). The pack
  does not hold the first.

## 5. Questions

Brief part 9 (13 questions): the design answers all of them in `HANDOFF.md` section 3. Where each lands:

| Brief Q | Where |
|---|---|
| 1 Haptics | 16-b9 |
| 2 Trackers and people from Settings | Accept: rows open briefs 5 and 7's screens |
| 3 About | 16-b10 |
| 4 Timeout | 16-b4 |
| 5 Hidden people | 16-b3 |
| 6 Desktop lock | 16-b5 |
| 7 Lock-screen mark | 16-b12 |
| 8 Categories | 16-b14 |
| 9 Delete everything | 16-b15 and a3 |
| 10 Privacy wording | 16-b7 and a4 |
| 11 Primary action | None on What is stored (a2) |
| 12 Issue page | A placeholder in the design; the real address is an open ADR 0008 decision |
| 13 Import | 16-b8 |

New questions: 16-b1, 16-b2, 16-b6, 16-b11, 16-b13.

## 6. Invented, not supported by SPEC

- "Turning the lock off unhides everyone after a confirmation" (16-b3).
- The About screen and its licences row (16-b10).
- A haptics switch (16-b9).
- Lock timeout values (16-b4).
- "Send crash reports" as a product setting (16-b2).
- Radio rows for choices (16-b11).

## 7. Not verified

- No frame was rendered. Clipping in the right-to-left and 200% frames is unchecked.
- Arabic is a machine draft.
- The iOS backup wording follows the owner's recorded decision; the Android line depends on C25's device
  check. Neither was checked against platform documentation here.
- Icons not loaded in Android Studio; the preview was viewed as a PNG.

## 8. Owner decisions (2026-11-30)

The owner took every recommendation on 2026-11-30 ("go with your recommendations on the design
decisions"). Outcomes:

- 16-b1: the designer is asked for the Motion frame (a radio group System, Reduced, Full under
  Appearance); if the owner does not want to wait, it is built as a second radio group with the same
  row.
- 16-b2: ADR 0008's model is built: "keep a local log" (on by default), "Report a problem" with the
  preview, and the next-launch offer; no "Send crash reports" switch until a reporting SDK is
  approved. ADR 0008 ("Confirmed for the screens") and the SPEC locked decision.
- 16-b3: a hidden person is left out until unlock; turning the lock off unhides everyone after a
  confirmation, which is to be drawn. SPEC I1.
- 16-b4: lock timeout At once, 1, 5, 15 minutes, default 1. SPEC I1.
- 16-b5: no desktop lock in P1; kept open. SPEC Platforms table.
- 16-b6: per-platform masking wording; the row is hidden on desktop. SPEC I1.
- 16-b7: the where-data-lives lines, true only after the C25 device check. `UNVERIFIED.md` (C25 row).
- 16-b8: no import screen in P1; re-import is covered by a data test. SPEC I3.
- 16-b9: a Haptics switch, default on, hidden on desktop. SPEC H4.
- 16-b10: the About screen with "Open-source licences".
- 16-b11: radio rows for Appearance, reused for Motion. DS 11.
- 16-b12: the lock screen shows the name, not the mark.
- 16-b13: no bundled monospace; the platform monospace. DS 4.1.
- 16-b14: the seven data categories. SPEC I3.
- 16-b15: after "Delete everything" the app returns to the first onboarding screen. SPEC I3.

Still open for the owner:

- 16-b3: whether a hidden person's reminders still fire while the app is locked (they name no
  person, so they can).
- 16-b2: the screen's title (for example "Problems and logs") and copy, approved with the screen.

Design follow-ups (`docs/designs/FOLLOW-UPS.md`): the Motion frame (F1), the crash and log screen
(F2), the lock-off confirmation (F3), exports (F14).

## 9. Texts changed after the hand-off (owner, 2026-12-20)

`HANDOFF.md` stays as delivered. Two of its texts for What is stored were changed when the screen was built:

- The desktop line "Stored only on this computer." is "Stored on this computer. It can be included in your
  computer's backup if you use one." (S958; "can be" owner, 2026-12-21).
- The note of an export that did not finish, "The export didn't finish. Nothing was changed.", is "The export didn't
  finish." (S959): on Android an older export file that was picked can be lost (S943).
