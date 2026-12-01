# Onboarding and people design: review against the brief and the design system

- Date: 2026-11-30.
- Design: brief 7, `docs/designs/briefs/2026-11-29-onboarding-people.md`, answered by `HANDOFF.md` in
  this folder (dated 2026-11-30; "brief 7 of 17").
- Compared against: `DESIGN_SYSTEM.md` revision 3, `SPEC.md` (A1, A3, B10, C3, the crash-reporting rule
  at the top, I1), `standards.md` (UI-*, A11Y-*), the foundation review. The designer's brief said Inter
  and 4dp; DS revision 3 says Atkinson Hyperlegible Next and 2dp. The frames use Atkinson Hyperlegible
  Next. Not deviations.
- Status: report only. No code changed. Every (b) item needs the owner before code follows it (PROC-01,
  UI-13).

Classes: **(a)** code should follow the design; **(b)** owner decides; **(c)** a new component or icon
and its owning commit. "Q" is the hand-off's question (section 3), equal to brief part 9.

## 1. What was delivered

| Brief deliverable | Delivered | Gap |
|---|---|---|
| Onboarding step 1: content, picked, loading, error | `onboarding1-content`, `-picked`, `-loading`, `-error`, light and dark | none |
| Steps 2 and 3, walk-through, first check-in | `onboarding2-content`, `onboarding3-content`, `onboarding3-desktop`, `onboarding-first-checkin`, light and dark | none |
| Logo option | `onboarding1-logo`, light and dark | a labelled placeholder box, no logo drawn (Q5) |
| Person editor: new, editing, saving, failed, last person, delete confirm | `person-new`, `-editing`, `-saving`, `-failed`, `-last`, `-confirm`, light and dark | none |
| People list: one, several, loading, error | `people-one`, `-several`, `-loading`, `-error`, light and dark | none |
| Wording in both forms | `wording-care`, and the two check-in titles | none |
| Larger windows | `onboarding1-picked-light-medium`, `person-editing-light-expanded` (dialog) | no 1440 x 900 frame |
| Right-to-left | `onboarding1-picked-light-rtl`, `person-editing-light-rtl` | brief asked for exactly these two; the people list has none |
| 200% font | none | **Missing.** The acceptance list asks for the primary state of each main screen at 200%, phone size |
| PNG or PDF export | none; HTML only | owed |
| Icon: `ic_crash_report`, SVG, XML, preview | delivered | see section 3 |
| Deviations, questions, spoken labels, motion, taps | `HANDOFF.md` sections 4, 3, 5 | no chart in this brief |

Copied here: `HANDOFF.md`, `icons/svg/ic_crash_report.svg`, `icons/xml/ic_crash_report.xml`,
`icons/preview.png`. Not copied: the zip. The `brand/` folder in the pack is the brief's input (the logo
masters and rules), not a result, so it is not copied.

HTML artboards found: `onboarding-phone-light`, `onboarding-phone-dark`, `onboarding-wide-rtl-light`.
None has a script, an event handler, an image or an iframe. Their only external URL is a Google Fonts
stylesheet. They were not opened in a browser; text and inline styles were read by script. The logo
frame draws no logo, only a text box that reads "Flaremap horizontal lockup · option", so nothing in it
could breach the brand rules. Off-token colours are disabled and state-layer blends (for example
`#A5A29C`). Step rows use `button` elements with `aria-pressed`, which only matters if someone reuses
the HTML.

## 2. Comparison

| Topic | Design | DS / SPEC / standard | Class |
|---|---|---|---|
| Step chrome | Three marks (current is a 24 x 8 `primary` bar, others 8dp `outlineVariant` dots) with "1 of 3" in `labelLarge`; title `headlineLarge`; one line `bodyMedium`; bottom tonal "Skip" and filled "Next" of equal width, 24dp margins | SPEC A3; brief 3.1 | match; b6 |
| Step 1 | Six 56dp rows with `largeIncreased` corners: Eczema, IBS, Migraine, Asthma, Acne, Other; selected `primaryContainer` with `ic_check`; several allowed | SPEC A2, A3 | b1, b7 |
| Step 2 | Per illness, its metric rows without a drag handle: name, type, "Required" switch | SPEC A3, brief 4 metric row | match |
| Step 3 | Time picker header at 8:00 PM, one line about the notification prompt, a "Send crash reports" switch row with `ic_crash_report`, off; button "Start" | SPEC A3; the crash-reporting rule in SPEC | b2, b3, b4 |
| Desktop step 3 | Same without the crash switch, with the same copy "Your phone asks to allow notifications when you tap Start." | SPEC capabilities table: desktop notification behaviour open | b4 |
| First check-in | "Start" opens Today with the sheet open, empty, "How are you?" | SPEC A3 (90 seconds) | match |
| Skip behaviour | Skip step 1: no illness; skip step 3: no reminder, no prompt; "Next" with no selection acts like "Skip" | SPEC A3 "skippable with sensible defaults" | b1, b5 |
| Person editor | `ic_close`, title, name field, seven named accent chips, "Who is this?" segmented tabs "Me" and "Someone I care for", tonal "Delete person" with `ic_delete` when editing, "Save" in a bottom bar disabled while the name is empty | SPEC A1; brief 3.2; UI-10 | match; b8 |
| Delete person | Dialog: "Delete Sam and all their data?", "This removes Sam's illnesses, entries and photos from this device. It can't be undone.", "Cancel" and `error` "Delete" | DS 11 destructive dialog; SPEC A1 | match |
| Last person | "Delete person" disabled; line "Flaremap needs at least one person." | Brief Q8 | b9 |
| People list | `ic_back`, "People", a row per person with avatar, name and flag, tonal "Add person" | SPEC A1 | match; b10 |
| Wording | "How are you?" for me, "How is Sam?" for someone cared for | SPEC A1 (wording only) | match |
| Motion | Step slide in the reading direction, mirrored in right-to-left; cross-fade when reduced; template row fill cross-fades | DS 7, A11Y-06 | match |
| Spoken labels | "Step 1 of 3", "Eczema, selected", "Send crash reports" | A11Y-03 | match; the progress marks and the Skip/Next buttons are not listed, which is fine |
| Taps | Eczema, Next, Next, Start, set a value, Save: six taps, within 90 seconds | SPEC A3 | match |

