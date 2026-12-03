# Proof slice on the desktop (step 21): review against the docs

- Date: 2026-12-03.
- Design: brief 21 (`21-proof-slice-desktop/BRIEF.md` in the design pack), answered by
  `HANDOFF-21.md` in this folder (the designer's `HANDOFF.md`, copied unchanged and renamed so it
  sits beside step 20's). The frames this review cites are in `png/21/`.
- Compared against: `DESIGN_SYSTEM.md` (DS), `standards.md` (UI-16, which the owner confirmed as
  strict on 2026-12-03; UI-09; A11Y-01), ADR 0004 and the step 20 decisions in `REVIEW.md`.
- Status: decided by the owner on 2026-12-03 (see "Owner decisions (2026-12-03)" at the end). No
  code has changed. Step 21 supersedes step 20's desktop frames for building (`REVIEW.md`, status).

## Owner summary: the questions put to the owner

The desktop design is complete and follows the step 20 decisions: no "Debug" label, every failure
with its own words, the plain push on narrow windows, the 480 record dialog, "Copied" after Copy.
Eight points went to the owner, each with my recommendation first; all were accepted (see the end).

1. **The icon for "This item was removed" (n1).** The design system gives error screens a warning
   triangle. The designer used an "i" (information) icon, because nothing broke. Recommended: the
   "i" icon, and the design system says so for states where nothing failed.
2. **How the "removed" message looks when you tap a row (n2).** Drawn as a red error message that
   stays until you close it. A removed item is not the app failing. Recommended: the calm grey
   information message with "Reload", which goes away by itself after about 10 seconds.
3. **Width of the text card on wide windows (n3).** Without a limit, the sample text runs in one
   line of about 130 characters at 1440 wide. Recommended: at most 720dp wide, so lines stay
   readable.
4. **Close button on the crash record sheet (n4).** The designer drew a close button on the
   desktop's sheet only. Our rules do not let mouse or touch change what is on screen, only sizes.
   Recommended: show the close button on the sheet everywhere, phone included.
5. **The removed item's title (n5).** Recommended: no title, as drawn; the item is gone.
6. **What happens after "removed" (n6).** Recommended, as the designer proposes: "Back" closes the
   detail and the list updates itself so the row is gone; "Reload" updates the list and closes the
   message.
7. **Message colours: the outline of a red message (n7).** Still open since the toast design (step
   17). Recommended: a red outline (`error`) for the red Error message.
8. **New sizes for messages on the desktop (n8).** The design system has no desktop size for these
   messages, or for the gap below them when there is no navigation bar. Recommended: accept the
   designer's values (section 3) and add them to the design system.

## 1. What the design pack holds

| Brief deliverable | Delivered | Copied here |
|---|---|---|
| Two panes at 1280 x 800, every state, light and dark | Yes | Some |
| Toasts E4, E5 (list and detail), light and dark; E6 light | Yes | Some |
| 1440 x 900, and 800 x 700 and 480 x 700 at Compact density | Yes, plus a capped-card proposal at 1440 | Some |
| Motion stills: pane both directions, push and back at 480, reduced forms | Yes | One |
| Banner: collapsed, dialog, two crashes, "Copied", sheet at 480 | Yes | Some |
| Right to left and 200% | Yes, plus banner with toast at 480 and 200% | One |
| Phone failures E1 to E4, light and dark | Yes | One |
| Spec sheet with the failure table | Yes, light and dark | Light |
| Icons | None new | Nothing |

83 PNGs (81 frames and two spec sheets), 13 HTML sheets and a zip. Only the 14 PNGs this review
cites are copied, into `png/21/` because several names repeat step 20's.

Reading: `HANDOFF-21.md` and these frames: list E1, detail E3 and list E4 (desktop light), list E5
(desktop dark), detail E3 (phone), detail at 1440 uncapped and capped, detail at 800, list at 480,
push at its mid point at 480, record sheet at 480, "Copied", and the banner with an E5 toast at 480
and 200%. The light spec sheet was copied but not opened as an image; the hand-off's spec section
was read in full. So 13 PNGs were opened and the other 70 were not.

The HTML sheets were checked by text search: no scripts, event handlers, iframes or `@import`; one
Google Fonts stylesheet each. The trace uses a system monospace stack (Consolas, SF Mono, Menlo,
DejaVu Sans Mono), which fits DS 4.1. Atkinson Hyperlegible Mono appears only in the sheets' 12px
frame-name captions, outside the artwork.

## 2. Final failure wording (E1 to E6)

Checked against UI-16: each failure has its own message and an action that fits it; "Something went
wrong" is used only for E6. All labels are 1 to 3 words and no message blames the person (UI-14).
Accepted; n1 and n2 decided by the owner (2026-12-03).

| # | Failure | Where | Message | Action | Icon |
|---|---|---|---|---|---|
| E1 | The list did not load | List error state | "Items did not load" | "Try again" with `ic_retry` | `ic_warning` |
| E2 | The detail did not load | Detail error state, no title, Back in the top bar | "Item did not load" | "Try again" with `ic_retry` | `ic_warning` |
| E3 | The open item no longer exists | Detail pane, no title (n5) | "This item was removed" | "Back" | `ic_info` (n1) |
| E4 | A tapped row's item no longer exists | Info toast over the list (n2) | "This item was removed" | "Reload" | `ic_info`, the Info toast's |
| E5 | A refresh failed, content stays | Error toast | "Items did not update" (list), "Item did not update" (detail) | "Try again" | `ic_warning` |
| E6 | A failure the code has no kind for | The screen's error state | "Something went wrong" | "Try again" with `ic_retry` | `ic_warning` |

E3's action is "Back", not the draft "Back to list": on two panes the list never left, so "to list"
would be wrong there. One string fits both layouts, and it matches `ic_back` beside it. DS 11's
Error state row now says "Back" (2026-12-03).

## 3. Desktop sizes and layouts (Compact density)

All values are in `HANDOFF-21.md` section 3; this is what we take. They match DS 6.1 where it has a
value.

| Area | Compact value | Check |
|---|---|---|
| Top bar | 48; title 20 / 24; Back button 36, target 40 | DS 6.1 |
| List row | 52 minimum, padding 12, gap 12, 4 apart, circle 32, icon 20; selected, hover and focus corner 32 | DS 6.1; step 20 d2, d3 |
| States | Icon 40, button 36 (target 40), picture 96, indicator 48, updating pill 32 / 20 | DS 6.1; step 20 a6 |
| Detail card | Padding 12; name 20 / 24, text 14 / 20, gap 6; width per n3 | DS 6.1 |
| Expanded and larger (1280, 1440) | List pane 280, gap 12, margin 24, detail takes the rest | DS 6.1 |
| Medium (800 wide) | One pane, push, margin 16 | DS 6.1 |
| Compact (480 wide) | One pane, push, margin 12; banner in two rows, "Details" at the end; record as a sheet | DS 6.1; F16 answered for this slice |
| Banner | Padding 12, icon 20, title 14 / 20, line 13 / 18, "Details" and Dismiss 36 (target 40), 560 at most | DS 6.1, 11 |
| Record dialog | 480 wide, padding 16, title 18 / 24, close 36 (target 40), trace 12 / 16 with the 6dp scroll bar | Step 20 b7 |
| "Copy" | Tonal on `surfaceContainerHigh`, 40 high, 84 minimum width so "Copied" does not resize it | Step 20 d4, b6; minimum width is new (n8) |
| Toast | Icon 20, text 13 / 18, action and close 36 (target 40), 44 minimum height, 12 start padding; 480 at most, centred, 24 from the bottom; 16 from the bottom on a window with no navigation bar | New (n8) |
| Scroll bars | 6dp `outline` thumb on the end edge of the scrolling area; the trace keeps its bars right and bottom in both directions (left-to-right text) | Step 20 a7 |

The 200% and right-to-left frames show nothing clipped; at 480 x 700 and 200% the banner and an E5
toast do not touch. The 400 x 600 minimum window was not drawn.

## 4. Toast states

| State | Kind as drawn | Action | Ends | Notes |
|---|---|---|---|---|
| E4, removed on tap | Info (n2) | "Reload" | Fades after about 10 s, or when Reload is pressed; or the close button | Over the list, placeholder in the detail |
| E5, list refresh failed | Error | "Try again" | Close button, or the action | Content stays (MVI-02) |
| E5, detail refresh failed | Error | "Try again" | Close button, or the action | Content stays |

Both reuse the step 17 toast unchanged. E5 is the Error kind: `errorContainer` / `onErrorContainer`,
`ic_warning`, a 2dp `error` border (n7), read as a polite live region "Problem. <message>. <action>,
button", and it stays until closed. E4 is the Info kind: `surfaceContainerHighest`, `ic_info`, a 2dp
`outline` border, read as "This item was removed. Reload, button" without "Problem.", and it fades
after about 10 s or when Reload is pressed. Escape closes a focused toast on desktop (DS 11). Both
are centred on the window, not on a pane, because there is one toast host per window. The toast
library is not built yet (infrastructure plan, section 0, item 17).

## 5. Deviations

None where the design system must win: the push has no fade (ADR 0004), the trace uses the platform
monospace, there is no "Debug" label, Copy is tonal. The designer's own deviations:

| # | Designer's deviation | Verdict |
|---|---|---|
| 1 | E3's action "Back" | Accepted (section 2) |
| 2 | E3's icon `ic_info` | n1 |
| 3 | E3 has no title | n5 |
| 4 | Extra frames (capped card, banner with toast at 200%) | Accepted |
| 5 | Toast sizes at Compact | n8 |
| 6 | Toast 16 from the bottom with no navigation bar | n8 |
| 7 | Toast border `error` | n7 |
| 8 | "Copy" minimum width 96 / 84 | n8 |
| 9 | Close button on the record sheet at Compact only | n4: showing a control by density breaks UI-09 (density may choose sizes, never layout) |
| 10 | Empty-state picture 96 at Compact | Accepted (DS 6.1 has no Compact value) |
| 11, 12 | Sheet and still names | Accepted, naming only |

## 6. The designer's answers to the brief's 10 questions and the new ones

| # | Question | Designer | Accept? |
|---|---|---|---|
| 1 | Failure wording | Section 2; "Back" for E3 | Yes |
| 2 | Compact in narrow windows | Step 19 values hold at 480 and 800 | Yes |
| 3 | 1440 | Cap the card at 720, at the start of the pane, also at 1280 | n3 |
| 4 | Toast on two panes | Centred on the window | Yes (DS 11) |
| 5 | Banner and toast together | No clash at 480 and 200% | Yes; the 400 x 600 minimum is not drawn |
| 6 | "Copied" | Label change; announced once as a polite live region | Yes |
| 7 | Copy with several crashes | Every record of this run, newest first | Yes |
| 8 | E3's icon | `ic_info` | n1 |
| 9 | Scroll bars | End edge; trace bars stay right and bottom | Yes |
| 10 | Escape | Record, then the focused banner or toast, then the detail | Yes |
| 11 | E3's title | None | n5 |
| 12 | Close on the record sheet | Compact only | n4 |
| 13 | Toast with no navigation bar | 16 from the bottom | n8 |
| 14 | Toast sizes at Compact | Derived from DS 6.1 control values | n8 |
| 15 | After E3 and E4 | Back closes and the list updates; Reload updates and closes | n6 |
| 16 | E4 as an Error toast | Asks whether Info fits better | n2 |

## 7. Put to the owner (answered 2026-12-03, see the end)

| # | Point | Options | Recommendation |
|---|---|---|---|
| n1 | E3's icon. DS 11's error state names `ic_warning` or `ic_offline` | (a) `ic_info`, and DS 11 adds "`ic_info` where nothing failed"; (b) `ic_warning` as DS 11 says | (a) |
| n2 | E4's toast kind. Error is red and stays until closed; Info is neutral (`surfaceContainerHighest`, `ic_info`) and with an action times out after about 10 s (DS 11) | (a) Info; (b) Error, as drawn | (a). A removed item is not an app failure; E5 stays Error |
| n3 | Detail card width on wide windows | (a) at most 720dp, at the start of the pane, at every width; (b) no limit, as step 20 | (a). Readable line length; it is one constant in the card |
| n4 | Record sheet close button | (a) on the sheet at every density, phone included; (b) never on the sheet | (a). Density may not add or remove controls (UI-09), and a visible close also helps switch and keyboard users |
| n5 | E3's title | (a) none, as drawn; (b) keep the name if it was on screen | (a). Matches step 20 b4: the title shows only for an item that loaded and exists |
| n6 | After E3 and E4 | (a) Back closes the detail and the list updates itself; Reload updates the list and closes the toast; (b) leave the list as it is until a manual reload | (a) |
| n7 | Toast border colour for the Error kind (open since step 17, 17-b1) | (a) `error`; (b) `outline`, as the neutral kinds | (a). It reads as the kind's edge; contrast to be checked by `ContrastTest` |
| n8 | New toast and Copy values: Compact toast sizes (section 3), 16 from the bottom with no navigation bar, Copy minimum width 96 / 84 | (a) accept and add to DS 6.1 and 11; (b) redraw | (a) |

## 8. Changes to the logic list and build order

Logic (adds to `REVIEW.md` section 6; the E table there is superseded by section 2 above):

| # | Change | Rule |
|---|---|---|
| L7 | Final strings for E1 to E6 replace the drafts; E3's action is "Back" (`Back` intent) | UI-16 |
| L8 | E4 is an Info notice (n2): "This item was removed" with "Reload", spoken "This item was removed. Reload, button"; it ends after about 10 s (the toast's timeout sends `DismissNotice`) or when Reload is pressed (`Retry`, which also clears it). E5 is an Error notice that stays until closed; "Try again" sends `Retry` and clears it | MVI-10, UI-16 |
| L11 | New: a removed item disappears from the list without a manual reload (n6). Recommended: the list's sample source is observed as a stream, as real repositories are, so a removal reaches the list by itself; the alternative is the list loading again when the open detail closes (from the b3 stream). The architect chooses | MVI-12, DATA |
| B3 | "Copy" copies every record of this run, newest first, masked | SEC-01 |
| B6 | New: "Copied" for 2 s is local screen state, not Store State: it is a visual confirmation only, announced once as a polite live region | MVI-10, A11Y-03 |
| L6 | Escape order: the open record, then the focused banner or toast, then the open detail | NAV-03 |

Components: c5 (`AppCard`) takes the 720 maximum (n3); c11's sheet has its close button at every
density, phone included (n4). The toast host (`ToastHost`, DS 11) is needed for E4 and E5; it has
its own plan.

Build order (`REVIEW.md` section 8) changes:

- Step 7 (Compact sizes) can now be built: the design is decided (n3, n4 and n8 accepted,
  2026-12-03) and recorded in DS 6.1, 10 and 11. Building the sizes needs the density profile (c13)
  first, then the Compact values in section 3 above.
- Step 8 (final wording) is done: use the strings in section 2 from the start; step 3's logic and
  step 4's screens no longer need draft strings.
- L11 joins step 3, after the architect's choice.
- E4 and E5 on screen still wait for the toast library, a separate module the owner will describe
  (infrastructure plan, section 0, item 17).

## 9. Not verified

- 70 of the 83 PNGs were not opened; the HTML sheets were checked by text only.
- Motion is stills only. The Arabic is a machine draft.
- The 400 x 600 minimum window, with banner and toast at 200%, was not drawn.
- The `error` border contrast (n7) and the Info toast's timing with an action have not been checked
  in code.

## Owner decisions (2026-12-03)

The owner accepted all eight recommendations: "Yes to all but note that we have toasts designed in
the design folder if you need to implement their UI and I'll provide more details about our toasts
library, we will build it as a separate module that will be injected to the root module of the app
so every module will have access to it. remind me to provide the technical implementation details
when we need them".

| # | Decision | Recorded in |
|---|---|---|
| n1 | `ic_info` for E3 and any state where nothing failed | DS 11, Error state |
| n2 | E4 uses the Info toast with "Reload"; E5 stays Error | This review, section 2 |
| n3 | A detail's text card is at most 720dp wide, at the start of its pane | DS 10 |
| n4 | The crash record sheet has its close button on every platform and density | DS 11, Bottom sheet |
| n5 | E3 shows no title | This review |
| n6 | Back after E3 closes the detail and the list updates itself; Reload updates the list and closes the toast | This review, L11 |
| n7 | The Error toast's border is `error` | DS 11, Toast |
| n8 | Compact toast sizes, 16dp from the bottom with no navigation bar, Copy minimum width 96 / 84 | DS 6.1, DS 11 |
| Toasts | The toast library is a separate module injected into the app's root module; its UI is step 17; the owner gives the technical details before it is planned | Infrastructure plan, section 0, item 17 |
