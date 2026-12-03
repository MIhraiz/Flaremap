# Flaremap proof slice and debug error banner: hand-off (brief 20)

Date: 2026-12-03. Frames are on the "20 Proof slice" page of the design canvas; as static HTML in
`frames/`; and as PNG in `png/` (one file per frame, plus the two spec sheets). Invented sample
data only. Built on briefs 1 to 19 and on the design-system reference in the brief, including
the accepted desktop density (DS 6.1).

Both designs are developer-only. The proof slice is temporary; the banner exists in debug builds
only. Every banner frame is captioned "Debug build only" outside the artwork.

Where the brief was silent I did not decide behaviour: the frames follow the brief's own
proposals, and every gap is a numbered question in section 3.

## 0. Summary

- **Proof list** and **proof detail** on the phone in all four phases, both themes, plus the list
  refreshing.
- **Two panes** on tablet landscape (Default density) and desktop (Compact density), both themes:
  the eight list and detail combinations the brief names.
- **Detail pane motion** as stills: opening and closing in both directions, and reduced motion.
- **Debug error banner**: collapsed, with its record open (sheet on the phone, dialog on the
  desktop), and with a count.
- Right-to-left and 200% text frames, and a spec sheet with the interaction notes, in both themes.
- 85 frames. No new icon, colour, type style or component. Two values the reference does not
  give are listed as deviations 8 and 9.

## 1. Frames

Names: `<screen>-<state>-<theme>-<phone|tablet|desktop>[-rtl|-200]`. On two panes a frame is named
for the pane whose state it shows; the other pane is in content or shows the placeholder.

| Sheet (`frames/<name>.html`) | Frames (`png/<frame>.png`) |
|---|---|
| `proof-phone-light`, `-dark` | `proof-list-loading`, `-content`, `-empty`, `-error`, `-refreshing`; `proof-detail-loading`, `-content`, `-empty`, `-error`; each `-<theme>-phone` |
| `proof-panes-tablet-light`, `-dark` | `proof-detail-content`, `-placeholder`, `-loading`, `-empty`, `-error`; `proof-list-loading`, `-empty`, `-error`; each `-<theme>-tablet` (1024 x 768) |
| `proof-panes-desktop-light`, `-dark` | The same eight, `-<theme>-desktop` (1280 x 800). `proof-detail-content` shows a hovered row and the Back tooltip; `proof-detail-placeholder` shows keyboard focus on the first row |
| `proof-motion-light` | `proof-detail-opening-closed`, `-opening-mid`, `-opening-open`, `proof-detail-closing-open`, `-closing-mid`, `-closing-closed`, each `-light-desktop` and `-light-desktop-rtl`; `proof-detail-reduced-closed`, `-reduced-mid`, `-reduced-open`, `-light-desktop` |
| `proof-banner-light`, `-dark` | `proof-banner-collapsed-<theme>-phone`, `-details-<theme>-phone`, `-collapsed-<theme>-desktop`, `-details-<theme>-desktop`. Light only: `proof-banner-count-light-phone`, `proof-banner-count-details-light-desktop` |
| `proof-rtl-light` | `proof-list-content-light-phone-rtl`, `proof-detail-content-light-phone-rtl`, `proof-banner-collapsed-light-phone-rtl`, `proof-detail-content-light-desktop-rtl`, `proof-banner-collapsed-light-desktop-rtl`, `proof-banner-details-light-desktop-rtl` |
| `proof-200-light` | `proof-list-content-light-phone-200`, `proof-detail-content-light-phone-200`, `proof-banner-details-light-phone-200`, `proof-detail-content-light-desktop-200` |
| `proof-spec-light`, `-dark` | Sizes and tokens at Default and Compact, and the interaction notes |

## 2. Spec

Default is touch (phone, tablet). Compact is pointer (desktop). Sizes in dp, type in sp as
size / line.

### 2.1 Proof list

| Part | Tokens and style | Default | Compact |
|---|---|---|---|
| Top bar | Title "Sample items" in `headlineSmall`, `onSurface`; side padding is the screen margin. No back action | 64 high; 24 / 28 | 48 high; 20 / 24 |
| "Debug" label | The chip's shape, `surfaceContainerHigh`, `labelMedium`. Not a control | 32 high | 28 high |
| Row | A button; the whole row is the target. Rows are 4 (2) apart | 64 minimum; padding 16; gap 16 | 52 minimum; padding 12; gap 12 |
| Leading circle | `surfaceContainerHigh`; the first letter in `titleMedium`, `onSurfaceVariant` | 40 | 32 |
| Name, line | `titleMedium` `onSurface`; `bodyMedium` `onSurfaceVariant` | 16 / 24; 14 / 20 | 14 / 20; 13 / 18 |
| Trailing icon | `ic_forward`, `onSurfaceVariant`; mirrors | 24 | 20 |
| Selected row (two panes) | A `primaryContainer` pill behind the whole row; text and icon `onPrimaryContainer` | Corner 32 | Corner 26 |
| States | Layer 8% hover, 10% focus, 10% pressed; focus ring 2dp `onSurface`, 2dp out | | |
| Loading | Progress indicator, 48, `primary`, centred in the pane | | |
| Empty | Picture 96, "No items" in `titleMedium`, tonal "Reload" | Button 48 | Button 36 |
| Error | `ic_warning` in `onSurfaceVariant`, "Could not load" in `titleMedium`, tonal "Try again" with `ic_retry` | Icon 48; button 48 | Icon 40; button 36 |
| Refreshing | The updating pill under the top bar: `surfaceContainerHighest`, indicator 20, "Updating" in `labelMedium`. The rows stay | 32 high | 32 high |

