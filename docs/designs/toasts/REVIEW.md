# Toast (snackbar library) design: review

- Date: 2026-11-30.
- Design: brief 17, `docs/designs/briefs/2026-11-30-toasts.md`, answered by `HANDOFF.md` in this folder
  (dated 2026-11-30).
- Compared against: `DESIGN_SYSTEM.md` revision 3 (sections 3.2, 3.3, 6, 11, 12), `SPEC.md`,
  `standards.md` (UI-11, A11Y-01, A11Y-02, A11Y-04, A11Y-06), `UNVERIFIED.md` (CR2) and the foundation
  review with its owner answers. There is no code for this component yet, so "(a)" means "consistent with
  the design system, the code follows".
- Status: report only. Item IDs are `17-bN`; `docs/designs/REVIEWS-13-17.md` repeats them with a
  recommendation.

Classification: **(a)** consistent, the code follows; **(b)** the owner decides; **(c)** a new component,
role or icon and which commit owns it. The frames already use Atkinson Hyperlegible Next, the 2dp grid and
the 6dp step; the brief said Inter and 4dp, so those are expected differences.

## 1. What the design pack holds

Folder `17-toasts/results`: `HANDOFF.md` and 5 HTML sheets in `frames/`. There is no `icons/` folder (the
brief expected none) and a zip (not copied).

| Brief deliverable | Delivered | Missing or partial |
|---|---|---|
| Every kind with and without an action, both themes, over Today with the pill and over a screen without it | Confirmation, info, info with action, warning, warning with action, error, error with action, offline, offline with action, undo-delete, undo-archive, undo-stop; no-pill info with action and error with action | Nothing from part 3.1. Confirmation is drawn only without an action, undo only with one (deviation 4) |
| Special positions | Keyboard (a neutral placeholder block), over a bottom sheet, over a dialog, flare mode, swipe | |
| Queue and stack | Three in a row, merge, stack | |
| Undo sequence | Offer, undone, dismissed | |
| Larger windows | Medium (undo-delete), expanded (error with action), large (confirmation), light | Each size shows one kind only |
| Right-to-left and 200% | Confirmation and undo-delete in Arabic; confirmation, undo-delete and error-action at 200%. Light theme only | Arabic is draft. No dark right-to-left or 200% frame (as in the earlier briefs) |
| Spec sheet | `toast-spec-light`, `toast-spec-dark`: kinds, anatomy, colour, placement, queue, timing and motion, spoken text | |
| Icons | None new | |
| Deviation list, question list, spoken labels | Present (`HANDOFF.md` sections 3 to 5) | Not listed: the new colour roles' effect on DS 3.3 and the contrast test (17-b1) |

HTML check (all 5 sheets read by script, not opened): no `<script>`, no handlers, no images. The only
external URL is the Google Fonts stylesheet. Each toast is a `role="status"` region with `aria-live` set to
`polite`. Atkinson Hyperlegible Mono is for frame captions only. The only non-token colours are the new
green, blue and yellow families (light: `#39691F #DCF0CC #0F2A05 #2C5E9E #D9E6FF #04213F #A67C00 #FFF1BF
#2A2100`; dark: `#A3D684 #1F4A12 #D5F2BF #A6C8FF #11406F #D9E6FF #F2C744 #4F3F00 #FFEBA6`).

Artboards found: `toast-phone-light.html`, `toast-phone-dark.html`, `toast-wide-rtl-200-light.html`,
`toast-spec-light.html`, `toast-spec-dark.html`. The phone sheets are about 450KB each, because they repeat
the Today screen under every toast.

## 2. The design in short

- A card, not a bar: 12dp corners (`medium`), the window width minus 16dp (480dp on larger windows), a 2dp
  border in the kind's colour and a light tint inside. No shadow. Icon 24dp, message `bodyMedium`, an
  optional action (text button, `labelLarge`, 48dp; "Undo" 40dp), a 48dp close button when there is an
  action or the toast stays.
