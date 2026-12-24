# Desktop density design: review against the docs

- Date: 2026-12-02.
- Design: brief 19 (`19-desktop-density/BRIEF.md` in the design pack), answered by `HANDOFF.md` in
  this folder (dated 2026-12-02). Frames are in `png/`.
- Compared against: `DESIGN_SYSTEM.md` (DS), `standards.md`, `FOLLOW-UPS.md` "Desktop density".
- Status: decided by the owner on 2026-12-02 (see "Owner decisions (2026-12-02)" at the end). No
  code has changed. The designer ran unattended and called every value a proposal; the values
  below are the ones the owner accepted, with the changes listed there (PROC-01, UI-13).

## Owner summary: what you need to decide

The design gives the desktop a second, smaller set of sizes ("Compact"): body text 13sp instead of
14, rows 44dp instead of 64, buttons 36dp instead of 48, and so on. Layout still follows the
window width, as before. Ten questions need you. My recommendation is first in each.

1. **How density switches (b1).** Recommended: automatic when a mouse or trackpad is present, with
   a setting that overrides it. This fits UI-09 only if "input type" is allowed as a second input
   next to window size, and the layout code never asks "is this a desktop". Yes, with a one-line
   addition to UI-09. Open: a touch laptop (decide once when the window opens; recommended).
2. **Smaller click targets (b2).** The 48dp rule (A11Y-01) is for touch. The design uses 32dp for
   mouse input. Recommended: allow 32dp only at Compact density, keep 48dp everywhere else, and
   keep the "Undo" 40dp exception as it is. The designer could not confirm Material's own pointer
   figure (reported as 44dp, from a secondary source), so 32dp rests on the WCAG 2.2 AA floor of 24dp
   and desktop habit. If you want to stay near Material, choose 40dp instead.
3. **Type sizes (b3).** Recommended: accept the desktop scale. Body 13sp, titles 14sp, nothing
   below 11sp, small labels unchanged. One thing to watch: body 13 and small text 12 are close.
4. **The 1280 x 800 window (b4).** The brief called it "Expanded", but by the design system it is
   Large (1200dp and up), so it gets the docked rail, not the floating one the frames drew.
   Recommended: keep the design system's breakpoints; the 1280 frames' navigation is wrong, and
   the docked-rail sizes on the spec sheet are the ones to use.
5. **Display size setting (b5).** Recommended: yes, in Settings > Appearance, with Automatic,
   Compact and Default. Leave out "Large" for now. Use the same radio-row control as Theme and
   Motion, not the segmented bar the frame draws.
6. **Person switcher as a menu (b6).** Recommended: yes, but choose menu or sheet by window size
   (Medium and up), not by whether a mouse is present.
7. **Today tiles (b7).** The design shows 7 to 8 columns with no width limit. Recommended: keep the
   design system: 6 columns, content at most 1200dp wide.
8. **Check-in at wide windows (b8).** The design draws a centred dialog. The design system says a
   400dp side pane at Expanded and larger. Recommended: keep the design system.
9. **Card corners and cursor (b9).** Recommended: keep 28dp corners (shapes are fixed), and use
   the arrow cursor on controls, a hand only on links.
10. **Right click and mouse-only extras (b10).** Right click opening a row's More menu is a new
    behaviour. Recommended: not in this round.

## 1. What the design pack holds

The folder `19-desktop-density` holds the brief, `BRIEF-NOTES.txt`, two zips and `results/`.

| Brief deliverable | Delivered | Copied here |
|---|---|---|
| Today, Check-in, Illness detail, Settings, gap demo, phone beside desktop, 1280 x 800 and 1440 x 900, light and dark | Yes: 40 PNGs, `<screen>-content-<theme>-<expanded or large>-<phone or desktop>` | Yes, `png/` |
| One frame at 200% text, one right to left, at 1280 x 800 | Yes, Today only, desktop only, light: `today-content-light-expanded-desktop-200.png` and `-rtl.png`. No phone-density pair beside them | Yes |
| Spec sheet, phone and desktop values side by side | Yes, `density-spec-light.png` and `-dark.png` | Yes |
| List of deviations and open questions | Yes, `HANDOFF.md` sections 4 and 3 | Yes, unchanged |
| Export (PNG or PDF) plus HANDOFF.md | PNG: 44 files, 4.5 MB. No PDF | Yes |
| Icons | None. No new icons, so there are no SVG or XML files to check | Nothing to copy |
| Canvas | Published, not seen by the designer | Not in the repository |