### 2.2 Proof detail

| Part | Tokens and style | Default | Compact |
|---|---|---|---|
| Top bar | `ic_back` icon button, then the item's name in `headlineSmall` | 64 high; button 48 | 48 high; button 36, target 40 |
| Card | `surfaceContainer`, `extraLarge` corners, no shadow | Padding 16 | Padding 12 |
| Name, text | `headlineSmall`; `bodyLarge`; `onSurface` | 24 / 28; 16 / 24; gap 8 | 20 / 24; 14 / 20; gap 6 |
| Loading, empty, error | Under the top bar, so Back stays reachable. Empty is "No text yet" with tonal "Back" | | |

### 2.3 Two panes

| Part | Rule | Default | Compact |
|---|---|---|---|
| When | Expanded and larger (840dp and up). Below that, one pane and a push | | |
| List pane | Fixed width on the leading side; the detail takes the rest | 320 | 280 |
| Screen margin, pane gap | No divider and no pane container | 32; 16 | 24; 12 |
| Placeholder | Picture 96 and "Pick an item" in `titleMedium`, `onSurfaceVariant`; no action, no top bar | | |
| Back | `ic_back` in the detail's top bar closes the detail; Escape does the same on desktop | | |

Each pane has its own phase: the list can be in error while the detail shows its placeholder.

### 2.4 Debug error banner

| Part | Tokens and style | Default | Compact |
|---|---|---|---|
| Container | `errorContainer` / `onErrorContainer`, `large` corners, no shadow | Padding 16 | Padding 12 |
| Place | Top of the window, 8 under the top inset, over the top bar and content. It never pushes content. Above scrims, sheets, dialogs and toasts | | |
| Width | Compact windows: the window less the screen margin. Wider: centred, 560 at most | | |
| Icon, title | `ic_warning` in `onErrorContainer`; "Something crashed" or "2 crashes" in `titleMedium` | 24; 16 / 24 | 20; 14 / 20 |
| Detail line | The exception name and reason in `bodyMedium`; always left to right | 14 / 20 | 13 / 18 |
| "Debug" label | The chip's shape on `surface` / `onSurface`; not a control | 32 high | 28 high |
| "Details" | Tonal button as on a card: `surface` container, `onSurface` label | 48 | 36, target 40 |
| Dismiss | `ic_close` icon button in `onErrorContainer` | 48 | 36, target 40 |
| Layout | Compact windows: icon, text and Dismiss; then the Debug label and "Details". Wider: one row | | |

### 2.5 Crash record

| Part | Tokens and style | Default | Compact |
|---|---|---|---|
| Sheet (compact windows) | `surfaceContainerLow`, `extraLargeIncreased` top corners, handle 36 x 4 in `outlineVariant` | Padding 16 | Not drawn |
| Dialog (wider windows) | `surfaceContainerLow`, `extraLargeIncreased` corners, no shadow, over the scrim | Not drawn | 480 wide; padding 16 |
| Title, time | "Crash record" in `titleLarge`; the time in `bodyMedium`, `onSurfaceVariant` | | |
| Type, message | `titleMedium`; `bodyMedium`; `onSurface`; always left to right | | |
| Trace | Platform monospace, 12 / 16, in a `surfaceContainerHigh` block with `small` corners and 12 padding. At most about half the window height. Scrolls both ways | | 6dp scroll bar |
| "Copy" | Text button in `primary`, at the sheet and dialog action height, no icon | 56 | 40 |
| Close | Dialog only: `ic_close` icon button in the title row | | 36, target 40 |
| Several crashes | Title "Crash records"; newest first; the newest is open, the rest show time, type and message | | |

## 3. Questions and proposals

### The brief's questions (part 9)

