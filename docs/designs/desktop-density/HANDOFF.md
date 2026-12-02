# Flaremap desktop density: hand-off (brief 19)

Date: 2026-12-02. Frames are on the "19 Desktop density" page of the design canvas; as static HTML
in `frames/`; and as PNG in `png/` (one file per frame, plus the two spec sheets). Sample data
only. Built on briefs 1 to 18.

The brief says to ask instead of deciding. This was run unattended, so every value below is a
**proposal**, and the things I would have asked are in section 3. Nothing here is settled.

## 0. Summary

- A second density, **Compact**, for pointer input. It changes sizes only: type, control heights,
  row heights, padding, gaps. Layout still follows the window size class alone. Palette, roles,
  shapes, icons, fonts, components, structure and states are unchanged.
- Recommended switch: **Automatic by input type, with a user setting that overrides it**
  (Settings > Appearance > Display size: Automatic, Compact, Default, Large).
- Drawn from one set of components at both densities, so each pair differs only by density:
  Today, Check-in, Illness detail, Settings and the gap demo, at 1280 x 800 and 1440 x 900, light
  and dark; Today again at 200% text and right to left; a spec sheet in both themes.
- No new icons, colours or tokens. The existing spacing tokens are reused one step down.

## 1. Frames

Frame names: `<screen>-content-<theme>-<expanded|large>-<phone|desktop>`.

| Sheet (`frames/<name>.html`) | Frames on it (`png/<frame>.png`) |
|---|---|
| `density-today-light`, `-dark` | `today-content-<theme>-expanded-phone`, `-expanded-desktop`, `-large-phone`, `-large-desktop` |
| `density-checkin-light`, `-dark` | `checkin-content-…`, the same four |
| `density-detail-light`, `-dark` | `detail-content-…`, the same four |
| `density-settings-light`, `-dark` | `settings-content-…`, the same four (the detail pane shows the proposed Display size setting) |
| `density-gapdemo-light`, `-dark` | `gapdemo-content-…`, the same four |
| `density-200-rtl-light` | `today-content-light-expanded-desktop-200`, `today-content-light-expanded-desktop-rtl` |
| `density-spec-light`, `-dark` | The spec sheet (`png/density-spec-light.png`, `-dark.png`) |

In the desktop Today frames the Settings button is drawn hovered, with its tooltip. In Illness
detail and Settings one row is drawn hovered.

## 2. Spec

### 2.1 How density switches

| Option | Verdict |
|---|---|
| Input type | **Recommended as the automatic rule.** Compact when the main pointing device is a mouse or trackpad; Default with touch |
| Window size class | No. A touch tablet is Large and would get small targets; a small mouse window would stay oversized |
| User setting | **Recommended as the override.** Display size: Automatic, Compact, Default, Large |
| Platform ("desktop") | No. The brief rules it out, and a touch laptop is still a desktop |

Two independent axes: the window size class picks the layout, the density picks the sizes.

### 2.2 Type scale (sp, size / line)

| Role | Phone | Desktop |
|---|---|---|
| displayLarge | 56 / 60 | 44 / 48 |
| displayMedium | 44 / 48 | 36 / 40 |
| displaySmall | 40 / 44 | 32 / 36 |
| headlineLarge | 32 / 36 | 26 / 32 |
| headlineMedium | 28 / 32 | 24 / 28 |
| headlineSmall | 24 / 28 | 20 / 24 |
| titleLarge | 22 / 28 | 18 / 24 |
| titleMedium | 16 / 24 | 14 / 20 |
| titleSmall | 14 / 20 | 13 / 18 |
| bodyLarge | 16 / 24 | 14 / 20 |
| bodyMedium | 14 / 20 | 13 / 18 |
| bodySmall | 12 / 16 | 12 / 16 |
| labelLarge | 14 / 20 | 13 / 18 |
| labelMedium | 12 / 16 | 12 / 16 |
| labelSmall | 11 / 16 | 11 / 16 |

