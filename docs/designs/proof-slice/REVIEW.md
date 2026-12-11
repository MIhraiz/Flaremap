# Proof slice and debug error banner (step 20): review against the docs

- Date: 2026-12-03.
- Design: brief 20 (`20-proof-slice/BRIEF.md` in the design pack), answered by `HANDOFF.md` in this
  folder (copied unchanged, dated 2026-12-03). The frames this review cites are in `png/`.
- Compared against: `DESIGN_SYSTEM.md` (DS), `standards.md` (UI-*, A11Y-*, MVI-*, NAV-*, SEC-01,
  KT-02), the plan `2026-11-25-infrastructure.md` (section 0 items 12 to 16, the C34 notes) and the
  C34 code in `feature/demo/impl/.../list` and `feature/demodetail`.
- Recorded background (2026-12-02): the slice is temporary; `feature:demodetail` is deleted in the
  commit that adds the first P1 feature pair (plan, C34 notes); the proof list becomes the start
  route and the gap demo is deleted when the list screen lands; the developer screen becomes the dev
  settings screen (plan section 0, item 16); a recorded crash no longer ends a debug desktop build
  and a visible banner follows (section 0, item 13); a window-root `WindowExceptionHandlerFactory`
  is approved under KT-02 (section 0, item 14). Superseded 2026-12-03, ADR 0010: the owner removed
  the window handler; Compose's default dialog stays.
- Status: answered by the owner on 2026-12-03 (see "Owner decisions (2026-12-03)" at the end). No
  code has changed. The owner accepted the recommendations, with the changes there, and said "work
  on what you can until the desktop designs are ready"; phone and tablet are built on that basis.
  Step 20's 1280 x 800 frames are drawn at Compact density, but step 21 (`21-proof-slice-desktop` in
  the design pack) supersedes them for building: it redraws them with the decisions applied and adds
  narrow and 1440 x 900 windows, the failure states and the toasts. Desktop sizes are built from
  step 21's results. Sections 6 and 8 already follow the decisions.

## Owner summary: the questions put to the owner

The design is good and close to the design system. It draws the list and detail in every state,
the two-pane form on tablet and desktop, the motion, and the crash banner with its record. Ten
points need you. My recommendation is first in each.

1. **Where the crash banner can appear (b1).** On phones a real crash still ends the app (Android
   and iOS give us no safe way to keep going), so the banner cannot show for those. Recommended:
   show it for desktop crashes and, on every platform, for the errors the app already catches and
   survives (a screen's logic failing). Other options: desktop only; or also show last run's crash
   when a phone app starts again (later, with the developer settings screen).
2. **Several crashes (b2).** The app saves only the latest crash to disk, and only when logging is
   on. Recommended: the banner keeps its own list of this run's crashes in memory (for the count
   and the list), and saving stays as it is. Dismiss hides the banner and loses nothing.
3. **Marking the open item in the list (b3).** On wide windows the open item is highlighted. The
   list does not know today which item is open, or when it was closed. Recommended: the app tells
   the list which item is open, from the navigation history. The alternative is to leave the
   highlight out of this temporary slice. Because real screens will copy this, the architect
   confirms the mechanism first.
4. **The detail's title before it loads (b4).** The frames show the item's name in the title bar
   while loading or after an error, but the name only arrives with the item. Recommended: show only
   the Back arrow until the item has loaded. The other option is to pass the name along when the
   row is tapped.
5. **An item that no longer exists (b5).** The design's "No text yet" is for an item with no text;
   it says nothing about a missing item. Recommended: show the normal error ("Something went wrong",
   "Try again"). Other options: the empty picture without a name, or close the detail.
6. **Copy feedback (b6).** Nothing confirms that "Copy" worked, and the toast is not built yet.
   Recommended: the button reads "Copied" for two seconds. Or wait for the toast; or nothing.
7. **Crash record width on a tablet (b7).** The design system gives dialogs 312dp, too narrow for a
   stack trace; desktop uses 480dp. Recommended: 480dp on any wide window. Or 560dp, or a sheet.
8. **The "Debug" label on the banner (b8).** The designer calls it noise there. Recommended: drop
   it on the banner and keep it on the list's title bar. Or keep both.
