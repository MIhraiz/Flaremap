# Flaremap foundation: hand-off (brief 2 of 17)

Date: 2026-11-30. Covers brief parts 3 to 10. The frames live on the "02 Foundation" page of the
"Flaremap icons" design canvas; each artboard is named `<screen>-<state>-<theme>[-rtl|-200]` so an
export keeps the names. Sample data only.

## 0. Summary

What the owner decided on 2026-11-30:

- **Text font:** Atkinson Hyperlegible Next replaces Inter, at the same weights (400, 500, 600),
  sizes and line heights. Bricolage Grotesque stays for numbers and titles. Section 1 has every
  family.
- **Primary colour:** teal stays, as in DS 3.1. Orange is only a comparison
  (`compare-primary-orange`, question 11) and is not decided. Do not change `primary`.

What this brief adds:

- 22 artboards on the "02 Foundation" page of the design canvas (section 2).
- Six icons in `icons/`: `ic_remove` and `ic_sleep_quality_1` to `ic_sleep_quality_5`, as SVG and
  XML (section 3). The filled destination icons from the icon run are reused, not redrawn.

Check these first:

- **Arabic text** is a machine draft, marked as such on the frames. It needs a native read.
- **Severity shapes** are scaled so the rounded stars fill their box. Without that, values 7 to 10
  looked up to 30% smaller than 0 to 2. If the code does not normalise the shape the same way, the
  app will differ from the frames (deviation 2, question 12).
- **Sizes the brief did not give:** 144dp large severity shape, 32dp heatmap cell, 2dp `onSurface`
  focus ring (questions 6 to 8).
- **Empty-state shape:** proposed as an enlarged empty heatmap cell, a dashed rounded square
  (question 1).

Everything in sections 4 and 5 is a proposal until the owner answers it. Section 8 lists what was
not verified.

## 1. Fonts used

| Family | Weights | Used for | Note |
|---|---|---|---|
| Bricolage Grotesque | 700 | Numbers and titles (display, headline, `titleLarge`) | As in DS 4.1 |
| Atkinson Hyperlegible Next | 400, 500, 600 | All other Latin text | Replaces Inter (deviation 1) |
| Alexandria | 700 | Arabic numbers and titles | As proposed in DS 4.2 |
| IBM Plex Sans Arabic | 400, 500, 600 | Arabic text | As proposed in DS 4.2 |
| Atkinson Hyperlegible Mono | 400 | Token names and hex values on the sheets only | Not an app font |

All five are on Google Fonts. Check each family's licence file when bundling; I did not open them.

## 2. Frames

| Artboard | Holds |
|---|---|
| `tokens-colour-light`, `-dark` | DS 3.1 roles and fixed roles, `severity.fill.0-10`, `severity.onFill.0-10`, `severity.stroke`, `sleep.fill.1-5`, `sleep.stroke`, `accent.<name>` with `.container` and `.onContainer` |
| `tokens-type-light`, `-dark` | Every DS 4.1 role, the Arabic set (DS 4.2), the four families |
| `tokens-shape-light`, `-dark` | Corner tokens, spacing tokens, component sizes, elevation |
| `components-severity-light`, `-dark` | Severity shape at 56dp and 144dp (all 11 values), severity input (five states), heatmap cell, sleep quality input (five states) |
| `components-cards-light`, `-dark` | Bento card 1 x 1 and 2 x 1, Today ring (0%, partial, complete), sparkline, confidence bar, illness pulse card (logged, not yet logged, gap), avatar, progress indicator, empty-state shape, screen states (loading, empty, error, offline) |
| `components-controls-light`, `-dark` | Buttons (filled, tonal, text, destructive, icon; five states; 56dp sheet size), chips, segmented tabs, range selector, text field (five states), switch, checkbox, list row, top app bar, snackbar with undo, dialogs |
| `components-overlays-light`, `-dark` | Bottom sheet with scrim, time picker (12 hour, 24 hour header), date picker, date-and-time picker |
| `sample-content-light`, `-dark` | The sample card stack on `surface` |
| `sample-content-light-rtl` | The sample in right-to-left, draft Arabic, Western digits |
| `sample-content-light-rtl-indic` | The same with Arabic-Indic digits [Q4] |
| `components-rtl-light` | Severity input, sleep input, range selector, chip row, list row and top app bar in right-to-left |
| `components-200-light` | List row and bento card at 100% and 200% font |
| `compare-primary-orange` | Key components with teal primary (as briefed) and an orange primary, both themes |
| `icons-preview-components` | Preview of the icons this brief owns |

