# Flaremap proof slice on the desktop: hand-off (brief 21)

Date: 2026-12-03. Frames are on the "21 Proof slice desktop" page of the design canvas; as static
HTML in `frames/`; and as PNG in `png/` (one file per frame, plus the two spec sheets). Invented
sample data only. Built on briefs 17, 19 and 20 and on the design-system reference in the brief.

Both designs are developer-only. Every banner frame is captioned "Debug build only" outside the
artwork. The owner's twelve decisions from the step 20 review (brief part 2) are applied in every
frame. Where the brief is silent I did not decide behaviour: each gap is a numbered question in
section 4, with the proposal the frames use.

## 0. Summary

- The proof slice and the debug banner at **Compact density**: two panes at 1280 x 800 in both
  themes, 1440 x 900, and the narrow windows step 20 did not draw (800 x 700 and 480 x 700, one
  pane).
- **Final wording for the six failures**, each drawn at least once, on the desktop and (E1 to E4)
  on the phone.
- Motion as stills: the detail pane in both directions, the push on one pane, and the
  reduced-motion form of each.
- The banner collapsed, with the record dialog (480 wide), with two crashes, and the "Copied"
  moment; the record as a sheet at 480 x 700.
- Right-to-left, 200% text, and a spec sheet with the failure table, in both themes.
- 81 frames. No new icon, colour or type style. No "Debug" label anywhere.

## 1. Frames

Names: `<screen>-<state>-<theme>-<phone|desktop>[-<width>][-rtl|-200]`. Desktop frames are
1280 x 800 unless a width is given. The canvas sheets are named `proof21-…` so they do not replace
step 20's.