9. **Phone push motion (b9).** On a phone the detail is drawn sliding in from the side, like the
   wide-window pane. This becomes the rule for every real screen too. Recommended: accept it and
   add it to the design system (fade only with reduced motion). Or keep the platform default.
   (The question as first written here, the designer's proposal; see the decisions at the end.)
10. **Desktop sizes now or later (b10).** The smaller desktop sizes (Compact density) are decided
    but not built. Recommended: build the slice at the normal sizes now, and switch to the desktop
    sizes when density is built. Building density first delays the slice.

## 1. What the design pack holds

| Brief deliverable | Delivered | Copied here |
|---|---|---|
| List and detail on the phone, four states, light and dark | Yes, plus an extra "refreshing" frame | Some, see below |
| Two panes on tablet (Default) and desktop (Compact), eight combinations each, light and dark | Yes | Some |
| Detail pane motion: opening and closing, both directions, reduced motion, as stills | Yes, 15 stills | One |
| Banner: collapsed, record open (sheet, dialog), with a count | Yes; count form light only, as asked | Some |
| Right to left and 200% | Yes, light | Some |
| Spec sheet with interaction notes, light and dark | Yes | Light |
| `HANDOFF.md` with questions, deviations, spoken labels | Yes | Yes, unchanged |
| Icons | None new, so nothing to check or copy | Nothing |

The pack has 87 PNGs (85 frames and two spec sheets), 13 HTML frame sheets and a zip. As agreed,
only the 15 PNGs this review cites are copied now; the owner copies the full set when all design
work is done.

Reading: `HANDOFF.md`, the light spec sheet, and these frames: list content, refreshing, detail
loading and empty (phone, light); detail content (desktop light, tablet dark, desktop right to
left); list error with the placeholder (desktop dark); opening mid (motion); banner collapsed
(phone light, desktop dark), with its record (phone light, phone at 200%), and the count with the
dialog (desktop light). The other 72 were not opened; they share their code with the ones above,
per the hand-off.

The HTML sheets were checked by text search, not opened: no scripts, event handlers, iframes or
`@import`. Each links one Google Fonts stylesheet, the only external reference. The trace is set
in Atkinson Hyperlegible Mono, which the design system does not use (d1).

## 2. Compliance, frame by frame

| Area | Complies | Notes |
|---|---|---|
| List top bar: title `headlineSmall`, 64 / 48, no back | Yes | DS 4.1, 6.1 |
| "Debug" label | Removed | Owner, 2026-12-03: no "Debug" label anywhere (b8) |
| List row: 64 / 52 minimum, padding 16 / 12, `titleMedium` + `bodyMedium` `onSurfaceVariant`, `ic_forward` mirrored | Yes | DS 6.1 (two-line row 52), UI-05, UI-15 |
| Leading circle 40 / 32, `surfaceContainerHigh` | Yes | 32 at Compact is the accepted density value (density review 3.2), so Q16 is already answered |
| Row gap 4 / 2 | No at Compact | 2 is not a spacing token (d3) |
| Selected row: `primaryContainer` pill | Yes | DS 3.2, A11Y-04. Corner value fixed in d2 |
| Hover 8%, focus 10%, pressed 10%, focus ring 2 / 2 | Yes | DS 6.1, 12. The spec sheet says "focus only" at Default; that means no hover on touch, which is right |
| Loading: 48 indicator, after a delay | Yes | UI-06. "Kept long enough not to flicker" is not in DS or UI-06 (d6) |
| Empty: picture 96, "No items", tonal "Reload" | Yes | DS 11 |
| Error: `ic_warning` 48 / 40, message, tonal "Try again" with `ic_retry` | Layout yes; wording no | One message for every failure breaks UI-16 (owner, 2026-12-03); see E1 to E6 |
| Refreshing: updating pill under the top bar | Yes | DS 11 gives no size; 32 high and a 20 indicator are new values (accepted, a6) |
| Detail: top bar with `ic_back`, card `surfaceContainer`, `extraLarge`, padding 16 / 12 | Yes | DS 11 |
| Detail loading, empty, error under the top bar | Yes | Title before load: b4 |
| Two panes from 840dp, list leading, 320 / 280, margin 32 / 24, gap 16 / 12, no divider | Yes | DS 6, 6.1, 10. The code's scene uses the library's widths today (c9) |
| Placeholder "Pick an item" | Yes | The scene draws an empty box today (c9) |
| Back tooltip on desktop | Yes | DS 6.1 |
| Detail motion, wide windows, and reduced motion | Yes | DS 7, A11Y-06 |
| Detail motion on one pane | Not in DS | b9 |
| Banner: `errorContainer` / `onErrorContainer`, `large`, `ic_warning`, padding 16 / 12, 560 max | Yes | DS 11 failed-save banner. Words and icon, not colour alone (A11Y-04) |
| Banner above scrim, sheets, dialogs, toasts; never pushes content | Yes | Brief Q8. It covers the title bar and its Back until dismissed; acceptable for a debug surface. Superseded for sheets and dialogs by d21 (owner, 2026-12-04): an open Material sheet or dialog covers the banner |
| Banner offset 8 under the top inset | Yes | 8 is a token |
| Record sheet: `surfaceContainerLow`, `extraLargeIncreased`, handle 36 x 4 | Yes | DS 6, 11 |
| Record dialog 480 at Compact, no shadow, scrim | Yes | DS 6.1. Width at Default: b7 |
| Trace: monospace 12 / 16 in `surfaceContainerHigh`, `small` corners | Partly | Font is wrong (d1). `surfaceContainerHigh` fits DS 3.2 (inside a sheet) |
| Scroll bar 6dp `outline` | Yes, new | DS 10 asks for scroll bars without a style (a7) |
| "Copy" as a text button | No | DS 11 has no text button except the toast action (d4) |
| Record dialog `ic_close` | Yes | Q17, accepted |
| Spoken labels, live region, no focus steal | Yes | A11Y-03 |
| Right to left | Yes | Mirrored layout and Back; trace and exception line stay left to right. Sample names are data, not translated (d7; superseded by ADR 0012, Q3: they get English and Arabic) |
| 200% | Yes | Rows and banner grow; the exception name breaks inside the word, readable, nothing clipped (A11Y-05) |
| No toast, no developer settings, no "still running" dialog | Yes | Brief part 8 |

## 3. Deviations: where the design system wins

| # | Design | We build | Rule |
|---|---|---|---|
| d1 | Trace in Atkinson Hyperlegible Mono | The platform monospace (`FontFamily.Monospace`) | DS 4.1 |
| d2 | Selected and hovered row corner 32 at Default, 26 at Compact | `extraLargeIncreased` (32) at both densities. Compose limits a corner to half the height, so a 52dp row is still a full pill, and a tall row at 200% stays a rounded rectangle, which is what the designer wanted | DS 5.1, UI-01 |
| d3 | Rows 2dp apart at Compact | 4dp at both densities | DS 6 tokens start at 4 |
| d4 | "Copy" as a `primary` text button | A tonal button (`surfaceContainerHigh`, as a control inside a sheet), at the sheet action height (56 / 40). The owner may overrule this; it would add a text button component | DS 11, DS 3.2 |
| d5 | Updating pill and banner motion are new | Built as drawn; they add to DS, they do not conflict | DS 7, 11 |
| d6 | Loading "kept long enough not to flicker" | Delay only, as `ScreenStateLayout` does now. A minimum display time is a later `core:ui` change if a real screen flickers | UI-06, DS 7 |
| d7 | Arabic sample names in the right-to-left frames | Superseded (owner, 2026-12-07; ADR 0012, Q3): the sample names get English and Arabic, as strings objects. It was: Sample names stay as data in the sample sources, not string resources. The screen's own words ("Sample items", "No items", "Reload", "Pick an item", "No text yet", the banner's words) are strings | UI-03 |
| d8 | Error message "Could not load" | Superseded by the owner (2026-12-03, UI-16): each failure has its own message and action (section 6, E1 to E6); "Something went wrong" only for a truly unknown failure. Final wording comes from step 21 | UI-16 |
| d9 | One-pane push with an added fade while sliding | The push as ADR 0004 decided and C23 built: new screen from the end edge, old one past the start edge, predictive back reverses it, cross-fade with reduced motion; no added fade | ADR 0004, DS 7 |

## 4. The designer's answers to the brief's 14 questions

| # | Question | Designer's answer | Accept? |
|---|---|---|---|
| 1 | Shell or bare | Bare, top bar only | Yes |
| 2 | Title and names | "Sample items"; names changed (Q15) | Yes, see Q15 |
| 3 | Empty-state actions | List "Reload", detail "Back" | Yes. "Reload" reuses the `Retry` intent |
| 4 | No item open | Placeholder "Pick an item" | Yes |
| 5 | Back on two panes | `ic_back` closes the detail; Escape on desktop | Yes. Needs the open-detail fix (L5) and Escape handling (L6) |
| 6 | Selected row | `primaryContainer` pill | Yes, corner per d2; mechanism b3 |
| 7 | Detail loading | Whole pane under the top bar, top bar stays | Yes; title per b4 |
| 8 | Banner placement | Top, above everything including scrims | Yes; superseded for sheets and dialogs by d21 (owner, 2026-12-04): an open Material sheet or dialog covers the banner |
| 9 | Details and Copy | Sheet or dialog with time, type, message, trace, "Copy", plus a dialog close button | Yes; Copy per d4, width b7 |
| 10 | Several crashes | Count in the banner, "Crash records" newest first | Yes, from an in-memory list (b2) |
| 11 | Dismiss | Hides the banner, keeps the record; a later crash shows it again | Yes; only a different crash brings it back, a repeat only counts (ADR 0010, owner answer 3) |
| 12 | "Debug" label | Drawn on both, noise on the banner | No label anywhere (owner, b8) |
| 13 | Focus and announcements | No focus on appear, polite live region, Escape dismisses when focused | Yes |
| 14 | Compact in a narrow window | 1280 x 800 only | Yes (F16 stays open) |