Not copied: `19-desktop-density.zip` (the brief), `results/19-desktop-density-results.zip`
and the packed HTML.

Reading: I read `HANDOFF.md`, the spec sheet, and the PNGs for Today (1440 wide), Today at 200%,
and Settings (1280 wide). The other 40 PNGs were not opened one by one; I did not check them
against the hand-off's table beyond their names and count. The hand-off itself says not every frame was
inspected.

### HTML artboards (13, in `results/frames/`)

`density-today`, `density-checkin`, `density-detail`, `density-settings`, `density-gapdemo` and
`density-spec`, each in `-light` and `-dark` (12), plus `density-200-rtl-light`. Checked by text
search, not opened: no `<script>`, no inline event handlers, no iframes and no `@import`. Each
has one external reference, the Google Fonts stylesheet (`fonts.googleapis.com`: Bricolage
Grotesque, Atkinson Hyperlegible Next and Atkinson Hyperlegible Mono). They are not copied. The PNGs
carry the same pictures.

Note: the designer loaded Atkinson Hyperlegible Mono, which the design system does not use. It
looks like a sample-page choice only; no frame shows it as a text role.

## 2. The proposed density switch

Two independent axes: the window size class picks the layout, the density picks the sizes.
Layout never reads the density, and no screen branches on it. Density is a `DensityProfile` value
(Default or Compact) from a CompositionLocal at the window root.

| Option | Designer's verdict | My check against UI-09 |
|---|---|---|
| Input type (mouse or trackpad present) | Automatic rule | UI-09 bans "device type or platform checks" in layout. Input type is a capability, not a device, and a touch laptop shows why it differs. It stays inside UI-09 only if it feeds sizes, never structure, and is injected through an interface (KMP rules), never an `if desktop`. Needs one added sentence in UI-09 (b1) |
| Window size class | Rejected | Agree. A touch tablet at 1200dp would get small targets; UI-09 is about layout, not sizes |
| User setting | Override | Clean under UI-09 |
| Platform | Rejected | Agree; UI-09 forbids it |

The hybrid-device question (Q2): decide once when the window opens, do not change while it is open.
I agree: a density that changes under the pointer would reflow lists.

Detection of "a mouse is present" is a platform fact that is not reliable on every target and
has not been checked here (see `UNVERIFIED.md` once it is built). The setting is the dependable path.

Not to do (hand-off 2.9, agreed): do not get the effect by lowering `LocalDensity`. It scales
everything by one factor, would move the window-size-class breakpoints, and the proposed values are
not one factor (12sp text does not shrink).

## 3. Values, phone beside desktop

All values are from `HANDOFF.md` section 2 and the spec sheet. Line heights and sizes stay on the
2dp grid, as DS 6 and UI-01 require (every proposed size is even).

### 3.1 Type roles (sp, size / line)

| Role | Phone (today) | Desktop |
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

Families and weights are unchanged. Nothing is below 11sp (DS 4.1). Arabic keeps its existing
1.2 line factor. Display roles shrink about 20% (Q8). Observation: bodyMedium and titleSmall at
13 sit one sp above bodySmall at 12, so the hierarchy between body and caption is thin; it reads
acceptably in the frames.

### 3.2 Control and row sizes (dp)

| Item | Phone | Desktop |
|---|---|---|
| Button | 48 (side padding 24) | 36 (16) |
| Sheet and dialog action | 56 | 40 |
| Chip | 32 | 28 (target padded to 32) |
| Icon button | 48 (icon 24) | 36 (icon 20) |
| Avatar button | 48 (avatar 40) | 36 (avatar 28) |
| Severity button | 56 | 40 |
| Large severity shape (check-in) | 144 | 96 |
| Quick-log button | 64 (corner 20) | 48 (corner 16) |
| Extended "Log" | 56 | 40 |
| Floating pill | 64 | 48 |
| List row, one line | 64 min | 44 (padding 12, circle 32) |
| List row, two lines | 64 min | 52 |
| Illness card | 72 min | 56 |
| Bento row (Today) | 168 (tile min width 176) | 128 (144) |
| Text field | 56 | 40 (label stays above) |
| Switch row | 48 | 36 |
| Switch | 52 x 32 | 40 x 24 (thumb 24/16 to 16/12) |
| Segmented control | 48 | 32 |
| Icon | 24 | 20 |
| Small icon | 18 | 16 |
| Icon in screen states | 48 | 40 |
| Top bar | 64 | 48 |
| Menu item | 48 | 32 |
| Heat-map cell | 32 | 24 |
| Minimum target | 48 x 48 touch | 32 x 32 pointer |