Families and weights do not change. Nothing goes below 11sp; the 12 and 11 roles do not shrink.
Line heights stay on the 2dp grid. Arabic uses the same sizes with its existing 1.2 line factor.

### 2.3 Control and row sizes (dp)

| Item | Phone | Desktop | Note |
|---|---|---|---|
| Button | 48 | 36 | Side padding 24 to 16 |
| Sheet and dialog action | 56 | 40 | |
| Chip | 32 | 28 | Pointer target 32: 2 above and below |
| Icon button | 48 | 36 | Icon 24 to 20 |
| Avatar button | 48 (avatar 40) | 36 (avatar 28) | |
| Severity button | 56 | 40 | |
| Large severity shape | 144 | 96 | Check-in |
| Quick-log button | 64 | 48 | Corner 20 to 16 |
| Extended "Log" button | 56 | 40 | Docked rail |
| Floating pill (compact windows) | 64 | 48 | A compact desktop window still gets the pill |
| List row, one line | 64 | 44 | Side padding 16 to 12; leading circle 40 to 32 |
| List row, two lines | 64 | 52 | |
| Illness card, minimum | 72 | 56 | |
| Bento row height (Today) | 168 | 128 | Tile minimum width 176 to 144 |
| Text field | 56 | 40 | The label stays above the field |
| Switch row | 48 | 36 | |
| Switch | 52 x 32 | 40 x 24 | Thumb 24 / 16 to 16 / 12 |
| Segmented control | 48 | 32 | |
| Icon | 24 | 20 | The same 24-unit drawing, scaled |
| Small icon | 18 | 16 | |
| Icon in screen states | 48 | 40 | |
| Top bar | 64 | 48 | |
| Menu item | 48 | 32 | |
| Heat-map cell | 32 | 24 | |
| **Minimum target** | **48 x 48 touch** | **32 x 32 pointer** | Section 2.8 |

### 2.4 Spacing (dp)

| Use | Phone | Desktop |
|---|---|---|
| Spacing tokens | 4, 6, 8, 12, 16, 20, 24, 32, 48 | The same set; each use steps down one token |
| Screen margin: compact / medium / expanded and large | 16 / 24 / 32 | 12 / 16 / 24 |
| Card gap: compact / medium / expanded and large | 8 / 12 / 16 | 8 / 8 / 12 |
| Card padding | 16 | 12 |
| Gap between a row's icon and text | 16 | 12 |
| Section gap inside a pane | 24 | 16 |
| Card corner | 28 | 28 (kept) [Q5] |
| Dialog width / settings list pane | 560 / 320 | 480 / 280 |
| Today columns at 1280 / 1440 | 6 / 6 | 7 / 8 [Q9] |

### 2.5 Navigation

| Part | Phone | Desktop |
|---|---|---|
| Floating rail | 80 wide; indicator 56 x 32; label `labelMedium` | 64 wide; indicator 48 x 28; label `labelSmall` |
| Docked rail (large windows) | 220 wide; items 56 high | 200 wide; items 36 high |
| Extended "Log" | 56 high | 40 high |
| Top bar | 64 high; title `headlineSmall` (24) | 48 high; title `headlineSmall` (20) |
| Menu | Items 48 high | Items 32 high; 4dp top and bottom padding |
| Person switcher | A bottom sheet | With a pointer, a menu under the avatar: 40 high rows, a 24 avatar, a tick on the current person, "Manage people" last [Q6] |
| Rail at 150% text and above | | Labels are dropped and tooltips name the items, as the phone pill already does |

### 2.6 Hover and pointer states