Not delivered, with the reason:

- Tablet and desktop frames: this brief has no product screen, and no component changes layout by
  window size.
- Dark right-to-left sample and a slider alternative for the severity input [Q3].
- Image exports of the frames. `frames/` holds a static HTML copy of every artboard, with the same
  names; open one in a browser (fonts load from Google Fonts). For PNG or PDF, export from the
  canvas (Share, then Export).

## 3. Icons (part 6)

In `icons/`: `svg/` masters, `xml/` vector drawables, `preview.png`.

| Name | Status |
|---|---|
| `ic_remove` | New. Outline, 2px stroke |
| `ic_sleep_quality_1` to `ic_sleep_quality_5` | New. Filled: the lit part of the moon on a 9-unit radius disc centred at 12, 12, right side lit. Draw a `surface` disc beneath and a 1.5dp `primary` outline above, in code |
| `ic_today_filled`, `ic_illnesses_filled`, `ic_insights_filled` | Not redrawn: the icon run produced them |

All six files pass the DS 8 checks by script (canvas, single `#000000`, presentation attributes only,
at most two decimals, XML paths identical to the SVG, no references, artwork inside the central
20 x 20). They have not been loaded in Android Studio or Compose.

No other new icon was needed. The previous-month button in the date picker is `ic_forward` mirrored.

## 4. Deviation list

| # | Where | Reference says | This design | Reason |
|---|---|---|---|---|
| 1 | Text font | Inter 400, 500, 600 | Atkinson Hyperlegible Next 400, 500, 600; same sizes and line heights | Owner's choice, 2026-11-30: a face that fits the app and reads clearly (distinct I, l, 1 and 0, O) |
| 2 | Severity shapes | Ratio and 13% rounding of the outer radius | Shapes are scaled up after rounding so the rounded tips reach the full 56dp or 144dp | Without it values 7 to 10 look 15 to 30% smaller than values 0 to 2 (question 12) |
| 3 | Large severity shape | "The large check-in size", no number | 144dp | New size (question 6) |
| 4 | Heatmap cell | No size | 32dp | New size (question 7) |
| 5 | Focus ring | "Visible focus rings" | 2dp `onSurface`, 2dp offset | New value; 15.8:1 on `surface` in light, 14.6:1 in dark (question 8) |
| 6 | State layers | Not specified | Hover 8%, focus and pressed 10% of the content colour over the container; disabled container `onSurface` at 10%, content `onSurface` at 38% | Material 3 defaults. Filled button text stays 4.9:1 or better in light, 6.4:1 in dark |
| 7 | Text field | "Border in `outline`" | 56dp high, `small` corners, label above the field in `labelMedium`, message below with `ic_warning` | Label above holds at 200% font; the icon keeps the error from being colour alone (question 9) |
| 8 | Selected chip and segment | `primaryContainer` | `primaryContainer` plus `ic_check` at 18dp | Never colour alone |
| 9 | Tonal button label | Not specified | `onSurface` | 14.4:1 on `surfaceContainer` in light, 13.0:1 in dark (question 15) |
| 10 | Segmented tabs | "Connected button group" | 48dp high, 1dp `outline` border, `full` corners | Sizes not in DS 6 |
| 11 | Switch, checkbox | Not specified | Switch 52 x 32; checkbox 20dp box in a 48dp target | Material 3 sizes |
| 12 | Snackbar | Not specified | `inverseSurface` / `inverseOnSurface`, action in `inversePrimary`, `medium` corners, no shadow | DS 6 limits shadows to navigation, FAB and menus. Action text 7.6:1 light, 4.8:1 dark |
| 13 | Dialog and pickers | Not specified | Dialog 312dp wide; pickers 328dp wide; 40dp day cells; 256dp clock dial | Material 3 sizes |
| 14 | Date-and-time picker | Named, not described | One dialog with Date and Time tabs | Question 10 |
| 15 | Loading indicator | Expressive loading indicator | The stills use a pentagon, a pill and a four-leaf shape only | Star-like shapes are reserved for severity (question 13) |
| 16 | Empty-state shape | "One shape" | A 96dp dashed rounded square in `outline`: an enlarged empty heatmap cell | Proposal for Q1. 4.1:1 on `surface` in light, 5.9:1 in dark. Dashed, so drawn in code, not as a drawable |
| 17 | Icons on the canvas | Named components used by reference | Inlined from the approved path data and tagged `data-icon="ic_<name>"` | The canvas shows every component file as its own artboard |
| 18 | `ic_sleep_quality_*` | Outline icons, no fill | Filled shapes | They are the lit part of a moon |
| 19 | List row | Leading icon or avatar | A leading icon sits in a 40dp `surfaceContainerHigh` circle; minimum height 64dp | New values |
| 20 | Avatar | 48dp with initial and colour | The illness accent `container` / `onContainer` pair | 11.8:1 light, 7.8:1 dark for Rose (Q2) |
| 21 | Chip counter | "Counter chip with a number" | Number in a badge tinted 12% of the content colour | New treatment |
| 22 | Pulse card, not logged | "Neutral gap" | Dashed empty shape, "–" as the value, status "No entry yet" | Wording avoids "missed" |
| 23 | Severity input, nothing selected | Not specified | Dashed circle with "–"; minus stepper disabled | Question 16 |
| 24 | Band buttons | Five 56dp shape buttons | An unselected button shows its band's lower-value colour; the selected one shows the chosen value's colour; "1–2" to "9–10" under each | Question 14 |
| 25 | Sample page | Phone 360 x 800 | 360 wide, 900 high (1010 in Arabic) | A card stack scrolls; nothing is cut |
| 26 | Orange comparison | Not in the reference | `#B9512F`, `#FFDBCC`, `#301306` (light); `#EE9E63`, `#3A1A05`, `#6A3B1E`, `#FFDBCC` (dark) | Comparison only (question 11). On-colour contrast 4.9:1 and 13.3:1 light, 7.3:1 and 7.2:1 dark |
| 27 | Sheet annotation | Not in the reference | Atkinson Hyperlegible Mono for token names and hex values | Sheet only |

