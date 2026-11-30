# Flaremap toasts: hand-off (brief 17 of 18)

Date: 2026-11-30. Frames are on the "17 Toasts" page of the design canvas and, as static HTML, in
`frames/`. Sample copy only. Built on briefs 1 to 16.

This is the starting set. The owner's detailed toast requirements come later, so every decision
below that the brief did not fix is a **proposal**, marked with its question number. Nothing here
should be treated as settled except the owner's decisions: from the brief, no shadow, the 40dp
"Undo" target and one line of plain text; and from the review on 2026-11-30:

- **The look.** A card like a Material outlined card: 12dp corners, the full width of the phone
  minus the margins, a filled 2dp border in the kind's real colour, and a light tint of that
  colour inside (red border, light pink-red inside). Two earlier drafts were rejected: a dark
  full-width bar ("these are snackbars"), and a coloured pill that hugged its content.
- **The kind has a colour.** Green for success, blue for info, yellow for warning, red for error.
  This replaces the brief's single `inverseSurface` container.

## 0. Summary

- One toast component with six kinds (Confirmation, Info, Warning, Error, Offline, Undo), a slot
  for one action and a slot for the close button, and one host that places and queues it.
- Drawn: every kind with and without its action in both themes, the special positions, the queue
  and stack rules, the undo sequence, larger windows, right-to-left, 200% font, and a spec sheet in
  both themes.
- No new icons. No `icons/` folder in these results.
- This supersedes the "Snackbar with undo" item on the foundation component sheet. Earlier frames
  that still show the old snackbar are listed in section 4.

## 1. Frames

| Sheet (`frames/<name>.html`) | Frames on it |
|---|---|
| `toast-phone-light`, `-dark` | Kinds over Today: `toast-confirmation`, `-info`, `-info-action`, `-warning`, `-warning-action`, `-error`, `-error-action`, `-offline`, `-offline-action`, `-undo-delete`, `-undo-archive`, `-undo-stop`. Positions: `toast-nopill-info-action`, `-nopill-error-action`, `-keyboard`, `-over-sheet`, `-over-dialog`, `-flare`, `-swipe`. Queue: `toast-queue-1`, `-2`, `-3`, `-merge`, `-stack`. Undo: `toast-undo-offer`, `-undone`, `-dismissed` |
| `toast-wide-rtl-200-light` | `toast-undo-delete-light-medium`, `toast-error-action-light-expanded`, `toast-confirmation-light-large`, `toast-confirmation-light-rtl`, `toast-undo-delete-light-rtl`, `toast-confirmation-light-200`, `toast-undo-delete-light-200`, `toast-error-action-light-200` |
| `toast-spec-light`, `toast-spec-dark` | Kinds, anatomy, placement, timing and motion, queueing, spoken text |

## 2. Component spec

### 2.1 Anatomy

| Part | Spec |
|---|---|
| Container | Corners `medium` (12dp) [Q4]. A 2dp border in the kind's colour, a light tint of it inside (2.2a). No shadow |
| Padding | Measured from the outer edge, border included: 4dp top and bottom; 16dp at the start; at the end 4dp when a control is there, 16dp when not |
| Height | Content plus padding, never fixed. Minimum 48dp; 56dp when the close button is present |
| Kind icon | 24dp, the border colour, 12dp before the text |
| Message | `bodyMedium`, the kind's text colour, one short line; wraps when longer |
| Action | Text button, `labelLarge`, 12dp side padding, 48dp high, in the kind's text colour (`primary` on the neutral kinds). "Retry" carries `ic_retry` at 18dp |
| "Undo" action | 40dp high: the owner's exception (2026-11-30), to be tested [Q5] |
| Close | 48 x 48dp, `ic_close` in the kind's text colour, spoken "Dismiss" |
| Width | Compact: the window minus 16dp each side. Medium and larger: 480dp [Q6] |

Order, start to end: icon, message, action, close. In right-to-left it reverses; no icon mirrors.

### 2.2 Kinds

| Kind | Icon | Sample copy | Action | Stays? |
|---|---|---|---|---|
| Confirmation | `ic_check` | "Saved", "Restored" | none | 4 s |
| Info | `ic_info` | "Range changed"; "Reminder set" | optional ("Change") | 4 s; 10 s with an action |
| Warning | `ic_warning` | "Low storage" | optional ("Review") | 4 s; 10 s with an action |
| Error | `ic_warning` [Q1] | "Couldn't save" | "Retry" | Until dismissed [Q9] |
| Offline | `ic_offline` | "No connection" | "Retry" | 4 s; 10 s with an action |
| Undo | `ic_delete`, `ic_archive` or none [Q2] | "Entry deleted", "Illness archived", "Treatment stopped" | "Undo" | Until acted on, dismissed or the context is left |

### 2.2a Colour

Owner decision, 2026-11-30: the border is the real colour and the inside is a light tint of it.
The icon and the words still carry the kind, so it never depends on colour alone. The `success`,
`info` and `warning` families are **new roles** the design system does not have yet; the hex
values are my proposal and need adding to the foundation tokens. Error and the neutral kinds use
existing roles.