| Part | Rule |
|---|---|
| State layer | The content colour over the container: hover 8%, focus 10%, pressed 10%, dragged 16%. The same values as on touch |
| Focus ring | 2dp `onSurface`, 2dp from the control, keyboard focus only (unchanged) |
| Cards and rows | The whole card or row takes the 8% layer on hover. No lift, no shadow |
| Tooltip | On every icon-only button and on rail items without labels. After 500 ms of hover; at once on keyboard focus. `inverseSurface`, `bodySmall`, 24 high, 8 side padding, 4dp corners, 4dp from the control |
| Cursor | Arrow on buttons, rows, cards, chips and switches; hand only on links; I-beam in text fields [Q7] |
| Right click, wheel | Right click opens a row's More menu where one exists. No hover-only actions: everything stays reachable by keyboard and touch |

Drawn on the spec sheet for: filled, tonal and text buttons, chip, icon button, list row.

### 2.7 Display size setting

Recommended: **yes**, in Settings > Appearance, between Theme and Reduce motion.

| Value | Sets |
|---|---|
| Automatic (default) | Compact with a mouse or trackpad, Default with touch [Q2] |
| Compact | The desktop column of this spec |
| Default | Phone density: every earlier brief |
| Large | Phone density with text at 115% [Q4] |

### 2.8 Targets and sources

Minimum pointer target at Compact: **32 x 32dp**. Where the drawn shape is smaller (chips are 28
high) the target is padded to 32. Touch still works at Compact, only with smaller targets, which
is why Automatic never picks Compact for touch.