## 5. Question list

1. **Empty-state shape (brief Q1).** Proposed: the enlarged empty heatmap cell (deviation 16). It
   reuses the app's own sign for "nothing here yet" and stays out of the severity family.
2. **Identity shapes (brief Q2).** The avatar is shown as a circle, and once with an arch shape as
   the option. Not decided here.
3. **Severity input (brief Q3).** Band buttons and steppers are drawn. No slider alternative.
4. **Arabic digits (brief Q4).** Both are drawn (`sample-content-light-rtl` and `-indic`,
   `components-rtl-light`). Owner's call.
5. **Arabic fonts (brief Q5).** Alexandria and IBM Plex Sans Arabic are used in every Arabic frame.
   Judge them there. Atkinson Hyperlegible Next has no Arabic, so Latin words inside Arabic text
   fall to IBM Plex Sans Arabic's Latin glyphs.
6. **Large severity shape.** Is 144dp right for the check-in?
7. **Heatmap cell.** Is 32dp right?
8. **Focus ring.** Confirm 2dp `onSurface` with a 2dp offset, or name a token.
9. **Text-field label.** Above the field (drawn) or Material's floating label?
10. **Date-and-time picker.** One dialog with tabs (drawn), or two dialogs in sequence?
11. **Primary colour.** `compare-primary-orange` shows the conflict: with an orange primary the
    3dp selection ring, the Today ring and the selected chip sit in the same hue as severity
    values 5 to 8. Adopting orange also means new container pairs, a new sleep scale (it is
    defined "in the primary hue") and rewriting DS 1 principle 4 and DS 3.3.
12. **Star normalisation.** Should the code scale the rounded star to fill its box (deviation 2)?
13. **Loading indicator shapes.** May the morph use Material's star-like shapes, or only the
    non-star ones drawn here?
14. **Band button colour.** See deviation 24.
15. **Tonal button label and the empty-state action.** Label in `onSurface` (drawn) or `primary`?
    Is the empty-state button filled on screens that have no quick-log button?