| Sheet (`frames/<name>.html`) | Frames (`png/<frame>.png`) |
|---|---|
| `proof21-panes-light`, `-dark` | `proof-detail-content` (a hovered row, Back's tooltip), `-placeholder` (keyboard focus on a row), `-loading`, `-empty`, `-e2`, `-e3`; `proof-list-loading`, `-empty`, `-refreshing`, `-e1`; each `-<theme>-desktop` |
| `proof21-toasts-light`, `-dark` | `proof-list-e4`, `proof-list-e5`, `proof-detail-e5`, each `-<theme>-desktop`; light only: `proof-list-e6-light-desktop` |
| `proof21-sizes-light` | `proof-detail-content-light-desktop-1440`; `proof-detail-capped-light-desktop-1440` (a proposal, question 3); `proof-list-content-light-desktop-800`, `proof-detail-content-light-desktop-800`; `proof-list-content-light-desktop-480`, `proof-detail-content-light-desktop-480`, `proof-detail-e3-light-desktop-480` |
| `proof21-motion-light` | Pane: `proof-detail-opening-closed`, `-opening-mid`, `-opening-open`, `proof-detail-closing-open`, `-closing-mid`, `-closing-closed`, each `-light-desktop` and `-light-desktop-rtl`; `proof-detail-reduced-closed`, `-mid`, `-open`, `-light-desktop`. Push: `proof-detail-push-start`, `-mid`, `-end`; `proof-detail-back-start`, `-mid`, `-end`; `proof-detail-push-reduced-start`, `-mid`, `-end`; each `-light-desktop-480` |
| `proof21-banner-light`, `-dark` | `proof-banner-collapsed`, `-details`, `-count-details`, each `-<theme>-desktop`; light only: `proof-banner-copied-light-desktop`, `proof-banner-collapsed-light-desktop-480`, `proof-banner-details-light-desktop-480` |
| `proof21-rtl-200-light` | `proof-detail-content-light-desktop-rtl`, `proof-banner-details-light-desktop-rtl`; `proof-detail-content-light-desktop-200`, `proof-banner-details-light-desktop-200`, `proof-detail-e3-light-desktop-200`; `proof-banner-e5-light-desktop-480-200` (extra, for question 5) |
| `proof21-phone-light`, `-dark` | `proof-list-e1`, `proof-detail-e2`, `proof-detail-e3`, `proof-list-e4`, each `-<theme>-phone` |
| `proof21-spec-light`, `-dark` | Compact beside Default, and the failure table |

## 2. Failures: the final wording

| # | Failure | Where it shows | Message | Action | Icon |
|---|---|---|---|---|---|
| E1 | The list did not load; nothing to show | The list's error state | "Items did not load" | "Try again" with `ic_retry` | `ic_warning` |
| E2 | The detail did not load; nothing to show | The detail's error state; Back stays in the top bar | "Item did not load" | "Try again" with `ic_retry` | `ic_warning` |
| E3 | The open item no longer exists | The detail pane | "This item was removed" | "Back" | `ic_info` |
| E4 | A tapped row's item no longer exists | An Error toast over the list | "This item was removed" | "Reload" | `ic_warning` (the toast's) |
| E5 | A refresh failed while content is shown; the content stays | An Error toast | "Items did not update" (list), "Item did not update" (detail) | "Try again" | `ic_warning` (the toast's) |
| E6 | A failure the code has no kind for | The screen's error state | "Something went wrong" | "Try again" with `ic_retry` | `ic_warning` |

Why these fit:

- **E1, E2.** The drafts stand. Each names what failed in three or four words and blames nothing.
  Plural and singular tell the two apart when both panes show a failure at once.
- **E3.** The message stands. The action is **"Back"**, not "Back to list": on two panes the list
  never left, so "to list" is wrong there, while "Back" is right on one pane and on two. It is
  also what `ic_back` in the same pane already says and does, and what the empty state's action
  says. One string for every layout.
- **E3's icon** is `ic_info`: nothing failed and nothing can be retried. A warning triangle
  would say the app broke.
- **E4.** The same fact as E3, so the same words. "Reload" fits because the list is stale.
- **E5.** "Update", not "load": what is on screen is still good, and the message should not
  suggest it is gone.
- **E6.** Unchanged, and used for nothing else.

## 3. Spec

Default is the step 20 phone and tablet value. Compact is the desktop value. Sizes in dp, type in
sp as size / line.

### 3.1 Proof list

| Part | Tokens and style | Default | Compact |
|---|---|---|---|
| Top bar | "Sample items" in `headlineSmall`; no back action; no label | 64 high; 24 / 28 | 48 high; 20 / 24 |
| Row | A button; the whole row is the target | 64 minimum; padding 16; gap 16 | 52 minimum; padding 12; gap 12 |
| Rows apart | | 4 | 4 |
| Row corner | `extraLargeIncreased` for the selected, hovered and focused row | 32 | 32 |
| Leading circle | `surfaceContainerHigh`; the first letter in `titleMedium`, `onSurfaceVariant` | 40 | 32 |
| Name, line | `titleMedium` `onSurface`; `bodyMedium` `onSurfaceVariant` | 16 / 24; 14 / 20 | 14 / 20; 13 / 18 |
| Trailing icon | `ic_forward`, `onSurfaceVariant`; mirrors | 24 | 20 |
| Selected row | `primaryContainer` behind the whole row; text and icon `onPrimaryContainer` | | |
| States | Layer 8% hover, 10% focus, 10% pressed; focus ring 2dp `onSurface`, 2dp out | | |
| Loading | Progress indicator, `primary`, centred; after a short delay | 48 | 48 |
| Empty | Picture, "No items" in `titleMedium`, tonal "Reload" | Picture 96; button 48 | Picture 96; button 36, target 40 |
| Failure state | Icon in `onSurfaceVariant`, the message in `titleMedium`, a tonal action | Icon 48; button 48 | Icon 40; button 36, target 40 |
| Refreshing | Updating pill; the rows stay | 32 high; indicator 20 | The same |
| Scroll bar | A 6dp `outline` thumb on the pane's end edge, only when the rows overflow | None (touch) | 6 wide |

### 3.2 Proof detail

| Part | Tokens and style | Default | Compact |
|---|---|---|---|
| Top bar | `ic_back` icon button, then the title | 64 high; button 48 | 48 high; button 36, target 40 |
| Title | The item's name in `headlineSmall`, only once the item has loaded (content, empty). None while loading, in E2 or in E3 | 24 / 28 | 20 / 24 |
| Card | `surfaceContainer`, `extraLarge` corners, no shadow | Padding 16 | Padding 12 |
| Name, text | `headlineSmall`; `bodyLarge`; `onSurface` | 24 / 28; 16 / 24; gap 8 | 20 / 24; 14 / 20; gap 6 |
| Empty | Picture, "No text yet", tonal "Back"; the name stays in the top bar | | |

### 3.3 Window sizes

| Window | Layout | Default | Compact |
|---|---|---|---|
| Expanded and larger (840 and up) | List on the leading side, the detail takes the rest; gap only | List 320; gap 16; margin 32 | List 280; gap 12; margin 24 |
| Medium (600 to 839) | One pane, push to the detail | Margin 24 | Margin 16 |
| Compact (under 600) | One pane, push to the detail | Margin 16 | Margin 12 |

### 3.4 Debug error banner

| Part | Tokens and style | Default | Compact |
|---|---|---|---|
| Container | `errorContainer` / `onErrorContainer`, `large` corners, no shadow, no label | Padding 16 | Padding 12 |
| Place | Top of the window, 8 under the top inset, above everything; centred, 560 at most | | |
| Icon, title | `ic_warning`; "Something crashed" or "2 crashes" in `titleMedium` | 24; 16 / 24 | 20; 14 / 20 |
| Detail line | The exception name and reason in `bodyMedium`; always left to right | 14 / 20 | 13 / 18 |
| "Details" | Tonal button as on a card: `surface`, `onSurface` | 48 | 36, target 40 |
| Dismiss | `ic_close` icon button in `onErrorContainer` | 48 | 36, target 40 |
| Layout | Compact windows: icon, text and Dismiss, then "Details" at the end. Wider: one row | | |

### 3.5 Crash record

| Part | Tokens and style | Default | Compact |
|---|---|---|---|
| Dialog | Any window wider than Compact, at both densities: 480 wide, `surfaceContainerLow`, `extraLargeIncreased` corners | Padding 24 | Padding 16 |
| Sheet | Compact windows: `surfaceContainerLow`, `extraLargeIncreased` top corners, handle 36 x 4 | Padding 16 | Padding 16 |
| Title, time | "Crash record" in `titleLarge`; the time in `bodyMedium`, `onSurfaceVariant` | 22 / 28; 14 / 20 | 18 / 24; 13 / 18 |
| Type, message | `titleMedium`; `bodyMedium`; always left to right | 16 / 24; 14 / 20 | 14 / 20; 13 / 18 |
| Trace | The platform's monospace, 12 / 16, in a `surfaceContainerHigh` block, `small` corners, padding 12, with the 6dp `outline` scroll bar | | |
| "Copy" | Tonal button on `surfaceContainerHigh`, `onSurface` label. Reads "Copied" for 2 s and keeps its width | 56 high; 96 minimum width | 40 high; 84 minimum width |
| Close | `ic_close` icon button in the title row | 48 | 36, target 40 |
| Several crashes | Title "Crash records"; newest first, the newest open | | |

**Trace font, as drawn:** the system monospace, by a font stack: Consolas on Windows, SF Mono or
Menlo on macOS, the system monospace elsewhere. The PNG exports were rendered on Linux and show
DejaVu Sans Mono. The canvas on a Windows machine shows Consolas.

### 3.6 Toasts used here (E4, E5)

The Error toast from step 17, not redesigned.

| Part | Tokens and style | Default | Compact |
|---|---|---|---|
| Container | `errorContainer` / `onErrorContainer`, `medium` corners, 2dp border, no shadow | | |
| Border | Drawn in `error`. Its colour is still open in the design system | 2 | 2 |
| Width, place | The window less 16 each side, 480 at most; centred on the window, 24 from the bottom | | |
| On a compact window | 16 from the bottom: this slice has no navigation pill to sit above | | |
| Icon, message | `ic_warning`; `bodyMedium` | 24; 14 / 20 | 20; 13 / 18 |
| Action | Text action in `labelLarge`, `onErrorContainer` | 48 high | 36 high, target 40 |
| Close | `ic_close` icon button | 48 | 36, target 40 |
| Height | The control plus 4 above and below; grows with the text | 56 minimum | 44 minimum |

### 3.7 Motion

| Moment | Motion | Reduced motion |
|---|---|---|
| Detail pane opens (two panes) | Enters from the end edge on the default spatial spring while fading in; the list stays put | Cross-fades in place |
| Detail pane closes | The reverse | Cross-fades in place |
| Push on one pane | Full width on the default spatial spring: the detail enters from the end edge while the list leaves past the start edge. No fade | Cross-fade, both ways |
| Back on one pane | The reverse of the push | Cross-fade |
| Right to left | Start and end swap: the pane enters from the left | The same cross-fade |
| "Copy" to "Copied" | The label cross-fades (about 150 ms); nothing moves | The same |
| Toast, banner, record | As in steps 17 and 20 | As in steps 17 and 20 |

## 4. Questions and proposals

### The brief's questions (part 7)

1. **Failure wording.** Section 2. "Back to list" is not right on two panes; "Back" is right on
   both, so the frames use "Back".
2. **Compact density in narrow windows.** The step 19 values hold at 480 and at 800. Nothing
   needed its own value: margins 12 and 16, the 48 top bar, 52 rows and 36 controls all fit, and
   the banner and the record sheet fit at 480 x 700.
3. **1440 x 900.** Yes, I would cap it. Uncapped, the card is 1100 wide and the sample text is
   one line of about 130 characters. Proposed: the card at most 720 wide, at the start of the
   pane. Both are drawn: `proof-detail-content-light-desktop-1440` (as specified) and
   `proof-detail-capped-light-desktop-1440` (the proposal). The same cap would apply at 1280.
4. **Toast placement on two panes.** Centred on the window, as DS 11 says for medium and larger
   windows. There is one toast host per window, and a toast about the list would otherwise sit
   under a 280-wide pane, narrower than the toast.
5. **Banner and toast together.** No clash. At 480 x 700 and 200% text the banner ends about 180
   from the top and the toast starts about 110 from the bottom
   (`proof-banner-e5-light-desktop-480-200`). At the 400 x 600 minimum and 200% they would still
   not touch, but together they would cover about half the window. Not drawn.
6. **"Copied".** The label change is enough to see, because the button is where the eye already
   is. For a screen reader it needs an announcement as well: the button is a polite live region,
   so "Copied" is read once when the label changes, and nothing is read when it returns to
   "Copy".
7. **Copy with several crashes.** Proposed: every record of this run, newest first. There is one
   "Copy" under the whole list, and a developer filing a report wants the sequence.
8. **E3's icon.** `ic_info` (section 2).
9. **Scroll bars.** On the end edge of the area that scrolls: the right edge left-to-right, the
   left edge right-to-left, for the list pane and the detail pane. The trace is always
   left-to-right text, so its scroll bars stay at its right and bottom in both directions; the
   right-to-left frame shows this.
10. **Escape.** The order holds, with one addition the brief does not cover: a staying Error
    toast. DS 11 says Escape closes it on the desktop. Proposed full order: the open record;
    then whichever of the banner or the toast has keyboard focus; otherwise the open detail. A
    toast or banner that does not have focus is not closed by Escape.

### New questions

11. **E3's title.** No title is drawn: the item is gone. Decision 3 covers loading and failing to
    load. E3 can also happen to an item that was on screen a moment ago, whose name is known.
    Keep the name there, or never?
12. **Close button on the record sheet.** Drawn on the sheet at Compact density, because the
    brief lists it and a mouse cannot drag a sheet down reliably. Should the phone's sheet have
    it too?
13. **Toast with no pill.** DS 11 places a toast 8 above the pill on compact windows. This slice
    has no pill. Drawn 16 from the bottom.
14. **Toast sizes at Compact.** DS 6.1 has no toast row. Drawn from its control values: a 36 icon
    button and action (target 40), a 20 icon, 13 / 18 text, 44 minimum height, 12 start padding.
15. **After E3 and E4.** What "Back" and "Reload" do to the list is not specified. Proposed:
    "Back" closes the detail and the list refreshes itself, so the removed row is gone;
    "Reload" refreshes the list and closes the toast.
16. **E4 as an Error toast.** The brief fixes the Error kind, which is red and stays until closed.
    A removed item is not a failure of the app. Is the Error kind still wanted for E4, or the
    Info kind?

## 5. Deviations

| # | Where | This design | Reason |
|---|---|---|---|
| 1 | E3's action | "Back" | The brief's draft and DS 11's example say "Back to list". Question 1 |
| 2 | E3's icon | `ic_info` | DS 11's error state names `ic_warning` or `ic_offline`. Question 8 |
| 3 | E3's title | None | Question 11 |
| 4 | Extra frames | `proof-detail-capped-light-desktop-1440`, `proof-banner-e5-light-desktop-480-200` | They show the answers to questions 3 and 5 |
| 5 | Toast at Compact | 36 controls, 44 minimum height, 12 start padding | No value in DS 6.1. Question 14 |
| 6 | Toast on a compact window | 16 from the bottom | No pill to sit above. Question 13 |
| 7 | Toast border | `error` | The colour is open in DS 11 |
| 8 | "Copy" | A minimum width of 96 (Default) and 84 (Compact) | So the button keeps its width when it reads "Copied"; not a token |
| 9 | Record sheet at Compact | Has the close button | Question 12 |
| 10 | Empty-state picture at Compact | 96, unchanged | DS 6.1 gives no Compact value |
| 11 | Canvas sheet names | `proof21-…` | So step 20's sheets stay on the canvas beside these |
| 12 | Motion still names | `proof-detail-opening-mid`, `proof-detail-push-mid` and the like | The state has two words |

At Compact, 36-high buttons, icon buttons and the toast's action need a 40 target. The padding is
invisible, so the frames cannot show it.

## 6. Spoken labels

| Control or region | Spoken |
|---|---|
| `ic_back` in the detail's top bar | "Back" (also its tooltip) |
| `ic_close` on the banner | "Dismiss" (also its tooltip) |
| `ic_close` on the record | "Close" (also its tooltip) |
| `ic_close` on a toast | "Dismiss" |
| E4 toast | A polite live region: "Problem. This item was removed. Reload, button" |
| E5 toast | "Problem. Items did not update. Try again, button" or "Problem. Item did not update. Try again, button" |
| Banner | A polite live region: "Something crashed. IllegalStateException: sample failure". With a count: "2 crashes" |
| "Copy" | "Copy, button"; then "Copied" is announced once |
| A row | The name, then the line; on two panes the open row adds "selected" |
| E1, E2, E3, E6 states | The message as a heading, then its action |
| Progress indicator | "Loading" |
| Trace | A region named "Stack trace" |
| `ic_forward`, `ic_warning`, `ic_info`, `ic_retry`, the leading letter, the pictures | Not read: decoration beside text that says the same |

## 7. Acceptance, checked against the brief

| Criterion | Status |
|---|---|
| Every colour, type style, corner, spacing and size is a token or a Compact value, or a listed deviation | Yes, with deviations 5, 6, 8 |
| No "Debug" label in any frame | Yes |
| E1 to E6 each have their own message and action, drawn at least once; "Something went wrong" only for E6 | Yes |
| 40 x 40 target at Compact, 48 x 48 at Default | Sizes yes. The 40 target on 36-high controls is a note, not visible |
| Hover, focus and tooltips where step 20 described them | Yes: `proof-detail-content` and `proof-detail-placeholder` in both themes |
| Right-to-left and 200% frames show nothing clipped, overlapped or misordered | Yes in the frames I inspected (section 8) |
| Every motion has its reduced-motion form | Yes |
| No new icon | Yes: `ic_back`, `ic_forward`, `ic_warning`, `ic_info`, `ic_retry`, `ic_close` |

## 8. Verified and not verified

- Every frame was rendered to PNG in headless Chrome with the web fonts loaded.
- Looked at, in light unless said: two panes with the detail open, E2, E3 and the E5 list toast;
  the record dialog, the "Copied" moment, two crashes (dark) and the E4 toast (dark); at 480 x 700
  the list, E3, the banner, the record sheet, the push at its mid point and its reduced form, and
  the banner with a toast at 200%; the three 200% frames at 1280; the right-to-left banner with
  its dialog; the capped card at 1440; the detail at 800; the four phone failures and E4 in dark;
  the light spec sheet.
- Rendered but not each inspected: the other frames, which come from the same code with a
  different theme or state.
- The canvas itself was published without being opened.
- The Arabic is a machine draft, marked "draft translation" in each caption.
- The motion is drawn as stills; nothing was animated or prototyped.
- The 400 x 600 minimum window was not drawn (question 5).