Light theme:

| Kind | Border and icon | Inside | Text, action, close | Text on inside | Border on `surface` |
|---|---|---|---|---|---|
| Confirmation | `success` `#39691F` | `successContainer` `#DCF0CC` | `onSuccessContainer` `#0F2A05` | 12.8:1 | 6.0:1 |
| Info | `info` `#2C5E9E` | `infoContainer` `#D9E6FF` | `onInfoContainer` `#04213F` | 12.9:1 | 6.0:1 |
| Warning | `warning` `#A67C00` | `warningContainer` `#FFF1BF` | `onWarningContainer` `#2A2100` | 14.1:1 | 3.5:1 |
| Error | `error` `#BA1A1A` | `errorContainer` `#FFDAD6` | `onErrorContainer` `#410002` | 13.3:1 | 5.9:1 |
| Offline, Undo | `outline` `#7B7769` | `surfaceContainerHighest` `#E4DFD6` | `onSurface` `#1D1B16`; action `primary` | 13.0:1 | 4.1:1 |

Dark theme:

| Kind | Border and icon | Inside | Text, action, close | Text on inside | Border on `surface` |
|---|---|---|---|---|---|
| Confirmation | `#A3D684` | `#1F4A12` | `#D5F2BF` | 8.4:1 | 11.1:1 |
| Info | `#A6C8FF` | `#11406F` | `#D9E6FF` | 8.4:1 | 10.9:1 |
| Warning | `#F2C744` | `#4F3F00` | `#FFEBA6` | 8.7:1 | 11.5:1 |
| Error | `#FFB4AB` | `#93000A` | `#FFDAD6` | 7.2:1 | 10.9:1 |
| Offline, Undo | `#969082` | `#34322C` | `#E9E3D7`; action `primary` | 10.0:1 | 5.8:1 |

- The light-theme warning border is a dark gold, not a bright yellow: bright yellow on the cream
  surface is about 1.5:1 and the border would disappear. The inside is the light yellow.
- Dark theme follows the existing `error` pattern: a light border, a deep tint inside, light text.
- Offline and Undo stay neutral: neither is a success, a warning or a failure.
- Green is kept yellower than the teal `primary` (`#2C6B66`) so the two do not read as one colour.
- `primary` on `surfaceContainerHighest` (the neutral action) is 4.7:1 light, 7.4:1 dark.

The close button is on every toast that has an action and on every toast that stays; a plain
toast that hides on its own has none on phones. On desktop every toast has it.

### 2.3 Host: placement

| Where | Position |
|---|---|
| Compact, with the pill | Bottom edge at system inset + 12 + 64 (the pill) + 8dp gap [Q12]; 16dp from each side; above the pill and the quick-log button |
| Compact, no pill | System inset + 16dp [Q14] |
| Keyboard open | 8dp above the keyboard [Q14] |
| Over a bottom sheet | Above the scrim, inside the sheet, 8dp above the sheet's button row (or inset + 16dp when it has none) [Q14] |
| Over a dialog | Above the scrim, at the window bottom, inset + 16dp; the dialog keeps focus [Q14] |
| Flare mode | 8dp above the "Exit flare mode" button [Q14] |
| Medium, expanded, large | Centred in the content area beside the rail, 24dp from the bottom [Q13] |

The toast floats above content and never pushes it.

### 2.4 Host: queue

| Case | Rule [Q10] |
|---|---|
| Several plain messages | One visible at a time; the rest wait in order, three at most |
| Same kind and text again | No second toast. If it is showing, its timer restarts; if it is waiting, the new one is left out |
| A plain message while an action toast is open | It shows above the action toast for its 4 s (two visible at most); the action toast stays |
| A second action toast while one is open | The newer takes the visible place; the older returns when the newer is resolved |

### 2.5 Timing and motion

| | Value | Reduced motion |
|---|---|---|
| Auto-hide, no action | 4,000 ms [Q8] | same |
| Auto-hide, with an action | 10,000 ms [Q8] | same |
| Timer pauses | While pressed, hovered, focused, or read by a screen reader [Q8] | same |
| Timing indicator | None [Q8] | none |
| Enter | Slide up 16dp and fade in, 300 ms, Expressive spatial (default) | Cross-fade, 150 ms |
| Exit | Slide down 16dp and fade out, 200 ms, Expressive spatial (fast) | Cross-fade, 100 ms |
| Swipe | Follows the finger; past 40% of the width, or a fling, it leaves; otherwise it springs back | Follows the finger, then cross-fade 100 ms |
| Next in queue | The old one exits, a 100 ms pause, the next enters | Cross-fade, 150 ms |

### 2.6 Suggested shape for the code

One `Toast` composable (kind, message, optional action, optional close) and one `ToastHost` per
window that owns placement and the queue. A screen never draws a toast; it sends a message to the
host. The undo offer is a field of the screen's `UiState`, and the host renders it from there, so
rotation, resizing and recreation do not lose it.

## 3. Questions and proposals (brief part 9)

All sixteen are open. These are the answers the frames use.