Rule UI-15 applies at Compact: these are minimum heights, so a 36dp button must still grow at 200%
text. The 200% frame (Today, desktop) shows cards growing and the rail dropping its labels, which
fits that. Only Today is shown at 200%.

### 3.3 Spacing (dp)

| Use | Phone (today) | Desktop |
|---|---|---|
| Tokens | 4, 6, 8, 12, 16, 20, 24, 32, 48 | Same set, each use one step down |
| Screen margin: compact / medium / expanded+ | 16 / 24 / 32 | 12 / 16 / 24 |
| Card gap: compact / medium / expanded+ | 8 / 12 / 16 | 8 / 8 / 12 |
| Card padding | 16 | 12 |
| Row gap between icon and text | 16 | 12 |
| Section gap inside a pane | 24 | 16 |
| Card corner | 28 | 28 (kept) |
| Dialog width / settings list pane | 560 / 320 | 480 / 280 |
| Today columns at 1280 / 1440 | 6 / 6 | 7 / 8 |

### 3.4 Navigation

| Part | Phone density (today) | Desktop |
|---|---|---|
| Floating rail | 80 wide; indicator 56 x 32; label `labelMedium` | 64 wide; indicator 48 x 28; label `labelSmall` |
| Docked rail | 220 wide; items 56 | 200 wide; items 36 |
| Extended "Log" | 56 | 40 |
| Top bar | 64; title `headlineSmall` 24 | 48; title `headlineSmall` 20 |
| Menu | items 48 | items 32, 4dp top and bottom padding (8dp is built: owner, 2026-12-17, S719) |
| Person switcher | bottom sheet | menu under the avatar; rows of 52dp at least (two lines), 28dp avatar, tick on current, "Add person" last (corrected 2026-12-17: owner, S671; integrator's choice, S721 and S731; the frame drew 40dp rows, a 24dp avatar and "Manage people") |
| Rail at 150% text and up | n/a | labels dropped, tooltips name the items |

### 3.5 Hover, tooltips, cursor

- State layer: 8% hover, 10% focus, 10% pressed, 16% dragged. Same as touch and Material's defaults.
- Focus ring: 2dp `onSurface`, 2dp from the control, keyboard only (unchanged).
- Cards and rows: the whole card or row takes the 8% layer. No lift or shadow.
- Tooltip: on every icon-only button and every rail item without a label. Shows after 500 ms of
  hover, at once on keyboard focus; `inverseSurface`, `bodySmall`, 24 high, 8 side padding, 4dp
  corners, 4dp from the control.
- Cursor: arrow on controls, hand only on links, I-beam in text fields (Q7).
- Right click opens a row's More menu where one exists (b10). No hover-only actions.

### 3.6 Display size setting

Recommended by the designer: yes, Settings > Appearance, between Theme and Reduce motion.
Values: Automatic (default), Compact, Default, Large (Default at 115% text, Q4).

## 4. Differences, classified

Classes as in the foundation review: (a) follow in code, (b) needs the owner, (c) new component.

### (a) Follow, once b1 to b3 are answered

| # | What | Rule |
|---|---|---|
| a1 | Desktop type scale, 3.1, delivered as a second typography the theme swaps (no per-screen branches) | UI-01, UI-09 |
| a2 | Sizes in 3.2 and 3.3 as a `DensityProfile`, read by components from the design system only; features hold no size literals | UI-01, UI-02 |
| a3 | Sizes are minimums, never fixed heights, so 200% text still fits at Compact | UI-15, A11Y-05 |
| a4 | State layers (8, 10, 10, 16%) and the focus ring stay as they are; hover applies to the whole card or row | A11Y-01, DS 10 |
| a5 | Tooltip on every icon-only button, 500 ms, immediate on keyboard focus; the rail drops labels and uses tooltips from 150% text, as the phone pill does | A11Y-03 |
| a6 | Desktop navigation sizes in 3.4 for the floating and docked rail; the docked rail from 1200dp (see b4) | DS 9.3, UI-09 |
| a7 | Spacing steps in 3.3, except Today columns (b7) and corner radius (b9) | UI-01 |
| a8 | No hover-only actions; everything reachable by keyboard and touch | A11Y-03 |
| a9 | Previews: each density needs the UI-07 set (light, dark, 200%, right to left) for the screen's primary state; today the design shows 200% and right to left for Today only | UI-07 |

### (b) Needs the owner

| # | Difference or question | Recommendation |
|---|---|---|
| b1 | Density from input type plus a setting (section 2); UI-09 does not mention input type; hybrid devices (Q2) | Accept: Automatic by input type, override by setting, decided once at window open. Add to UI-09 that input type and the setting may choose sizes but never layout, through an injected interface. Until detection is verified on each platform, treat the setting as the dependable path |
| b2 | A11Y-01 says 48dp for every interactive element. The design uses 32dp for pointer input (Q3). It cites WCAG 2.5.8 (24dp AA) and says Material's pointer figure is 44dp, from a secondary source it could not load; so 32dp is not backed by Material. The brief's claim that Material allows smaller pointer targets was not confirmed by the designer | Amend A11Y-01: 48dp touch (Default density), 32dp pointer (Compact density only), "Undo" 40dp stays. Before that, verify Material's current pointer-target figure from its own page and what Compose's minimum interactive size supports. Choose 40dp instead if you want to stay close to Material's 44. Chips are drawn at 28 and padded to 32 |
| b3 | Type scale 3.1 (display shrinks 20%, Q8) | Accept. Display shrinks with the rest. Review again with real data |
| b4 | The brief labelled 1280 x 800 "Expanded", but DS 9.3 gives Expanded 840 to 1199dp, so 1280dp is Large with the docked rail. The 1280 frames draw the floating rail (Q1) | Keep DS breakpoints. Treat the 1280 navigation as a drawing error; no redraw needed since the docked-rail sizes are on the spec sheet. Consequence: the app's default window is Large |
| b5 | A display size setting with four values (Q4). Large is Default at 115% text. The frame draws a segmented bar; the design system uses radio rows for Appearance and Motion (16-b11). The same frame shows a "Reduce motion" switch, where DS 7 and F1 in FOLLOW-UPS ask for a System, Reduced, Full radio group | Yes to Automatic, Compact, Default; leave Large for later (it adds a text-scale axis on top of 200% testing). Use the radio row. Keep the Motion radio group (F1), not the switch |
| b6 | Person switcher as a menu "with a pointer" (Q6) | Yes as a menu, but choose it by window size class (Medium and up), not by pointer, so it follows UI-09 |
| b7 | Today at 7 columns (1280) and 8 (1440), with no maximum width (Q9); DS 10 says 6 columns, max 1200dp. The 1440 frame fills about 1240dp of content | Keep DS 10: 6 columns, max content width 1200dp; tile minimum width 144 may still apply |
| b8 | Check-in is drawn as a centred dialog at 1280 and 1440 (Q11). DS 10 says a 400dp supporting pane on the trailing side at Expanded and larger (06-b9) | Keep DS 10. The density values apply to either |
| b9 | Card corner stays 28 on 56 to 128dp cards (Q5); cursor arrow or hand (Q7); Compact corner on quick-log 16 and Log 12 (deviation 8) | Keep 28 (shapes unchanged). Arrow on controls, hand on links only. The quick-log corners follow the smaller button |
| b10 | Right click opens a row's More menu; Compact on a phone-size window not drawn (Q10); Compact switch 40 x 24 is a custom size (Material's is fixed at 52 x 32); icons scaled to 20 so a 2dp stroke reads about 1.7dp | Right click: not this round. Compact in a narrow window: accept (size and layout are independent), draw it before code. Custom switch: accept, but it needs its own touch and 200% checks. Icons: accept scaling, re-check strokes on screen |