## 3. Icons (checked)

One new icon, `ic_crash_report`: a rounded square with a pulse line.

Checked by script and by eye: 24 x 24, one `#000000` colour, one `path` with presentation attributes
only (stroke width 2, round caps and joins), no forbidden element, at most two decimals. The XML has
24dp size and viewport, `#FF000000` stroke, literal values only, no `autoMirrored`, `tint`, group or clip
path. **The XML `pathData` equals the SVG `d`; stroke width, cap and join match. No mismatch.** Bounds
were read from `preview.png`, not computed; `checkDrawables` has not been run. It does not mirror.

Meaning: a pulse line in a square reads as activity or a vital-sign monitor more than as a crash. In a
health app that could suggest "health data is sent". See b3.

## 4. Lists

### (a) Code should follow the design

| # | Item |
|---|---|
| a1 | Each step has its own state set: step 1 has loading and error for the templates; "Try again" retries the load |
| a2 | The progress marks announce "Step N of 3"; the current mark is a bar and the others dots, always with the "N of 3" text (SPEC A3 asks for text, not dots alone) |
| a3 | Step change slides in the reading direction and mirrors in right-to-left; cross-fade when motion is reduced |
| a4 | Person editor: "Save" disabled while the name is empty, all input kept after a failed save, "Delete" only when editing |
| a5 | The delete dialog names the person and says what goes; the confirm button uses `error` / `onError` (UI-11) |
| a6 | "Me" is created silently; nothing asks for a name, birth date or account |

### (b) Owner decisions

| # | Item (Q) | Design | Recommendation |
|---|---|---|---|
| b1 | Step 1 (Q1): "Other" is a sixth row and opens a blank illness after onboarding; with no selection "Next" acts as "Skip": no illness, and the first check-in shows the "No illnesses yet" state | As drawn | Accept. Note that without an illness the 90-second first check-in (SPEC A3) cannot happen; the empty state's "Add illness" is the way in. Alternative: keep "Next" disabled until a row is picked or "Skip" is used |
| b2 | Crash reporting (Q4): a switch row on step 3, off by default, phones only, with the line "Off unless you turn it on. No health data." | As drawn | Accept the placement. Fix the copy before code: SPEC says the user chooses Crashlytics, so the line should say who receives the reports and what they hold, and "No health data" needs to be true. Have the owner check what Crashlytics collects, and word the line to match. This is the app's only data leaving the device, so UI-14 brevity yields to accuracy |
| b3 | `ic_crash_report` meaning | A pulse in a square | Ask whether it is the right picture. A bug or `ic_warning` would not suggest health data. If kept, the switch row's text still names it plainly |
| b4 | Reminder (Q2, Q3): one reminder, 8:00 PM; the system permission prompt appears when "Start" is tapped with a reminder set, never earlier. On desktop the copy still says "Your phone asks..." and the SPEC leaves desktop notifications open | As drawn | Accept the timing. Change the desktop copy, and decide desktop notifications first (SPEC capabilities table). Where notifications are not available, step 3 should show a short neutral note or be skipped, as brief part 2 asks. Also reconcile with B10 smart reminders (morning and evening prompts): say that step 3 sets the evening prompt time and the morning one defaults later in Settings |
| b5 | Skip on step 3 sets no reminder and shows no prompt, while SPEC A3 says "skippable with sensible defaults" | No reminder | Accept: a reminder is a permission, so a default would ask without consent. Confirm that "defaults" in SPEC A3 is read that way |
| b6 | Progress marks: a bar for the current step plus dots (deviation 1) | As drawn | Accept; it satisfies SPEC A3 and adds a component for DS 11 |
| b7 | Template rows are 56dp with `largeIncreased` (20dp) corners rather than chips (deviation 2). DS 5.1 gives `largeIncreased` to the quick-log button | New use | Accept the 56dp rows. Use `large` (16) instead, to keep `largeIncreased` for the FAB, unless the owner likes 20 |
| b8 | Person colour (Q6) and shape (Q7): the seven illness accents; no shape (identity shapes undecided, DS 15.2); a person and an illness may share an accent (deviation 5) | As drawn | Accept the accents. Sharing is fine because a name always accompanies the colour (DS 3.6). The shape follows the owner's answer on illness-profiles b1 |
| b9 | Last person (Q8): "Delete person" is disabled with "Flaremap needs at least one person." | Disabled | Accept. SPEC is silent on whether "Me" itself can be deleted while others remain; confirm that it can, because a carer may stop tracking themselves |
| b10 | Managing people (Q9): from the switcher's "Add person" and from Settings | As drawn | Accept. Brief 16 (settings) adds the entry |
| b11 | Logo (Q5): not on the default screens; an optional horizontal lockup above the title | Placeholder only | Accept "no logo on onboarding" (the spec asks for none). If the owner wants it, use the masters from the brand pack, with the brand rules |
| b12 | The first-check-in frame shows Eczema and Migraine chips after only Eczema was picked | Sample data | Treat as a frame error; the real sheet lists the person's illnesses only |