1. **Error icon and colour.** Answered in part by the owner: the Error toast is red (an `error`
   border, `errorContainer` inside). It reuses `ic_warning`, which DS 8 already names as the error-state icon. Warning
   and Error now differ by colour and words but share the icon; a new `ic_error` is the
   alternative if they must also differ by icon.
2. **Undo icon.** The icon of the action that was taken (`ic_delete`, `ic_archive`); none when the
   action has no icon ("Treatment stopped").
3. **Offline.** Designed, not wired in P1.
4. **Corners.** `medium`, 12dp, as the brief proposed and as the owner asked for in review ("like
   Material cards", not a pill).
5. **"Undo" at 40dp.** Drawn at 40dp. The toast with a close button is already 56dp high, so
   moving "Undo" to 48dp later changes no layout.
6. **Width.** Full width minus the margins on compact; 480dp on larger windows.
7. **Swipe.** Toward either side. A toast that stays can be swiped too; for an undo offer that
   means the removal stands.
8. **Timing.** 4 s without an action, 10 s with one; the timer pauses on press, hover, focus and
   screen-reader reading; no timing indicator.
9. **What stays.** Error and Undo. The undo offer is kept until it is acted on, dismissed, or its
   context is left.
10. **Queue.** Section 2.4.
11. **Leaving the context.** Proposed: going to another top-level destination, switching person,
    or the app process ending closes the offer and the removal stands. Opening a sheet or dialog
    on the same screen, rotating, resizing, or a short trip to another app does not.
12. **Gap above the pill.** 8dp.
13. **Larger windows.** Centred in the content area, 24dp from the bottom.
14. **Special positions.** Section 2.3.
15. **Screen readers.** A polite live region for every kind, Error included, because the screen
    keeps its own error state. Wording in section 5.
16. **Platforms.** The same everywhere. Desktop adds hover-pause, keyboard focus, Escape to
    dismiss and an always-present close button; swipe is touch only; no haptics.

17. **New, from the colour decision.** The exact green, blue and yellow, their tints and their
    role names; the border width (2dp is drawn); whether Offline and Undo stay neutral; the
    dark-theme tints.
18. **New, from the toast decision.** Position stays at the bottom, above the navigation pill, as
    the brief says. Whether a toast should instead appear at the top is open.

Decisions a later requirement is most likely to change: the colour values (2.2a), the
close-button rule (2.2), the queue rules (2.4), what ends an undo offer (11), and the sample copy.

## 4. Deviations and follow-ups

| # | Where | This design | Reason |
|---|---|---|---|
| 1 | "Undo" target | 40dp | Owner exception, 2026-11-30, to be tested [Q5] |
| 2 | Action colour, neutral kinds | `primary` on `surfaceContainerHighest`: 4.7:1 light, 7.4:1 dark | The brief said `inversePrimary` on `inverseSurface`; the neutral toast is no longer inverse |
| 3 | Container | A coloured 2dp border with a tinted inside, by kind | Owner, 2026-11-30. Brief part 3.2 and part 7 said `inverseSurface` with no border |
| 3a | New colour roles | `success`, `info`, `warning` with their container and on-container roles | The design system has none; section 2.2a |
| 3b | Light Warning border | Dark gold `#A67C00`, not bright yellow | A bright yellow border is about 1.5:1 on the light surface |
| 4 | Confirmation, Undo | Confirmation is drawn only without an action, Undo only with one | That is what the kinds are |
| 5 | Keyboard | A neutral placeholder block | No fake system chrome |
| 6 | Right-to-left, 200% | Light theme only | As in the earlier briefs |
| 7 | Minimum height | 56dp when the close button is present | 48dp control plus 4dp padding each side |
| 8 | Action colour, coloured kinds | The same colour as the message | One rule for every kind; the button is told apart by `labelLarge` and its place |

Follow-ups in earlier briefs, not changed in this run:

- Foundation `components-overlays` still shows the old "Snackbar with undo" (no icon, no close).
- Settings frame `stored-done` shows "Export saved" with "Open" as the old snackbar. Under this
  brief it is an Info toast with an action; the `toast-nopill-info-action` frame shows it.

## 5. Spoken labels

| Kind | Announcement (polite; focus does not move) |
|---|---|
| Confirmation | "Saved" |
| Info | "Range changed"; with an action, "Reminder set. Change, button" |
| Warning | "Attention. Low storage"; with an action, "… Review, button" |
| Error | "Problem. Couldn't save. Retry, button" |
| Offline | "Offline. No connection. Retry, button" |
| Undo | "Entry deleted. Undo, button" |
| Controls | "Undo", "Retry", "Dismiss" |

The action and the close button are reachable by normal screen-reader navigation for as long as
the toast is visible.

## 6. Not verified

- The artboards were published without being opened or rendered, so the layouts are unchecked by
  eye. That includes the card look from the review.
- The contrast figures are computed from the hex values. The new green, blue and yellow and
  their tints were chosen by contrast and hue arithmetic, not judged on a screen.
- Motion values are proposals on paper; none was prototyped.
- The Arabic in the two right-to-left frames is a machine draft.