### (c) New components

| # | Component | Notes |
|---|---|---|
| c1 | `DensityProfile` and Compact typography, provided at the window root | In `core:designsystem` (UI-01). Not a public layout input |
| c2 | An input-capability interface (is a mouse or trackpad primary) | One implementation per platform, injected; nothing in common code asks which platform it is |
| c3 | Tooltip on icon-only controls (`AppTooltip`) | Material has a plain tooltip; wrap it in `core:designsystem` (UI-02). Cursor icons belong in the same wrapper |
| c4 | Menu (`AppMenu`, items 32dp) for the person switcher and row More menu | No menu component in DS 11 yet |
| c5 | Radio-row setting for Display size | The DS radio row exists (section 11); no new component if reused |
| c6 | Custom Compact switch | Only if b10 is accepted |

## 5. Deviations the designer lists

`HANDOFF.md` section 4 has ten. All are covered above: 1 (target, b2), 2 (type, a1/b3), 3 (icons,
b10), 4 (spacing, a7), 5 (switch, b10), 6 (text field 40, a2; label stays above, as the design
system already has it), 7 (person switcher, b6), 8 (corners, b9), 9 (window labels, b4), 10 (extra sample
tiles on Today; sample data only, no action).

## 6. Designer's open questions

Q1 window label: b4. Q2 hybrid: b1. Q3 target: b2. Q4 Large: b5. Q5 corners: b9. Q6 person
switcher: b6. Q7 cursor: b9. Q8 display roles: b3. Q9 Today width: b7. Q10 Compact in a small
window: b10. Q11 sheets with a pointer: b8.