1. **Shell or bare.** Drawn bare, as proposed.
2. **Title and names.** Title "Sample items" as proposed. Names changed: see question 15.
3. **Empty-state actions.** "Reload" and "Back", as proposed.
4. **No item open.** The placeholder, as proposed.
5. **Back on two panes.** As proposed.
6. **Selected row.** A `primaryContainer` pill behind the whole row, as proposed.
7. **Detail loading.** The whole pane under the top bar. The top bar stays, because on a phone it
   holds the only Back action; the name is already known from the row.
8. **Banner placement.** As proposed, including above the scrim. I agree with above: a crash while
   a sheet is open is exactly when it could be missed, and the banner is also where Dismiss is.
9. **Details and Copy.** As proposed, plus a Close button on the dialog (question 17).
10. **Several crashes.** As proposed. The record's title becomes "Crash records".
11. **Dismiss.** As proposed.
12. **"Debug" label.** Drawn on both. On the list's top bar it earns its place. On the banner it
    is close to noise: an exception name already says this is not a product message.
13. **Focus and announcements.** As proposed.
14. **Compact in a narrow window.** Only 1280 x 800 is drawn. Enough for this round.

### New questions

15. **Leading letter.** With "Sample item A" to "E" every circle would show "S". I used invented
    names with different first letters: Amber, Birch, Cedar, Dune, Ember, each followed by
    "sample". If the original names stay, should the circle show something else?
16. **Leading circle at Compact.** DS 6.1 gives no value. Drawn at 32.
17. **Closing the record dialog.** The brief gives it one action, "Copy". With a pointer a dialog
    needs a visible way out, so I drew an `ic_close` button in its title row. Keep, or a "Close"
    text button beside "Copy", or neither?
18. **The record on a wide window at Default density** (a tablet). Not drawn. DS 11 makes a
    dialog 312 wide and DS 6.1 makes it 480 at Compact; at 312 the trace would be very narrow.
    Which width?
19. **Copy feedback.** None is drawn: a toast is out of scope here. What confirms the copy?
20. **Pane separation.** Gap only, no divider and no container for the detail pane. Agreed?
21. **Detail card width.** At 1280 the detail pane is 936 wide and the sample text is one line.
    Should the card or its text have a maximum width?
22. **Push on one pane.** DS 7 gives the motion for the wide detail pane only. Proposed: the same
    enter from the end edge when the detail pushes full width; cross-fade with reduced motion.
23. **Keyboard.** Proposed: the banner's controls come first in the tab order; the rows are one
    tab stop with Up and Down inside; while the record is open, focus stays inside it and the
    banner above the scrim is skipped; the trace is a tab stop so it can be scrolled.
24. **Scroll bar.** The reference has no scroll bar style. Drawn as a 6dp `outline` thumb.
25. **Trace block.** `surfaceContainerHigh` is not in the brief's token list for these screens.
    It is one step above the sheet's `surfaceContainerLow`. Agreed?
26. **Banner offset.** 8dp under the top inset. The brief gives no value.
27. **Tablet portrait.** Part 4 lists the 720 x 1024 Medium window; the deliverables do not. Not
    drawn: it is the phone layout with a 24 margin. Wanted?

## 4. Deviations

| # | Where | This design | Reason |
|---|---|---|---|
| 1 | Sample names | Amber, Birch, Cedar, Dune and Ember "sample" | Question 15 |
| 2 | Selected and hovered row shape | Corner 32 at Default, 26 at Compact: half the row's minimum height, not `full` | Identical at normal text size. At 200% a `full` corner turns a tall row into an oval |
| 3 | "Debug" label | The chip's shape and size, but not interactive | The reference has no label chip |
| 4 | Banner on compact windows | The Debug label sits in the action row, beside "Details" | Title, label and Dismiss do not fit one line at 360 |
| 5 | Record dialog | An `ic_close` button in the title row | Question 17 |
| 6 | Trace block | `surfaceContainerHigh`, `small` corners, 12 padding | Question 25 |
| 7 | Scroll bar | A 6dp `outline` thumb in the dialog's trace | Question 24 |
| 8 | Leading circle at Compact | 32 | Question 16 |
| 9 | Banner offset | 8 under the top inset | Question 26 |
| 10 | Detail loading, empty, error | The top bar stays | Question 7 |
| 11 | Extra frame | `proof-list-refreshing` | The brief describes the refresh but lists no frame for it |
| 12 | Updating pill | 32 high, 20 indicator | DS 11 calls it a small pill and gives no size |
| 13 | Second crash in the count frame | "IllegalArgumentException: sample input" | Invented, so the two entries differ |
| 14 | Empty-state picture at Compact | 96, unchanged | DS 6.1 gives no Compact value |
| 15 | Motion still names | `proof-detail-opening-mid` and the like | The state has two words; the pattern is otherwise kept |

At Compact, buttons, icon buttons and the "Details" button are drawn 36 high and need a 40 target.
The padding is invisible, so the frames cannot show it.