- Six kinds: Confirmation (`ic_check`), Info (`ic_info`), Warning and Error (both `ic_warning`), Offline
  (`ic_offline`), Undo (the action's icon or none).
- Timing: 4 s without an action, 10 s with one; Error and Undo stay. The timer pauses on press, hover, focus
  and screen-reader reading.
- Placement: bottom, 8dp above the pill (system inset + 12 + 64 + 8dp); medium and larger: centred in the
  content area, 24dp from the bottom; 8dp above the keyboard; above the scrim over a sheet or dialog; 8dp
  above "Exit flare mode".
- Queue: one plain toast at a time, three waiting; a plain toast shows above an open action toast; a second
  action toast takes the place and the older returns later.
- The undo offer is State, rendered by a window-level host (the design says a field of the screen's `UiState`; see section 7, 17-b3).

## 3. Comparison

### (a) The design agrees; the code follows it

| # | What | Rule |
|---|---|---|
| a1 | The undo offer is State rendered by the host (the design says a field of the screen's `UiState`; since the offer outlives a screen change (17-b3), its owner is a store above the screens, decided in the toast host's plan), so rotation, resizing and recreation do not lose it. A screen never draws a toast; it sends a message to the host | UI-11, MVI-03 |
| a2 | Every kind has an icon and words, so colour is never the only signal | A11Y-04 |
| a3 | Controls are 48dp, except "Undo" at 40dp: the owner exception, with its test CR2 in `UNVERIFIED.md`. Height is content plus padding with a minimum, never fixed | A11Y-01, UI-15 |
| a4 | Toasts are polite live regions and keep focus where it is; the action and close button are reachable by normal navigation. Spoken text per kind is in `HANDOFF.md` section 5 | A11Y-03 |
| a5 | Reduced motion: cross-fade only (150 ms in, 100 ms out); the swipe follows the finger, then cross-fades | A11Y-06 |
| a6 | No shadow; elevation is tonal, with the border as the separator. DS 6 lists the snackbar as having no shadow | DS 6 |
| a7 | Corners `medium` and the 480dp maximum width on larger windows (answers brief Q4, Q6) | DS 5.1 |
| a8 | Desktop adds hover-pause, keyboard focus, Escape to dismiss and an always-present close button; swipe is touch only; no haptics | SPEC Platforms |
| a9 | Settings' "Export saved" (brief 16) and the foundation's `components-overlays` snackbar show the old form; build them as toasts from this brief | |

### (b) Owner decisions

| # | Item | Design | Recommendation |
|---|---|---|---|
| 17-b1 | **Confirm and record the coloured toast.** The hand-off says that on 2026-11-30, in review, the owner asked for a Material-outlined-card look with a real-colour border and a tint, in green, blue, yellow and red, replacing the single `inverseSurface` container. Nothing in the repository records this, and DS 11 still says `inverseSurface` / `inverseOnSurface`, `inversePrimary` action. The decision must be recorded (as foundation b2 was) before code follows it. What it costs: 18 new colour values (9 per theme: `success`, `info` and `warning`, each with a container and an on-container), none in the contrast test (A11Y-02; `ContrastTest` must gain the rows); green and yellow take over jobs that DS 3.3 and principle 4 give to teal (completion) and clay (caution); the new hues sit close to existing accents (Sea green and Olive, Blue, and light Mustard `#9C7312` against the new warning `#A67C00`); the light warning border is 2.7:1 on `surfaceDim` and 2.9:1 on `surfaceContainerHighest` (3:1 is needed for a boundary); and the tint is only 1.0 to 1.2:1 against `surface` in light, so with no shadow the card edge is the border alone. The designer's own figures (text on tint 12.8 to 14.1:1 light, 7.2 to 8.7:1 dark; borders 3.5 to 6.0:1 on `surface`) re-computed correctly | Coloured card with 3 new families | Prefer the same card shape, with **no new colours**: Confirmation in `primaryContainer` / `onPrimaryContainer` (teal is completion), Warning in `secondaryContainer` (clay is caution), Error in `errorContainer`, and Info, Offline and Undo neutral in `surfaceContainerHighest` with the 2dp `outline` border. The kind still shows in the icon and the words. If the owner wants green, blue and yellow, add them to DS 3.1 and 3.3, add contrast rows, and darken the light warning border to 3:1 on every tier |
| 17-b2 | **Undo and swipe** (brief Q7). A swipe toward either side dismisses any toast, including a persistent undo offer; "the removal stands". An accidental swipe loses the undo | Swipe dismisses | Plain toasts can be swiped. An Undo or Error toast is dismissed only with its close button (and Escape on desktop). UI-11 asks that the offer cannot be lost |
| 17-b3 | **What ends an undo offer** (Q9, Q11). Going to another top-level destination, switching person or the process ending closes the offer and the removal stands. UI-11 says the offer "cannot be lost" | As proposed | Keep it until Undo, dismissal, switching person, or process end. Moving between screens of the same person does not end it. A new undoable action replaces it (the older removal stands) |
| 17-b4 | **Timing** (Q8). 4 s plain, 10 s with an action; the timer pauses on press, hover, focus and screen-reader reading; no timing indicator | 4 s and 10 s | Accept as the starting values. Where the platform has an accessibility timeout setting, use it when it is longer. 4 s is short for two lines at 200% font; let the time grow with the text length |
| 17-b5 | **Close button rule** (hand-off 2.2). On phones a plain toast that hides by itself has none; present on every toast with an action or that stays; always on desktop | As drawn | Accept |
| 17-b6 | **Queue rules** (Q10, section 2.4): at most three waiting; a plain toast shows above an open action toast (two visible at most); a second action toast takes the visible place and the older returns later | As drawn | Accept as a starting set. Revisit when more than one undoable action can happen in a row |
| 17-b7 | **Action colour** (deviation 8): in the kind's text colour, told apart only by `labelLarge` and its place. Neutral kinds use `primary` | Same colour as the message | Accept for now; the CR2 test of the 40dp "Undo" should also check that the action reads as a button. If it does not, give it a tonal container |
| 17-b8 | **Warning and Error share `ic_warning`** (Q1). They differ by colour and words ("Attention" and "Problem" in the spoken text) | Shared icon | Accept. DS 8 names `ic_warning` for errors. No new icon |
| 17-b9 | **Screen readers** (Q15). Polite for every kind, Error included, because the screen keeps its own error state | Polite | Accept |
| 17-b10 | **Placement** (Q12 to Q14): 8dp above the pill; medium and larger centred 24dp from the bottom; above the keyboard; above the scrim over a sheet or dialog; above "Exit flare mode"; never pushing content | As drawn | Accept. Check that a toast above the scrim over a dialog does not take focus from it |
| 17-b11 | **Position at the top** (hand-off question 18) | Bottom | Keep the bottom |
| 17-b12 | **Offline and Undo stay neutral** (hand-off question 17) | Neutral | Accept |

### (c) New components, roles and icons

| # | Component | Proposed owner |
|---|---|---|
| c1 | `Toast` composable (kind, message, optional action, optional close) | A design-system commit with the first screen that needs an undo (the first destructive flow), because DS 11 and CR2 tie the snackbar to it |
| c2 | `ToastHost`: one per window, owns placement, queue and the undo offer's rendering | Same commit, with the navigation shell for the pill offset |
| c3 | New colour roles `success`, `info`, `warning` and their containers | Only if 17-b1 chooses them |
| c4 | Text button and 48dp icon button (the toast uses both) | A design-system commit (foundation c2) |

No new icons. `ic_check`, `ic_info`, `ic_warning`, `ic_offline`, `ic_retry`, `ic_close`, `ic_delete` and
`ic_archive` are all in the starter set.

## 4. Questions

All 16 brief questions are answered in `HANDOFF.md` section 3 and carried above:

| Brief Q | Where |
|---|---|
| 1 Error icon and colour | 17-b8, 17-b1 |
| 2 Undo icon | The action's icon, none for "Treatment stopped": accept |
| 3 Offline | Designed, not wired in P1: accept |
| 4 Corners | a7 |
| 5 "Undo" at 40dp | a3 |
| 6 Maximum width | a7 |
| 7 Swipe | 17-b2 |
| 8 Timing | 17-b4 |
| 9 Persistent kinds | Error and Undo: accept; 17-b3 |
| 10 Queue | 17-b6 |
| 11 Leaving the context | 17-b3 |
| 12 to 14 Placement | 17-b10 |
| 15 Screen readers | 17-b9 |
| 16 Platforms | a8 |

New questions: 17-b1 (the coloured card), 17-b11 (top position), 17-b12 (neutral kinds).

The designer expects the owner's detailed toast requirements later. Decisions likely to change, per the
hand-off: the colour values, the close-button rule, the queue rules, what ends an undo offer and the sample
copy.

## 5. Invented, not supported by SPEC or DS

- The coloured kinds and the three new colour families (17-b1).
- Swipe dismissal and the leaving-the-context rule (17-b2, 17-b3).
- All timings and the queue rules (17-b4, 17-b6); these are marked as proposals in the design.

## 6. Not verified

- No frame was rendered; the card look from the review is unchecked by eye.
- Contrast was re-computed here from the hex values and agrees with the designer's figures (for example
  `primary` on `surfaceContainerHighest` is 4.65:1 light, not 4.7).
- Motion values are paper proposals; nothing was prototyped.
- Arabic is a machine draft. The design's "owner decision" on colour is the designer's statement; it is not
  confirmed anywhere in the repository.

## 7. Owner decisions (2026-11-30)

The owner took every recommendation on 2026-11-30 ("go with your recommendations on the design
decisions"). All are recorded in DS 11 (the toast row, which replaces the snackbar row). Outcomes:

- 17-b1: the same card shape with existing roles and no new colours: Confirmation
  `primaryContainer`, Warning `secondaryContainer`, Error `errorContainer`, and Info, Offline and Undo
  neutral in `surfaceContainerHighest` with the 2dp `outline` border. Component c3 (new colour roles)
  is dropped.
- 17-b2: swipe dismisses plain toasts only; Undo and Error close with the close button (Escape on
  desktop). `standards.md` UI-11.
- 17-b3: an undo offer ends only on Undo, dismissal, a person switch, a newer undoable action or the
  process ending; moving between screens keeps it. `standards.md` UI-11.
- 17-b4: 4 s plain, 10 s with an action, longer with the platform's accessibility timeout and with
  longer text. Owner test DR8.
- 17-b5: the close button on action and persistent toasts on phones, always on desktop.
- 17-b6: the queue rules as a starting set.
- 17-b7: the action in the message colour; CR2 also checks that it reads as a button, and if not it
  gets a tonal container. `UNVERIFIED.md` CR2.
- 17-b8: Warning and Error share `ic_warning`.
- 17-b9: a polite live region for every kind.
- 17-b10: the placement rules; a toast above a dialog's scrim must not take its focus (owner test
  DR8).
- 17-b11: the toast stays at the bottom.
- 17-b12: Offline and Undo stay neutral.

Still open for the owner: the border colour of the Confirmation, Warning and Error kinds (17-b1), which the
recommendation does not set; whatever is chosen gets its contrast rows (A11Y-02).

Still open, architecture (not a product question): which store above the screens owns the cross-screen
undo offer; decided in the toast host's plan with its design check (PROC-03; UI-11).

Queue (17-b6 with 17-b3): an older action toast returns later, but an older undo offer ends and its
removal stands.
The hand-off expects the owner's detailed toast requirements later.

Design follow-ups (`docs/designs/FOLLOW-UPS.md`): the spec sheet redrawn with existing roles (F12).