## 7. Not delivered or not verified

- Compact and Medium windows at Compact density; states other than content; the other twelve
  areas; 200% and right to left for screens other than Today.
- The canvas was not opened by the designer. No real 2560 x 1440 display check. Arabic in the
  right-to-left frame is a machine draft. No Compose code was run.
- Material's pointer-target figure is from a secondary source.
- "Is a mouse present" detection on each platform, and what Compose Multiplatform exposes for it,
  has not been checked.
- Whether `LocalMinimumInteractiveComponentSize` and Material's component heights can reach the
  proposed sizes was not checked against the shipped `material3` version; some components may need
  their own sizing in `core:designsystem`.
- The hand-off's "Atkinson Hyperlegible Mono" font in the frames is not in the design system.

## Owner decisions (2026-12-02)

The owner answered "go with your recommendations" on the (b) list, as stated in the owner summary.
Where the recommendation was a choice between options, the choice is named here.

| # | Decision |
|---|---|
| b1 | Density switches automatically by input type (pointer or touch), decided once when the window opens. A Display size setting overrides it. It changes sizes only, never layout. UI-09 gets one sentence: input type and the setting may choose sizes, through an injected interface, never layout |
| b2 | Minimum target is 40dp at Compact density, 48dp at Default. The owner was told "40dp, close to Material's guidance" and chose the recommendation, so 40dp is the owner's choice; 32dp was this review's earlier draft and the designer's value. The toast "Undo" keeps its 40dp exception. A11Y-01 amended |
| b3 | The desktop type scale in section 3.1 is accepted |
| b4 | DS 9.3 breakpoints stay. 1280dp is Large, so it gets the docked rail. The floating rail in the 1280 frames is a drawing error; the docked-rail sizes on the spec sheet apply |
| b5 | Display size setting in Settings > Appearance: Automatic (default), Compact, Default, as radio rows like Theme and Motion. Large is left for later. Added to SPEC H4 as an owner note |
| b6 | The person switcher is a menu or a sheet by window size class (Medium and up get the menu), not by pointer |
| b7 | Superseded (owner, 2026-12-24; `DESIGN_SYSTEM.md` section 10): Today has as many columns as fit, with no widest content. It was: Today keeps DS 10: 6 columns at most, content at most 1200dp wide |
| b8 | Check-in keeps the 400dp supporting pane at Expanded and larger |
| b9 | Card corners stay 28dp. Arrow cursor on controls, hand only on links. Quick-log corners follow the smaller button |
| b10 | Right-click menus: later. Compact applies at any window size; only the drawing of Compact in a narrow window is pending (F16), before code for it. Custom Compact switch and scaled icons: accepted, with their own checks |

Where each decision is recorded: `DESIGN_SYSTEM.md` section 6.1 (new) and section 15 item 10;
`standards.md` UI-09 and A11Y-01; `SPEC.md` H4; `FOLLOW-UPS.md` "Desktop density" and new items
F15 to F18; `UNVERIFIED.md` DR14 to DR18.

Consequence of b2 for the tables above: wherever section 3.2 says 32dp target, read 40dp.
Controls drawn below 40dp (36dp buttons, 36dp icon buttons, 32dp menu items and segmented controls,
28dp chips, 24dp heat-map cells) keep their drawn size but must be padded to a 40 x 40dp target.
