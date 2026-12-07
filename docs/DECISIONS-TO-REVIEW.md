# Small decisions to review

The owner decided on 2026-12-05 ("Take recommendation, log for review"): for small detail choices, such as look and feel, Material defaults and internal behaviour nobody notices, the recommended option is taken and listed here. Anything bigger is still asked: data, scope, product behaviour, and wording users read. To overturn an item, say its id. The change then goes to the lane that owns that area.

| Id | Area | Decision taken | Alternative |
|---|---|---|---|
| S1 | Compact top bar (C34 step 36) | A title-only bar starts its title 16dp in. That is Material's minimum, against the frame's 12dp. With Back, the bar matches the frame. | Offset the title 4dp back, working around Material |
| S2 | Compact tooltip | Material's placement: above the control when there is room, otherwise below | Always below |
| S3 | Compact tooltip | A tooltip shown by keyboard focus hides after Material's ~1.5 s. One shown by hover stays until the pointer leaves. | Keep it while focused |
| S4 | Compact tooltip | Screen readers announce the tooltip as Material does (an assertive live region), and the anchor gets a "Show tooltip" long-press action | Silence the tooltip for screen readers |
| S5 | Haptics, Android | The view's own haptic feedback: no permission, and it follows the system touch-feedback setting | `Vibrator`, with the VIBRATE permission |
| S6 | Haptics | Tick: Android's clock tick and iOS's selection feedback. Confirm: Android's confirm and iOS's success notification. | Other platform effects |
| S7 | Haptics | The feature checks the Haptics switch and reduced motion before playing; the capability only plays | The capability checks them |
| S8 | Screen masking, iOS | In the app switcher, a plain cover in the app's background colour | A blur, or the launch screen |
| S9 | Screen masking | Off by default | On by default |
| S10 | People | Active person: the one selected, otherwise the first by position. Adding a person does not switch to them, and deleting the active person falls back to the first. | Switch to each newly added person |
| S11 | People | Names are trimmed, a blank name is refused, duplicates are allowed, and there is no length limit | Refuse duplicates, or set a length limit |
| S12 | Crash screen (step 32) | Its 9 strings and `kotlinx-datetime` ship in every build, release included. The strings are a few KB, and the P1 features need `kotlinx-datetime` anyway. The overlay code stays debug-only. | Move the strings and the dependency behind the debug flag |
| S13 | Crash screen | The "Repeated N times" line uses `bodyMedium` in `onSurfaceVariant`, under the message, and is translated in Arabic. The copied text stays English. | Another style, or English only |
| S14 | Screen masking, iOS | `core:designsystem` exposes a public read of the light and dark background colours so the iOS app-switcher cover (S8) uses them | The Compose root pushes the current colour to the masking class |
| S15 | Exit on Back (Android) | Draft wording "Press Back again to exit" (Arabic draft in UNVERIFIED); the second Back must come within the toast's 4 s | Other wording or time |
| S16 | Compact spacing | Features use role-named spacing tokens (text gap, section padding, card gap…) with one value per density; the x-steps keep their literal values | Remap every x-step one size down at Compact |
| S17 | Toasts | An Error toast without an action still takes the action place, because it stays until closed: a plain toast can show above it, and a newer action toast displaces it | Treat it as a plain toast |
| S18 | Toasts | With three toasts already waiting, a new plain toast drops the oldest waiting plain toast (by send order). A toast that stays until closed, an undo offer, or a toast pushed aside is never dropped; if nothing can be dropped the new plain toast is left out | Drop the oldest of any kind except Undo |
| S19 | Toasts | An undo offer pushed aside by a newer non-undo action toast (e.g. an Error) waits and returns; only a newer undo offer ends it (UI-11) | Any newer action toast ends it |
| S20 | Toasts | The toast card is Material's `OutlinedCard` (no shadow, 2dp border in the kind's colour) instead of `Snackbar`, whose fixed 6dp shadow and paddings break reviewed values. Borders: Confirmation `primary`, Warning `secondary`, Error `error`, others `outline`. At Compact every toast has a close button; at Default only toasts with an action or that stay. | `Snackbar` with its shadow and paddings as deviations |
| S21 | Toasts | A newer undo offer is always a new toast, even with the same message: the older offer ends and the newer one gets its own handle | Treat it as a repeat of the older offer |
| S22 | Navigation | `switchTo` and `activeDestination` live on the app's navigator class only, not on the shared `Navigator` interface features see | Put them on the interface |
| S23 | Crash screen | Closing the crash record returns focus to "Details" however it was closed (keyboard, mouse or touch) | Only after a keyboard close |
| S24 | Crash screen | If the banner was dismissed while the record was open, closing the record moves focus nowhere in particular | Move focus to the screen's first item |
| S25 | Illnesses | Illness and metric names follow the person-name rule (trimmed, blank refused); archived illnesses are read separately; Restore and new items go last; metric direction is stored as `none` for types without one; the unit is used only by Count | Other ordering or rules |
| S26 | Illnesses | The flare fields on an illness (flare threshold, calm days to end, good-day value) are added with the flare feature (D8), not with the first illness storage step | Add them now, unused |
| S27 | Compact spacing | The card sits 4dp under the Compact top bar (measured on the frame; no document gives it), against 8dp at Default | 8dp at both densities |
| S28 | Compact spacing | The gap between stacked blocks (e.g. the updating pill over the card) stays 8dp at Compact; no frame draws it | 6dp at Compact |
| S29 | Compact spacing | One-pane windows keep today's margins until a one-pane scene exists; HANDOFF's Medium 16 at Compact is applied then | Apply it now |
| S30 | Toasts | A toast's time grows with its text: +1 s per 40 characters beyond the first 40, on top of the larger of the base time and the platform's accessibility timeout | No growth, or another formula |
| S31 | Toasts | A toast action may carry an icon (Retry shows `ic_retry` at 18dp, HANDOFF 2.1) | Text-only actions |
| S32 | Toasts | Sizes: 56dp minimum height at Default (DS 6.1), 44dp at Compact; 8dp between a plain toast and an action toast below it | HANDOFF's 48dp |
| S33 | Toasts | Swipe to dismiss works only on plain toasts that hide by themselves; on desktop Material also accepts a mouse drag | Touch only |
| S34 | Toasts | Motion uses the app's spring motion for slide and fade, with no pause between one toast leaving and the next arriving; reduced motion jumps and fades | The sheet's 300/200 ms timing |
| S35 | Toasts | The toast icon takes the border colour; the action text takes the message colour (`primary` on neutral kinds); screen readers hear the kind ("Attention", "Problem", "Offline") before the message | Other colours, or no spoken kind |
| S36 | Dialogs | Dialog padding stays 16dp at both densities (HANDOFF 2.5, b7), not HANDOFF-21's 24dp at Default | 24dp at Default |
| S37 | Desktop scroll bars | At Compact, the code block shows a thin 6dp position bar (wheel, trackpad and keyboard scroll it); the bar itself can't be dragged | A draggable bar |
| S38 | Desktop scroll bars | Only the code block gets a scroll bar for now; the list and detail panes get one with the shell's desktop work | Add them now |
| S39 | Compact spacing and previews | Section padding stays 24dp at Compact; no frame draws it. Compact previews are light only. | Section padding one step down, 16dp; Compact previews also at 200% text |
| S40 | Data files (D2, D4, D5) | The illness templates are a Kotlin raw string (`BuiltInTemplates`), not a resource file: `core:data` has no resources plugin and a resource reader would need a new dependency. The seam is `JsonTemplateRepository(text)`, so moving the text to a resource later is a one-line change in `DataModule`. The same decision covers the tracker definitions (D4) and the starter tags (D5). | Resource files read through Compose resources, once the owner approves the dependency |
| S41 | Range aggregation | The range length counts both end days: 90 days or fewer is daily, 91 to 365 weekly, more than 365 monthly (named constants) | 366 as the monthly line, or one end day left out |
| S42 | Range aggregation | A week or month the range only partly covers is shown, with an `isPartial` flag; its span (start and end day) is the whole week or month, its value uses only the days inside the range | Cut the bucket to the range, or drop it |
| S43 | Range aggregation | A bucket with any value is shown; one with none is an explicit gap bucket with a null value, never a zero | A minimum number of days per bucket (a Q14 threshold) |
| S44 | Range aggregation | The caller passes the locale's first day of the week (Monday to Sunday) and plain epoch days; the analysis module has no date library, so months use its own calendar arithmetic | Add kotlinx-datetime to the analysis module |
| S45 | Range aggregation | Several samples on one day are averaged into the day's value first, and a bucket is the mean of its days' values, so a day with many entries does not outweigh one with a single entry | Mean of all samples in the bucket |
| S46 | Crash record Copy | The clipboard call is `LocalClipboardManager.setText`, which is deprecated, with a compile warning: common code cannot build a text `ClipEntry` for `Clipboard` | Platform code for each target, which ships in release |
| S47 | Crash record Copy | The Copy button sits at the top of the record's content, above the entries, so a long trace does not hide it | Below the entries, or beside the title |
