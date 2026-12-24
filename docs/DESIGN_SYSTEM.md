# Design system

Design system for the Illness & Diet Tracker (working title). It is written for two readers: the
designer, to produce screens and exportable assets, and the implementer, to build the theme and
components in Compose Multiplatform.

- Source: `theme-prototypes.html` (palette and tokens, Today, Check-in, Illness detail, light and
  dark).
- Status: revision 3, 2026-11-30. The original colours and tokens are kept. Values marked "added"
  fill gaps the prototype does not cover; nothing original was replaced except the light Mustard
  accent, darkened by the owner on 2026-11-29 (section 3.6). Revision 3 records the owner's answers
  to the foundation design (`docs/designs/foundation/REVIEW.md`, 2026-11-30): the text font, the 2dp
  grid, Western digits, elevation, and the component details in sections 6, 7, 8, 10, 11 and 12.
- Contrast is proven by `ContrastTest` in `core:designsystem` (C18), which reads the theme's own
  tokens in both themes: every pair that sections 3.2 to 3.7 name passes, text at 4.5:1 or better,
  large text and meaningful graphics at 3:1 or better. Two pairs that no section names fail
  (`secondary` as text on `surfaceContainerHighest` in light, `outline` on `surfaceVariant` in
  dark); they are recorded in `UNVERIFIED.md` and need a check before a screen uses them.
- Companion files: `SPEC.md` (features), `ARCHITECTURE_REFERENCES.md` (code architecture).
- [Section 14](#14-deviations-from-the-prototype) lists every place this document departs from the
  prototype.

## 1. Principles

1. **Number, shape, colour, then words.** A screen is readable from its numbers and shapes alone.
   Labels are 1 to 3 words; insights are one line.
2. **Calm paper, quiet chrome.** Warm neutral surfaces in flat tonal layers. Content never casts a
   shadow. Only surfaces that float over scrolling content without a scrim do; section 6 lists them.
3. **Severity is a shape first.** Spikier means worse. Colour reinforces the shape and is never the
   only signal.
4. **Each key colour has one job.** Teal is action and completion. Clay is caution. Violet is the
   Coach. The warm ramp is severity.
5. **Gaps are neutral.** Missing data is drawn as absence, never as failure.
6. **One primary action per screen**, reachable with a thumb.
7. **Arabic is a first-class language.** Every screen is designed for right-to-left as well as
   left-to-right.

## 2. Platform and Material version

- Material 3 Expressive, through Compose Multiplatform's `material3` artifact
  (`MaterialExpressiveTheme`, `MotionScheme`, `MaterialShapes`, floating toolbars).
- Many Expressive APIs are still marked `@ExperimentalMaterial3ExpressiveApi`. Confirm what the
  chosen Compose Multiplatform version ships before relying on a component, and isolate each
  Expressive component behind a project composable in `core:designsystem`.
- Targets: Android and iOS phones and desktop (Windows, macOS, Linux) are developed together;
  tablets and foldables follow through adaptive layouts. One design system serves all of them;
  section 10 defines how layouts adapt.
- Dynamic colour (Material You) is off. Severity, accents and the Coach role depend on fixed hues.
- Theme: Settings offers System, Light and Dark; the default is System (owner decision,
  2026-11-25). At cold start the app shows its logo until the stored theme, motion and language are
  read, then its first screen in the stored choices, with no flash (owner, 2026-12-12; ADR 0007).
  If a setting cannot be read, the app shows it as System. The logo screen follows the system's
  light or dark, because the stored theme is not known yet.

## 3. Colour

### 3.1 Material roles

| Role | Light | Dark | Source |
|---|---|---|---|
| `primary` | `#2C6B66` | `#7ED3C9` | original |
| `onPrimary` | `#FFFFFF` | `#003733` | light added, dark original |
| `primaryContainer` | `#BDEBE5` | `#1C4D49` | original |
| `onPrimaryContainer` | `#00201E` | `#BDEBE5` | original |
| `secondary` | `#8C5A45` | `#E5B8A3` | original |
| `onSecondary` | `#FFFFFF` | `#492818` | added |
| `secondaryContainer` | `#F2DDD2` | `#4A2F22` | original |
| `onSecondaryContainer` | `#3A1F12` | `#F2DDD2` | original |
| `tertiary` | `#655A9E` | `#CCBEFF` | original |
| `onTertiary` | `#FFFFFF` | `#322666` | added |
| `tertiaryContainer` | `#E6DEFF` | `#3E3375` | original |
| `onTertiaryContainer` | `#1F1745` | `#E6DEFF` | original |
| `error` | `#BA1A1A` | `#FFB4AB` | added |
| `onError` | `#FFFFFF` | `#690005` | added |
| `errorContainer` | `#FFDAD6` | `#93000A` | added |
| `onErrorContainer` | `#410002` | `#FFDAD6` | added |
| `background` | `#F8F5EE` | `#14130F` | original |
| `onBackground` | `#1D1B16` | `#E9E3D7` | original |
| `surface` | `#F8F5EE` | `#14130F` | original |
| `onSurface` | `#1D1B16` | `#E9E3D7` | original |
| `surfaceVariant` | `#E9E2D2` | `#4A473B` | added |
| `onSurfaceVariant` | `#5E5A4E` | `#C9C3B4` | original |
| `surfaceDim` | `#DCD7CE` | `#14130F` | light added, dark original |
| `surfaceBright` | `#F8F5EE` | `#3B3933` | light original, dark added |
| `surfaceContainerLowest` | `#FFFFFF` | `#0F0E09` | added |
| `surfaceContainerLow` | `#F6F0E7` | `#1A1814` | light added, dark original |
| `surfaceContainer` | `#EFEAE0` | `#201E19` | original |
| `surfaceContainerHigh` | `#EAE5DC` | `#2A2823` | light added, dark original |
| `surfaceContainerHighest` | `#E4DFD6` | `#34322C` | added |
| `outline` | `#7B7769` | `#969082` | added |
| `outlineVariant` | `#D6CFBF` | `#3A3730` | original |
| `inverseSurface` | `#32302A` | `#E9E3D7` | light added, dark original |
| `inverseOnSurface` | `#F6F0E7` | `#32302A` | added |
| `inversePrimary` | `#7ED3C9` | `#2C6B66` | added |
| `scrim` | `#000000` | `#000000` | added |
| `surfaceTint` | `#2C6B66` | `#7ED3C9` | added |

The prototype's "Outline" swatch (`#D6CFBF` / `#3A3730`) is kept and
drawn wherever the prototype drew it: ring tracks, dividers, the sheet handle. In Compose that
slot is named `outlineVariant`. Compose's `outline` slot is used by components the prototype does
not show (text-field borders, unchecked boxes), which need 3:1, so it gets an added, stronger
value.

Fixed roles (same in both themes, added):

| Role | Value |
|---|---|
| `primaryFixed` | `#A8F0E8` |
| `primaryFixedDim` | `#8CD3CC` |
| `onPrimaryFixed` | `#00201E` |
| `onPrimaryFixedVariant` | `#00504B` |
| `secondaryFixed` | `#FFDBCC` |
| `secondaryFixedDim` | `#F1BBA3` |
| `onSecondaryFixed` | `#301306` |
| `onSecondaryFixedVariant` | `#633D2C` |
| `tertiaryFixed` | `#E6DEFF` |
| `tertiaryFixedDim` | `#CABEFF` |
| `onTertiaryFixed` | `#1C0D50` |
| `onTertiaryFixedVariant` | `#483D7E` |

Theme-independent ground (added; owner, 2026-11-30; design review 04-b7, 13-b12): the camera
panel and the full-screen photo viewer sit on one fixed dark ground, `#0F0E09` (the dark
`surfaceContainerLowest`) in both themes, provided as its own token, never by picking the dark
theme's role. A colour drawn on it gets its contrast row in the test before use (A11Y-02).

### 3.2 Which surface goes where

| Element | Role |
|---|---|
| Screen background | `surface` |
| Card (bento tile) | `surfaceContainer` |
| Chip or control sitting on a card | `surface` |
| Unselected control sitting on the screen | `surfaceContainer` |
| Bottom sheet, dialog, side pane | `surfaceContainerLow` |
| Unselected control inside a sheet | `surfaceContainerHigh` |
| Floating navigation bar and rail | `surfaceContainerHighest` |
| Menu | `surfaceContainerHighest` |
| Selected control, active navigation item | `primaryContainer` with `onPrimaryContainer` |
| Divider, ring track, sheet handle | `outlineVariant` |
| Input border, unchecked box | `outline` |
| Scrim behind sheets | `scrim` at 35% in light, 55% in dark. Dialogs: the platform's scrim (proof slice `REVIEW.md` d30) |

### 3.3 What each key colour means

| Colour | Use it for | Never for |
|---|---|---|
| Primary (teal) | The main action, completion (rings, done dots), selection, sleep quality | Severity |
| Secondary (clay) | Caution: suspects, "worse than usual", experiments in progress | Errors, destructive actions |
| Tertiary (violet) | Coach and anything written by the model | Any non-AI feature |
| Error (red, added) | Destructive confirmation, failed actions, the static "seek care" card | Severity values |

### 3.4 Severity, 0 to 10

Each value has its own colour. The six original ramp colours anchor values 0, 1, 3, 5, 7 and 9;
each even value sits halfway to the next anchor, so 2 is a little deeper than 1, 4 a little deeper
than 3, and so on. In light theme the ramp darkens as severity rises; in dark theme it brightens.

Shape comes from the band: the five original shapes cover two values each, and colour separates
the two values inside a band.

| Value | Band | Shape | Light fill | Light text | Dark fill | Dark text | Source |
|---|---|---|---|---|---|---|---|
| 0 | 0 | Circle with stroke | `#E4DDCC` | `#1D1B16` | `#2B2822` | `#E9E3D7` | original |
| 1 | 1 | Circle | `#F3D9A6` | `#1D1B16` | `#5A4A2A` | `#E9E3D7` | original |
| 2 | 1 | Circle | `#F0C685` | `#1D1B16` | `#735A2E` | `#E9E3D7` | added |
| 3 | 2 | Star, ratio 0.87 | `#EDB267` | `#1D1B16` | `#8F6A33` | `#E9E3D7` | original |
| 4 | 2 | Star, ratio 0.87 | `#E59855` | `#1D1B16` | `#AB7A3C` | `#14130F` | added |
| 5 | 3 | Star, ratio 0.73 | `#DB7F4B` | `#1D1B16` | `#C98A47` | `#14130F` | original |
| 6 | 3 | Star, ratio 0.73 | `#CB683C` | `#1D1B16` | `#DB9454` | `#14130F` | added |
| 7 | 4 | Star, ratio 0.60 | `#B9512F` | `#FFFFFF` | `#EE9E63` | `#14130F` | original |
| 8 | 4 | Star, ratio 0.60 | `#9B3D25` | `#FFFFFF` | `#F7AA77` | `#14130F` | added |
| 9 | 5 | Star, ratio 0.47 | `#7E2A1B` | `#FFFFFF` | `#FFB68A` | `#14130F` | original |
| 10 | 5 | Star, ratio 0.47 | `#5C1E15` | `#FFFFFF` | `#FFD4BB` | `#14130F` | added |

- Band from value: 0 is band 0; otherwise `(value + 1) / 2` in integer arithmetic.
- Shape geometry: one 8-point rounded star family. The inner-to-outer radius ratio is 1.00 for the
  circle, then 0.87, 0.73, 0.60 and 0.47, with the tips rounded by about 13% of the outer radius and the valleys between them left sharp
  (owner, 2026-12-22; S1030). Bands 1 to 4 differ clearly; the 9-10 band is hardly spikier than 7-8, which is open
  (`UNVERIFIED.md`, DR22).
  Build it with `RoundedPolygon.star` and animate the ratio when the band changes; with reduced
  motion, switch without animating. After rounding, scale each shape so its rounded tips reach the
  full box (owner, 2026-11-30); without that, values 7 to 10 look up to 30% smaller than 0 to 2.
- Sizes: 56dp on buttons and cards, 144dp as the large shape in the check-in (owner, 2026-11-30).
  Also 112dp as the status shape on Illness detail and 40dp in list and timeline rows (owner,
  2026-11-30; design review 04-b8, 13-b2). On the flare-mode buttons 56dp if a button still
  holds it at 200% font; otherwise 48dp (owner, 2026-11-30; design review 11-b11).
- Built as `AppSeverityShape` in `core:designsystem` (DS4; S1028): the morph is drawn by Material's `Morph.toPath` (common
  code, `material3` 1.12.0-alpha03) and each polygon is fitted to the box from its exact bounds by a matrix.
- `RoundedPolygon` is in common code, but its path conversion helpers are Android-only in
  `graphics-shapes`. Check what the chosen `material3` version offers for other targets before
  writing a converter.
- Stroke: any severity shape or heatmap cell whose fill has less than 3:1 contrast with its parent
  gets a 1.5dp stroke in `severity.stroke` (light `#90682C`, dark
  `#C98A47`). That is values 0 to 5 in light and 0 to 2 in dark, on a card.
- Text on a fill uses that value's text colour and must be large (24sp or more, or 18.66sp bold).
  All eleven values then pass 3:1. Small text never sits on a severity fill.
- The value is always shown as a number with the shape.
- No data is not value 0. A gap is an empty cell with a dashed `outlineVariant` border, or a break
  in a line chart.

### 3.5 Sleep quality, 1 to 5

Sleep quality is higher-is-better, so it has its own scale and never uses the star shapes or the
warm ramp. The glyph is a moon that fills as quality rises; the colour is the primary hue,
ending on the original primary.

| Quality | Word | Glyph | Light | Dark | Source |
|---|---|---|---|---|---|
| 1 | Very poor | Thin crescent | `#C5DCD8` | `#3A4F4D` | added |
| 2 | Poor | Crescent | `#98BDB9` | `#4C6F6B` | added |
| 3 | Fair | Half | `#6E9F9A` | `#5C8F8A` | added |
| 4 | Good | Gibbous | `#4A837E` | `#6CB2AB` | added |
| 5 | Great | Full | `#2C6B66` | `#7ED3C9` | original primary |

- The unlit part of the moon is `surface`, with a 1.5dp outline in `primary`, so the glyph reads
  on a card at every step.