| Source | What it says | Use here |
|---|---|---|
| Android accessibility help, "Touch target size" (https://support.google.com/accessibility/android/answer/7101858) | Touch targets at least 48 x 48dp, 8dp apart | Kept for Default |
| Material Design 2, "Applying density" (https://m2.material.io/design/layout/applying-density.html) and the Material density article (https://m2.material.io/blog/material-density-web) | A density scale from 0 down to -3; each step takes 4dp off a component's height. The article also says touch targets should stay at least 48px | Desktop buttons at 36 are three steps under 48 |
| Material Design 2, Accessibility, pointer targets | 44 x 44dp for pointer devices. I could not load the primary page (it needs JavaScript); the figure is as reported by https://craftcms.com/blog/accessible-target-sizes | **Not met.** Deviation 1, [Q3] |
| WCAG 2.2, success criterion 2.5.8 Target Size (Minimum), level AA (https://www.w3.org/WAI/WCAG22/Understanding/target-size-minimum.html) | 24 x 24 CSS px. Figure confirmed through the same secondary source | The floor. Nothing here is under 32 x 32 |

The brief says Material allows smaller targets for pointer input than 48dp. What I could confirm
is narrower: Material's density scale shrinks components, and its pointer-target figure is 44dp,
not something smaller. 32dp is my proposal, justified by WCAG 2.2 AA and by desktop convention,
not by Material.

### 2.9 Suggested shape for the code

- One `DensityProfile` value (Default or Compact) holding the sizes in 2.3 and 2.4, provided by a
  CompositionLocal at the window root. Components read sizes from it; no screen branches on it.
- The type scale is swapped by giving `MaterialTheme` the Compact typography.
- `LocalMinimumInteractiveComponentSize` becomes 32dp at Compact.
- Input type comes from an interface with one implementation per platform, injected; nothing in
  common code asks which platform it is.
- Do not get the effect by lowering `LocalDensity`. That scales everything by one factor (these
  values are not one factor: 12sp text does not shrink, buttons go to 75%) and it would also move
  the window-size-class breakpoints.

## 3. Questions

1. **1280 x 800 is labelled Expanded, but the brief's own classes make it Large** (Large is 1200dp
   and up). I drew 1280 x 800 with the floating rail, as labelled, and 1440 x 900 with the docked
   rail. If the breakpoints are right, the 1280 frames should have the docked rail; if the label
   is right, the Large breakpoint is above 1280. Which?
2. **Hybrid devices.** A touch laptop, a tablet with a mouse, a Chromebook. Proposed: Automatic is
   decided when the window opens (mouse or trackpad present means Compact) and does not change
   while it is open. Should it instead follow the last input used?
3. **Minimum pointer target.** 32dp, 44dp (Material's pointer figure), or 24dp (the WCAG floor)?
   At 44dp, rows would pass as drawn and buttons would need a 4dp invisible margin each side.
4. **"Large".** Is it wanted at all, and is "Default with text at 115%" the right meaning?
5. **Card corners.** Kept at 28dp, since shapes are to be kept. On 128dp-high cards with 12dp
   padding that is a large radius. Keep, or 20dp at Compact?
6. **Person switcher** as a menu when a pointer is present: agreed?
7. **Cursor.** Arrow on controls and a hand only on links, or a hand on everything clickable?
8. **Display roles.** They shrink about 20%. Should the big numbers keep their phone size instead?
9. **Today at Compact** shows more tiles per row (7 at 1280, 8 at 1440) with no maximum content
   width. Cap the width, or let it fill?
10. **Compact on a phone-size window.** A 400dp-wide desktop window would get the 48dp pill and
    44dp rows. Not drawn. Wanted in this round?
11. **Sheets with a pointer.** Check-in is drawn as a centred dialog at both densities, as in
    brief 6 for wide windows. Unchanged here; confirm.

## 4. Deviations from the design system

| # | Where | This design | Reason |
|---|---|---|---|
| 1 | Minimum target at Compact | 32 x 32dp, not 48 | The purpose of the brief. Above the WCAG 2.2 AA floor, below Material's 44dp pointer figure [Q3] |
| 2 | Type scale at Compact | Section 2.2 | The purpose of the brief |
| 3 | Icon size at Compact | 20 (16 small, 40 in states) | 24dp icons look heavy beside 13sp text. Same drawings, scaled; 2dp strokes become about 1.7dp |
| 4 | Spacing at Compact | Margins, gaps and padding one token down | Section 2.4 |
| 5 | Switch at Compact | 40 x 24 | Material's switch is fixed at 52 x 32; a custom size is needed |
| 6 | Text field at Compact | 40 high | Under Material's 56; the label was already above the field, so nothing moves |
| 7 | Person switcher with a pointer | A menu, not a sheet | A bottom sheet in a wide mouse window is a phone pattern [Q6] |
| 8 | Quick-log and Log corners at Compact | 16 and 12, from 20 and 16 | Kept in proportion to the smaller button |
| 9 | Window labels | 1280 x 800 drawn as Expanded | As the brief labels it; see question 1 |
| 10 | Sample cards on Today | Added "Hay fever", "Stress" and "Evening check-in" tiles | So both densities have enough content to compare. Sample labels only |

Not changed: palette, colour roles, corner shapes, icon drawings, fonts, the 2dp grid, focus
ring, state-layer values, component structure, screen structure and states.

## 5. Not drawn in this round

- Compact and medium windows at Compact density (question 10).
- States other than content for the five screens. They use the same sizes; a 40dp state icon and
  `headlineSmall` at 20 replace 48 and 24.
- The other twelve areas (meals, sleep, treatments and so on). The spec applies to them as it is.
- 200% and right-to-left for screens other than Today.

## 6. Verified and not verified

- Checked by eye: I rendered every frame to PNG in headless Chrome with the web fonts loaded, and
  looked at Today, Check-in, Illness detail, Settings and the gap demo at both densities (light,
  1280 x 800), Today at 1440 x 900 in both themes, Check-in dark at 1440 x 900, the 200% and
  right-to-left frames, and the whole light spec sheet. The remaining frames were rendered but
  not each inspected.
- The canvas itself was published without being opened.
- Not tested on a real 2560 x 1440 display at 100%. The sizes are judged from a render at 1 px per
  dp, which is what that display shows, but not seen on the hardware.
- The Material pointer-target figure comes from a secondary source (section 2.8).
- The Arabic in the right-to-left frame is a machine draft.
- No Compose code was written or run; section 2.9 is a suggestion.