16. **Nothing selected.** Is a severity input with no value a real state, or does it open at 0?
17. **Chart direction in Arabic (DS 12).** The Arabic sample shows one sparkline each way, with
    "7 days ago" and "Today" on the axis.
18. **Tabular figures.** The frames ask for tabular numerals. Confirm Atkinson Hyperlegible Next
    supports them in Compose; if not, numbers in columns stay in Bricolage Grotesque.
19. **"Short delay" before loading shows.** Proposed 300 ms.
20. **Step 1 icons.** `ic_warning`, `ic_retry` and `ic_offline` are used in the screen states while
    still pending approval. The filled destination icons are used in the navigation pill.

## 6. Spoken labels and chart summaries

Icon-only controls:

| Control | Spoken label |
|---|---|
| `ic_back` in the top app bar | Back |
| `ic_calendar` in the top app bar | Go to date |
| `ic_more` | More actions |
| `ic_settings` | Settings |
| Avatar button in the Today top bar | Switch person |
| `ic_remove` stepper | Lower severity |
| `ic_add` stepper | Raise severity |
| Band button | Severity 1 to 2 (then 3 to 4, 5 to 6, 7 to 8, 9 to 10) |
| Moon button | Sleep quality 1 of 5, Very poor (then Poor, Fair, Good, Great) |
| `ic_edit` icon button | Edit |
| Month buttons in the date picker | Previous month, Next month |
| Navigation item without a drawn label | Today, Illnesses, Insights |
| Quick-log button | Quick log |
| Switch, checkbox | The setting's own name, for example "Reminders", "Taken" |

Graphics that carry meaning:

| Graphic | Spoken text |
|---|---|
| Severity shape | Severity 4 of 10 |
| Heatmap cell | Severity 4; an empty cell reads "No entry" |
| Today ring | 3 of 4 check-ins done |
| Confidence bar | Confidence Medium |
| Progress indicator | Loading |

Chart summaries (one line each):

| Chart | Summary |
|---|---|
| Sparkline specimen | Eczema, last 7 days, between 2 and 5, two days without an entry |
| Pulse card, Eczema | Eczema, last 7 days, between 2 and 5, now 4 |
| Pulse card, Migraine | Migraine, last 7 days, between 0 and 6, no entry today |
| Pulse card, IBS | IBS, severity over the last 7 days |

## 7. Motion and taps (parts 3 and 5)

Durations are proposals; the reference fixes only the loading pulse.

| Moment | Motion | Reduced motion |
|---|---|---|
| Severity shape | When the band changes, the inner ratio morphs to the new band on the Expressive default spatial spring. On every value the fill steps to the new colour on the standard effects curve, about 200 ms | The shape changes at once; the colour cross-fades in about 150 ms |
| Button press | The state layer fades in (about 100 ms) and the corners ease from `full` towards `large` on the fast spatial spring, back on release | Colour change only |
| Chip selection | The container cross-fades to `primaryContainer`; the check scales in on the fast spatial spring | Colour change; the check appears |
| Sheet open and close | The sheet rises from the bottom edge on the default spatial spring; the scrim fades to 35% or 55% in about 200 ms. Closing reverses, about 150 ms for the scrim | The sheet and scrim fade, about 200 ms |
| Loading | Shown only after a short delay (proposed 300 ms). The Expressive loading indicator morphs between shapes | A still `primary` circle whose opacity goes 35% to full and back, 900 ms each way |
| Confirm on save | The primary button's label cross-fades to `ic_check` while the button morphs to a circle, holds about 600 ms, then the sheet closes | The label cross-fades to `ic_check` in about 200 ms |

Haptics, phones only: a light tick on each severity value, a confirm on save. Desktop has none.

Taps on the severity input:

| Goal | Taps |
|---|---|
| A band's lower value (1, 3, 5, 7, 9) | 1 |
| A band's upper value (2, 4, 6, 8, 10) | 2 on the same button |
| 0 | 1 on "None" |
| Any value from the current one | 1 per step on minus or plus |

This brief sets no tap limit for a flow, so there is none to check.

## 8. Not verified

- The artboards were generated and published without being opened or rendered afterwards.
- The Arabic is a machine draft and needs review by a native reader.
- No icon file was loaded in Android Studio or Compose; `checkDrawables` was not run.
- Font licences and tabular-figure support were not checked.