### (c) New components and icons

| # | Item | Proposed owner |
|---|---|---|
| c1 | Onboarding shell: progress marks, step layout with Skip and Next, template row | The onboarding commit (feature A3) |
| c2 | Reminder step: time picker header (reuses the foundation time picker) and the crash-report switch row | The onboarding commit; the crash switch with the crash-reporting feature |
| c3 | Person editor, people list, delete-person dialog, avatar rows | The people commit (feature A1); the avatar with the app-shell commit (foundation c3) |
| c4 | `ic_crash_report` | The icon commit with `ic_product` and the others: add the XML to `composeResources/drawable/`, add the `AppIcons` entry, run `checkDrawables` (UI-04) |

## 5. Questions

The designer answered brief Q1 to Q9 and raised no new question. New from this review:

- **N1.** No 200% frame for onboarding or the people screens.
- **N2.** Frame exports (PNG or PDF) are owed.
- **N3.** The crash-reporting line and its privacy claim (b2).
- **N4.** Desktop notifications and the "Your phone" copy (b4).

Invented, not in SPEC: "Pick one or more. You can change this later.", "Evening works for most people.",
the 8:00 PM default, "Off unless you turn it on. No health data.", "Flaremap needs at least one person.",
and the delete-dialog wording. All need owner approval as copy; the crash line needs fact-checking.

## 6. Not verified

- No frame was rendered; right-to-left layouts are unchecked for clipping or overlap.
- The Arabic is a machine draft.
- `ic_crash_report` was not loaded in Android Studio or Compose; `checkDrawables` was not run.
- Dark frames were checked by token scan only.
- The six-tap walk-through is the designer's count.

## 7. Owner decisions (2026-11-30)

The owner took every recommendation on 2026-11-30 ("go with your recommendations on the design
decisions"). IDs are written `07-bN` in the project documents. Outcomes:

- b1: "Other" is a sixth row; "Next" with nothing picked acts as "Skip"; "Add illness" in the empty
  state is the way in. SPEC A3.
- b2: the placement on step 3 is accepted, but held: with 16-b2 the owner kept ADR 0008, so no
  "Send crash reports" switch appears until a reporting SDK is approved. SPEC locked decisions and
  ADR 0008 ("Confirmed for the screens"). The line's copy waits for that (open below).
- b3: `ic_crash_report` is to be redrawn as a bug or warning picture; the Settings row for crash
  reporting and logs uses it too (design follow-up).
- b4: one reminder at 8:00 PM, the permission asked on "Start"; step 3 sets the evening prompt
  (B10) and the morning one is set later in Settings; the desktop copy loses "Your phone", and
  desktop notifications are not available in P1 (15-b7). SPEC A3, B10 and the Platforms table.
- b5: skipping step 3 sets no reminder; "sensible defaults" never include one. SPEC A3.
- b6: progress marks: a bar for the current step, dots for the others, "1 of 3". DS 11.
- b7: template rows 56dp with `large` (16dp) corners. DS 11.
- b8: a person's colour is one of the seven accents; the shape follows 04-b1; sharing an accent with
  an illness is fine. SPEC A1, DS 5.3.
- b9: the last person cannot be deleted. SPEC A1.
- b10: people are managed from the switcher and from Settings.
- b11: no logo on onboarding.
- b12: the extra Migraine chip is a frame error; the sheet lists the person's illnesses only.

Still open for the owner:

- b2: the crash-reporting line's wording, once a reporting SDK is approved and the owner has checked
  what it collects.
- b9: whether "Me" can be deleted while other people remain (recommended: yes).
- b4: on desktop, whether step 3 shows a short neutral note or is skipped (brief part 2 allows both).
- The invented copy in section 5 needs approval as copy.

Design follow-ups (`docs/designs/FOLLOW-UPS.md`): `ic_crash_report` redraw (I1), the crash and log
screen without a send switch (F2), 200% frames (F13), exports (F14).