The designer's new questions:

| # | Question | Answer |
|---|---|---|
| 15 | Leading letter with "Sample item A" to "E" | Use the designer's five names (Amber to Ember sample), with a one-line text each (L1) |
| 16 | Circle size at Compact | 32, already accepted in the density review |
| 17 | Closing the record dialog | Keep `ic_close`, spoken "Close" |
| 18 | Dialog width at Default | b7 |
| 19 | Copy feedback | b6 |
| 20 | Pane separation | Gap only, accepted |
| 21 | Detail card width | No maximum for this temporary slice |
| 22 | Push on one pane | Already decided in ADR 0004 (b9); the added fade is not used (d9) |
| 23 | Keyboard | Accepted. The scene already moves focus into a detail that opens (owner, 2026-11-30), which matches "Enter opens and focus moves into it" |
| 24 | Scroll bar | Accepted, 6dp `outline` thumb, desktop only (a7) |
| 25 | Trace block colour | Accepted, `surfaceContainerHigh` |
| 26 | Banner offset | Accepted, 8 |
| 27 | Tablet portrait | Not needed: the phone layout with the 24 margin |

Accepted additions to record in `DESIGN_SYSTEM.md` after the owner answers: a1 list pane 320 at
Default (280 at Compact is there); a2 pane gap 16 / 12 with no divider; a3 the placeholder pane;
a4 the leading letter circle 40 / 32; a5 the non-interactive label chip 32 / 28; a6 the updating
pill 32 high with a 20 indicator; a7 the desktop scroll bar; a8 the debug error banner and crash
record (debug builds only), with the banner and sheet motion. a5 (label chip) is dropped (b8).
b9 (ADR 0004's push) is recorded in DS 7 (2026-12-03); the rest after step 21.

## 5. Put to the owner (answered 2026-12-03, see the end)

| # | Point | Options | Recommendation |
|---|---|---|---|
| b1 | What feeds the banner. `CrashHook` ends the process on Android and iOS after recording, so a real crash there never reaches a banner | (a) desktop uncaught crashes only (thread hook and the window handler); (b) (a) plus the failures the Store already catches and reports to `StoreConfig.onFailure` (MVI-07, MVI-08), on every platform; (c) (b) plus last run's saved crash at the next start on phones | (b). (c) belongs with the developer settings screen (plan section 0, item 16) |
| b2 | Several crashes. `CrashRecorder` keeps one record, replaces the older one, writes nothing when logging is off, and `CrashReports.dismiss()` deletes it | (a) an in-memory list of this run's crashes, debug builds only, written to whether or not logging is on; saving unchanged; (b) change the saved record to keep several (ADR 0008 changes); (c) the banner shows only the latest | (a). Dismiss only hides; nothing is deleted |
| b3 | The selected row. The list cannot see which detail is open, or that Back closed it | (a) `:composeApp` gives the list a read-only "open item" stream derived from the back stack, through an interface in `feature:demo:api`; the list State holds `openItemId`; (b) the list remembers what it opened (wrong after Back); (c) no highlight in the slice | (a), confirmed by the architect first, because the first real list-detail feature copies it |
| b4 | Detail title before the item loads | (a) Back only until loaded; (b) the route also carries the name | (a). NAV-01 keeps routes to ids, and features load from the source of truth |
| b5 | Detail of an id that does not exist (today `NotFound`, shown as Empty) | (a) the error state; (b) the empty state with no name; (c) close the detail | (a). No new copy or path, and the sample data never hits it |
| b6 | Copy feedback (Q19) | (a) the button reads "Copied" for 2 s; (b) a toast once the toast host exists; (c) nothing | (a) |
| b7 | Record dialog width at Default density (Q18). DS 11 says 312, DS 6.1 says 480 at Compact | (a) 480 at both densities; (b) 560; (c) the sheet on tablets too | (a) |
| b8 | "Debug" label on the banner (Q12) | (a) only on the list's top bar; (b) both | (a) |
| b9 | Push motion on one pane (Q22). Designer's proposal: enter from the end edge on the default spatial spring while fading; cross-fade with reduced motion | (a) accept and add to DS 7 for every one-pane push; (b) the platform default for now | (a). Put to the owner as "phone slide-in as the rule with fade on reduced motion", which is ADR 0004's push (owner, 2026-11-30; C23). The designer's always-on fade was not put to the owner and is not used (d9) |
| b10 | Compact density is not built (no density profile in `core:designsystem`) | (a) build at Default now, Compact when density is built; (b) build density first | (a) |

## 6. What the C34 logic needs to change

The C34 non-UI part exists: list (`Load`, `Retry`, `Open`; effects `ItemGone`, `LoadFailed`) and
detail (`Load`, `Retry`, `Back`; effect `LoadFailed`), with all four phases. Changes, assuming the
recommendations above:

| # | Change | Where | Rule |
|---|---|---|---|
| L1 | `DemoItem` gains `line` (the row's second line). Both sample sources hold the same five ids, Amber to Ember sample. One item has no text, so the empty detail can be seen in the running app | `DemoItemSource`, `DemoDetailSource` | MVI-04 |
| L2 | Detail Empty means "item found, no text": `Loaded` with a blank text goes to `Empty` and keeps `detail`, so the name shows. `NotFound` becomes the specific failure E3 ("removed", Back to list), not Empty and not a generic error. Reducer table updated | `DemoDetailReducer`, its test | MVI-06, UI-16 |
| L3 | The list's empty "Reload" sends `Retry`; its doc says so. No new intent | `DemoListContract` | MVI-12 |
| L4 | Selected row (b3 a): `DemoListState.openItemId: String?`; a start intent `ObserveOpenItem` (policy `Once`) collecting the app's stream; partial `OpenItemChanged(id)`. The app implements the stream from the back stack | `feature:demo` api and impl, `:composeApp` | MVI-09, MVI-12, MVI-13, NAV-02 |
| L5 | Opening an item while a detail is open replaces it, so Back returns to the placeholder, not the previous item. Today `openDetail` pushes a second detail | `AppDemoNavigation`, its test | NAV-02 |
| L6 | Escape closes the open detail on two panes, wherever focus is. The detail screen alone cannot see Escape while focus is in the list, so the list-detail scene handles it through the back event | `AppListDetailSceneStrategy` | NAV-03 |
| L7 | Specific failure kinds in State (E1 to E6 below) instead of `ScreenError.Unexpected` for everything. The Processor maps the source's `AppError` (`NotFound` to "removed", the rest to the screen's own "did not load"); only a thrown exception (`failureOutput`) is the unknown failure | both features | UI-16, MVI-07 |
| L8 | `ItemGone` and `LoadFailed` stop being Effects. Each now carries an action, so the user must see it: it becomes a `notice` field in State, cleared by a `DismissNotice` intent or by its action, and shown as an Error toast when the toast host exists. Until then the entries show nothing and log it; the build of these two waits for the toast host | both features | MVI-10, UI-11, UI-16 |
| L8a | Refresh: nothing in the design starts a refresh while content shows, so `isRefreshing` and the refresh notice cannot happen in the running app. They stay covered by tests and the refreshing preview. No new intent | none | MVI-02 |
| L9 | Screens: `DemoListScreen` and `DemoDetailScreen` take `(state, onIntent, modifier)`, render through `ScreenStateLayout`, with UI-07 previews; the entries show them. Each overrides the error slot to show its own failure's message and action. No "Debug" label | both features | MVI-14, UI-06, UI-07, UI-16 |
| L10 | Start route becomes `DemoListRoute`; the gap demo (`DemoRoute`, its screen, ViewModel, lab, `sketch` and `candidate` packages and their tests) is deleted in its own commit | `feature:demo`, `:composeApp` | owner, 2026-12-02 |

Failures in the slice (UI-16). The wording below was the draft for step 21; the final wording,
and the step 21 changes to this list and to the build order, are in `REVIEW-21.md`.

| # | Failure | Where shown | Draft message | Action |
|---|---|---|---|---|
| E1 | List did not load, nothing shown | List error state | "Items did not load" | "Try again" (`Retry`) |
| E2 | Detail did not load, nothing shown | Detail error state, Back in the top bar | "Item did not load" | "Try again" (`Retry`) |
| E3 | The open item no longer exists | Detail, in the error slot | "This item was removed" | "Back to list" (`Back`) |
| E4 | A tapped row's item no longer exists (was `ItemGone`) | Error toast over the list | "This item was removed" | "Reload" (`Retry`) |
| E5 | Refresh failed while items or the detail are shown (was `LoadFailed`) | Error toast; content stays (MVI-02) | "Items did not update" / "Item did not update" | "Try again" (`Retry`) |
| E6 | Truly unknown failure (an exception the Processor did not expect) | The screen's error state | "Something went wrong" | "Try again" |

`ScreenError` in `core:mvi` holds only `Offline` and `Unexpected` and carries no text, and MVI-01
needs a non-null `ScreenError` in `Error`. Recommended: `ScreenError` gains an open case that a
feature implements with its own sealed failure kinds, which its error slot maps to strings; the
default slot keeps the generic message. This is a core contract change, so the architect confirms
it before L7.

New logic for the banner (not in C34):

| # | Change | Rule |
|---|---|---|
| B1 | An in-memory crash list for this run (b2), fed by `DesktopCrashHook`, by the window-root `WindowExceptionHandlerFactory` (plan section 0, item 14, which adds the KT-02 exception text and allowlists that one file), and by `StoreConfig.onFailure` (b1). Superseded 2026-12-03, ADR 0010: no window handler; the sources are `DesktopCrashHook` and `StoreConfig.onFailure` only | KT-02, MVI-08 |
| B2 | Banner State held at the window root: the crashes, whether the banner is shown, whether the record is open. Intents: dismiss, open details, close details, copy. It is State, not an Effect, because it must be seen. Which store holds it is for the architect | MVI-10 |
| B3 | The banner line, the record and Copy use the masked message (`MessageMasker`), as the saved report does. Copy gives time, type, message and trace | SEC-01 |
| B4 | No "Debug" label (b8). Debug builds only, switched on at the window root with `BuildInfo.isDebug`. Whether release builds leave the code out or only never show it is for the architect; until checked it goes in `UNVERIFIED.md` | PROC-05 |
| B5 | The banner takes no focus when it appears, is a polite live region, and Escape dismisses it when it has focus | A11Y-03 |

## 7. Components we lack

Nothing below exists yet in `core:designsystem` (today: `AppButton`, `OnCardAppButton`, `AppIcon`,
`AppText`, `AppTextField`, `AppSwitch`, `AppScaffold`, `AppProgressIndicator`,
`AppPicturePlaceholder`, the list-detail scene). Each is built once, sized from tokens (UI-01),
with minimum heights (UI-15) and the 48 / 40 target (A11Y-01).

| # | Component | For |
|---|---|---|
| c1 | `AppTopBar`: title, optional leading back button, trailing slot; 64 / 48 | List, detail |
| c2 | `AppIconButton` with its tooltip on desktop (`AppTooltip`, density review c3) | Back, Dismiss, Close |
| c3 | `AppListRow`: leading slot, title, line, trailing `ic_forward`, selected pill, state layers | List |
| c4 | Leading letter circle | List |
| c5 | `AppCard`: `surfaceContainer`, `extraLarge`, padding 16 / 12 | Detail |
| c7 | `AppUpdatingPill` | Refreshing |
| c8 | `AppBanner` in the failed-save banner pattern; also used later by forms | Banner |
| c9 | Scene changes: a placeholder slot for the empty detail pane, list pane 320 / 280, margins and gap from tokens, Escape (L6) | Two panes |
| c11 | `AppBottomSheet` and `AppDialog` | Crash record |
| c12 | A monospace code block that scrolls both ways, with `AppScrollbar` on desktop | Trace |
| c13 | The density profile (density review c1), separate work | Compact sizes (b10) |

## 8. Build order

Updated by step 21: see `REVIEW-21.md` section 8.

Now, at phone and tablet sizes (Default density):

1. The architect confirms the open-item stream (b3, L4), the specific failure contract (L7) and the
   banner's window-level State and release exclusion (B2, B4).
2. `core:designsystem` pieces: c1 to c5, c7 and c9, with tests and previews, at Default density.
3. Logic L1 to L7, with reducer and navigation tests. L8 (notices as State) can be written and
   tested now; its toasts wait for the toast host.
4. The two screens and their previews (L9), Escape (L6). The one-pane push already exists in the
   host (ADR 0004, C23).
5. Start route to the proof list; delete the gap demo (L10), one commit.
6. Banner logic: the crash list and the window exception handler with its KT-02 allowlist (B1), the
   banner State and wiring (B2 to B5); then c8, c11 and c12 at Default sizes.

Waits for design step 21 (desktop sizes and final failure wording). Step 20's desktop frames are not
built from; step 21 supersedes them:

7. Compact sizes for every component and screen above, built from step 21's results once they are
   reviewed, with the density profile (c13). Desktop-only details: hover, tooltips, scroll bar, the
   480 record dialog.
8. Final wording for E1 to E6 from step 21 (the draft strings are used until then).

Waits for the toast host: E4 and E5 on screen.

Last: update `DESIGN_SYSTEM.md` (a1 to a4, a6 to a8, b7), the plan's C34 row and `UNVERIFIED.md`.

## 9. Not verified

- 72 of the 87 PNGs were not opened; the HTML sheets were not opened.
- The motion is stills only; nothing was animated.
- The Arabic is a machine draft.
- Whether Compose can catch every window crash through `WindowExceptionHandlerFactory` on the
  shipped version, and what Android and iOS allow after an uncaught exception, was not checked.
- Escape through the scene's back event (L6), and observing the back stack from `:composeApp`
  (L4), were not tried.
- Trace class names: the frames use an invented `example.` package and name no class of this app.

## Owner decisions (2026-12-03)

| # | Decision |
|---|---|
| b1, b2, b3, b4, b6, b7, b9 | As recommended (owner, 2026-12-03). b3 still needs the architect's confirmation of the mechanism. b9: the owner was asked "phone slide-in as the rule with fade on reduced motion" and accepted it (2026-12-03). That is ADR 0004's push (owner, 2026-11-30; built in C23), with a cross-fade only under reduced motion; it is recorded in `DESIGN_SYSTEM.md` section 7. The designer's always-on fade while sliding was not put to the owner and is not used (d9: ADR 0004 wins) |
| b5 | Not the generic error. Owner: "we need to try and avoid generic errors as much as possible and have meaningful error messages". A missing item gets its own message and a fitting action ("This item was removed", "Back to list"). The same applies to every failure in the slice (E1 to E6); "Something went wrong" only for a truly unknown failure. Recorded as UI-16 in `standards.md` and in `DESIGN_SYSTEM.md` section 11, Error state |
| b8 | Owner: "no need for such label". No "Debug" label anywhere, list or banner |
| b10 | Owner: "we need desktop sizes and whenever you ask for designs include it. for now put a prompt in the design folder with 21 as index so I can work with the design agent on it. work on what you can until the desktop designs are ready". Design step 21 (`21-proof-slice-desktop`) redraws step 20's 1280 x 800 Compact frames with these decisions and adds narrow and 1440 x 900 windows, the failure states and the toasts; desktop sizes are built from its results, and step 20's desktop frames are superseded for building. Every screen brief written from 2026-12-03 includes desktop Compact-density frames (`DESIGN_SYSTEM.md` section 7, design briefs plan) |
| d10 | Top bar side padding, a deviation from `HANDOFF.md` section 2.1 ("side padding is the screen margin"). Owner, 2026-12-03: "Follow the frames". The frames put the bar's content 16dp inside its own pane on phone and tablet alike (tablet: list pane 16 to 336, title at 32; detail Back at 364, card at 368), so `AppTopBar` keeps 16dp side padding inside its pane (Back's 48dp button starts 4dp before that edge, the title 8dp after the button), and the wider margin of a larger window comes from the list-detail scene around each pane (plan C34 step 8). Built in C34 step 4 |
| d11 | The letter circle in a selected row. Asked: "the design text says the circle is the plain grey-ish surface colour, but the frames draw it as a light tint of the selected highlight's colour". Owner, 2026-12-03: "Follow the frames". In a selected row the circle is `onPrimaryContainer` at 12% over the `primaryContainer` pill, with an `onPrimaryContainer` letter, as measured in both themes (light (166, 211, 205), dark (47, 96, 92)); `ContrastTest` checks the letter on it as text. Recorded in `DESIGN_SYSTEM.md` section 11, List row (a4). Built in C34 step 5 |
| d12 | How the placeholder leaves and returns. Asked: "before any item is opened, the right pane shows a placeholder. When you open an item, how should the placeholder leave?" Owner, 2026-12-03: "Slide like a detail". The placeholder moves exactly as a detail does: with full motion it slides out towards the end edge while fading as a detail enters, and slides back in from the end edge when the detail closes; with reduced motion it cross-fades in place. Built in C34 step 8 |
| d13 | Where a sliding detail is clipped. The frame `proof-detail-opening-mid-light-desktop` draws the sliding card running to the window's edge, past its pane. Owner, 2026-12-03: "Window edge". The sliding detail is clipped at the window edge, not at the pane edge, so it runs through the scene's margin while it moves. Built in C34 step 8 |
| d14 | Banner (c8): the gap between the icon and the text. Measured on `proof-banner-collapsed-light-phone.png` (360 wide, Default): icon box ends at 56, text starts at 68. 12dp, `x3`; main session's call, 2026-12-04, under the owner's standing "Follow the frames" (d10, d11); not an owner decision. Built in C34 step 27 |
| d15 | Banner: where Dismiss sits. Measured on `proof-banner-collapsed-light-phone.png` (360 wide, Default): the 48dp button at 288 to 336 and 16 to 64 of a banner at 16 to 344 and from 8. Inset 8dp, `x2`, from the banner's top and end edges, inside the 16dp padding; main session's call, 2026-12-04, under the owner's standing "Follow the frames" (d10, d11); not an owner decision. Built in C34 step 27 |
| d16 | Banner: how the icon aligns. Centred on the title's first line; the frame also centres that line on Dismiss (both at 40), so the title starts 20dp from the top at 100%; main session's call, 2026-12-04, under the owner's standing "Follow the frames" (d10, d11); not an owner decision. Built in C34 step 27 |
| d17 | Banner: the detail line. Straight under the title in the text column, with no gap (0dp): the frame measures about 2dp from the title to the line, so the line sits about 2dp higher than drawn; main session's call, 2026-12-04, under the owner's standing "Follow the frames" (d10, d11); not an owner decision. Built in C34 step 27 |
| d18 | Banner: the gap above the second row on a compact window. The frame measures about 2dp from the title to the line and 4dp from the line to the action row, 6dp in all; with d17's 0 the whole 6dp, `x1Half`, goes under the line, so the action row lands exactly where the frame draws it (at 98); main session's call, 2026-12-04, under the owner's standing "Follow the frames" (d10, d11); not an owner decision. Built in C34 step 27 |
| d19 | Banner: the action ("Details") on the second row is end-aligned, its end 16dp in, on the content edge (328 in the frame); main session's call, 2026-12-04, under the owner's standing "Follow the frames" (d10, d11); not an owner decision. Built in C34 step 27 |
| d20 | Banner: the text column fills the space between the icon and Dismiss; long text wraps and is never cut. `AppBanner` is the card alone: the 8dp offset under the top inset, centring, the 560dp maximum width and the motion are the step 32 overlay's. API `AppBanner(title, dismiss, modifier, line, action)` with `ic_warning` fixed; main session's call, 2026-12-04, under the owner's standing "Follow the frames" (d10, d11); not an owner decision. Built in C34 step 27 |
| d21 | Sheets and dialogs are Material 3's. Asked: "The debug crash record opens in a bottom sheet with a drag handle. We have to draw the sheet ourselves (Material's sheet would cover the banner and toasts). Should dragging it down close it now?" Owner, 2026-12-04: "No don't build it yourself just use the ones M3 provide with the customizations needed". `AppBottomSheet` wraps `ModalBottomSheet` and `AppDialog` wraps Material's dialog; dragging down closes the sheet, as Material does. Each is its own layer, so while it is open the banner and toasts sit under its scrim: this supersedes "above scrims, sheets, dialogs" in row 8 of the brief's answers and in the design check above, and `DESIGN_SYSTEM.md` section 11's toast placement. Recorded in ADR 0007 and as UI-17 (the owner's rule of the same day for every component) |
| d22 | Sheet (c11): Close at Default density. The phone frame (`proof-banner-details-light-phone.png`) predates n4 and draws no Close; the 480 frame (Compact) draws a 36dp Close 16dp from the sheet's end, centred on the title's line. At Default it is the 48dp `AppIconButton` at the same 16dp from the end, with the title's first line centred on it; C34 step 28's call, 2026-12-04, under the owner's standing "Follow the frames" (d10, d11), for the main session to confirm; not an owner decision. Built in C34 step 28 |
| d23 | Sheet: a long title wraps and keeps 16dp (`x4`) from Close; not drawn; C34 step 28's call, 2026-12-04, under the owner's standing "Follow the frames" (d10, d11), for the main session to confirm; not an owner decision. Built in C34 step 28 |
| d24 | Sheet: the content starts 8dp (`x2`) under the Close row. Measured on the phone frame: the title's line centre at about 400 and the time's first line at about 432, so a 48dp row centred on the title ends at about 424, 8 above the time; the 16dp side and bottom padding is `HANDOFF.md` section 2.5's "Padding 16"; C34 step 28's call, 2026-12-04, under the owner's standing "Follow the frames" (d10, d11), for the main session to confirm; not an owner decision. Built in C34 step 28 |
| d25 | Sheet: the drag handle. The phone frame puts it 12dp below the sheet's top and the title row 16dp under it; Material's standard handle has a fixed 22dp above and below. Asked: "Material's standard drag handle has fixed 22dp space above and below; the design has 12 above … The sheet accepts our own handle in its handle slot (a 36×4 rounded Material Surface). Which?" Owner, 2026-12-04: "Our handle in M3's slot (Recommended)". `AppBottomSheet` passes a 36 x 4 Material `Surface` in `outlineVariant` with full rounding into `ModalBottomSheet`'s `dragHandle` slot, 12dp (`x3`) from the top and 16dp (`x4`) above the title row, so the title sits where the frame draws it. Material wraps the slot in a clickable node carrying the sheet's dismiss action, which screen readers use, so the handle keeps the name Material's own handle gives it, "Drag handle" (Material's Arabic "مقبض السحب"). Material's 640dp maximum width is kept; the sheet is used only on compact windows, narrower than that (C34 step 28's call). Built in C34 step 28 |
| d26 | Sheet: reduced motion. Asked: "With 'reduce motion' on, Material's bottom sheet can't fade in: it jumps into place (the dimmed background still fades). Changing that needs custom motion. Accept the jump?" Owner, 2026-12-04: "Accept the jump (Recommended)". With reduced motion `AppBottomSheet` jumps into place and its scrim fades; this replaces "Sheet and scrim fade" for Material's sheet in `DESIGN_SYSTEM.md` section 7. Built in C34 step 28 |
| d27 | Reworking the hand-built components onto Material 3 (UI-17). Asked whether the 7 hand-built components (top bar, icon button, list row, letter circle, card, updating pill, banner) should be reworked onto `TopAppBar`, `IconButton`, `ListItem`, `Card` and `Surface`. Owner, 2026-12-04: "Yes, after the sheet/dialog/code block (Recommended)". Planned as C34 steps 31a to 31g, one component per commit; `FocusRing` and the progress indicator's pulse stay as they are |
| d28 | Dialog (c11): the layout at Default density. The frames draw the dialog only at Compact (`proof-banner-count-details-light-desktop.png`, step 21's `proof-banner-copied-light-desktop.png`): 480 wide, 16dp padding, the 36dp Close 16dp in from the top and end with the title's line centred on it, the content about 12dp under the Close row and 16dp under the last content. At Default the same arrangement holds with the 48dp Close, and the content starts 8dp (`x2`) under the Close row, as in the sheet (d24); the Compact 12 is step 39's. The title row is shared with the sheet (d22, d23); C34 step 29's call, 2026-12-04, under the owner's standing "Follow the frames" (d10, d11), for the main session to confirm; not an owner decision. Built in C34 step 29 |
| d29 | Dialog: centred in the window, as Material's dialog places it; its width is set to 480 with the platform's default width turned off, so no platform narrows it; C34 step 29's call, 2026-12-04, under the owner's standing "Follow the frames" (d10, d11), for the main session to confirm; not an owner decision. Built in C34 step 29 |
| d30 | Dialog: scrim and motion. Asked: "Its dimmed background comes from the platform: black at 60% on desktop/iOS, the system dim on Android. The design asks 35% (light) / 55% (dark), and a ~200ms fade. Matching that needs small platform-specific settings per OS … Which?" Owner, 2026-12-04: "Accept the platform's (Recommended)". `AppDialog` keeps the platform dialog's scrim and transition; this replaces the record dialog's fade with the scrim, about 200 ms, in `HANDOFF.md`:215. Built in C34 step 29 |
| d31 | Code block (c12): its height cap. Asked: "The handoff text says 'at most about half the window height', but every design frame draws it much shorter (~150–210dp, about a quarter of the window). Which cap?" Owner, 2026-12-05: "Follow the frames: ~208dp (Recommended)". `AppCodeBlock` grows with its text up to a fixed 208dp: 12 lines of 16 and its 12dp padding, as the phone frame draws it (`proof-banner-details-light-phone.png`, 512 to 720). This replaces `HANDOFF.md` section 2.5's "at most about half the window height". Built in C34 step 30 |
| d32 | Code block: scrolling from the keyboard; narrows question 23 for the block. First asked: "Debug crash record's stack-trace block: with the keyboard only, Page Up/Down scroll it up and down, but nothing scrolls it sideways, so the end of a long trace line can't be seen without a mouse/touch. … Which?" Owner, 2026-12-05: "Try a read-only text field". Tried in C34 step 30 with Material's `BasicTextField`, both its value and its state forms, read-only and with no key handling of its own, in JVM host tests: the arrow keys and End move its caret, but a read-only field follows the caret in neither direction, inside outer scroll containers or with the height cap on the field and its own scroll; only an editable field follows it, both ways. Then asked: "Trace block keyboard scrolling: the read-only text field doesn't follow its cursor (tested both ways). Compose only scrolls to the cursor when the field is editable. Options now?" Owner, 2026-12-05: "Page Up/Down + Copy (Recommended)". `AppCodeBlock` stays Material's `Text` in a focusable block with the focus ring, named by its label for screen readers ("Stack trace", `HANDOFF-21.md`:257): from the keyboard Page Up and Page Down scroll it down and up, a viewport at a time, as Compose's scrollable does, and arrow keys do not scroll it; only a pointer (mouse, trackpad, touch) scrolls it sideways; Copy gives the full text. No key handling is written (UI-17). Its direction, asked: "Should the stack-trace block in the debug crash record stay left-to-right when the app is in Arabic (right-to-left)?" Owner, 2026-12-05: "Yes, keep it LTR (Recommended)". The block reads left to right inside, in either layout direction, while a caller's modifier keeps the screen's direction. Built in C34 step 30 |
| d33 | Top bar (c1) on Material's `TopAppBar` (UI-17). Asked: "Top bar on Material's TopAppBar: at very large font sizes (200%) a long title wraps and the bar grows. Material's bar grows to exactly the title's height, so the wrapped title touches the bar's top and bottom … Which?" Owner, 2026-12-05: "Accept Material's (Recommended)". The answer also covers two smaller differences put with it: Material keeps 4dp between the title and the actions (before, none), so a long title wraps 4dp sooner when the bar has actions, and screen readers read the bar as one group. `AppTopBar` keeps its 64dp minimum, the title 16dp from the start, Back at 12dp with the title at 68dp, the last action 16dp from the end, no fill of its own and `onSurface` icons. Built in C34 step 31a |
| d34 | List row (c3, c4) on Material's `ListItem` (UI-17). Asked: "List row on Material's ListItem: when you select an item, its highlight pill would fade in over ~0.1–0.2s instead of appearing instantly (Material always animates it, also with reduce-motion on …). Everything else stays identical. Which?" Owner, 2026-12-05: "Accept the quick fade (Recommended)". `AppListRow` and `LetterAppListRow` keep every other value: 64dp minimum, 16dp sides and 8dp above and below, the circle, name and forward icon where they were, centred at any height, the 32dp pill corner in every state, one button read as the name then the line, and a selected state only when selected. Built in C34 step 31c |
| d35 | Card (c5) on Material's `Card` (UI-17). Asked: "Card on Material's Card: it looks identical, but on desktop, screen readers (Windows/macOS) may announce 'group' when entering a card, because Material marks it as a container … Which?" Owner, 2026-12-05: "Accept Material's (Recommended)". `AppCard` keeps every value it had: 720dp at the most at the start, the card padding, `surfaceContainer` with `extraLarge` corners, no shadow, content in `onSurface`, no role, name or action. Material's `Surface` sets the container flag; in the Compose 1.12 sources only the desktop accessibility bridge reads it (as a group box), not Android or iOS. The sheet, dialog and code block, already on Material surfaces, do the same (`UNVERIFIED.md`). Built in C34 step 31e |
| d36 | Banner (c8) and updating pill (c7) on Material's `Surface` (UI-17): taps. Asked: "Banner on Material's Surface: today a tap on the banner's text or icon passes through to whatever is behind it … Material's Surface keeps those taps … The 'updating' pill shipped this way already (step 31f), unreported. Which, for both?" Owner, 2026-12-05: "Accept Material's (Recommended)". A tap on `AppBanner` outside Dismiss and its action, and a tap on `AppUpdatingPill`, stays on it and reaches nothing behind. Both nodes are marked containers by Material's surface; each carries its text, so desktop screen readers still read it as a label (as for d35). The banner keeps d14 to d20, its merged text and its polite live region. The top bar (31a, Material's `TopAppBar`) and the card (31e, Material's `Card`) keep taps the same way, which their steps did not record; asked: "Does your 'Accept Material's' tap answer cover them too?" Owner, 2026-12-05: "why would something be behind the topbar or the card? I think it is okay like this" (nothing sits behind them today; it would matter only if content scrolled under the bar), taken as acceptance. Built in C34 steps 31f and 31g; the bar's and the card's tap tests added in 31g |
| d37 | Compact top bar and icon button with its tooltip (c1, c2; `HANDOFF-21.md` 3.2; DS 6.1). Bar 48dp minimum, title 20 / 24 (step 35), Back's 36dp circle 8dp in and the title 6dp after it, the last action's layout 12dp from the end, all measured on `proof-detail-content-light-desktop`. Icon button 36dp with a 20dp icon in Material's 40dp target (A11Y-01, step 35); `AppIcon` one step smaller at Compact (16, 20, 40). Tooltip `AppTooltip` on Material's `TooltipBox` and `PlainTooltip`, Compact only: 500 ms of hover through a wrapper on Material's tooltip state, at once on keyboard focus, 24dp high, `bodySmall`, 4dp from the circle. Small choices taken and logged for the owner's review in `docs/DECISIONS-TO-REVIEW.md` (owner, 2026-12-05): S1, a title without Back starts at Material's 16dp, not the frame's 12; S2, Material's placement, above when there is room, else below; S3, a focus-shown tooltip hides after Material's ~1.5 s; S4, screen readers announce the tooltip and the control gets a "Show tooltip" action, as Material does. A mouse click in the 2dp ring around the circle misses, as on Material's own icon button; a touch lands. Built in C34 step 36 |
| d38 | Compact list row, letter circle, card and updating pill (c3, c4, c5, c7; `HANDOFF-21.md` 3.1, 3.2; DS 6.1). Row 44dp minimum with one line and 52dp with two (DS 6.1), 12dp side padding, 12dp between circle, text and forward icon (Material's own gap), circle 32, forward icon 20 (step 36's icon sizes); the frame's row start 12 and name at 56 match. Hover is Material's 8% `onSurface` layer over the whole row, as DS 6.1 asks. Card padding 12 through `ThemeSpec.compactSpacing`, which keeps every spacing step and sets only the card padding and the 40dp target; margins, gap and pane width follow in step 38. The updating pill is unchanged at Compact (32 high, 20dp indicator, "The same" in the handoff). Taken, logged for review: the row's 6dp above and below at Compact (only seen at 200% text; the frames do not show it). Built in C34 step 37 |
| d39 | Compact spacing and the scene (c13; `HANDOFF-21.md` 3.2, 3.3; DS 6.1; owner S16, 2026-12-06). Role-named tokens in `AppSpacing` with one value per density; the steps keep their values. List pane 280 and gap 12; screen margin 12 / 16 / 24 and card gap 8 / 8 / 12 by window size. The scene puts `screenMargin - paneInset` outside each pane (it was `- x4`), `paneInset` being 16 at Default and 12 at Compact, so the content lands on the margin: measured on `proof-detail-content-light-desktop` (1280 wide), the list pane runs 12 to 292, the detail card starts at 316 in a pane that starts at 304, and ends at 1256. `DemoDetailScreen` takes its side and bottom padding, the gap above its card, the gap between blocks and the name-to-text gap (8, 6 at Compact) from tokens. Taken, logged for review in `docs/DECISIONS-TO-REVIEW.md`: S27, the card sits 4dp under the Compact top bar (measured: bar 48, card from 52; Default 8); S28, the block gap, between the updating pill and the card, stays 8 at Compact because no frame draws it; S29, one-pane windows keep today's margins until a one-pane scene exists. Built in C34 step 38 |
| d40 | Compact Close on the sheet and the dialog (c11, n4; `HANDOFF-21.md` 3.5; DS 6.1). Close is a 36dp circle in a 40dp target. Measured on `proof-banner-count-details-light-desktop` (the dialog, 480 wide): the circle's centre is 34dp under the dialog's top and its right edge 16dp from the end, the title's centre on it. So the circle keeps the place the 48dp one has at Default and the target reaches 2dp past the padding; the row is as tall as the target, 40dp, and the content is 8dp under it. Padding stays 16 at both densities and the dialog 480 wide. Built in C34 step 39 |
| d41 | Compact banner and the code block's scroll bar (c8, c12; `HANDOFF-21.md` 3.4, 3.5; a7). The banner: padding 12 (the card padding), icon 20, text 12 after the icon, Dismiss's circle 8 from the top and end edges (as at Default) in a 40dp target, so the layout takes 2dp off its distances to the circle; the action 12 before and 12 after to Dismiss's circle, "Details" 40 high (the target). Measured on `proof-banner-collapsed-dark-desktop`: the icon's box at 12 and the text at 44, the circle's centre 8 from the end, and 12 between "Details" and the circle; the frame's own height of 64 holds the removed "Debug" label, so 62 (12, 20, 18, 12) is used. The two-row form on a narrow window has no Compact frame; it follows the same distances. The scroll bar: a 6dp `outline` thumb, 4dp from the right edge and the bottom edge, 8dp from the ends, measured on the same frame as the dialog's trace (thumb 854 to 860 of a block from 416 to 864, from 8dp down); drawn only at Compact density and while the text overflows, over the block, in `AppScrollbars.kt`. Built in C34 step 39 |
| d42 | Compact previews and the list screen on role tokens (c13; owner S16, 2026-12-06). `PreviewConfig` gains `Compact`, the desktop's Compact density in the light theme, so the primary state of every screen and the one state of every component draws at Compact: 5 + 2 (n - 1) previews for a screen with n states (ADR 0007). `DemoListScreen` and its placeholder take the row gap (4), the block gap (8, under the updating pill), the section padding (24) and the section gap (16) from new tokens, with no different Compact value, because no frame draws one: the rows are 4 apart in `HANDOFF-21.md` 3.1, and DS 6.1 gives the section gap as 16. Taken, logged for review in `docs/DECISIONS-TO-REVIEW.md`: S39, section padding stays 24 at Compact and Compact previews are light only. Built in C34 step 40 |
| d43 | Navigation pill, quick-log button and extended button (P1 DS1, step A; app-shell 03-a5, 03-b2; DS sections 6, 6.1, 9.1). The pill wraps Material's `HorizontalFloatingToolbar` (UI-17): `surfaceContainerHighest`, `full` corners, level 3 shadow, 64 high at both densities; its items are Material's `ShortNavigationBarItem` with the icon at the start (owner, 2026-12-07: "Material item, 40dp"), so tabs with selected state and the label as the name; the selected one has a `primaryContainer` indicator 40 high (36 at Compact) with its filled icon and `labelLarge` label, the others are icon-only in `onSurfaceVariant`. Material's toolbar keeps its own 64 minimum height, so the pill is 64 at Compact too (owner, 2026-12-07: "64dp on desktop too"; DS 6.1 amended). At 200% text the labels are dropped and stay in the semantics. The quick-log button wraps `FloatingActionButton`: 64 with `largeIncreased` corners (Compact 48, `large`), `primary` on `onPrimary`, `ic_add`; the extended one wraps `ExtendedFloatingActionButton`: 56 (Compact 40, `medium`). Taken, logged for review: S52 to S55 in `docs/DECISIONS-TO-REVIEW.md`. The rails follow in step B |
| d44 | Floating and docked rails (P1 DS1, step B; app-shell 03-b1; DS 9.3, 6.1). Both wrap Material's `WideNavigationRail` (UI-17), collapsed and expanded, with `WideNavigationRailItem`: width and corners by parameter, the indicator by `indicatorPadding` (56 x 32 at Default, 48 x 28 at Compact), the docked item 56 high (Compact 36). The Compact floating rail is 72 wide (owner, 2026-12-07), because Material keeps 20dp of item padding and 64 left a 44-wide indicator. Taken, logged for review: S58 to S62 in `docs/DECISIONS-TO-REVIEW.md`. Built in P1 DS1 step B |

Implementation choice, not an owner decision (C34 step 5): the list row's top and bottom padding is 8dp, the `x2` spacing token. No document gives it; the frames allow at most 10dp at 100% (a 64dp row holding 44dp of text) and show about 6dp in the 200% frame, and 8dp is the token in that range.

Implementation choices, not calls (C34 step 27): the banner's one-row form on wider windows is drawn only at Compact density (`proof-banner-collapsed-dark-desktop.png`). There the icon, text, action and Dismiss are centred on the row, Dismiss sits 8 from the end and the action 12 before Dismiss. At Default the step uses the same centring and d15's 8dp, and puts 16dp (`x4`) before and after the action, one step up from the frame's 12, as DESIGN_SYSTEM section 6.1 makes each Compact spacing one step down; the text keeps 16dp above and below it.

Implementation choices, not owner decisions (C34 step 20): the placeholder ("Pick an item") uses the empty state's
24dp padding and 16dp gap, and the updating pill sits 8dp above the rows (the `x2` spacing token); no document gives
either value.

Implementation choices, not owner decisions (C34 step 21): the detail's card sits 8dp under its top bar (`x2`), as
the frames draw it, and the detail shows the same updating pill above the card while a refresh runs (L8a); no
document gives the detail's refreshing layout.