- The word and the number accompany the glyph; the glyph is never the only signal.
- Moons do not mirror in right-to-left layouts.

### 3.6 Illness accents

The seven original accents, unchanged except light Mustard (below). The container pairs are added,
for labelled chips.

| Name | Light | Light container | On light container | Dark | Dark container | On dark container |
|---|---|---|---|---|---|---|
| Terracotta | `#B4583E` | `#FFDBD1` | `#44180C` | `#F0A08A` | `#653527` | `#FFDBD1` |
| Olive | `#6B7D2A` | `#E0E6BF` | `#202900` | `#C9D56F` | `#3C4618` | `#E0E6BF` |
| Violet | `#7A5BB0` | `#EBDDFB` | `#2D1D47` | `#C2A6F2` | `#4A3B63` | `#EBDDFB` |
| Blue | `#3F6FB5` | `#D7E3FC` | `#09264A` | `#8FB5F0` | `#2D4365` | `#D7E3FC` |
| Rose | `#B8527A` | `#FFD9E3` | `#421728` | `#F0A3C0` | `#623444` | `#FFD9E3` |
| Mustard | `#9C7312` | `#F8DFB6` | `#332300` | `#E3C25C` | `#553E0A` | `#F8DFB6` |
| Sea green | `#3E8068` | `#CBE9DA` | `#002C1F` | `#8ED3B5` | `#154B39` | `#CBE9DA` |

- Light Mustard changed (owner, 2026-11-29): `#A07612` became `#9C7312`, the same hue made
  slightly darker, because the original reached only 2.9:1 on `surfaceDim`; it now passes 3:1 on
  every surface tier.
- Accents are for graphics: shapes, sparklines, headers. They pass 3:1 on every surface. Do not
  set body text in an accent; use the container pair.
- Terracotta and Mustard sit close to the severity ramp, Violet to the Coach colour and Sea green
  to primary. An accent therefore never appears without the illness name beside it, and never
  signals a state on its own.

### 3.7 Contrast summary

| Check | Result |
|---|---|
| `onSurface` on every surface tier | 12.9:1 or better in light, 10.0:1 or better in dark |
| `onSurfaceVariant` on every surface tier | 5.1:1 or better in light, 7.2:1 or better in dark |
| Key colours as text on `surface` | 5.2:1 or better in light, 10.3:1 or better in dark |
| On-colours on their key colour and container | 5.7:1 or better in light, 7.2:1 or better in dark |
| Added `outline` on every surface tier | 3.3:1 or better in light, 4.0:1 or better in dark |
| Large number on its severity fill, all 11 values | 4.5:1 or better in light, 3.8:1 or better in dark |
| Severity and sleep strokes on cards and sheets | 4.1:1 or better |
| Accents on surface, cards and sheets | 3.4:1 or better in light, 7.9:1 or better in dark |
| Accent container text | 11.7:1 or better in light, 7.7:1 or better in dark |

## 4. Typography

### 4.1 Latin

Bricolage Grotesque (weight 700) for numbers and titles, Atkinson Hyperlegible Next (400, 500, 600)
for everything else. Atkinson Hyperlegible Next replaced the prototype's Inter (owner, 2026-11-30):
it fits the app and keeps easily confused characters apart (I, l and 1; 0 and O). Both are under
the SIL Open Font License and are bundled in `core:designsystem` (ADR 0007), never loaded from the
network.

| Role | Family | Weight | Size / line (sp) | Used for |
|---|---|---|---|---|
| `displayLarge` | Bricolage Grotesque | 700 | 56 / 60 | Current status number on Illness detail |
| `displayMedium` | Bricolage Grotesque | 700 | 44 / 48 | Value on an illness pulse card |
| `displaySmall` | Bricolage Grotesque | 700 | 40 / 44 | Value inside the check-in shape |
| `headlineLarge` | Bricolage Grotesque | 700 | 32 / 36 | Large section titles |
| `headlineMedium` | Bricolage Grotesque | 700 | 28 / 32 | Ring value |
| `headlineSmall` | Bricolage Grotesque | 700 | 24 / 28 | Screen title, sleep duration |
| `titleLarge` | Bricolage Grotesque | 700 | 22 / 28 | Card value (Suspect, stat tiles) |
| `titleMedium` | Atkinson Hyperlegible Next | 600 | 16 / 24 | Metric name, row title |
| `titleSmall` | Atkinson Hyperlegible Next | 600 | 14 / 20 | Small titles |
| `bodyLarge` | Atkinson Hyperlegible Next | 400 | 16 / 24 | Long text (Coach, notes) |
| `bodyMedium` | Atkinson Hyperlegible Next | 400 | 14 / 20 | Default body |
| `bodySmall` | Atkinson Hyperlegible Next | 400 | 12 / 16 | Captions, card labels |
| `labelLarge` | Atkinson Hyperlegible Next | 600 | 14 / 20 | Buttons, active navigation label |
| `labelMedium` | Atkinson Hyperlegible Next | 500 | 12 / 16 | Chips, tabs, rail labels |
| `labelSmall` | Atkinson Hyperlegible Next | 500 | 11 / 16 | Dense annotations only |

- No further family is bundled. Monospaced text (the redacted log preview) uses the platform's
  monospace (`FontFamily.Monospace`) (owner, 2026-11-30; design review 16-b13).
- Use tabular figures for any number that updates or sits in a column. The theme sets them on every
  role (`tnum`); the Latin families and Alexandria have them, IBM Plex Sans Arabic does not.
- No letter spacing on any role (owner, 2026-11-30, from the foundation design).
- All sizes are in sp and must hold at 200% font scale: text wraps or the layout reflows; nothing
  is clipped.

### 4.2 Arabic

Neither Latin family contains Arabic glyphs, so the Arabic locale swaps both families. The pairing
is decided (owner, 2026-11-30); both are under the SIL Open Font License, bundled, and contain Latin
glyphs for mixed text:

| Replaces | Arabic family | Weights | Why |
|---|---|---|---|
| Bricolage Grotesque | Alexandria | 700 | Variable from Thin to Black, sturdy at display sizes, includes Arabic-Indic digits |
| Atkinson Hyperlegible Next | IBM Plex Sans Arabic | 400, 500, 600 | Neutral text face with matching weights; static files from 100 to 700 |

Rules for Arabic text:

- Same type roles and sizes, with line height increased by about 20% and no letter spacing.
- Minimum size 12sp; `labelSmall` is not used in Arabic.
- Never use all caps, italics or letter-spaced labels as the only emphasis; use weight.
- Numbers, dates and durations come from the locale-aware formatter, never from string
  concatenation. Month and weekday names follow the app language, the first day of the week and the
  12 or 24 hour clock the device (`SPEC.md` J4; ADR 0012).
- A count has a comma between the thousands, "2,100", the same in both languages (`groupedNumber` in
  `core:localization`; S952).
- Digits are always Western, 0 to 9, in Arabic too; never Eastern Arabic (Arabic-Indic) digits
  (owner, 2026-11-30). A number a platform formatter wrote passes through `withWesternDigits()` in
  `core:ui` before it is shown.
- Mixed-direction strings (a Latin medicine name inside Arabic text, times, units) are wrapped in
  bidirectional isolates so punctuation and numbers stay in place.

## 5. Shape

### 5.1 Corners

| Token | Radius (dp) | Used for |
|---|---|---|
| `small` | 8 | Heatmap cells |
| `medium` | 12 | Menus, tooltips |
| `large` | 16 | Swatches, small tiles |
| `largeIncreased` | 20 | Quick-log FAB |
| `extraLarge` | 28 | Cards |
| `extraLargeIncreased` | 32 | Bottom sheet top corners, dialogs |
| `full` | 50% | Buttons, chips, navigation pill (avatars take their identity shape, section 5.3) |

Token names follow the Material 3 Expressive shape scale; confirm them against the `material3`
version in use.

### 5.2 Severity shapes

Defined in section 3.4. On an illness pulse card the current severity shape is filled with the
illness accent, as in the prototype. In the check-in and in heatmaps it is filled with the
severity colour.

### 5.3 Identity shapes

The spec gives every illness and person "a shape". The prototype does not show one. Decided
(owner, 2026-11-30; design review 04-b1, 07-b8): the illness editor has a shape picker beside the
accent, drawn in the accent, with fixed identity shapes separate from the severity family. Four
(owner, 2026-12-10, "Three now", then a fourth, Diamond, owner, 2026-12-13; S534): Material's rounded square and arch
(round top, flat base), an upright pill (owner, 2026-12-11; S144) and a diamond, a square on its corner with soft tips
(S591), built as `AppIdentityShape` and awaiting the
owner's approval in the avatar preview (`UNVERIFIED.md`, DR19). No circle, because a circle is
severity band 1 (section 3.4). A person's shape follows the same rule, and a person's avatar is
their shape in their accent container with their initial (section 11). A person and an illness
may share an accent, since a name always accompanies it (section 3.6).

## 6. Spacing, size and elevation

The prototype's palette and tokens are kept; pixel spacing and sizes are normalised to the
project's 2dp grid (4dp until 2026-11-30) and 48dp target rule. Section 14 lists each change.

- Grid: 2dp (owner, 2026-11-30; it was 4dp). Spacing tokens: 4, 6, 8, 12, 16, 20, 24, 32, 48. The
  6dp step separates an icon from its label in chips, tabs and badges.
- Screen margin: 16 (compact), 24 (medium), 32 (expanded and larger).
- Gap between cards: 8 (compact), 12 (medium), 16 (expanded and larger). Card padding: 16.
- Minimum touch target: 48 x 48dp, including for chips and icon buttons that look smaller; at Compact density (chosen automatically with a pointer, or by the Display size setting) the minimum is 40 x 40dp; at Default it is 48 x 48dp (section 6.1).

