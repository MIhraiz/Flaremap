# App shell design: review against the brief and the design system

- Date: 2026-11-30.
- Design: brief 3, `docs/designs/briefs/2026-11-29-app-shell.md`, answered by `HANDOFF.md` in this
  folder (dated 2026-11-30; it calls itself "brief 3 of 17").
- Compared against: `DESIGN_SYSTEM.md` revision 3, `SPEC.md` (A1, C3, C4, B1), `standards.md`
  (UI-*, A11Y-*), and the foundation review in `docs/designs/foundation/REVIEW.md`. The briefs the
  designer saw said Inter and a 4dp grid; DS revision 3 says Atkinson Hyperlegible Next and a 2dp grid.
  The designer used Atkinson Hyperlegible Next (the foundation hand-off's text face). Neither
  difference is a deviation here.
- Status: report only. No code changed. Every (b) item needs the owner before code follows it (PROC-01,
  UI-13).

Classes as in the foundation review: **(a)** the design agrees with DS/brief/SPEC and the code should
follow it; **(b)** the design departs from DS, brief, SPEC or standards, or rests on an open question,
so the owner decides; **(c)** a new component or icon, with the commit that should own it.
Question numbers are the hand-off's section 3 (Q1 to Q11), which equal brief part 9.

## 1. What was delivered

The pack is `03-app-shell/results`: `HANDOFF.md`, five HTML sheets in `frames/`, and a zip that holds
nothing extra. No `icons/` folder (the brief expected none).

| Brief deliverable | Delivered | Gap |
|---|---|---|
| Pill over Today, each destination active once (phone, light and dark) | `today-content`, `illnesses-content`, `insights-content`, both themes | none |
| Rail at medium, rail at large | `today-content-light-medium` (720 x 1024), `today-content-light-large` (1440 x 900), `switcher-content-light-expanded` (1024 x 768), `today-content-light-desktop-min` (400 x 600) | light only, as the brief asks |
| Right-to-left pill, 200% pill | `today-content-light-rtl`, `today-content-light-200` | light only. The 200% frame shows one card and two rows, not the Today layout (brief 12) |
| Today top bar, past day, past day empty | `today-pastday`, `today-pastday-empty`, both themes | none |
| Person switcher: several, one, loading, error | `switcher-content`, `-one`, `-loading`, `-error`, both themes | none. Empty cannot occur |
| Range picker: content, no entries | `rangepicker-content`, `rangepicker-empty`, both themes; large and right-to-left in light | none |
| Go-to-date picker | `gotodate-picker`, both themes | none |
| Options (brief Q1) | `option-progress-fab`, `option-travelling-1` to `-3`, light only | none |
| PNG or PDF export of the frames | none; HTML only | owed, as for the foundation |
| Icons | none; brief said none expected | none. No new icon was needed |
| Deviation list, question list, spoken labels, motion and tap notes | `HANDOFF.md` sections 4, 3, 5, 6 | chart summaries: none owned |

HTML artboards found, not copied: `shell-phone-light`, `shell-phone-dark`, `shell-wide-light`,
`shell-rtl-200-light`, `shell-options-light`. None contains a script, an event handler, an image or an
iframe. The only external URL in each is a Google Fonts stylesheet. They were not opened in a browser;
this review read their text and inline styles by script.

Frame names match the hand-off's table. Colours in the frames that are not DS tokens, with the likely
source: `#A5A29C` and `#69655E` (disabled text, `onSurface` at 38% over the surface), `#EDE7DF`,
`#E2DFD8`, `#22201C` and `#292823` (the 4% `onSurface` row tint and similar pre-blended state layers),
and `rgba(0,0,0,0.15 / 0.30)` shadows. None is a new brand colour; they are the derived values in
deviations 5 and 6.

## 2. Comparison

| Topic | Design | DS / SPEC / standard | Class |
|---|---|---|---|
| Pill | 64dp, `full`, `surfaceContainerHighest`, level 3, 8dp padding, 4dp gap; active 48dp `primaryContainer` pill with filled icon and `labelLarge`; inactive 48 x 48 `onSurfaceVariant` | DS 9.1 exactly | match |
| Quick-log button | 64 x 64, `largeIncreased`, `primary`, 8dp from pill, trailing | DS 9.1 | match |
| Right-to-left, 200% | Order reverses, button on the left; icon-only pill with active pill drawn | DS 9.1, 12 | match |
| Floating rail | 80dp wide, 16dp from leading and top edges, 32dp corners, level 3, 56 x 32 indicator, `labelMedium` label beneath, FAB on top | DS 9.3 gives no sizes; level 3 and `surfaceContainerHighest` match DS 6 | b1 |
| Docked rail | 220dp wide, full height, no shadow, 56dp items with icon and `labelLarge` beside, extended FAB "Log" 56dp high | DS 9.3 gives no sizes; no shadow matches DS 6; the FAB is 56, DS 6 says 64 | b1, b2 |
| Desktop navigation | Follows window size class: pill at 400 x 600, floating rail at medium and expanded, docked rail from 1200 | DS 9.3: "On desktop the rail is always docked, never floating" | b3 |
| Top bar | Avatar (40dp in a 48dp button) leading, title `headlineSmall`, `ic_calendar` and `ic_settings` trailing; "Today" chip before the actions on a past day | Brief 3.2; DS 6 says avatar 48 | b4, b5 |
| Switcher on phone | Bottom sheet "People"; 48dp avatar, `titleMedium` name, status dot with label; active: 3dp `primary` ring, `ic_check`, 4% `onSurface` row tint; tonal "Add person" with `ic_add` | Brief 3.3; DS 11 chip rule (dot plus label); tint is new | b6, b9 |
| Switcher on wider windows | 320dp menu under the avatar, `surfaceContainerLow`, `medium` corners, level 3 shadow | DS 6: menus level 2; DS 3.2: menu `surfaceContainerHighest` | a1, b7 |
| Range picker | Full screen on phone (`ic_close`, "Custom range", range in `headlineSmall`, months scroll); in-range `primaryContainer` band, endpoints `primary`, today 1dp `primary` outline, outside range disabled at 38%; bottom bar "Cancel" tonal, "Apply" filled; 720dp dialog with two months on larger windows | DS 11 date range picker, DS 10 (full screen then dialog); 40dp cells match DS 11 | match, with a2, b8 |
| Go-to-date | The foundation date picker as a dialog over a scrim | DS 11 | match |
| Past day | Entries as list rows; "Nothing logged" with the empty-state shape; tonal "Add entry" "shown only if adding is allowed" | Brief 3.5, UI-14 (neutral wording) | b10 |
| Text and tokens | Roles as in the brief and DS | UI-01 | match |
| Tooltip | `inverseSurface` / `inverseOnSurface`, `medium` corners, text "Illnesses · Ctrl+2" | Not in DS | c |
| Motion | Cross-fade on destination change; travelling pill on the default spatial spring; FAB morphs into the sheet; every item has a reduced-motion form | DS 7, A11Y-06 | match |
| Spoken labels | Listed in `HANDOFF.md` section 5, including full dates on day buttons and the ring option's "3 of 4" | A11Y-03 | match |
| Touch targets | All 48dp or more; the top-bar avatar is a 40dp circle in a 48dp button | A11Y-01 | see b4 |
| Never colour alone | Active person: ring and check; status dot has a label; selected range days have endpoints | A11Y-04 | match |

Notes on `HANDOFF.md`: it contains one mojibake sequence (`Â·` for a middle dot) in the shortcut
tooltip text. The file is copied unchanged.

## 3. Icons

None delivered, none needed. Every icon in the frames is in the starter inventory (`ic_today`,
`ic_illnesses`, `ic_insights` and their filled variants, `ic_add`, `ic_settings`, `ic_calendar`,
`ic_close`, `ic_check`, `ic_forward`, `ic_back`). Nothing to verify against SVG.

## 4. Lists

### (a) Code should follow the design

| # | Item | Where |
|---|---|---|
| a1 | The switcher menu is a menu, so DS 6 (revision 3) gives it a level 2 shadow and `surfaceContainerHighest`. The frames draw level 3 and `surfaceContainerLow` (deviation 4, citing DS 5.1 and 6). Follow DS, not the frame, for the shadow and the surface | person switcher menu |
| a2 | Week start and month names come from the locale (DS 11, brief 3.4). The frames show Monday first in both English and the Arabic draft. Do not hard-code Monday | range and date pickers |
| a3 | Disabled days are Material's 38% `onSurface`; a past day outside the first entry to today cannot be picked | range and date pickers |
| a4 | Tooltips on desktop rail and pill items show the destination name and its shortcut (copy to be approved, see the invented list in section 5) | navigation |
| a5 | The pill, rail and quick-log button content inset, spoken labels and tab semantics as in `HANDOFF.md` section 5 and DS 9.1 | navigation |

### (b) Owner decisions

Each has a recommendation. "Q" is the hand-off's question number.

| # | Item | Design | Recommendation |
|---|---|---|---|
| b1 | Rail sizes not in DS 9.3: floating rail 80dp wide, 16dp edge inset, 32dp corners, 56 x 32 indicator; docked rail 220dp, 56dp items | As drawn (deviation 3) | Accept and add the sizes to DS 9.3. They are on the 2dp grid and conform to DS 6 elevation |
| b2 | Extended FAB: "Log" at 56dp high (Q2). DS 6 says the quick-log button is 64 | 56 high, label "Log" | Accept 56 high (an extended FAB is a different shape) and the label "Log"; spoken label stays "Quick log" |
| b3 | Desktop navigation (Q11): window size class decides (pill at 400 x 600, floating rail at medium and expanded, docked rail from 1200). DS 9.3 says desktop always has a docked rail | As drawn | Accept as drawn and amend DS 9.3: navigation follows the window size class on every platform, as UI-09 requires (no platform branch). Desktop then shows the pill at the 400 x 600 minimum, the floating rail at medium and expanded, and the docked rail from 1200 |
| b4 | Top-bar avatar drawn 40dp inside a 48dp button; DS 6 says avatar 48 | 40 visual | Use 48 everywhere, as in the switcher rows. Only 40 in the bar if the bar looks crowded at 200% |
| b5 | "Today" chip to return from a past day (Q4) | A chip before the actions, with `ic_calendar` kept | Accept |
| b6 | Switcher status dot (Q5): "Logged today" (a `primary` dot) or "Not yet today" (an `outline` dot) | As drawn | Accept. Define "logged today" as at least one entry dated today for that person. The wording is neutral; no severity or flare is shown |
| b7 | Switcher on wider windows (Q7): a 320dp menu under the avatar | As drawn | Accept; shadow per a1 |
| b8 | Range picker with no entries (Q8): every day but today disabled, "No entries yet", "A range starts at the first entry", "Apply" disabled | As drawn | Accept |
| b9 | Active person row also takes a 4% `onSurface` tint (deviation 5). The ring and check already satisfy A11Y-04 | Tint plus ring plus check | Drop the tint. It is a colour that is not a token and adds nothing |
| b10 | Add entry on past days (Q9): a tonal "Add entry" on every past day "if the rule allows". SPEC B1 allows backfill for 30 days; older days are an open SPEC item | Button drawn on a day 7 days back and an empty day | Recommend: show it for days within 30 days, hide it older (read and edit only). Record as an owner decision, because SPEC lists it as open |
| b11 | Expressive options (Q1): progress ring on the quick-log button, travelling indicator | Both drawn as options | Ship the travelling indicator (spring only, no new data). Skip the ring for P1: "3 of 4" turns into a target the person is behind on, which cuts against UI-14 and DS 1 principle 5, and it needs a definition of what counts as a check-in |
| b12 | Keyboard shortcuts (Q3): Ctrl or Cmd plus 1, 2, 3 for Today, Illnesses, Insights; plus N for quick log | As drawn | Accept. Cmd on macOS. Check that Ctrl+N does not clash with a platform "new window" on desktop (the app has one window) |
| b13 | Hidden people (Q6): no sign in the switcher; unlocking is reached from Settings (brief 16) | Not drawn | Accept. It matches SPEC C3 and I1 (hidden people never show while locked) |
| b14 | Fourth destination (Q10): none, three drawn | Three | Accept |
| b15 | Frames are grouped on sheets, not one artboard each (deviation 1) | Process only | Accept. Exports (PNG or PDF) are still owed, one per frame name |

### (c) New components and who should own them

| # | Component | Proposed owner |
|---|---|---|
| c1 | Navigation pill, floating rail, docked rail, extended FAB, tooltip | The app-shell commit. The pill and quick-log button first; rails with the adaptive step |
| c2 | Top app bar and avatar (foundation c3 gave these to the shell) | The app-shell commit |
| c3 | Person switcher (sheet and menu), status dot | The person-switcher commit (feature C3) |
| c4 | Range selector chips, date range picker, single-date picker dialog | The date-range commit (feature C4). UI-02: wrap Material's pickers in `core:designsystem` |
| c5 | Past-day list rows and the Today chip | With the Today screen (brief 12) |

## 5. Questions

The hand-off answers brief Q1 to Q11 (section 3 of `HANDOFF.md`); b-items above are those answers put
to the owner. No question was left open by the designer, and no new question was raised in the
hand-off. New from this review:

- **N1.** DS 9.3 and UI-09 disagree on whether desktop is a special case (b3). The recommendation
  keeps UI-09 and amends DS 9.3.
- **N2.** Frame exports (PNG or PDF) are owed for this folder.
- **N3.** Placeholder copy in the frames is not SPEC content: "Check-ins 3/4", "Possible link ·
  Eczema, Dairy, Often before worse days, Medium", "7h 20m Good". Today and Insights own that copy.
  What counts as a check-in for the ring option is not defined in SPEC.

Invented, not in SPEC: the "People" sheet title, the "Add person" row (the brief proposed it), the
tooltip text, "Nothing logged", "No entries yet" and "A range starts at the first entry". All are
short and neutral; they need owner approval only as copy.

## 6. Not verified

- No frame was rendered. Overlap, clipping and ordering in the right-to-left and 200% frames are
  unchecked.
- The Arabic is a machine draft, and the right-to-left range picker shows Monday first.
- The level 3 shadow values (`rgba(0,0,0,0.15 / 0.30)`) were not compared to Material's elevation
  tokens.
- Dark frames were checked by token scan, not line by line.

## 7. Owner decisions (2026-11-30)

The owner took every recommendation on 2026-11-30 ("go with your recommendations on the design
decisions"). IDs are written `03-bN` in the project documents. Outcomes:

- b1: the rail sizes are accepted and recorded in DS 9.3.
- b2: the extended FAB is 56dp high with the label "Log" (spoken "Quick log"); recorded in DS 6.
- b3: navigation follows the window size class on desktop too (UI-09); DS 9.3 amended, replacing
  "always docked".
- b4: the top-bar avatar is 48dp; 40dp only if the bar is crowded at 200% (owner test DR12).
- b5: the "Today" chip returns from a past day.
- b6: the status dot reads "Logged today" (at least one entry dated today) or "Not yet today"; SPEC C3
  and DS 11 (person switcher).
- b7: the 320dp switcher menu on wider windows, with the level 2 shadow and `surfaceContainerHighest`
  of a menu (a1); DS 11.
- b8: the range picker with no entries, as drawn.
- b9: the 4% row tint is dropped; DS 11.
- b10: "Add entry" shows on past days within 30 days and is hidden beyond; SPEC C4 (closes its open
  item).
- b11: the travelling indicator ships; the progress ring does not (DS 9.2).
- b12: Ctrl (Cmd on macOS) with 1, 2, 3 and N; DS 10. The Ctrl+N clash check is owner test DR11.
- b13: hidden people leave no hint in the switcher; SPEC C3.
- b14: three destinations, no fourth; SPEC navigation section, DS 15.7 closed.
- b15: frames grouped on sheets; exports still owed.

Still open: none of the (b) items. The section 5 questions (N2 exports, N3 placeholder copy) and the
invented copy still need owner approval as copy.

Design follow-ups: PNG or PDF exports (`docs/designs/FOLLOW-UPS.md`, F14).
