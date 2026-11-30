# Foundation design: review against the code

- Date: 2026-11-30.
- Design: brief 2, `docs/designs/briefs/2026-11-29-foundation.md` (file dated 2026-11-29), answered
  by the hand-off in this folder (`HANDOFF.md`, dated 2026-11-30).
- Code compared: `core:designsystem` and `core:ui` at `fe902e9`.
- Status: report only. No code has changed. Every item in the (b) list and in the question list
  needs the owner before code follows it (PROC-01, UI-13).

Classification used below:

- **(a)** The design agrees with `DESIGN_SYSTEM.md` (DS) and the brief, and the code does not. The code
  should change.
- **(b)** The design departs from DS, the brief or `standards.md`, or the design depends on an open
  question. The owner decides. Where code would follow, that is noted.
- **(c)** A new component or icon. The design introduces it and no code exists yet. Each one has a
  proposed owning commit.

Question numbers are the hand-off's, Q1 to Q20 in `HANDOFF.md` section 5. Brief part 9 questions are
written "brief Q1". DS open decisions are written "DS 15.n".

## 1. What the design pack holds

The pack is the `02-foundation/results` folder: 37 files. One of them is a zip, and every file in
the zip is byte-identical to the loose copy, so it adds nothing.

| Kind | Files | Copied here |
|---|---|---|
| Hand-off notes | `HANDOFF.md` (deviations 1 to 27, questions 1 to 20, spoken labels, motion, not verified) | Yes, unchanged |
| Frames | 22 static HTML artboards in `frames/`, no image export (see below) | No |
| Icon masters | `icons/svg/ic_remove.svg`, `ic_sleep_quality_1.svg` to `_5.svg` | Yes, `icons/svg/` |
| Vector drawables | `icons/xml/` with the same six names | No. They are code and belong in the code commit (section 6) |
| Icon preview | `icons/preview.png`: 24 and 48px, light and dark, default and active colour | Yes, `icons/preview.png` |
| Archive | `02-foundation-results.zip` | No |

The frames are `tokens-colour`, `tokens-type`, `tokens-shape`, `components-severity`,
`components-cards`, `components-controls` and `components-overlays`, each in `-light` and `-dark`.
There are also `sample-content-light`, `-dark`, `-light-rtl` and `-light-rtl-indic`, plus
`components-rtl-light`, `components-200-light`, `compare-primary-orange` and
`icons-preview-components`.

The frames arrived only as HTML. The hand-off says image exports must be made from the design
canvas (Share, then Export). The brief asked for "an export of the frames", so PNG or PDF exports
are still owed for this folder. Until they arrive, the frames are not in the repository. The HTML
files contain no scripts and load only Google Fonts. They were not opened in a browser. This review
read their inline styles and text by script.

Also not delivered, with the hand-off's reasons: tablet and desktop frames, a dark right-to-left
sample, and a slider alternative for the severity input (brief Q3).

The six icon files meet DS 8.2 and the drawable rules when read by eye:

- 24 x 24 viewBox, one `#000000` colour, presentation attributes only, `path` only.
- At most two decimals, artwork inside the central 20 x 20.
- XML `pathData` identical to the SVG, `#FF000000`, no references, no `autoMirrored`.

`checkDrawables` has not been run on them.

## 2. The active icon colour

The owner saw two variants. Three separate facts settle what this design uses:

1. **The preview sheet's "active" colour is `primary` teal**: `#2C6B66` in light and `#7ED3C9` in dark
   (`icons/preview.png`, `icons-preview-components`). The default colour is `onSurfaceVariant`.
2. **On screens, the active icon is not drawn in `primary`.** In the frames, the active navigation
   item (`ic_today_filled`) and every selected chip's `ic_check` use `onPrimaryContainer` on a
   `primaryContainer` pill: `#00201E` on `#BDEBE5` in light, `#BDEBE5` on `#1C4D49` in dark. That
   follows DS 8.5 and DS 9.1. The only icons drawn in `primary`'s place are inside filled primary
   buttons, in `onPrimary`.
3. **The pack holds one orange set, as a comparison only** (`compare-primary-orange`, Q11).
   - Light: primary `#B9512F`, container `#FFDBCC`, on-container `#301306`.
   - Dark: primary `#EE9E63`, container `#6A3B1E`, on-container `#FFDBCC`.
   - The hand-off says teal stays and `primary` must not change. If the owner saw a second orange
     variant, it is not in this pack.
   - The orange primary is exactly `severity.fill.7` in both themes (`#B9512F` light, `#EE9E63` dark).
     DS 3.3 says primary is never used for severity. Adopting it breaks that rule and DS 1 principle 4.