| Component | Visual size (dp) |
|---|---|
| Button | 48 high; 56 high for the sheet's primary and secondary actions |
| Chip | 32 high |
| Icon button, avatar | 48 |
| Severity button | 56 |
| Quick-log FAB | 64 |
| Extended FAB in the docked rail | 56 high, label "Log", spoken "Quick log" (owner, 2026-11-30; design review 03-b2) |
| Floating navigation pill | 64 high |
| Bottom-sheet drag handle | 36 x 4 |
| Bottom sheet, maximum height | Stops 40 below the window's top edge (owner, 2026-11-30; design review 06-b6) |
| Code block, scroll bar | At Compact density (the desktop), a 6dp `outline` thumb with full rounding on the right edge and another on the bottom edge, 4dp from the edge and 8dp from the ends of the block, each only while the text overflows that way; they stay right and at the bottom in both layout directions because the trace reads left to right. The thumb shows the place and takes no input: wheel, trackpad and keyboard scroll. None at Default (touch). Material 3 has no scroll bar, so it is drawn over the block (proof slice `REVIEW.md` a7, d41; `HANDOFF-21.md` 3.1, 3.5) |
| Code block, maximum height | 208: 12 lines of 16 and its 12dp padding, as the frames draw it; it replaces `HANDOFF.md` section 2.5's "at most about half the window height" (owner, 2026-12-05; proof slice `REVIEW.md` d31). Built as `AppCodeBlock`; a long text, such as a log, as `AppCodeBlock(lines, label)`, which draws only the lines in view, with the same surface, type, cap, keys and scroll bars |
| Large severity shape (check-in) | 144 |
| Status shape (Illness detail header) | 112 (owner, 2026-11-30; design review 13-b2) |
| Severity shape in a timeline row | 40 (owner, 2026-11-30; design review 13-b2) |
| Identity shape in a list row (the illness card's and the avatar's mark) | 40, 28 at Compact density (owner, 2026-12-12, "Identity shape now", replacing the severity shape of design review 04-b8) |
| Illness list card | 72 minimum height (owner, 2026-11-30; design review 04-b8); 56 at Compact density (S451, integrator's choice, 2026-12-12; for the owner to review) |
| Settings-style list row (Settings, Reminders) | 64 minimum height; it grows with its content (owner, 2026-11-30; design review 15-b6) |
| Reorder drag handle | 48 (owner, 2026-11-30; design review 04-b8) |
| Camera shutter | 72 (owner, 2026-11-30; design review 04-b8) |
| Heatmap cell | 32 by default; 40 in the month grid of Illness detail, so a month fills the card (owner, 2026-11-30; design review 13-b2) |
| Icon | 24; 18 in a selected chip or segment and in card titles (owner, 2026-11-30; design review 14-b10); 48 heading a screen state. The delta icon in the Illness detail header is 18 or 24, not 20 (owner, 2026-11-30; design review 13-b2) |
| Empty-state picture | 96 |
| Focus ring | 2 line, 2 from the control's edge |
| Toast "Undo" action | 40 high (owner exception to the 48 target, section 12) |
| Sleep dial | 248 ring, 28 track, 48 handles (owner, 2026-11-30; design review 09-b3) |

- Elevation is tonal. A shadow is used only where a surface floats over scrolling content with no
  scrim and no docked edge: the floating navigation pill and floating rail and the FAB beside the
  pill (Material level 3), and menus (level 2). The docked rail, a FAB inside a rail, sheets,
  dialogs, pickers, the side pane, the toast and all content have no shadow. A shadow is never
  the only separator: every floating surface also uses `surfaceContainerHighest`. Interaction
  changes the state layer, not the shadow (owner, 2026-11-30; sources: Material's
  m3.material.io/styles/elevation/applying-elevation and /tokens).

### 6.1 Desktop density

Two independent axes: the window size class picks the layout, the density picks the sizes. Layout
never reads the density. Density is Default (phone values, touch) or Compact (desktop values,
pointer). It follows the input type, decided once when the window opens, and the Display size
setting (Settings > Appearance: Automatic, Compact, Default) overrides it; Large is a later option.
Input type and the setting are read only at the window root and inside `core:designsystem`, which provides the density; feature code never reads them (UI-09). Do not get the effect by lowering
`LocalDensity`: it would move the window-size-class breakpoints. Source and frames:
`docs/designs/desktop-density/`. Accepted values (owner, 2026-12-02; desktop density review b1,
b3, b4, b9); the owner's changes to the design follow the tables.

**Type, sp (size / line).** Families and weights unchanged; nothing below 11sp.

| Role | Phone | Desktop |
|---|---|---|
| displayLarge / Medium / Small | 56 / 60, 44 / 48, 40 / 44 | 44 / 48, 36 / 40, 32 / 36 |
| headlineLarge / Medium / Small | 32 / 36, 28 / 32, 24 / 28 | 26 / 32, 24 / 28, 20 / 24 |
| titleLarge | 22 / 28 | 18 / 24 |
| titleMedium | 16 / 24 | 14 / 20 |
| titleSmall | 14 / 20 | 13 / 18 |
| bodyLarge | 16 / 24 | 14 / 20 |
| bodyMedium | 14 / 20 | 13 / 18 |
| bodySmall, labelMedium | 12 / 16 | 12 / 16 |
| labelLarge | 14 / 20 | 13 / 18 |
| labelSmall | 11 / 16 | 11 / 16 |

**Controls and rows, dp.** These are minimum heights; at 200% text they grow (UI-15).

| Item | Phone | Desktop |
|---|---|---|
| Button | 48 (side padding 24) | 36 (16) |
| Sheet and dialog action | 56 | 40 |
| Chip | 32 | 28 |
| Icon button | 48 (icon 24) | 36 (icon 20) |
| Avatar button | 48 (avatar 40) | 36 (avatar 28) |
| Severity button | 56 | 40 |
| Large severity shape (check-in) | 144 | 96 |
| Quick-log button | 64 (corner 20) | 48 (corner 16) |
| Extended "Log" | 56 | 40 |
| Floating pill | 64 | 64 (owner, 2026-12-07: "64dp on desktop too"; Material's toolbar keeps its 64 minimum) |
| List row, one line / two lines | 64 min | 44 / 52 |
| Settings switch row (`IconAppSwitchRow`) | 64 min | 44 |
| Count row (`AppCountRow`) | 56 min | 56 min (Material's own; S952) |
| Metric row (`AppMetricRow`, reorder handle 48 / 40) | 64 min | 52 |
| Metric switch row (`AppMetricSwitchRow`) | 64 min | 52 |
| Checkbox row (`AppCheckboxRow`, the box's target 48 / 40) | 48 min | 40 |
| Level scale button (`AppLevelScale`) | 56 | 48 (S1240) |
| Counter row (`AppCounterRow`, its steps 48 / 36 in a 40 target) | 48 min | 40 |
| Illness card | 72 min | 56 |
| Treatment row (`AppTreatmentRow`, its kind disc 40 / 28) | 72 min | 56 |
| Bento row (Today) | 168 (tile min width 176; columns: section 10) | 128 (144) |
| Text field | 56 | 40 (label stays above) |
| Switch row | 48 | 36 |
| Switch | 52 x 32 | 40 x 24 |
| Segmented control | 48 | 32 |
| Icon / small icon | 24 / 18 | 20 / 16 |
| Top bar | 64 | 48 |
| Menu item | 48 | 32 |
| Heat-map cell | 32 | 24 |
| Minimum target (A11Y-01) | 48 x 48 at Default | 40 x 40 at Compact (automatic with a pointer, or by the Display size setting) |
| Icon in screen states | 48 | 40 |
| Extended "Log" corner | per phone | 12 |
| Menu vertical padding | per phone | 8 top and bottom, Material's own (owner, 2026-12-17, S719; the design drew 4: section 14, M5) |
| Tooltip | n/a | 24 high, 8 side padding, 4 from the control |
| Toast (owner, 2026-12-03; proof slice step 21 review n8) | 56 min; action 48 ("Undo" 40, section 12); close 48; icon 24; text 14 / 20 | 44 min; action and close 36 (target 40); icon 20; text 13 / 18; start padding 12 |
| "Copy" in the crash record (debug builds; same source) | 56 high, 96 minimum width | 40 high, 84 minimum width, so "Copied" does not resize it. A failed copy reads "Couldn't copy" for 2 s (owner, 2026-12-05). Built as `AppCopyButton` on Material 3's tonal button: `surfaceContainerHigh`, `onSurface` `labelLarge`, side padding 24 (16 at Compact), as wide as its widest label in the language shown, one polite live region read as its current label |

Spacing: the same tokens, each use one step down. Screen margin 12 / 16 / 24 (compact / medium /
expanded and larger); card gap 8 / 8 / 12; card padding 12; icon-to-text gap 12; section gap in a
pane 16; dialog width 480; settings list pane 280. Card corners stay 28.

Spacing tokens (owner, 2026-12-06, S16; C34 step 38; proof slice `REVIEW.md` d39). The steps `x1` to `x12`
are sizes and keep their value at both densities. A distance with a role has a role-named token in `AppSpacing`
with one value per density, which a screen reads through `AppTheme.spacing` and never through the density
(UI-09): the screen margin and the card gap by window size, the card padding, `paneInset` (a pane's content from its
edge), `textGap` (a name to its text), `contentTopGap` (the content under a top bar), `blockGap` (blocks stacked
in a pane), `rowGap`, `sectionPadding` and `sectionGap`, the list pane's width and the pane gap.

| Token | Default | Compact |
|---|---|---|
| `screenMargin` (compact / medium / expanded and larger) | 16 / 24 / 32 | 12 / 16 / 24 |
| `cardGap` (the same) | 8 / 12 / 16 | 8 / 8 / 12 |
| `cardPadding` | 16 | 12 |
| `modalActionHeight` | 56 | 40 |
| `listPaneWidth`, `paneGap` | 320, 16 | 280, 12 |
| `paneInset` | 16 | 12 |
| `textGap` | 8 | 6 |
| `contentTopGap` | 8 | 4 |
| `blockGap` | 8 | 8 |
| `rowGap` (between list rows) | 4 | 4 |
| `sectionPadding`, `sectionGap` (a placeholder in a pane) | 24, 16 | 24, 16 |

**Navigation.** Floating rail (Medium and Expanded): 72 wide (owner, 2026-12-07), indicator 48 x 28, label
`labelSmall`. Docked rail (Large, from 1200dp): 200 wide, items 36. Top bar 48, title
`headlineSmall` at 20sp. Rail at 150% text and up drops its labels and uses tooltips. The person
switcher is a menu under the avatar from Medium up (rows of 52 at least, two lines, avatar 28, tick on the current person,
"Add person" last; owner, 2026-12-10 and 2026-12-17, S671; S721 and S731 are the integrator's) and a bottom sheet below that, chosen by window
size class, not by pointer.

**Hover, tooltips, cursor.** State layers 8% hover, 10% focus, 10% pressed, 16% dragged. Cards and
rows take the 8% layer whole; no lift or shadow. A tooltip on every icon-only button and every rail
item without a label: after 500 ms of hover, at once on keyboard focus; `inverseSurface`,
`bodySmall`, 24 high, 4dp corners. Cursor: arrow on controls, hand only on links, I-beam in text
fields. No hover-only actions. Built as `AppTooltip` on Material 3's plain tooltip, at Compact density only
(on the phone it is n/a): above the control when there is room, else below (S2); one shown by keyboard focus
hides after Material's ~1.5 s, one shown by hover stays until the pointer leaves (S3); screen readers announce
it, and its control gets a "Show tooltip" long-press action, as Material does (S4). `AppIconButton` at Compact
is a 36dp circle with a 20dp icon in a 40dp target, its label also its tooltip; every `AppIcon` is one step
smaller (16, 20, 40). A mouse click in the 2dp between the circle and the target misses, as on Material's own
icon button; a touch there lands. Proof slice `REVIEW.md` d37.

**Owner changes to the design (2026-12-02).**
- The minimum target at Compact density is 40 x 40dp, not the designer's 32 (the owner was told
  "40dp, close to Material's guidance"). Controls drawn below 40dp (for example 36dp buttons, icon
  buttons and avatar buttons, the 24dp switch, 32dp menu items and segmented controls, 28dp chips,
  24dp heat-map cells) are padded to a 40dp target (desktop density review b2).
- The 1280 x 800 window is Large: docked rail, not the floating rail the frames draw (b4).
- Today has as many columns as fit and no widest content (section 10; owner, 2026-12-24). This supersedes
  what was taken from b7: 6 columns at most and content at most 1200dp wide.
- Check-in keeps the 400dp supporting pane at Expanded and larger, not a centred dialog (b8).
- Compact applies at any window size; only the drawing of Compact in a narrow window is pending
  (F16). Right-click menus are later (F17) (b10).

## 7. Motion and haptics

- Use the Expressive motion scheme (spring-based) for spatial movement and the standard scheme for
  colour and opacity.
- Signature moments: the severity shape morphs when the band changes and its colour steps on
  every value; the FAB morphs into the check-in sheet; saving plays one confirm morph.
- Reduced motion: no morphs, no spatial springs; cross-fade only. Flare mode also reduces motion.
  Reduced motion is on when the app's motion setting is Reduced, or when it is System (the default)
  and the device asks for reduced motion (owner, 2026-11-30; SPEC H4).
- Loading (owner, 2026-11-29, "Expressive + pulse"): the indeterminate progress indicator is
  Material's Expressive loading indicator, a shape morph, with full motion. With reduced motion it
  is a still `primary` circle whose opacity pulses (from 35% to full and back, 900 ms each way), so
  nothing moves in space.
- The indeterminate indicator uses Material's own default shape sequence; no custom shapes (owner,
  2026-11-30).
- Accepted for the components (owner, 2026-11-30, from the foundation hand-off, section 7; the
  durations are approximate, because colour and opacity use the standard scheme's springs):

  | Moment | Motion | Reduced motion |
  |---|---|---|
  | Severity shape | The ratio morphs to the new band on the default spatial spring; the fill steps to each value's colour (about 200 ms) | The shape changes at once; the colour cross-fades (about 150 ms) |
  | Button press | The state layer fades in (about 100 ms); the corners ease from `full` towards `large` on the fast spatial spring and back | Colour change only |
  | Chip selection | The container cross-fades to `primaryContainer`; the check scales in on the fast spatial spring. Built (DS3a, S114): the check comes in as Material's `FilterChip` brings it, expanding on the fast spatial spring while fading, since `FilterChip` has no parameter for its icon's entrance (a UI-17 gap) | Colour change; the check appears |
  | Sheet | Rises from the bottom edge on the default spatial spring; the scrim fades in (about 200 ms); closing reverses (about 150 ms for the scrim) | Sheet and scrim fade (about 200 ms); with Material's sheet (`AppBottomSheet`), the sheet jumps into place and the scrim fades (owner, 2026-12-04; proof slice `REVIEW.md` d26) |
  | Dialog | The platform dialog's own transition and scrim (owner, 2026-12-04, proof slice `REVIEW.md` d30); replaces `HANDOFF.md`'s 200 ms fade | The same |
  | Detail pane, wide windows (owner, 2026-11-30) | Opening, the detail enters from the end edge on the default spatial spring while fading in; closing reverses it; the list stays put. The placeholder shown while no item is open moves exactly as a detail does (owner, 2026-12-03, proof slice review d12), and a sliding detail is clipped at the window edge, not at its pane's, so it runs through the margin (owner, 2026-12-03, d13) | The detail, and the placeholder, cross-fade in place |
  | Supporting pane, expanded and larger (check-in; DS2, S96, S97) | Opening, the pane enters from the end edge on the default spatial spring while fading in, clipped at the window edge, and the screen beside it narrows at once; closing reverses it, and the screen widens once the pane has gone. A plain screen keeps its place. Beside a list and its detail, the list leaves and the detail moves to the start at once, without motion, and the list comes back at once on close | The pane cross-fades; the screen changes as with full motion |
  | Confirm on save | The primary button's label cross-fades to `ic_check` while the button morphs to a circle, holds about 600 ms, then the sheet closes | The label cross-fades to `ic_check` (about 200 ms) |
  | Push between screens, one pane (owner, 2026-11-30; ADR 0004, built in C23) | Full width on the default spatial spring: the new screen enters from the end edge while the old one leaves past the start edge; back and predictive back reverse it; start and end follow the layout direction | Cross-fade both ways |

- Escape (desktop and hardware keyboards): on two panes Escape closes the open detail wherever focus is, unless the
  focused control uses Escape itself (proof slice L6; ADR 0004, 2026-12-04 amendment). On one pane Escape goes back one
  screen and does nothing on the first, as Compose does on desktop (owner, 2026-12-04, "Keep it (Recommended)"; asked:
  "Desktop, narrow window (one pane): Compose already makes Escape act as Back, so pressing Escape on any screen goes back one screen (does nothing on the first screen). No document asks for this. Keep it?").
- Haptics (phones only): a light tick on each severity value, a confirm on save.
- Design briefs: a brief for a screen asks for motion where it improves the screen and suits it,
  without overdoing it. Every animation still needs its reduced-motion form.
- Every screen brief and draft has phone frames and desktop Compact-density frames (section 6.1). Tablet
  frames are drawn only when this document does not already settle how the screen looks at that width (owner,
  2026-12-19; S960; this replaces the line of 2026-12-03, which asked for tablet frames every time).

## 8. Icons and drawables

Icons are project assets, not a built-in icon set. No icon font, no `material-icons` dependency.
Every icon in a design must be extractable as its own SVG, which is converted to an Android
vector drawable (XML) and placed in `composeResources/drawable/` for all platforms.

### 8.1 Style

As in the prototype: outline icons on a 24 x 24 grid, 2px stroke, round caps and joins, no fill.
The active navigation item may use a filled variant named `ic_<name>_filled`.

### 8.2 Rules every SVG must meet

| Rule | Requirement |
|---|---|
| File | One icon per file, `ic_<name>.svg`, lowercase snake case, no spaces |
| Canvas | `viewBox="0 0 24 24"`, width and height 24, artwork inside the central 20 x 20 |
| Colour | One colour, `#000000`; icons are tinted in code. No `currentColor` |
| Styling | Presentation attributes only (`fill`, `stroke`, `stroke-width`, `stroke-linecap`, `stroke-linejoin`). No `<style>` blocks, classes or inline `style=` |
| Elements | `path` preferred; basic shapes are acceptable. Transforms flattened before export |
| Text | None. Convert any lettering to outlines |
| Not allowed | Raster images, gradients, patterns, masks, clip paths, filters, blur, shadows, dashed strokes, blend modes, group opacity, `<use>` and symbols, scripts, animation |
| Numbers | Plain px units, at most two decimals, no percentages |
| Fill rule | Non-zero by default; set even-odd explicitly on the path that needs it |

Those limits come from the vector drawable format: it has no dashed strokes, blur, shadows,
patterns, masks, group opacity or embedded bitmaps.

### 8.3 Illustrations and multi-colour drawables

Empty states and any multi-colour art follow the same rules, with flat fills taken from the token
tables. Because they cannot be tinted, ship a light and a dark version as two files,
`<name>_light.xml` and `<name>_dark.xml`. Do not use the `drawable-light` and `drawable-dark`
resource qualifiers: they follow the system theme, and the app has its own theme setting
(section 2).

Themed images work like colours. The design system holds one image set with a light and a dark
instance, and the theme provides the one that matches the app's active theme, so a screen asks
the theme for an image and never picks a variant itself. An image is added to the set only when
it exists (owner decision, 2026-11-25).

### 8.4 Conversion and use

- Convert each SVG with Android Studio's Vector Asset Studio (or an equivalent converter) and fix
  any warning it reports; do not hand-edit path data.
- The XML must contain literal values only: no references to Android colour or dimension
  resources, which multiplatform resources cannot resolve.
- Load with `painterResource` or `vectorResource` and tint with the content colour.
- Severity shapes are generated in code so they can morph. Sleep moons ship as five drawables of
  the lit part only (`ic_sleep_quality_1` to `ic_sleep_quality_5`), drawn over a circle in code.
- Directional icons are listed below. Mirror them in code from the layout direction; do not rely
  on the drawable's own auto-mirror flag on every platform until it has been verified.

### 8.5 What a design must deliver

- Every icon is a named component whose name is its file name, used by reference on every screen.
- No icon is drawn inline, pasted as an image, or taken from an icon font or emoji.
- An `icons/` export with one SVG per component, meeting section 8.2.
- Screens show icons in `onSurfaceVariant`, `onSurface` or an on-container colour only, with these
  exceptions: `ic_warning` in an error message (under a text field) takes `error`, like the message
  beside it (owner, 2026-11-30); a completion check (the "Taken" check on the Next treatment card)
  may take `primary`, which section 3.3 gives to completion (owner, 2026-11-30; design review
  10-b3); `ic_suspect` and the confidence bar may take `secondary`, the caution colour (owner,
  2026-11-30; design review 12-b2).

### 8.6 Starter inventory

The owner approved importing the first icon set on 2026-11-30: all 42 icons below. The vector
drawables live only in `core/designsystem/src/commonMain/composeResources/drawable/`, and `AppIcons`
holds one entry per drawable. `docs/designs/icons/` holds the SVG masters (`svg/`), the preview
sheet (`preview.png`, `preview@2x.png`) and the designer's hand-off notes (`HANDOFF.md`).

The colour of an active or selected icon is teal (owner, 2026-11-30): on screens it is
`onPrimaryContainer` on the `primaryContainer` pill (section 3.2), as the foundation frames draw it.
The orange alternative is dropped: it was `severity.fill.7` in both themes, which section 3.3
forbids. The icon files are tinted in code.

The foundation design added six component icons (owner, 2026-11-30); their masters and preview are
in `docs/designs/foundation/icons/`.

The screen designs (briefs 4 to 17) deliver more icons, imported with the screens that use them.
When `ic_flare_exit` is imported it mirrors in right-to-left, because its arrow points into the
door (owner, 2026-11-30; design review 11-b13). Not imported: `ic_flip`, `ic_timeline` and
`ic_notification` (owner, 2026-11-30; design review 04-b6, 13-b1, 15-b3), and `ic_snooze` not
until notification action buttons arrive with B9 in P2 (owner, 2026-11-30; design review
10-b1). The list for the
next design round is in `docs/designs/FOLLOW-UPS.md`.

| Name | Used for | Mirrors in RTL |
|---|---|---|
| `ic_today` | Today destination | no |
| `ic_illnesses` | Illnesses destination | no |
| `ic_insights` | Insights destination | no |
| `ic_coach` | Coach destination | yes |
| `ic_add` | Quick log, add meal | no |
| `ic_settings` | Settings | no |
| `ic_check` | Mark taken, done | no |
| `ic_close` | Dismiss | no |
| `ic_back` | Back | yes |
| `ic_forward` | Next, disclosure | yes |
| `ic_more` | Overflow menu | no |
| `ic_edit` | Edit entry | no |
| `ic_delete` | Delete | no |
| `ic_calendar` | Go to date | no |
| `ic_date_range` | Custom range | no |
| `ic_person` | Person | no |
| `ic_people` | Switcher, household | no |
| `ic_meal` | Meals | no |
| `ic_drink` | Drinks | no |
| `ic_sleep` | Sleep | no |
| `ic_medication` | Treatments | no |
| `ic_flare` | Flare mode | no |
| `ic_stress` | Stress tracker | no |
| `ic_exercise` | Exercise tracker | yes |
| `ic_caffeine` | Caffeine tracker | no |
| `ic_alcohol` | Alcohol tracker | no |
| `ic_water` | Water tracker | no |
| `ic_note` | Note | no |
| `ic_reminder` | Reminders | no |
| `ic_lock` | App lock | no |
| `ic_export` | Export, share | no |
| `ic_archive` | Archive illness | no |
| `ic_camera` | Photo | no |
| `ic_filter` | Overlays, filters | no |
| `ic_info` | Information | no |
| `ic_warning` | Seek-care card; screen error state (owner, 2026-11-30) | no |
| `ic_retry` | Try again, in the screen error and offline states (owner, 2026-11-30) | no |
| `ic_offline` | No connection, in the offline state (owner, 2026-11-30) | no |
| `ic_today_filled` | Today, active navigation item | no |
| `ic_illnesses_filled` | Illnesses, active navigation item | no |
| `ic_insights_filled` | Insights, active navigation item | no |
| `ic_coach_filled` | Coach, active navigation item | yes |
| `ic_remove` | Minus stepper on the severity input | no |
| `ic_theme` | Appearance row in the Settings list (settings design, `HANDOFF.md` part 2) | no |
| `ic_haptics` | Haptics row in the Settings list (settings design, `HANDOFF.md` part 2) | no |
| `ic_trackers` | Trackers row in the Settings list: Material Symbols Outlined `checklist`, weight 400, Apache License 2.0, its path scaled from the 960 box to 24 (S694, S697) | no |
| `ic_privacy` | Privacy and lock row in the Settings list: a shield (settings design, `icons/`) | no |
| `ic_mask` | "Mask the app preview" in Privacy and lock: a hatched square (settings design, `icons/`) | no |
| `ic_hidden` | A hidden person in Privacy and lock: a person with a slash (settings design, `icons/`) | no |
| `ic_storage` | What is stored row in the Settings list: a storage drum (settings design, `icons/`) | no |
| `ic_crash_report` | Logs and reports row in the Settings list: a bug (follow-ups design, F2, `icons/`) | no |
| `ic_drag_handle` | The reorder handle of a metric row in the illness editor (illness-profiles design, `icons/`) | no |
| `ic_restore` | Restore an archived illness (illness-profiles design, `icons/`) | no |
| `ic_repeat` | "Same as last time" in the check-in (check-in design, `icons/`) | no |
| `ic_cream` | Cream, a kind of treatment (treatments design, `icons/`) | no |
| `ic_supplement` | Supplement, a kind of treatment (treatments design, `icons/`) | no |
| `ic_therapy` | Therapy, a kind of treatment (treatments design, `icons/`) | no |
| `ic_as_needed` | An as-needed treatment or use (treatments design, `icons/`) | no |
| `ic_time` | A time, such as "Now" (check-in design, `icons/`) | no |
| `ic_scale`, `ic_yes_no`, `ic_count`, `ic_duration`, `ic_bristol`, `ic_body_area` | The metric types Scale 0 to 10 (also the check-ins count of What is stored, S952), Yes or no, Count, Duration, Bristol and Body area; Photo uses `ic_camera` and Note `ic_note` (illness-profiles design, `icons/`) | no |
| `ic_sleep_quality_1` to `ic_sleep_quality_5` | The lit part of each sleep moon, drawn over a `surface` disc in code | no |

## 9. Navigation shell

Destinations: Today, Illnesses, Insights, Coach. Quick log is an action, not a destination.
Settings and the person switcher live in the Today top bar.

### 9.1 Phone (compact width)

A floating pill with a separate FAB beside it, anchored bottom-centre.

| Part | Spec |
|---|---|
| Pill | 64dp high at both densities (owner, 2026-12-07), `full` corners, `surfaceContainerHighest`, level 3 shadow, 8dp inner padding, 4dp between items |
| Inactive item | Icon only, `onSurfaceVariant` (the Coach icon uses `tertiary`), in a target of at least 48 |
| Active item | Indicator with icon and label in `labelLarge`; `primaryContainer` / `onPrimaryContainer`; Coach uses `tertiaryContainer` / `onTertiaryContainer`. Items are Material's `ShortNavigationBarItem` with the icon at the start, so the indicator is 40dp high, 36 at Compact (owner, 2026-12-07: "Material item, 40dp") |
| FAB | 64 x 64dp, `largeIncreased` corners, `primary` / `onPrimary`, 8dp from the pill on the trailing side |
| Position | 12dp above the system navigation inset, at least 16dp from each side edge |
| Content inset | Scrolling content gets bottom padding equal to the pill height plus offsets, so the last item is never covered |

- Semantics: the pill is a tab list; each item is a tab with a selected state and a label, even
  when the label is not drawn.
- At 200% font scale, fall back to icon-only with the active pill still drawn, and keep the label
  in semantics.
- In right-to-left the item order reverses and the FAB moves to the left side.
- Material's floating toolbar is specified for actions, not navigation. This bar reuses its
  geometry but is a project component with navigation semantics. That is a deliberate deviation.

### 9.2 Expressive options

Each is optional and independent. None is required for P1. Decided so far (owner, 2026-11-30):
option 2 ships in P1 (design review 03-b11); option 1 is not in P1, because "3 of 4" reads as a
target the person is behind on (design review 03-b11); option 4 is not used, because the flare
screen has no pill or FAB (design review 11-b6). Option 3 waits: meals are reached from the Diet
card in P1, and a "Meal" choice on the FAB is revisited when the FAB menu is decided (design review
08-b1). Options 5 to 7 are undecided.

1. **Progress FAB.** A ring around the FAB shows today's check-ins (for example 3 of 4).
2. **Travelling indicator.** The active pill slides between items on a spring.
3. **FAB menu.** Long-press or drag up on the FAB to fan out Symptoms, Meal, Sleep and Med.
4. **Flare bar.** In flare mode the pill and FAB merge into one full-width button.
5. **Person chip.** The active person's avatar docks at the leading end of the pill.
6. **Scroll collapse.** On scroll down the pill shrinks to the active icon; the FAB stays.
7. **Frosted bar.** Translucent blur behind the pill. Not recommended as the default: it lowers
   contrast over busy content and behaves differently per platform.

### 9.3 Larger windows

| Window width | Navigation | Quick log |
|---|---|---|
| Compact, under 600dp | Floating pill, bottom-centre | FAB beside the pill |
| Medium, 600 to 839dp | Floating vertical rail on the leading edge, icons with labels beneath | FAB at the top of the rail |
| Expanded, 840 to 1199dp | Same floating rail | FAB at the top of the rail |
| Large, 1200dp and up | Docked rail with labels beside icons | Extended FAB at the top of the rail |

Navigation follows the window size class on every platform, desktop included, as UI-09 requires:
a desktop window at the 400 x 600dp minimum shows the pill, at medium and expanded widths the
floating rail, and from 1200dp the docked rail (owner, 2026-11-30; design review 03-b3; this
replaces "on desktop the rail is always docked").
The default 1280 x 800 desktop window is Large, so it shows the docked rail (owner, 2026-12-02;
desktop density review b4).

Rail sizes (owner, 2026-11-30; design review 03-b1):

| Part | Spec |
|---|---|
| Floating rail | 80dp wide (72 at Compact density: owner, 2026-12-07, because Material keeps 20dp beside an item and the indicator stays 48 x 28), 16dp from the leading and top edges, 32dp corners, `surfaceContainerHighest`, level 3 shadow; 56 x 32dp active indicator; label in `labelMedium` beneath the icon; FAB on top |
| Docked rail | 220dp wide, full height, no shadow; 56dp-high items with the icon and a `labelLarge` label beside it; the extended FAB (section 6) on top, with no shadow |

## 10. Adaptive layout

Layouts are driven by window size class, never by device type, and pane behaviour comes from
Navigation 3 scenes, all the project's own in `core:designsystem` (ADR 0004): the list-detail scene, built on
Material's list-detail scaffold, a single-pane scene for every other screen, and the form scenes. An entry marked
`AppModalRole.form()` and drawn with `AppModalForm` opens as a sheet, a dialog or a supporting pane by size class, as
the Check-in row says; the pane is beside the screen in the screen's own scene, so `NavDisplay` runs no transition
(DS2; decisions S94 to S99 in `DECISIONS-TO-REVIEW.md`). On a window with a vertical hinge the pane fills the side
after the fold instead of 400dp, and the screen ends at the hinge (owner, 2026-12-10, "Split at the hinge").
A form that opens from a full screen it must leave whole is marked `AppModalRole.dialog()`: a bottom sheet at Compact
and the 560dp dialog at every other size, never a pane (S850; ADR 0004, amendment of 2026-12-19). The illness
editor is such a screen, also where it is the detail beside its list, so it and the metric editor are never two sheets
on top of each other. Navigation that would drop an editor with unsaved changes asks "Discard changes?" first, in one
dialog above whatever is open (owner, 2026-12-20; S995).

| Screen | Compact | Medium | Expanded and larger |
|---|---|---|---|
| Today | Bento, as many columns as fit, at least 2 | Bento, as many columns as fit | Bento, as many columns as fit, full width |
| Illnesses and Illness detail | One pane, push to detail | One pane | List and detail side by side |
| Insights | One pane | One pane | List and chart side by side |
| Illness editor, and its templates | Full screen | Full screen | Beside the Illnesses list, which keeps its narrow pane; the fields and Save at most 720dp wide (owner, 2026-12-19; S991). Full screen where there is no list |
| Metric editor, over the illness editor | Modal bottom sheet | Centred dialog, max width 560dp | Centred dialog, max width 560dp (owner, 2026-12-19; S850) |
| Check-in | Modal bottom sheet | Centred dialog, max width 560dp | Supporting pane beside the current screen, 400dp wide on the trailing side (owner, 2026-11-30; design review 06-b9) |
| Date range picker | Full-screen modal | Dialog | Dialog |
| Coach | One pane | One pane | Thread list and conversation |
| Settings | One pane | One pane | List and detail |

- Foldables: never place a control across the hinge; with two panes, split at the hinge.
- Desktop adds hover and focus states on every control, visible focus rings, keyboard shortcuts
  for the four destinations and Quick log, scroll bars, and a minimum window of 400 x 600dp. The
  shortcuts are Ctrl (Cmd on macOS) with 1, 2 and 3 for Today, Illnesses and Insights, and with N
  for Quick log (owner, 2026-11-30; design review 03-b12).
- Desktop window: it opens 1280 x 800dp, centred on the screen, and cannot be resized below the
  400 x 600dp minimum (owner, 2026-12-02 for "1280 x 800, centred"; Compose's default of 800 x 600
  was too small). Main-session choice, 2026-12-02, for the owner to confirm: on a screen whose usable
  area (without the taskbar) is smaller, the window opens at that area's size instead, and the minimum
  is capped to that area too (a usable height of 580dp gives a 580dp minimum height), so the title
  bar and the window stay on screen. The
  sizes are `AppWindowDefaults` in `core:designsystem` (UI-01); `:desktopApp` only reads them and
  the screen's usable bounds, and the layout still follows the window size class (UI-09). The
  window does not remember its size or place between launches yet.
- A detail's text card is at most 720dp wide, at the start of its pane, at every window width, so
  lines stay readable (owner, 2026-12-03; proof slice step 21 review n3).
- Bento tiles keep their aspect and reflow; they never stretch into wide strips. When two columns do
  not fit, for example at 200% font on a phone, the grid falls to one column (owner, 2026-11-30).
  Superseded in part (owner, 2026-12-24): at normal text a window narrower than 600dp keeps two columns
  even where two tiles of the minimum width do not fit (next rule).
- Today's bento grid has as many tiles of the minimum width (176dp, 144dp at Compact density; section 6.1)
  as fit the width it is given, with their gaps, with no most columns. It uses the full width it is given;
  other screens keep their own limits. A window narrower than 600dp has at least two columns at normal text.
  From 600dp up there may be one, as in the about 216dp left beside a side pane in an 840dp window (owner,
  2026-12-24: "One column there (Recommended)"). From a font scale of 1.5 there may be one in any window
  (S1281; integrator's choice, for the owner to review).

## 11. Components

| Component | Notes |
|---|---|
| Bento card | `surfaceContainer`, `extraLarge` corners, 16dp padding (12 at Compact density, section 6.1), answers one question, no shadow. Built as `AppCard`, whose `onClick` form is one button with a focus ring (S1265, S1266; integrator's choice, for the owner to review). The grid is `AppBentoGrid` of `AppBentoTile`s: as many columns of at least 176dp (144) as fit its width, at least two at normal text in a window narrower than 600dp and at least one from 600dp, no most columns and no widest content (section 10; owner, 2026-12-24). A tile is one or two columns wide, a row at least 168dp (128) and every tile of it as high as the tallest (S1275, S1277, S1278); from a font scale of 1.5 the minimum grows with the scale and there may be one column (S1281, S1282; integrator's choice, for the owner to review) |
| Today ring | Track `outlineVariant`, progress `primary`, round caps, value in `headlineMedium`. Built as `AppTodayRing` on Material's `CircularProgressIndicator`: 96dp with an 8dp line (80 and 6 at Compact), growing with the font scale, shrinking as a square in a narrower place, where the caller gives it at least 64dp times the font scale, clockwise from the top in both directions, read by the caller's sentence alone (S1267 to S1269; integrator's choice, for the owner to review) |
| Illness pulse card | Label, current severity shape in the illness accent, value in `displayMedium`, 7-day sparkline in accent |
| Illness card (`AppIllnessCard`, the Illnesses list) | Material's clickable `Card`, `extraLarge` corners, `surfaceContainer`; `primaryContainer` and read as selected when its illness is open beside the list. The illness's identity shape in its accent `container` with its initial (as the avatar, owner, 2026-12-12), the name in `titleMedium` and today's line in `bodyMedium` `onSurfaceVariant`, today's value in `titleLarge` read by its spoken form, then `ic_forward`. 72dp minimum height (56 at Compact), growing with larger text; 16dp side padding (12 at Compact), 12dp above and below (8 at Compact) (S451) |
| Treatment row | One treatment in a list (`AppTreatmentRow`; treatments design, `HANDOFF.md` section 2, and follow-ups design, F8): a `surfaceContainer` row with `extraLarge` corners, 72dp minimum (56dp at Compact density): the kind's icon in a 40dp (28dp) `surface` disc (in the open row `onPrimaryContainer` at 12%, as the settings row's), the name in `titleMedium`, the schedule line in `bodyMedium`, an 8dp status dot with "Active" (`primary`) or "Stopped" (`onSurfaceVariant`), the linked illnesses with their identity marks or "Not linked to an illness" in `bodySmall`, and `ic_forward`; the whole row is one button, and the one open beside the list is `primaryContainer`. Built on Material's `ListItem` |
| Sparkline and charts | 2.5dp stroke, round joins; gaps break the line; baseline is dashed `outlineVariant`; every chart has a text summary. Severity charts add dotted guides at 5 and 10 with their numbers (owner, 2026-11-30; design review 14-b6). Axis labels are text in sp and scale at 200% font; where they do not fit, fewer ticks are shown or the labels move below (owner, 2026-11-30; design review 14-b7). The sparkline is `AppSparkline`, drawn on a `Canvas`: 32dp high (24 at Compact), the accent and the range from the caller, a lone value a dot (S1270, S1271; integrator's choice, for the owner to review) |
| Heatmap cell | `small` corners, severity fill by value, stroke rule from section 3.4, dashed empty cell for no data |
| Chip | 32dp high, `full` corners; selected uses `primaryContainer` and adds `ic_check` at 18dp; status dot plus label, never dot alone. Exception: a selected illness chip (check-in) uses the illness's accent container pair, `ic_check` and a 2dp accent outline, always with the name (owner, 2026-11-30; design review 06-b5). Built as `AppChip` and `AppIdentityChip` on Material's `FilterChip` (DS3a; S111 to S114), 32dp high and 28dp at Compact density. An identity chip (check-in's illnesses and the person editor's colours) shows the identity's shape at 12dp in its accent where an unselected chip had a dot (owner, 2026-12-13; S536, S590). A disabled identity chip (an archived illness's colour) fades whole to 38% in its own colours, so the accent, the mark and the check still show (illness profiles design, deviation 3; S812) |
| Severity input, 0 to 10 | Large shape with the number, and five 56dp shape buttons. First tap on a button sets the band's lower value (1, 3, 5, 7, 9); a second tap sets the upper (2, 4, 6, 8, 10). A "None" chip sets 0. Minus (`ic_remove`) and plus (`ic_add`) steppers on the large 144dp shape reach any value. Selected button has a 3dp `primary` ring. An unselected button shows its band's lower-value colour, the selected one the chosen value's colour, with "1–2" to "9–10" under each. With nothing selected the shape is a dashed circle with "–" and the minus stepper is disabled (owner, 2026-11-30). Built as `AppSeverityInput` on `AppSeverityShape`, an unclipped selectable box (the target, 56dp or 40dp) around Material's `Surface` for the star, and `AppIconButton` (DS4; S1022, S1029, S1031 to S1033): the edge of a shape is judged against the surface the input sits on (screen `surface`, card `surfaceContainer`, sheet `surfaceContainerLow`), disabled fades only the shapes, the five buttons shrink together, never below 48dp (40dp at Compact), when the row would not fit, a third tap on a band button returns to its lower value, minus reaches 0 from 1, plus from no value gives 1 and stops at 10, the band label is isolated from right-to-left text (S457), and the shapes keep their size at 200% text |
| Yes/no input | Two chips, "Yes" then "No", in a group named for the metric (illness profiles design, section 3; review 04-b10). Built as `AppYesNoChips` on `AppChip`, so Material's `FilterChip` (DS4; S1020, S1024): the chosen chip has `ic_check`, none is chosen with no value (not "No"), the container is the sheet's `surfaceContainerHigh` unless a placement says otherwise, and they wrap at 200% text. Read as radio buttons, since only one can be chosen (S1036). Tapping reports the answer; the metric header's "Clear" clears it (S1034) |
| Duration input | Chips for 15 min, 30 min, 1 h, 2 h and "Other" (illness profiles design, section 3; review 04-b10). Built as `AppDurationChips` on `AppChip` (DS4; S1023): the sizes, check, placement and wrapping of the yes/no input; a value that is not a chip chooses "Other", whose label the caller writes. Tapping "Other" opens two inline number fields under the chips, "Hours" then "Minutes" (S532; F7 handoff section 3.7 and its `f7-duration-*` frames): hours 0 to 23, minutes 0 to 59, at least one minute, 112dp wide with 8dp between, stacked at full width at 200% text; empty, each shows a grey "0" under its small label; the error under both in `error`, a polite live region, with only the wrong field marked. The form keeps the input as one `AppDurationValue` (none, a chosen duration, or the fields open with their texts) and applies each event the input reports with `after` (S1037); each field keeps its own text and cursor while the user types (UI-12) and takes the form's text only when the form changes it otherwise. The error, a Save that waits (`canSave`), what Save stores (`savedMinutes`, S1047), the header's "Clear" (`canClear`, shown with the fields open too, S1048) and the minutes on "Other" (`otherMinutes`, the value the fields were opened over, S1049) all come from the value. Only digits are kept, Arabic-Indic ones as 0-9, and a key filtered out is no typing; once something is typed, empty or zero is "Enter 1 minute or more"; fields left with nothing typed close back to the value they were opened over; a stored value of 24 hours or more opens as it is with the hours error; they close on Done or when focus leaves with a valid entry, and a preset or "Clear" ends an error; one chip is chosen at a time; tapping the chip opens the fields with its value. With the mouse, a press anywhere in the window keeps the fields until its release, so a click on a control below them lands at the first click (S1181; the window's presses come from `AppPointerPressRoot` at the app's root and from each sheet and dialog, S1180), and a click on the open "Other" chip changes nothing (`UNVERIFIED.md`, DR21, with the deviations from the frames). The input without the fields (`minutes` and `onChoose`) only reports the tap on "Other" |
| Count input | `ic_remove`, the number in `headlineMedium` with its unit beneath, `ic_add` (illness profiles design, section 3). Built as `AppCountStepper` on `AppIconButton` (Material's `IconButton`; DS4; S1021, S1025): the buttons are 48dp (36dp in a 40dp target at Compact), minus is disabled at 0 and with no value, no value is a dash read as "no value" and is not 0, plus from no value gives 1 and stops at 999, and the number is one polite live region |
| Note input | A three-line text area (illness profiles design, section 3). Built as `AppNoteField` on Material's outlined text field with `AppTextField`'s border and floating label (DS4; S1026): three lines high, growing to six and then scrolling, sentence case, Enter starts a line. It keeps no text: `DebouncedTextField` in `core:ui` does (UI-12) |
| Metric header | The header over every metric input, the same for every input type (S1034; owner, 2026-12-22, "A small Clear button"): the metric's name in `titleMedium`, an optional helper line in `bodySmall` `onSurfaceVariant` ("From the last entry", as the check-in hand-off draws it) and at the end Material's text button "Clear" in `primary`, shown only when the metric has a value. Its place stays when hidden, so nothing moves; it is read as "Clear" with the metric's name ("Clear Itch") and is at least the theme's target, 48dp (40dp at Compact). Built as `AppMetricHeader` on Material's `TextButton` (DS4; S1034). The inputs themselves never clear |
| Sleep quality input, 1 to 5 | Five 56dp moon buttons from section 3.5, with the word under the selected one. On the Last night card it is the compact form: 48dp buttons with a 36dp moon; the editor keeps 56dp (owner, 2026-11-30; design review 09-b2) |
| Sleep dial | A 248dp 24-hour ring, 12 AM at the top, a 28dp track in `surfaceContainerHigh`, a `primaryContainer` arc and two 48dp `primary` handles, the duration in the centre; the plain Bed and Wake time fields always stay beside it; labels from the locale formatter; the dial does not mirror (owner, 2026-11-30; design review 09-b3) |
| Level scale (Stress) | Five 56dp buttons with `large` corners, levels 1 to 5, a rising-bars glyph drawn in code (like the severity shapes, section 8.4) over the number; selected `primaryContainer` with a 3dp `primary` ring; neutral, never the star shapes or the warm ramp; tapping the selected level again clears it (owner, 2026-11-30; design review 05-b1, 05-b2). Built as `AppLevelScale` on Material's selectable `Surface` (DS6; S1240 to S1243): 48dp buttons at Compact, growing in height with text and shrinking together in width when five do not fit (no floor: under 48dp wide in less than 272dp); each read as a button "Stress, level 3 of 5" with its state, the chosen one with the action "Clear"; the glyph does not mirror |
| Counter row | One full-width row per counted tracker (Caffeine, Alcohol, Water): icon, name, minus, count, plus, each step 48 x 48dp, 48dp minimum height; minus disabled at 0 (owner, 2026-11-30; design review 05-b3, 05-b4). Built as `AppCounterRow` on Material's `Surface` and `IconButton` (DS6; S1244 to S1248): `extraLarge` corners, the container behind the steps so their focus rings are whole and cross the row's edge by up to 4dp, `surfaceContainerHigh` at 0 and `primaryContainer` above it, 40dp high at Compact, plus disabled at the caller's maximum; the steps go under the name when its longest word does not fit beside them; the name is read as "Caffeine, 2" and announced when it changes |
| Usual-meal item | 48dp-high pill holding a saved, favourite or recent meal; one tap logs it (owner, 2026-11-30; design review 08-b7) |
| Bristol input | Seven buttons, glyph over number, in two rows of four and three, each 48dp or more (owner, 2026-11-30; design review 04-b3). Built as `AppBristolInput` on Material's selectable `Surface` (DS4; S1027): `large` corners, the chosen button `primaryContainer` with a 3dp `primary` ring, each at least 64dp high (56dp at Compact) and 40dp wide at Compact, growing to 96dp, read as a radio button "Bristol type N" with its state, and no help word until design review b11 is settled |
| Range selector | Chips: 7, 30, 90, All, Custom. Custom opens the date range picker; the chosen range then shows in the chip (for example "1 Sep to 23 Nov") |
| Date range picker | Material date range picker bounded by the first entry and today; selected days `primaryContainer`, endpoints `primary`; week start and month names from the locale |
| Go-to-date | A calendar action on Today and on the Timeline that opens a single-date picker and shows that day's entries |
| Segmented tabs | Connected button group, 48dp high, 1dp `outline` border, `full` corners; labels in `labelMedium` (owner, 2026-11-30); selected `primaryContainer` with `ic_check`. Built as `AppSegmentedTabs` on Material's single-choice segmented button row (DS3b; S115, S116), 48dp high and 32dp at Compact density |
| Top bar | Optional Back, then the title in `headlineSmall` (a heading), then the actions; 64dp minimum height, growing to the title's height when it wraps, with no space above or below it then; the title 16dp from the start, Back 12dp from the start with the title 8dp after it, the last action 16dp from the end, 4dp between the title and the actions; no fill of its own, title and icons `onSurface`; one group for screen readers (owner, 2026-12-05; proof slice `REVIEW.md` d33). At Compact density: 48dp minimum, title 20 / 24, Back's 36dp circle 8dp from the start with the title 6dp after it, the last action 12dp from the end; without Back the title starts 16dp in, Material's smallest inset, not the frame's 12 (S1; `REVIEW.md` d37). A destination's bar can show a button where Back would be, such as Today's avatar, in Back's place and with the title where it is after Back, at both densities (S970). Built as `AppTopBar` on Material 3's `TopAppBar` |
| List row | A row that opens something (`AppListRow`, `LetterAppListRow`): 64dp minimum height with one line or two, growing with its text; 16dp side padding, 8dp top and bottom (an implementation choice on the spacing token, within what the frames allow; proof slice review, after d11), 16dp between its parts; the name in `titleMedium` `onSurface`, an optional second line in `bodyMedium` `onSurfaceVariant`, `ic_forward` at the end in `onSurfaceVariant` (mirrors). The whole row is one button. Selected (the item open beside the list): a `primaryContainer` pill behind the whole row with `extraLargeIncreased` corners, its content in `onPrimaryContainer`, read as "selected". Rows sit 4dp apart. Leading rounded-square letter mark (a4; the avatar's mark with neutral colours, merged on 2026-12-10 by the owner, S142): 40dp, 28dp at Compact, the name's first letter in `titleMedium`; `surfaceContainerHigh` with an `onSurfaceVariant` letter, and in a selected row `onPrimaryContainer` at 12% over the pill with an `onPrimaryContainer` letter (owner, 2026-12-03, "Follow the frames"; proof slice review d11); screen readers skip it. The pill's corner is proof slice review d2. Built as `AppListRow` on Material 3's `ListItem`: the selected pill fades in and out with Material's colour motion (about 0.1 to 0.2s), reduced motion included (owner, 2026-12-05; proof slice `REVIEW.md` d34). At Compact density (section 6.1; `REVIEW.md` d38): 44dp minimum with one line and 52dp with two, 12dp side padding, 6dp top and bottom, 12dp between its parts, the 28dp letter mark (S142), a 20dp forward icon, Material's 8% hover layer over the whole row. Led by an avatar (`AvatarAppListRow`; people list, design 07; S409): the same row with the person's or illness's avatar in place of the letter mark (section 5.3 shape in its accent `container`, the initial in `onContainer`, 40dp, 28dp at Compact), its title the identity's name; in a selected row the avatar keeps its accent; screen readers skip it |
| Settings row | A row of the Settings list that opens a screen (`IconAppListRow`): the list row above led by an icon in a disc, 40dp (28dp at Compact density) in `surfaceContainerHigh` with the icon in `onSurfaceVariant`, and in a selected row `onPrimaryContainer` at 12% over the pill with an `onPrimaryContainer` icon; the current value in `bodyMedium` `onSurfaceVariant` before `ic_forward`. Built on the list row's Material 3 `ListItem` (clickable). The disc only decorates, because the title says it (settings design, `HANDOFF.md` part 2) |
| Settings switch row | A row with a switch and no screen of its own, such as Haptics (`IconAppSwitchRow`): the same disc, the label in `titleMedium`, Material 3's `Switch` at the end. 64dp minimum (44dp at Compact density, section 6.1), growing with its label. Built on Material 3's toggleable `ListItem`, whose checkbox role is replaced by the switch role; the whole row is one control, and the switch has no handler of its own. Keyboard focus draws the focus ring around the row |
| Settings switch row with a line | `IconAppSwitchRow` given an `AppSwitchRowContent` with a `line`: the line in `bodyMedium` and `onSurfaceVariant` under the label, read after it (follow-ups F3, "App lock" over "The device's own unlock") |
| Settings switch row without an icon | `LineAppSwitchRow`: the label and its line, then the switch, with no disc (follow-ups F2, "Keep a local log"); otherwise `IconAppSwitchRow` |
| Avatar switch row | A person's switch (`AvatarAppSwitchRow`; follow-ups F3, Hidden people): the list row's avatar, the name in `titleMedium`, an optional mark before the switch (`AppRowMark`: `ic_hidden` at 18dp and "Hidden" in `bodyMedium`, `onSurfaceVariant`), then the switch; the switch row's sizes. Not enabled, Material greys it, it ignores taps and screen readers announce it disabled ("Me", S762) |
| Note | A neutral note in place of a control the device cannot offer (`AppNote`; settings design, "Not available"): `surfaceContainerHigh`, `large` corners, 16dp by 12dp padding, the text in `bodyMedium` and `onSurfaceVariant`, no role. With an action (`AppNoteAction`; settings `REVIEW.md` c3, "The export didn't finish") it has a tonal button on `surface` 8dp under the text and is a polite live region, because it comes while the screen is open |
| Count row | How many there are of something (`AppCountRow`; settings design, "What is stored"): the icon in `onSurfaceVariant`, the name in `titleMedium`, the count in `titleLarge` at the end, its tabular figures under each other. Built on Material 3's `ListItem` without an action: no role, read as "Check-ins, 2,100" |
| Metric row | A metric of the illness editor (`AppMetricRow`, illness-profiles design 04, `HANDOFF.md` section 2; 04-a5): the reorder handle `ic_drag_handle` in a 48dp target (40dp at Compact density), the name in `titleMedium`, the type icon and its line ("Scale 0 to 10 · lower is better") in `bodyMedium` `onSurfaceVariant`, and Material 3's `Switch` for "Required" at the end, named "Itch required in check-in". Built on Material 3's clickable `ListItem`, whose tap opens the metric; 64dp minimum (52dp at Compact), growing with its text. The handle is its own control named "Reorder Itch": dragging it moves the row one place each time half of the next row, whatever its height, is passed, and the row stays under the finger (the rows are drawn in `AppMetricRows`, which lets a row see its neighbours), the Up and Down arrow keys move it while the handle has keyboard focus, and screen readers get the actions "Move up" and "Move down" where they apply. While dragged, the row uses the list item's dragged state: `surfaceContainerHigh`, no shadow, following the finger; the rows it passes move at once, without a spring (S809) |
| Metric switch row | A metric and its "Required" switch on onboarding's metrics step (`AppMetricSwitchRow`, onboarding drafts): the metric row's name, type icon and line without the reorder handle and with no tap of its own. The whole row is one control with the role of a switch, so a tap anywhere on it turns "Required" on or off, and screen readers read the name and the line with "Required" or "Not required" as the switch's state; the rows stand under the illness's name, the heading, with "Required" at the end. Material 3's `ListItem` and `Switch`; 64dp minimum (52dp at Compact), growing with its text |
| Time input | The evening time on onboarding's reminder step (`AppTimeInput`, onboarding drafts): Material 3's `TimeInput` with its hour and minute boxes, and AM and PM when the device uses the 12 hour clock (`SPEC.md` J4), centred in the column on every platform (S923). The time given is read when it is first shown; after that the boxes hold it and each change is sent in minutes after midnight (S1019). Material's AM and PM buttons are drawn at its own size; the 40dp buttons of S922 are a gap (`UNVERIFIED.md`) |
| Radio row | 64dp-minimum row with a 24dp radio (2dp ring, 12dp dot), a label and an optional helper line; used for Appearance, Display size and the Motion choice in Settings instead of segmented tabs (owner, 2026-11-30; design review 16-b11). Built as `AppRadioRow` in an `AppRadioGroup` on Material's single-selection `ListItem` and `RadioButton` (DS3c; S117, S118); Material's ring is 20dp (`UNVERIFIED.md`, DR18c) |
| Checkbox row | A tick box with its label, such as the start error's "I understand everything will be deleted" (`AppCheckboxRow`; start-error draft, sections 8 and 9): Material's toggleable `ListItem` holding Material's `Checkbox` (an 18dp box, 2dp line) in the middle of a touch target, the label 4dp after it in `bodyMedium` and `onSurface`, no padding of its own. Ticked: `primary` with an `onPrimary` tick; unticked: an `outline` line. The whole row is one checkbox named by its label, and Material's hover, press and focus layer covers the whole row in one shape (S1092; integrator's choice, for the owner to review); the focus ring lies just inside the box's touch target. Disabled at Material's 38% |
| Buttons | Filled `primary` for the one main action; tonal `surfaceContainer` tier for the rest, label in `onSurface`; on a card the tonal button is `surface` (section 3.2), built as `OnCardAppButton` (C27); `secondaryContainer` for "Test" on a suspect. Onboarding's "Skip" is Material's text button, label in `primary`, and its "Next" is full width (owner, 2026-12-19; S920); "Skip" stands above "Next" (integrator's choice, 2026-12-19, for the owner to review; S921). The text button is `AppTextButton` on Material's `TextButton`: at least the touch target high, its label in `labelLarge`, the focus ring on keyboard focus. Its destructive form, `DestructiveAppTextButton`, has its label and an optional leading icon in `error`: a quiet way into a delete that is then confirmed, such as the start error's "Start fresh" with `ic_delete` (start-error draft, sections 2 and 9); with an icon it has Material's text-button padding, 12dp before the icon and 16dp after the label, and disabled it is at Material's 38%. An optional leading icon (16dp before it, 24dp after the label). The filled `primary` button and the destructive `error` / `onError` one (the delete question's "Delete", the discard question's "Discard") are `PrimaryAppButton` and `DestructiveAppButton` on Material's `Button` (S589). Disabled: container `onSurface` at 12%, label at 38%: Material's values, which also match the switch and text field and separate a disabled button from the surface more clearly for people with low vision (plan choice, delegated by the owner, 2026-11-30). While its action runs, the primary button is `BusyPrimaryAppButton`: the same button disabled, with the small (20dp) progress indicator before its label, such as "Saving"; read as disabled and in progress, the indicator silent (illness profiles design, "Saving"; S812). The tonal and the destructive button have the same busy form, `BusyAppButton` (the start error's "Saving") and `BusyDestructiveAppButton` ("Deleting", in the start error's dialog and the delete flow): disabled with Material's colours, so a busy destructive button is no longer in `error` (start-error draft, sections 4 and 8) |
| Text field | Material's outlined field with its floating label inside, Material's 56dp minimum height and 4dp corners; border `outline`, 2dp `primary` when focused, `error` on error; an error message under it in `bodySmall` `error` after `ic_warning` (owner, 2026-11-30) |
| Toast (replaces the snackbar) | Owner, 2026-11-30; design review 17-b1 to 17-b12. It replaces the earlier `inverseSurface` snackbar, and the 40dp "Undo" exception (sections 6 and 12, A11Y-01, CR2) is now the toast's. A card with `medium` corners, the window width less 16dp (at most 480dp on larger windows), a 2dp border (`error` for the Error kind, owner, 2026-12-03, proof slice step 21 review n7; the Confirmation kind has a `primary` border (integrator's choice, 2026-12-13, S538; for the owner to review); the colour for the Warning kind is open for the owner), no shadow; an icon, the message in `bodyMedium`, an optional text action in `labelLarge` ("Undo" 40dp high) and a 48dp close button. Kinds and colours use existing roles only, no new colours: Confirmation `primaryContainer` / `onPrimaryContainer` with `ic_check`; Warning `secondaryContainer` / `onSecondaryContainer` and Error `errorContainer` / `onErrorContainer`, both with `ic_warning`; Info (`ic_info`), Offline (`ic_offline`) and Undo neutral in `surfaceContainerHighest` with a 2dp `outline` border. The action takes the message's colour (`primary` on the neutral kinds). Timing: 4 s without an action, 10 s with one, longer when the platform's accessibility timeout is longer and as the text grows; Error and Undo stay; the timer pauses on press, hover, focus and screen-reader reading. The close button is on every toast with an action or that stays, and on every toast at Compact density: "always on desktop" (owner, 2026-12-07), an exception to UI-09. Swipe dismisses plain toasts only; Undo and Error close only with the close button. Escape never closes a toast; it goes to the sheet, the dialog or the back (owner, 2026-12-17). Queue (owner, 2026-12-13, S600, replacing 17-b6; ADR 0011, "toasts stack"): toasts stack, the oldest at the bottom and each newer one 8dp above it, three visible at most; fewer when the stack would be taller than half of the space left once the top and bottom insets are taken away, the bottom inset including the open keyboard (owner, 2026-12-14, S604); a later toast waits and comes on top when a visible one ends, the others closing up; undo offers and Errors wait at the front (owner, 2026-12-13, S608); three wait at most, one more dropping the oldest waiting toast that has no action and hides by itself, and more than three can wait when only toasts that cannot be dropped are waiting (S18); each visible toast has its own timer (integrator's choice, S605; for the owner to review); a repeat stays one toast in its place; a newer undo offer still ends the older one, whose removal stands (17-b3), and enters in the same step as any new undo offer does, on top of the stack when there is a place and otherwise behind the undo offers and Errors already waiting (integrator's choice, S609; for the owner to review). Tab and screen readers go through the stack from the top down (integrator's choice, S606; for the owner to review). Every kind is a polite live region. Placement: at the bottom, 8dp above the pill (16dp from the bottom on a compact window with no navigation bar; owner, 2026-12-03, step 21 review n8); on medium and larger windows centred 24dp from the bottom; above the keyboard, above the scrim of a sheet or dialog (without taking its focus), in the same place as without one: the toasts never move when a sheet or dialog opens or closes or while a sheet is dragged, and may cover a sheet's button row (owner, 2026-12-17, ADR 0011, option A′); while a sheet or dialog is open the keyboard does not reach them, a pointer or a finger does (owner, 2026-12-13, S601, widened to sheets 2026-12-17); above "Exit flare mode"; it never pushes content. Changed by the owner, 2026-12-13, for sheets and dialogs: a toast draws above an open sheet's or dialog's scrim (the owner's rule of 2026-12-04 put it under the scrim, proof slice `REVIEW.md` d21). Reduced motion: cross-fade only. One `ToastHost` per window renders it; the undo offer is State (UI-11), held above the screens because it outlives a screen change; which store owns it is decided in the toast host's plan (PROC-03) |
| Divider | 1dp of `outlineVariant` across the whole width it is given, with no inset of its own, as the proof slice frame draws it between two crash records (`proof-banner-count-details-light-desktop.png`: one 1px row of `#D6CFBF` spanning the dialog's content). Screen readers skip it. Built as `AppDivider` on Material 3's `HorizontalDivider` |
| Dialog | `surfaceContainerLow`, `extraLargeIncreased` corners, 312dp wide, no shadow (the scrim separates it); the destructive form confirms with `error` / `onError`. Built as `AppDialog` on Material 3's `BasicAlertDialog` with a Material `Surface` (owner, 2026-12-04; UI-17): the crash record's dialog is 480dp wide at both densities (proof slice `REVIEW.md` b7), with 16dp padding at both densities and a Close button in its title row, a 36dp circle in a 40dp target at Compact density, placed as in the bottom sheet (`REVIEW.md` d40). While something runs that cannot be stopped its Close can be off (`AppModalClose.enabled`), and then Escape, Back and a tap outside do nothing either. As a Material modal it is its own layer above the window and the banner (d21); toasts draw above it (owner, 2026-12-13); its scrim and motion are the platform dialog's (owner, 2026-12-04, d30) |
| Date and time pickers | 328dp wide, 40dp day cells, 256dp clock dial; the date-and-time picker is one dialog with Date and Time tabs (owner, 2026-11-30). Built as `AppDateTimePicker` on Material 3's `DatePicker` and `TimePicker` in the dialog's container (DS7; S1230 to S1239): the title, the chosen day and time in `headlineSmall`, the tabs, the calendar or the clock, then "Now" when offered, "Cancel" and "Apply". The day circles and the dial are as drawn; the dialog is 328dp at Compact density and 360dp at Default, where seven 48dp targets need it (A11Y-01; S1231, for the owner to review). Material disables a month button only at the end of a whole year (section 14, M6) |
| Confidence bar | Three segments, filled in `secondary`, with the word (Low, Medium, High) beside it. Built as `AppConfidenceBar` on three of Material's `LinearProgressIndicator`: 24 x 8dp segments 4dp apart, the unfilled `outlineVariant`, read "Confidence medium" (S1272, S1273; integrator's choice, for the owner to review) |
| Evidence bar | An 8dp `secondary` bar on `outlineVariant`, one per lag window on the evidence screen, with its text summary (owner, 2026-11-30; design review 12-b8). Built as `AppEvidenceBar` on Material's `LinearProgressIndicator` with round ends, mirrored in Arabic, read by its summary alone (S1274; integrator's choice, for the owner to review) |
| Flare track | A 16dp track across the chart's range with a `secondary` band per flare episode (owner, 2026-11-30; design review 14-b9) |
| Updating pill | A small `surfaceContainerHighest` pill with the progress indicator under the top bar while content stays visible: the refreshing state (owner, 2026-11-30; design review 12-b7). Built as `AppUpdatingPill`: `full` corners, 32dp minimum height and a 20dp indicator at both densities (proof slice review a6; Compact checked in C34 step 37), the label ("Updating") in `labelMedium`. Values taken from the proof slice frames, which no document gave (C34 step 7): 8dp before the indicator, 6dp between it and the label, 12dp after the label, and the label in `onSurface`. The pill is one node that carries the label and is marked as a polite live region; the indicator inside it is silent |
| Failed-save banner | `errorContainer` / `onErrorContainer`, `large` corners, `ic_warning` in the on-container colour, at the top of the form; the input is kept (owner, 2026-11-30; design review 04-b9). At Compact density (`REVIEW.md` d41; `HANDOFF-21.md` 3.4): padding 12, a 20dp icon, the title in 14 / 20 and the line in 13 / 18 (the type scale), 12 between the icon and the text, Dismiss a 36dp circle 8 from the top and end edges in a 40dp target, "Details" 40 high, 12 before the action and 12 between it and Dismiss's circle; 62dp high on one row with a line, 560 at most |
| Status card | The result of an action on a screen with no toasts, such as the start error's "Copy saved" (`AppStatusCard`; start-error draft, sections 6, 7 and 9; owner, 2026-12-21): the failed-save banner's shape on Material's `Surface`, `large` corners, padding 16 (12 at Compact), in the colours of its kind: a success in `primaryContainer` with `ic_check`, a failure in `errorContainer` with `ic_warning`, a note in `surfaceContainerHigh` and `onSurface` with `ic_info`, icon and text in the kind's on-colour. The title in `titleMedium` and the line in `bodyMedium` under it, 12 after the icon, in the language's direction. An optional action under the text: Material's text button in the on-colour with its label underlined and lined up with the text, at least the touch target high (S1093; integrator's choice, for the owner to review). An optional Dismiss with `ic_close`, its touch target half the padding in from the top and end edges, so the card's corner never cuts its focus ring (S1094; integrator's choice, for the owner to review). Always stacked, at every window size; as wide as its host makes it. A polite live region that takes no focus |
| Menu | A short list of choices on a temporary surface, with no scrim. Built as `AppMenu` (a menu a screen opens from its State) and, for an entry marked `AppModalRole.menu()` and drawn with `AppModalMenu`, the menu scene, both on Material 3's `DropdownMenu` (UI-17; ADR 0004, amendment of 2026-12-17): 320dp wide at both densities (S713), `medium` corners (12dp), `surfaceContainerHighest` with `onSurface`, no tonal elevation, Material's level 2 shadow, and Material's 8dp above and below the rows at both densities (owner, 2026-12-17, S719; a deviation from section 6.1, section 14 M5); Material's placement, scrolling, motion (a quick scale and fade, a fade with reduced motion) and keys. A menu entry is a bottom sheet in a compact window. It opens under the control marked with its anchor (`Modifier.appMenuAnchor`), its top on the control's bottom and its start on the control's start, and with none on screen at the top-start of the screen area, `screenMargin` in from the start and beside the rail (S712). A menu too tall for the window less 48dp above and below is centred and as tall as the window, and scrolls (Material's placement). Escape, Back and a press outside close it; the press does not reach the control under it (S717). In the menu `AppModalMenu` shows no title row and names the menu for screen readers; in the sheet it shows the title and Close. Toasts draw above it; Tab does not reach them while it is open (owner, 2026-12-17, S720) |
| Person switcher | A bottom sheet "People" on compact windows; a 320dp menu under the avatar on wider ones (a menu: level 2 shadow, `surfaceContainerHighest`). The active person has a 3dp `primary` ring, `ic_check` and a 4% `onSurface` row tint, in the sheet and in the menu (owner, 2026-12-17, S722, replacing "no row tint"); the tint is for the active row of a switcher only. The last row is "Add person" (S671). Each person has a status dot with its label, "Logged today" (at least one entry dated today) or "Not yet today" (owner, 2026-11-30; design review 03-b6, 03-b7, 03-b9). Each row is `AppPersonSwitchRow` on Material's `ListItem` (owner, 2026-12-17, S730): the list row's 40dp avatar (28dp at Compact density) with the 3dp ring 1dp outside its own outline, drawn along that outline on every identity shape, so the ring's room is the hand-off's 48dp; the name in `titleMedium`; an 8dp dot 8dp before its label in `bodyMedium` `onSurfaceVariant`; `ic_check` in `primary`; the list row's sizes two lines high, 64dp and 52dp at Compact density, and its 32dp corners for the tint. A person whose day did not load has no dot and no label (S673). Read as one button: "Sam, Logged today, selected" (S731). "Add person" is the tonal `AppButton` with `ic_add`; `AvatarAppListRow` is unchanged |
| Onboarding progress | 8dp-high marks with 8dp between them that fill the width of the content and share it equally (the screen inside its margins on a phone, the content column on desktop; owner, 2026-12-19; S916): `primary` for the current step and the finished ones (owner, 2026-12-19; S919), `outlineVariant` for the steps to come, always with "N of M" (owner, 2026-11-30; design review 07-b6), which stands on the row above them, across from Back (S917). M is the number of steps shown: 6, or 5 when the metrics step is skipped (owner, 2026-12-19; S900). Built as `AppOnboardingProgress`, with Back and the count in one row at least the touch target high and the marks 8dp under it. Back is the icon button, its icon in line with the content's edge; on the first step it is left out and the row keeps its height (S917). The caller gives the visible and spoken text; only the count is read, as the spoken text, and the marks are not (DS3e; S139) |
| Onboarding frame | One step: the progress row at the top, the step's content under it, which scrolls when it is taller than its room, and the buttons at the bottom, "Skip" 8dp above "Next", so nothing but the content moves between steps (S917, S921). In a compact window it fills the window inside the safe drawing area, the keyboard included, with 24dp at the sides and the bottom and 8dp above the row; in a wider one it is a column 480dp wide and 640dp high, centred 80dp from the top, lower in a lower window with 24dp kept at the bottom (S1007). The content starts 24dp under the marks and the buttons 16dp under the content (onboarding drafts). At Compact density the row is 40dp, Back's target (S1008). Built as `AppOnboardingFrame` |
| Onboarding template row | 56dp-minimum row with `large` corners; selected `primaryContainer` with `ic_check` (owner, 2026-11-30; design review 07-b7). Built as `AppTemplateRow` on Material's checkable `ListItem`, `surfaceContainer` when not chosen and the check at the end; 44dp at Compact (DS3e; S140, S141) |
| Avatar | A person's identity shape (section 5.3) in their accent `container` with their initial in `onContainer`, 40dp, 28dp at Compact density; as a button, 40dp in a 48dp target, or 28dp in a 36dp button with a 40dp target at Compact (owner, 2026-12-10). Every avatar is outlined 1.5dp in its accent, so the shape's edge reads against `surface` (owner, 2026-12-13; S535). Built as `AppAvatar` and `AppAvatarButton`; the list row's letter mark is the same mark with neutral colours in the rounded square and has no outline, because it is not an identity (DS3f; S142 to S145, S590) |
| Identity shape option | One shape of the person editor's shape picker: a 56dp tile (40dp at Compact density) with `large` corners on Material's `Surface`, holding the avatar in that shape, its name under it; the chosen tile has a 3dp `primary` ring and a bold label, replacing the drawn 2dp outline and check badge (owner, 2026-12-13; S545). One radio button named by its label; Material's indication on press and hover (S596). Built as `AppIdentityShapeOption` inside `AppRadioGroup`. Given no click (an archived illness's shape), it is disabled and fades whole to 38%, its ring and bold label kept (illness profiles design, deviation 3; S812) |
| Metric type tile | One of the eight types in the metric editor (illness-profiles design, `HANDOFF.md` section 2; its `metric-*` frames are not in the repository; S854, S863): a tile on Material's `Surface`, 56dp high at least (40dp at Compact density), growing with its text, `large` corners, 12dp side padding, the type's icon and its name; the chosen tile has a 3dp `primary` ring, a bold name and `ic_check`. Two columns, 8dp apart, the tiles of a row equally tall. One radio button named by its label. Built as `AppMetricTypeOption` inside `AppRadioGroup` |
| Bottom sheet | At Compact density Close is a 36dp circle in a 40dp target, in the place the 48dp one has at Default, and the title row is 40dp tall; the padding stays 16 (`HANDOFF-21.md` 3.5; `REVIEW.md` d40). `surfaceContainerLow`, `extraLargeIncreased` top corners, drag handle `outlineVariant`. The crash record sheet also has an `ic_close` button (spoken "Close") in its title row on every platform and density, phone included; a control never appears or disappears by density (UI-09), except the toast close button, which shows on every toast at Compact density (owner, 2026-12-07) (owner, 2026-12-03; proof slice step 21 review n4). Built as `AppBottomSheet` on Material 3's `ModalBottomSheet` (owner, 2026-12-04; UI-17): the sheet stops 40dp below the window's top edge, the scrim is `scrim` at 35% in light and 55% in dark, and its drag handle is a 36 x 4 Material `Surface` in Material's handle slot, 12dp below the sheet's top (owner, 2026-12-04; proof slice `REVIEW.md` d25). With reduced motion the sheet jumps into place while its scrim fades (owner, 2026-12-04; d26). As a Material modal it is its own layer above the window and the banner (proof slice `REVIEW.md` d21); toasts draw above its scrim (owner, 2026-12-13) |
| Coach surfaces | `tertiaryContainer` bubbles and chips; "data used" chips outlined; a "generated" label on model text |
| Seek-care card | `errorContainer` / `onErrorContainer`, static text, never styled as Coach output |
| Empty state | One picture, one line in `titleMedium` and one tonal action; no guilt copy. The picture is the screen's illustration (themed, section 8.3); until it exists, a 96dp dashed square with `extraLarge` corners in `outlineVariant` stands in (owner, 2026-11-30). Built as `EmptyState` in `core:ui` |
| Error state | `ic_warning` (or `ic_offline`) at 48dp in `onSurfaceVariant`, the message in `titleMedium`, and a tonal action. Each failure the user can see has its own message: the message names that failure and the action fits it ("Try again" with `ic_retry` where retrying can help, "Back" for a removed item, proof slice step 21 review, section 2; owner n6) (owner, 2026-12-03, proof slice review b5, quoted there). The generic message is only for an unknown failure, one the code has no kind for, such as an unexpected exception (reviewer's wording of the owner's direction, owner confirmed, 2026-12-03; UI-16). A state where nothing failed, such as an item that was removed, uses `ic_info` instead of `ic_warning` (owner, 2026-12-03; proof slice step 21 review n1) |
| Progress indicator | Indeterminate, 48dp, `primary`; Expressive loading indicator with Material's default shapes, or the opacity pulse with reduced motion (section 7) |

Every screen defines loading, empty, error and offline states. This app is local-first, so
"offline" only changes the features that fetch: weather (E5) and model download (G1).

## 12. Accessibility and right-to-left

- Text contrast 4.5:1, large text and meaningful graphics 3:1; every pair sections 3.2 to 3.7
  name is verified by the contrast test (see the note at the top of this document).
- Never colour alone: severity has shape and number, sleep has a glyph and a word, selection has a
  ring or pill, status dots have labels.
- 48dp touch targets; 40dp at Compact density (section 6.1); content descriptions on icon-only controls; charts carry a text summary. One
  owner exception (2026-11-30): the toast's "Undo" action is 40dp high.
- Focus ring: every control that takes keyboard focus draws a 2dp `onSurface` ring 2dp outside its
  edge, following its shape (owner, 2026-11-30). A text field shows focus with its 2dp `primary`
  border instead.
- 200% font scale and the largest display size must work on every P1 screen.
- Reduced motion and flare mode remove morphs.

Right-to-left (Arabic):

- Layouts use start and end, never left and right. Rows, the navigation pill, tabs, chips and the
  rail all reverse; the FAB sits on the trailing side.
- The severity and sleep button rows run from the leading edge, so the lowest value is on the
  right in Arabic.
- Directional icons mirror (section 8.6). Clocks, moons, media-style controls, check marks and
  the severity shapes do not.
- Text aligns to the start; numbers inside Arabic text keep their own direction.
- Time-series charts and sparklines do not mirror: time runs left to right in Arabic too, digits
  stay Western and both axis end labels are shown (owner, 2026-11-30; design review X4, 14-b11;
  closes open decision 5).
- Every screen ships previews in light, dark, 200% font and Arabic right-to-left.

## 13. Compose mapping

A sketch for `core:designsystem`. It has not been compiled.

```kotlin
val LightColors = lightColorScheme(
    primary = Color(0xFF2C6B66),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFBDEBE5),
    onPrimaryContainer = Color(0xFF00201E),
    secondary = Color(0xFF8C5A45),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF2DDD2),
    onSecondaryContainer = Color(0xFF3A1F12),
    tertiary = Color(0xFF655A9E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE6DEFF),
    onTertiaryContainer = Color(0xFF1F1745),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF8F5EE),
    onBackground = Color(0xFF1D1B16),
    surface = Color(0xFFF8F5EE),
    onSurface = Color(0xFF1D1B16),
    surfaceVariant = Color(0xFFE9E2D2),
    onSurfaceVariant = Color(0xFF5E5A4E),
    surfaceDim = Color(0xFFDCD7CE),
    surfaceBright = Color(0xFFF8F5EE),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6F0E7),
    surfaceContainer = Color(0xFFEFEAE0),
    surfaceContainerHigh = Color(0xFFEAE5DC),
    surfaceContainerHighest = Color(0xFFE4DFD6),
    outline = Color(0xFF7B7769),
    outlineVariant = Color(0xFFD6CFBF),
    inverseSurface = Color(0xFF32302A),
    inverseOnSurface = Color(0xFFF6F0E7),
    inversePrimary = Color(0xFF7ED3C9),
    scrim = Color(0xFF000000),
    surfaceTint = Color(0xFF2C6B66),
)

val DarkColors = darkColorScheme(
    primary = Color(0xFF7ED3C9),
    onPrimary = Color(0xFF003733),
    primaryContainer = Color(0xFF1C4D49),
    onPrimaryContainer = Color(0xFFBDEBE5),
    secondary = Color(0xFFE5B8A3),
    onSecondary = Color(0xFF492818),
    secondaryContainer = Color(0xFF4A2F22),
    onSecondaryContainer = Color(0xFFF2DDD2),
    tertiary = Color(0xFFCCBEFF),
    onTertiary = Color(0xFF322666),
    tertiaryContainer = Color(0xFF3E3375),
    onTertiaryContainer = Color(0xFFE6DEFF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF14130F),
    onBackground = Color(0xFFE9E3D7),
    surface = Color(0xFF14130F),
    onSurface = Color(0xFFE9E3D7),
    surfaceVariant = Color(0xFF4A473B),
    onSurfaceVariant = Color(0xFFC9C3B4),
    surfaceDim = Color(0xFF14130F),
    surfaceBright = Color(0xFF3B3933),
    surfaceContainerLowest = Color(0xFF0F0E09),
    surfaceContainerLow = Color(0xFF1A1814),
    surfaceContainer = Color(0xFF201E19),
    surfaceContainerHigh = Color(0xFF2A2823),
    surfaceContainerHighest = Color(0xFF34322C),
    outline = Color(0xFF969082),
    outlineVariant = Color(0xFF3A3730),
    inverseSurface = Color(0xFFE9E3D7),
    inverseOnSurface = Color(0xFF32302A),
    inversePrimary = Color(0xFF2C6B66),
    scrim = Color(0xFF000000),
    surfaceTint = Color(0xFF7ED3C9),
)

@Immutable
data class SeverityColors(
    val fill: List<Color>,    // index = value 0..10
    val onFill: List<Color>,  // text on the fill, large text only
    val stroke: Color,
)

@Immutable
data class SleepColors(val fill: List<Color>, val stroke: Color)  // index = quality - 1

@Immutable
data class AccentColors(val color: Color, val container: Color, val onContainer: Color)

val LightSeverity = SeverityColors(
    fill = listOf(
        Color(0xFFE4DDCC), Color(0xFFF3D9A6), Color(0xFFF0C685), Color(0xFFEDB267),
        Color(0xFFE59855), Color(0xFFDB7F4B), Color(0xFFCB683C), Color(0xFFB9512F),
        Color(0xFF9B3D25), Color(0xFF7E2A1B), Color(0xFF5C1E15),
    ),
    onFill = listOf(
        Color(0xFF1D1B16), Color(0xFF1D1B16), Color(0xFF1D1B16), Color(0xFF1D1B16),
        Color(0xFF1D1B16), Color(0xFF1D1B16), Color(0xFF1D1B16), Color(0xFFFFFFFF),
        Color(0xFFFFFFFF), Color(0xFFFFFFFF), Color(0xFFFFFFFF),
    ),
    stroke = Color(0xFF90682C),
)

val DarkSeverity = SeverityColors(
    fill = listOf(
        Color(0xFF2B2822), Color(0xFF5A4A2A), Color(0xFF735A2E), Color(0xFF8F6A33),
        Color(0xFFAB7A3C), Color(0xFFC98A47), Color(0xFFDB9454), Color(0xFFEE9E63),
        Color(0xFFF7AA77), Color(0xFFFFB68A), Color(0xFFFFD4BB),
    ),
    onFill = listOf(
        Color(0xFFE9E3D7), Color(0xFFE9E3D7), Color(0xFFE9E3D7), Color(0xFFE9E3D7),
        Color(0xFF14130F), Color(0xFF14130F), Color(0xFF14130F), Color(0xFF14130F),
        Color(0xFF14130F), Color(0xFF14130F), Color(0xFF14130F),
    ),
    stroke = Color(0xFFC98A47),
)

val LightSleep = SleepColors(
    fill = listOf(
        Color(0xFFC5DCD8), Color(0xFF98BDB9), Color(0xFF6E9F9A), Color(0xFF4A837E),
        Color(0xFF2C6B66),
    ),
    stroke = Color(0xFF2C6B66),
)

val DarkSleep = SleepColors(
    fill = listOf(
        Color(0xFF3A4F4D), Color(0xFF4C6F6B), Color(0xFF5C8F8A), Color(0xFF6CB2AB),
        Color(0xFF7ED3C9),
    ),
    stroke = Color(0xFF7ED3C9),
)

fun severityBand(value: Int): Int = if (value == 0) 0 else (value + 1) / 2

val LocalSeverityColors = staticCompositionLocalOf { LightSeverity }
val LocalSleepColors = staticCompositionLocalOf { LightSleep }
```

- Provide the severity, sleep and accent colours through composition locals next to
  `MaterialExpressiveTheme`; components read tokens only, never raw colours.
- Unit-test `severityBand` for all eleven values.
- Fonts and drawables live in `composeResources`. Strings do not (owner, 2026-12-07; ADR 0012): every text is a
  Kotlin strings object per module and language, and the theme takes the app language, which sets the fonts, the
  layout direction and the text together.

## 14. Deviations from the prototype

Colours: nothing original was removed, and only light Mustard (row 15) was changed. The rest are
additions and clarifications.

| # | Prototype | This document | Why |
|---|---|---|---|
| 1 | Six severity colours labelled "0 to 10" | Eleven: the six originals anchor 0, 1, 3, 5, 7, 9; five in-between values and the value-10 colour are added | One colour per value |
| 2 | "Outline" swatch | Same colour, in Compose's `outlineVariant` slot; a stronger `outline` is added | Compose's `outline` is used for input borders, which need 3:1 |
| 3 | Pale severity shapes drawn without an edge | 1.5dp stroke where fill contrast is under 3:1 | The spec's accessibility requirement (J3) |
| 4 | Number on dark severity shapes always `#1D1B16` | Per-value text colour | Dark text is unreadable on the darkest dark-theme fills |
| 5 | Value 4 drawn with the third shape | Shape from band: 4 is in band 2 | The prototype mapping was not defined |
| 6 | Sleep quality not designed | Moon scale in the primary hue | Quality is higher-is-better |
| 7 | No error role; three surface tiers | Error role and the full surface tier set added | Needed by components and destructive flows |
| 8 | Docked bottom bar with a raised centre button | Floating pill with a trailing FAB; rail on larger windows | Requested direction |
| 9 | Bottom sheet `#F8F5EE` light, `#201E19` dark | `surfaceContainerLow` (`#F6F0E7` / `#1A1814`) | One role for sheets in both themes |
| 10 | 44px buttons and avatars, 28px chips, 60px FAB | 48, 32 and 64dp | 48dp minimum target from the spec (J3) |
| 11 | Gaps of 6, 10 and 14px | 8, 8 and 16dp | 4dp grid, as normalised before the 2dp grid of 2026-11-30; 6dp is now a token (section 6) |
| 12 | Corner radii 9 and 14px | 8dp and `full` | Shape scale tokens |
| 13 | Type sizes 26, 15 and 13px | 24, 14 and 12sp | Type scale roles |
| 14 | Icons drawn inline in the mockups | Same style, delivered as named SVG assets | Drawable pipeline |
| 15 | Light Mustard accent `#A07612` | `#9C7312`, same hue, slightly darker (owner, 2026-11-29) | It was 2.9:1 on `surfaceDim`; 3:1 is needed on every surface |

Rows 9 to 13 and 15 are the only visual changes to existing elements, and each is small. Say so
if those should also follow the prototype exactly.

Deliberate deviations from Material 3 (owner, 2026-11-30):

| # | Material | This document | Why |
|---|---|---|---|
| M1 | Modal dialogs and sheets sit at a raised elevation level with a shadow | No shadow; the scrim alone separates them (section 6) | Calm paper: the scrim already separates a modal surface |
| M2 | A toolbar is at a low elevation level | The floating navigation pill (the floating toolbar's geometry, section 9.1) is level 3 | It floats over scrolling content with no scrim and no docked edge |
| M3 | Switch is 52 x 32dp, fixed | At Compact density the switch is 40 x 24dp (thumb 16 to 12), custom | A 52dp switch is out of scale beside 13sp text and 36dp rows; it needs its own touch and 200% checks (owner, 2026-12-02; desktop density review b10) |
| M4 | Text field is 56dp high | At Compact density 40dp, label above | Matches the 40dp control height; the label stays above, as at Default (owner, 2026-12-02; desktop density review b2) |

The other way round, where Material is kept against the design (owner, 2026-12-17, S719):

| # | The design | Material, kept | Why |
|---|---|---|---|
| M5 | A menu has 4dp above and below its rows at Compact density (desktop density sheet) | 8dp at both densities | Material's `DropdownMenu` has the 8dp built in and takes no parameter for it; the menu is not rebuilt for 4dp (UI-17; ADR 0004, amendment of 2026-12-17) |

Built as Material has it and not decided by the owner:

| # | The design | Material, built | Why |
|---|---|---|---|
| M6 | The previous-month button is disabled at the 30 day limit (check-in `HANDOFF.md`, "Backfill picker") | Enabled until January of the first year; the month before the limit opens with every day disabled | Material's `DatePicker` limits its months by whole years and takes no other limit; not rebuilt (UI-17). Open for the owner (`UNVERIFIED.md`) |

## 15. Open decisions

1. **Severity input.** Confirm the tap-twice buttons plus stepper in section 11, or choose a
   slider.
2. **Identity shapes.** Closed (owner, 2026-11-30; design review 04-b1, 07-b8; owner, 2026-12-10):
   a picked shape without a circle (section 5.3), four: rounded square, arch, upright pill and diamond
   (owner, 2026-12-13; S534). Shapes may be shared by people and illnesses.
3. **Arabic fonts.** Closed (owner, 2026-11-30): Alexandria and IBM Plex Sans Arabic (section 4.2).
4. **Arabic digits.** Closed (owner, 2026-11-30): always Western digits (section 4.2).
5. **Charts in right-to-left.** Closed (owner, 2026-11-30; design review X4, 14-b11): time runs
   left to right (section 12).
6. **Expressive navigation options.** Which of section 9.2 ship in P1. Partly decided (owner,
   2026-11-30; design review 03-b11, 08-b1, 11-b6; section 9.2); options 3, 5, 6 and 7 are open.
7. **P1 destinations.** Closed (owner, 2026-11-30; design review 03-b14): three in P1, no fourth.
8. **High-contrast theme.** Not specified.
9. **App name and icon.** Still open in the spec.
10. **Desktop density.** Closed (owner, 2026-12-02; desktop density review b1 to b10): section 6.1.
    Compact applies at any window size. Left for later: a Large display size (F15), the drawing
    of Compact in a narrow window (F16), right-click menus (F17) (`docs/designs/FOLLOW-UPS.md`).