## 5. Spoken labels

| Control or region | Spoken |
|---|---|
| `ic_back` in the detail's top bar | "Back" |
| `ic_close` on the banner | "Dismiss" |
| `ic_close` on the record dialog | "Close" |
| A row | The name, then the line: "Amber sample, A short line of sample text, button". On two panes the open row adds "selected" |
| Progress indicator | "Loading" |
| Updating pill | "Updating" (a status) |
| Banner | A polite live region: "Something crashed. IllegalStateException: sample failure". With a count: "2 crashes" |
| Trace | A region named "Stack trace" |
| `ic_forward`, `ic_warning`, the leading letter, the pictures | Not read: decoration beside text that says the same |
| "Debug" label | Read as text, "Debug" |

## 6. Interaction notes

### Motion

| Moment | Motion | Reduced motion |
|---|---|---|
| Detail pane opens (two panes) | Enters from the end edge on the default spatial spring while fading in; the list stays put | Cross-fades in place |
| Detail pane closes | The reverse | Cross-fades in place |
| Right to left | The end edge is the left edge | The same cross-fade |
| Detail on one pane | The same, full width (question 22) | Cross-fade |
| Loading | Shown after a short delay, then kept long enough not to flicker; the Expressive loading indicator | A still `primary` circle, opacity 35% to full and back, 900 ms each way |
| Row selection | The state layer changes; the `primaryContainer` tint cross-fades | The same |
| Banner | Enters from the top edge on the default spatial spring while fading in; leaves by fading out | Cross-fade only |
| Record sheet | Rises from the bottom edge on the default spatial spring; the scrim fades in, about 200 ms | Sheet and scrim fade, about 200 ms |
| Record dialog | Fades in with the scrim, about 200 ms | The same |

### Walk-through

| Action | Touch or pointer | Keyboard (desktop) |
|---|---|---|
| Open | Tap or click a row | Up and Down move through the rows; Enter opens the focused row |
| Back | `ic_back`; the system Back on a phone | Escape closes the detail on two panes |
| Retry | "Try again" | Tab to it, then Enter or Space |
| Dismiss | `ic_close` on the banner. It hides the banner and keeps the record | Tab to Dismiss, then Enter; Escape while the banner has focus |
| Details | "Details" opens the record | Enter opens it and moves focus into it; Escape closes it and returns focus to "Details" |
| Copy | "Copy" copies the time, type, message and trace as text | Tab to "Copy", then Enter |

### Tab order

| Where | Order |
|---|---|
| Banner, when shown | "Details", then Dismiss, before everything else in the window |
| List, one pane | The rows, top to bottom; then the state's action when there is one |
| Detail, one pane | Back; then the state's action when there is one |
| Two panes | The list's rows; the detail's Back; the detail's state action |
| Record open | Dialog: Close, the trace, "Copy". Sheet: the trace, "Copy" |

## 7. Acceptance, checked against the brief

| Criterion | Status |
|---|---|
| Every colour, type style, corner, spacing and size is a token or a listed deviation | Yes, with deviations 2, 6, 7, 8, 9, 12 |
| Every icon is from the reference; none new | Yes: `ic_back`, `ic_forward`, `ic_warning`, `ic_retry`, `ic_close` |
| Every state in part 3 has a frame in both themes | Yes. The count form and the storyboard are light only, as the brief asks ("once", "light") |
| Default frames use phone values, desktop frames Compact values, 40 x 40 minimum target | Sizes yes. The 40 target on 36-high controls is a note, not visible |
| Right-to-left and 200% frames show nothing clipped, overlapped or misordered | Yes in the frames I inspected (section 8). At 200% the exception name breaks inside the word |
| Banner frames labelled "debug build only" outside the artwork | Yes, in each caption and in the sheet's subtitle |
| Nothing from part 8 appears | Yes: no toast, no developer settings, no "still running" dialog |

## 8. Verified and not verified

- Every frame was rendered to PNG in headless Chrome with the web fonts loaded.
- Looked at: the nine phone frames in light; the banner on the phone (collapsed, details, count in
  light; details in dark); the desktop two panes with the detail open (light) and with the
  placeholder (dark); the tablet two panes with the detail open (light); the desktop banner with
  its dialog (light) and with a count; one motion still (opening, mid); the right-to-left phone
  list, phone banner and desktop dialog; all four 200% frames; the whole light spec sheet.
- Rendered but not each inspected: the other frames, which come from the same code with a
  different theme or state.
- The canvas itself was published without being opened.
- The Arabic is a machine draft, marked "draft translation" in each caption.
- The motion is described and drawn as stills; nothing was animated or prototyped.
- No real class of the app is named in the trace as far as I can tell: every line uses an
  invented `example.` package. I have not seen the app's code, so I cannot rule out a clash.