For the code this means nothing changes. `AppIcon` takes the content colour, and the active colour
is a theme role, as DS 8.6 already says. DS 8.6 still lists the active colour as open. Closing it
(teal, through `onPrimaryContainer` on screens) is item b1.

## 3. Comparison

### 3.1 Colour tokens

Every colour value on the token sheets was checked by script against DS 3.1 to 3.6: 76 values per
theme, covering the roles, fixed roles, severity fill, text and stroke, and sleep. Accents were
checked by eye. All match. The code's colour literals hold the same set: every DS value is in
`core:designsystem` and nothing else is, apart from the retired light Mustard `#A07612`, which
appears only in DS text.

Colours in the component frames that are not tokens:

- State layers and disabled colours (deviation 6).
- The chip counter badge (deviation 21).
- The orange comparison (deviation 26).

There are no other off-token colours.

### 3.2 Type

| Topic | Design | Code | Class |
|---|---|---|---|
| Sizes, line heights, weights per role | DS 4.1 exactly | DS 4.1 exactly | match |
| Text family | Atkinson Hyperlegible Next 400, 500, 600, replacing Inter | `FontFamily.Default`, no font files (ADR 0007 D11) | b2, then a1 |
| Number and title family | Bricolage Grotesque 700 | `FontFamily.Default` | a1 (D11 says fonts come later) |
| Letter spacing | None on any app text. Only the sheet's own eyebrow labels are tracked | Keeps Material's tracking per role (for example 0.5sp on `bodyLarge`, 0.1sp on `labelLarge`) | a2 |
| Tabular figures | `tabular-nums` on numbers throughout (404 uses) | Not set | a3 (DS 4.1 already asks for them; Q18 asks whether the new text face supports them) |
| Arabic set | Alexandria 700 and IBM Plex Sans Arabic 400, 500, 600; line heights about 20% taller (for example 56/72, 16/29, 12/19); no `labelSmall` | None | b3 (brief Q5, DS 15.3), then a1 |
| Segmented-tab labels | `labelLarge` (600, 14/20) | No component | b4: DS 4.1 gives tabs `labelMedium` |
| Chip counter number | 600 weight at 12sp | No component | b5: not a type role |

### 3.3 Shapes

All seven corner tokens match DS 5.1 and `AppShapes`. Radii in the frames that are not tokens:

- The checkbox box at 4dp. The code maps no `extraSmall`, so Material's 4dp would apply, but it is
  not a DS token.
- The identity-shape option's 10dp lower corners (Q2).
- The 2dp drag-handle ends, which equal `full` on a 4dp bar.

The first two are b5. The handle is fine.

### 3.4 Spacing and sizes

The spacing tokens, margins and card gaps match DS 6 and `AppSpacing`. Values off the 4dp grid
that the deviation list does not name (b5):

- A 6dp gap between icon and text in chips, tabs and band labels: about 200 uses.
- 6dp counter-badge padding.
- The reduced-motion pulse circle, drawn at about 35dp (radius 17.28 in a 48 box). The code
  draws it at 38dp, Material's active indicator size. Keeping 38dp is recommended.

The design adds these sizes:

- Already questioned in the hand-off: 144dp large severity shape (Q6), 32dp heatmap cell (Q7) and
  the 2dp focus ring with 2dp offset (Q8).
- Listed only as deviations: 52 x 32 switch, 20dp checkbox box, 312dp dialogs, 328dp pickers, 40dp
  day cells, 256dp clock dial, 64dp minimum list row with a 40dp icon circle, 48dp segmented tabs,
  96dp empty-state shape, 18dp icon in chips, and 48dp icon in the screen states.

### 3.5 Components that exist

**`AppText`.** Matches. It has no tabular figures (a3).

**`AppButton`**, the tonal button:

- These match: `surfaceContainer` container, `onSurface` label (deviation 9, Q15), `full` corners,
  48dp minimum height, `labelLarge`, 24dp side padding, and hover, focus and pressed layers at
  8%, 10% and 10% (Material's defaults, which the code inherits).
- **Different:** the design adds a leading icon at 24dp, with padding 16dp before it and 24dp after
  the label. It is used by "Try again" and "Log first entry" in the screen states. The code has no
  icon (a4).
- **Different:** the disabled container is `onSurface` at 10% in the design. Material, and so the
  code, uses 12%. The design's own switch and text field use 12%, so the design is not consistent
  with itself (b6).
- **Missing:** the 56dp sheet size in `surfaceContainerHigh` (DS 3.2 and DS 6). That is c2.

**`AppIcon`.** It always draws at 24dp. The design also uses 18dp (the check in a selected chip and
segment) and 48dp (screen-state icons) (a5). Tinting with the content colour matches.

**`AppScaffold`.** `surface` with `onSurface` matches. The design's top app bar is a new component
(c3).

**`AppTextField`.** It is Material's outlined field.

- These match: 1dp `outline` border, 2dp `primary` border when focused, `error` border on error,
  disabled border at 12% and text at 38%, and `bodyLarge` text.
- **Different:** the design puts the label above the field, in `labelMedium`, coloured
  `onSurfaceVariant`, `primary` when focused or `error` on error. The code uses Material's floating
  label (Q9; b7).
- **Different:** `small` 8dp corners in the design; the code has Material's 4dp (deviation 7; b7).
- **Different:** 56dp minimum height in the design. The code asks for 48, but Material's field is
  already 56 high, so nothing visible changes.
- **Missing:** the error message under the field, in `bodySmall` `error` with `ic_warning`. The
  brief requires it ("error with message") and the code has no slot for it (a6). The icon colour is
  b8.

**`AppSwitch`.** It is Material's switch, 52 x 32. The design's colours equal Material's defaults
mapped to the theme: checked track `primary`, unchecked track `surfaceContainerHighest` with an
`outline` border, disabled at 12%. They match by construction, not by pixel check. The labelled row
and its 48dp minimum match the design's intent. A list row holding a switch is c3.

**`AppProgressIndicator`.**

- These match: 48dp, `primary`, Material's Expressive loading indicator with full motion, and with
  reduced motion a still circle pulsing from 35% to full over 900 ms each way.
- **Different:** the design's morph stills use only a pentagon, a pill and a four-leaf shape, and
  ask that the star-like shapes be kept for severity (Q13; b9). The code uses Material's default
  shape sequence. Whether that sequence includes star-like shapes was not checked against the
  shipped `material3` version.
- The pulse circle size is discussed in 3.4.

### 3.6 Screen states (`core:ui` `ScreenStateLayout`)

| Phase | Design | Code | Class |
|---|---|---|---|
| Loading | The progress indicator, centred, after a short delay (300 ms proposed, Q19). The top bar stays | Same. `LoadingIndicatorDelay` is 300 ms, recorded as an owner assumption in ADR 0003 | match. Q19 confirms the ADR 0003 assumption |
| Empty | 96dp dashed shape (Q1), one line in `titleMedium` `onSurface`, one tonal button with a leading icon ("Log first entry", `ic_add`); padding 24dp, gaps 16dp | One line in `bodyLarge`, no shape, no action. The slot takes no action parameter | a7 (line style, action, layout); b10 (the shape) |
| Error | `ic_warning` at 48dp in `onSurfaceVariant`; message in `titleMedium`; tonal "Try again" with a leading `ic_retry`; padding 24dp, gaps 16dp | Icon at 24dp; message in `bodyLarge`; text-only button; padding 16dp | a8 |
| Offline | As error, with `ic_offline` and "No connection" | As error; the copy matches | a8 |
| Content | Stays visible with a small indicator while refreshing | `isRefreshing` is passed to content | match |

The copy differs. The design shows "No entries yet" and "Couldn't load this". The code has "Nothing
here yet" and "Something went wrong". The frames hold sample copy, so this is question N7, not an
(a) item.

### 3.7 States and accessibility

- **Hover, focus and pressed layers.** Material defaults (deviation 6). The code gets them through
  Material components.
- **Focus ring.** 2dp `onSurface` with a 2dp offset (Q8). Material Compose shows no ring by default,
  so every control needs one in code once Q8 is answered (b11).
- **Selection** is never colour alone (deviation 8): the chip and segment add `ic_check`. This
  belongs to the new components.
- **Snackbar.** The "Undo" action is 40dp high inside a 48dp snackbar. Its touch target needs to
  reach 48 x 48 (A11Y-01; b12).
- **Icon colour on error.** The text-field error message tints `ic_warning` in `error`. DS 8.5
  allows icons only in `onSurfaceVariant`, `onSurface` or an on-container colour (b8). The
  screen-state error icon uses `onSurfaceVariant`, which conforms.
- **Spoken labels and chart summaries** are listed in `HANDOFF.md` section 6. The existing components
  already meet A11Y-03 for what they draw.

### 3.8 Layout, right-to-left and 200%

- **Right-to-left.** The severity and sleep rows start from the leading edge, `ic_forward` and
  `ic_back` mirror, and moons do not mirror. This matches DS 12 and `AppIcon`'s mirroring.
- **Sparklines.** One each way (Q17, DS 15.5).
- **200% font.** List rows and bento cards grow with their text. The bento grid also drops from two
  columns to one at 200%, a layout rule DS 10 does not have (b13).
- **Sample page.** It is 900dp high, 1010 in Arabic (deviation 25). It is a sample, not a screen.

### 3.9 Motion

`AppMotion` already matches DS 7 and the design's frame:

- Expressive springs for spatial movement, the standard scheme for colour and opacity.
- Reduced motion snaps spatial movement and keeps cross-fades.
- The pulse runs from 35% to full over 900 ms each way.

The hand-off's motion table (section 7) describes components that do not exist yet. They are
proposals for the owner (b14):

- The severity shape morphs on band change, and its colour steps on every value.
- Pressing a button moves its corners from `full` towards `large` on the fast spatial spring.
- A chip's check scales in.
- The sheet rises on the default spatial spring, and the scrim fades in about 200 ms.
- The confirm-on-save morph holds for about 600 ms.
- Haptics: a light tick on each severity value and a confirm on save, phones only.

The "about N ms" durations cannot be matched exactly: Material's standard effects specs are springs,
not fixed durations. Colour and opacity changes should keep going through `AppMotion.effects()`.
Haptics need a platform capability with a "not available" result (ARCH-02).

## 4. Lists

### (a) Code should change to match the design

| # | Change | Where | Rule |
|---|---|---|---|
| a1 | Bundle the fonts and plug them into `AppTypography`: Bricolage Grotesque 700, the text face (Inter or Atkinson Hyperlegible Next, see b2), and the Arabic pair once b3 is decided. This revisits ADR 0007 D11 | `AppTypography`, `composeResources/font` | DS 4.1, 4.2 |
| a2 | Set letter spacing to 0 on every role, instead of keeping Material's tracking | `AppTypography` | UI-13 |
| a3 | Tabular figures for numbers that update or sit in a column | `AppTypography` or `AppText` | DS 4.1 |
| a4 | `AppButton` takes an optional leading icon, with padding 16dp before the icon and 24dp after the label | `AppButton` (public API) | UI-13 |
| a5 | `AppIcon` takes a size: 24dp by default, 18dp in chips and segments, 48dp in screen states | `AppIcon` (public API) | UI-13 |
| a6 | `AppTextField` shows an error message under the field | `AppTextField`, `AppTextFieldOptions` (public API) | brief 3.2, UI-12 |
| a7 | Default empty state: line in `titleMedium` `onSurface`, padding 24dp, gaps 16dp, one tonal action with an icon. The empty slot or the layout must then accept the screen's action | `ScreenStateLayout` (public API) | DS 11, MVI-03 |
| a8 | Default error and offline states: icon at 48dp, message in `titleMedium`, "Try again" with a leading `ic_retry`, padding 24dp | `ScreenStateLayout` | UI-06, UI-13 |

a4 to a8 change public APIs, so they need a short plan first (PROC-02).

### (b) Owner decisions, deviations from DS, the brief or the standards

| # | Item | Proposal in the design | Code that follows |
|---|---|---|---|
| b1 | Active icon colour (DS 8.6 open) | Teal. Screens use `onPrimaryContainer` on `primaryContainer`; orange is comparison only and equals `severity.fill.7` (Q11) | None. Update DS 8.6 |
| b2 | **Text font.** The hand-off says the owner chose Atkinson Hyperlegible Next over Inter on 2026-11-30. DS 4.1, ADR 0007 and the brief still say Inter, and nothing in the repository records the decision | Atkinson Hyperlegible Next 400, 500, 600 | Record it in DS 4.1 and 4.2, then a1. Licences were not opened (Q18 also asks about tabular figures) |
| b3 | Arabic fonts and digits (brief Q4, Q5; DS 15.3, 15.4; Q4, Q5) | Alexandria and IBM Plex Sans Arabic; both digit sets drawn. Latin words in Arabic fall back to IBM Plex Sans Arabic | a1 Arabic set; locale formatter |
| b4 | Segmented-tab labels in `labelLarge`, where DS 4.1 says `labelMedium` for tabs. Not on the deviation list | `labelLarge` | Tabs component (c2) |
| b5 | Values off the token set that are not on the deviation list: 6dp gaps and padding, 4dp checkbox radius, 10dp identity-shape corners, a 600-weight 12sp counter number, and a pulse circle of about 35dp | — | Recommend rounding to 4 or 8dp, mapping to tokens, and keeping 38dp |
| b6 | Disabled button container at 10% `onSurface`, labelled "Material default"; Material uses 12%, and the design's own switch and text field use 12% | 10% | Recommend 12%, which the code already has |
| b7 | Text field: label above the field (Q9), `small` 8dp corners, 56dp minimum (deviation 7) | As drawn | `AppTextField` rework |
| b8 | `ic_warning` tinted `error` in the text-field message; DS 8.5 allows only `onSurfaceVariant`, `onSurface` or on-container colours | `error` | Either amend DS 8.5 or use `onSurfaceVariant` with `error` text |
| b9 | Loading-indicator shapes without star-like shapes (Q13) | Pentagon, pill, four-leaf | Pass the shape list to `LoadingIndicator` |
| b10 | Empty-state shape (Q1, brief Q1): 96dp dashed rounded square, `extraLarge` corners, 2dp `outline`. DS 3.4's gap cell is dashed `outlineVariant`; the design uses `outline` for 4.1:1 | As drawn (deviation 16) | Drawn in code (dashed strokes cannot be a drawable) |
| b11 | Focus ring (Q8): 2dp `onSurface`, 2dp offset; new value | As drawn | A focus modifier on every control |
| b12 | Snackbar "Undo" is 40dp high; it needs a 48dp target (A11Y-01) | 40dp | Snackbar (c2) |
| b13 | Bento grid falls to one column at 200% font; not in DS 10 | As drawn | Today layout |
| b14 | Motion proposals (hand-off section 7) and their durations; button press corner morph; 600 ms confirm hold | As listed | Components in (c) |
| b15 | Severity shape normalisation (Q12, deviation 2): scale the rounded star so its tips reach the full box. DS 3.4 gives only ratio and 13% rounding | Normalise | Severity shape (c1) |
| b16 | New sizes: 144dp large severity shape (Q6), 32dp heatmap cell (Q7); the size deviations listed in 3.4 | As drawn | The owning components |
| b17 | Band button colour (Q14, deviation 24), nothing-selected state (Q16, deviation 23), tonal label and empty-state action (Q15), date-and-time picker as one tabbed dialog (Q10) | As drawn | Check-in, pickers |
| b18 | DS 1 principle 2 in the repository says "Only floating navigation is elevated"; DS 6 and the brief say navigation, FAB and menus. The frames follow DS 6 | DS 6 | Fix the DS 1 wording |

### (c) New components and icons

Ownership is a recommendation. The infrastructure plan says only that components beyond the first
seven "arrive with the screen that needs them". Each line needs its feature plan.

| # | Component or icon | Proposed owner |
|---|---|---|
| c1 | Severity shape (8-point rounded star from `RoundedPolygon`, with the morph), severity input (band buttons, steppers, "None" chip), and `ic_remove` | The check-in commit (brief 6) |
| c2 | Filled primary button (`PrimaryAppButton`, UI-02), text button, destructive button, icon button (48dp), 56dp sheet buttons, chips (on screen, on a card, in a sheet, selected with check, status dot, counter), segmented tabs, bottom sheet with scrim, snackbar with undo, confirmation and destructive dialogs | Filled primary and icon button: a design-system commit on this lane, with a4 and a5, because the screen states and every brief need them. The rest: the first screen that uses each one, check-in for the sheet and chips |
| c3 | Top app bar (64dp minimum, `headlineSmall` title, 48dp actions), list row (64dp minimum, 40dp icon circle, avatar or icon, trailing `ic_forward`), avatar (48dp, accent container pair), checkbox | App shell (brief 3) for the top bar and avatar; the first list screen (settings or treatments) for list row and checkbox |
| c4 | Range selector, date picker, time picker, date-and-time picker | App shell (brief 3, date range C4) |
| c5 | Sleep quality input: five 56dp moon buttons, `surface` disc, 1.5dp `primary` outline, `ic_sleep_quality_1` to `_5` | The sleep commit (brief 9) |
| c6 | Bento card, Today ring, illness pulse card, sparkline, heatmap cell (with the dashed empty cell), confidence bar | Today (brief 12) for the card, ring and pulse card; illness detail and analytics (briefs 13 and 14) for heatmap, sparkline and confidence bar |
| c7 | Empty-state shape | With a7, on this lane, once b10 is answered |
| c8 | The six drawables `ic_remove`, `ic_sleep_quality_1` to `_5`: add the XML to `composeResources/drawable/`, add `AppIcons` entries, and run `checkDrawables` | One icon commit on this lane, following `fe902e9`, or each with its owner (c1, c5) |

No icon beyond the six was introduced. The previous-month button reuses `ic_forward`, mirrored. The
filled destination icons are already in the code.

## 5. Questions: the design's answers and new questions

How the hand-off's questions map to the brief and DS:

| Hand-off | Brief or DS | Design's answer |
|---|---|---|
| Q1 | brief Q1 | Enlarged empty heatmap cell (b10) |
| Q2 | brief Q2, DS 15.2 | Circle avatar drawn, one arch-shaped option; undecided |
| Q3 | brief Q3, DS 15.1 | Band buttons and steppers; no slider drawn |
| Q4 | brief Q4, DS 15.4 | Both digit sets drawn; owner's call |
| Q5 | brief Q5, DS 15.3 | The proposed pair is used everywhere; judge in the Arabic frames |
| Q6 to Q16 | new | See b5 to b17 |
| Q17 | DS 15.5 | Both directions drawn |
| Q18 | new | Tabular figures in the new text face are unconfirmed |
| Q19 | ADR 0003 assumption | 300 ms, the value the code already uses; confirming it closes the ADR assumption |
| Q20 | DS 8.6 | Already closed: the owner approved `ic_warning`, `ic_retry` and `ic_offline` on 2026-11-30 |

New questions from this review:

- **N1.** Record the font decision (b2) in DS 4.1 and 4.2 and update ADR 0007 D11 when fonts are
  bundled. Bundling font files adds no library, but the licence files still need checking.
- **N2.** Disabled container at 10% or 12% (b6).
- **N3.** Icon colour on an error message (b8).
- **N4.** The values off the token set (b5): round them, or add them as tokens?
- **N5.** The one-column bento at 200% font (b13): add it to DS 10?
- **N6.** The undo action's 48dp target (b12).
- **N7.** Screen-state copy: "No entries yet" and "Couldn't load this" (design) against "Nothing here
  yet" and "Something went wrong" (code). Is the design's copy the default?
- **N8.** The frame exports (PNG or PDF) owed for this folder, and whether the missing dark
  right-to-left sample and the tablet and desktop frames are needed for the foundation.
- **N9.** The repository's DS 1 principle 2 wording (b18).

## 6. Not verified

- **No frame was rendered.** The hand-off says the designer did not open them either. This review
  parsed their inline styles and text, so nothing here confirms that nothing is clipped, overlapped
  or misordered in the right-to-left and 200% frames.
- **Dark frames** were checked by token scan and structure, not line by line.
- **Arabic text** is a machine draft.
- **Font licences.** The type sheet says all four families are under the SIL Open Font License; the
  hand-off says the licences were not opened.
- **Icons.** The six were checked by reading, not by `checkDrawables` or Android Studio.
- **Loading shapes.** Whether Material's default loading-indicator shapes include star-like shapes
  was not checked against the shipped `material3` version.

## 7. Owner answers (2026-11-30)

The owner answered the (b) list on 2026-11-30. The answers are recorded in
`docs/plans/2026-11-30-foundation-alignment.md` (which this review fed), `DESIGN_SYSTEM.md` (revision 3),
`standards.md` (UI-01, A11Y-01), ADR 0002 and ADR 0007. In short:

- b1: teal, and orange is dropped.
- b2: Atkinson Hyperlegible Next, bundled.
- b3: the Arabic pair stands, and digits are always Western.
- b4: `labelMedium` for tabs.
- b5: a 2dp grid with a 6dp token.
- b6: 12% (the plan's choice, delegated).
- b7: Material's floating label and Material's field shape.
- b8: `error` is allowed on `ic_warning` in an error message.
- b9: Material's default loading shapes.
- b10: empty states have pictures, with the dashed square in `outlineVariant` as a placeholder.
- b11: the focus ring as drawn.
- b12: 40dp "Undo" as an owner exception.
- b13: the bento grid falls to one column when two do not fit.
- b14 to b17: accepted.
- b18: decided after a UX review; DS 1 and the DS 6 elevation rule are rewritten.

The critical owner tests are CR1 to CR7 in `UNVERIFIED.md`. The frames-as-HTML question and the
screen-state copy stay there as owner test notes.
