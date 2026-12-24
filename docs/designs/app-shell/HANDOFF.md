# Flaremap app shell: hand-off (brief 3 of 17)

Date: 2026-11-30. Frames are on the "03 App shell" page of the design canvas and, as static HTML,
in `frames/`. Sample data only. Built on the brief 2 foundation: teal `primary`, Bricolage
Grotesque and Atkinson Hyperlegible Next (Alexandria and IBM Plex Sans Arabic in Arabic).

## 0. Summary

- The navigation pill, floating rail, docked rail, quick-log button, Today top bar, person
  switcher, custom range picker and go-to-date are drawn. No new icon was needed.
- Each sheet holds several named frames. The name under a frame is its export name.
- Today, Illnesses and Insights show placeholder content; briefs 12, 4 and 14 design them.
- Everything in section 3 is a proposal until the owner answers it.

## 1. Frames

| Sheet (`frames/<name>.html`) | Frames on it |
|---|---|
| `shell-phone-light`, `shell-phone-dark` | `today-content`, `illnesses-content`, `insights-content` (each destination active once), `today-pastday`, `today-pastday-empty`, `gotodate-picker`, `switcher-content`, `switcher-one`, `switcher-loading`, `switcher-error`, `rangepicker-content`, `rangepicker-empty` |
| `shell-wide-light` | `today-content-light-medium` (720 x 1024), `switcher-content-light-expanded` (1024 x 768), `today-content-light-desktop-min` (400 x 600), `today-content-light-large` (1440 x 900), `rangepicker-content-light-large` |
| `shell-rtl-200-light` | `today-content-light-rtl`, `rangepicker-content-light-rtl`, `today-content-light-200` |
| `shell-options-light` | `option-progress-fab`, `option-travelling-1` to `-3` |

The shell has no loading, empty or error state of its own. The switcher has content (one person,
several), loading and error; empty cannot occur.

## 2. What is drawn

| Part | Spec |
|---|---|
| Pill | As DS 9: 64dp high, `full` corners, `surfaceContainerHighest`, level 3 shadow, 8dp padding, 4dp between items. Active item: 48dp pill, filled icon and `labelLarge` label, `primaryContainer` / `onPrimaryContainer`. Inactive: 48 x 48, outline icon, `onSurfaceVariant` |
| Quick-log button | 64 x 64, `largeIncreased` corners, `primary` / `onPrimary`, `ic_add`, 8dp from the pill on the trailing side, 12dp above the bottom edge |
| Floating rail (medium, expanded) | 80dp wide, 16dp from the leading and top edges, 32dp corners, `surfaceContainerHighest`, level 3 shadow. FAB on top. Item: 56 x 32 indicator behind the icon, `labelMedium` label beneath |
| Docked rail (large) | 220dp wide, full height, `surfaceContainerHighest`, no shadow. Extended FAB "Log" (56dp high) on top. Item: 56dp high, icon and `labelLarge` label side by side, `full` corners |
| Today top bar | Leading 40dp avatar in a 48dp button; title in `headlineSmall`; trailing `ic_calendar` and `ic_settings`. On a past day the title is the date and a "Today" chip sits before the actions |
| Person switcher, phone | Bottom sheet titled "People". Row: 48dp avatar, name in `titleMedium`, status dot with label. Active person: 3dp `primary` ring on the avatar, `ic_check` trailing, row tinted 4% `onSurface`. Last: tonal "Add person" with `ic_add` |
| Person switcher, medium and up | The same rows in a 320dp menu under the avatar: `surfaceContainerLow`, `medium` corners, level 3 shadow |
| Range picker, phone | Full screen. `ic_close`, title "Custom range", the range in `headlineSmall`, months scrolling, Monday first. In range: `primaryContainer` band; endpoints: `primary` circles; today: 1dp `primary` outline; outside first entry to today: disabled. Bottom bar: "Cancel" tonal, "Apply" filled |
| Range picker, medium and up | 720dp dialog, two months side by side, "Cancel" and "Apply" at the end |
| Go-to-date | The foundation date picker as a dialog over a scrim |
| Past day | The day's entries as list rows, each opens for editing. With no entries: the empty-state shape and "Nothing logged" |

Bento columns: superseded (owner, 2026-12-24; `DESIGN_SYSTEM.md` section 10): as many as fit, with no widest content. It was: 2 on phone, 4 at medium, 6 at expanded and large (content at most 1200dp wide).

## 3. Questions and proposals (brief part 9)

1. **Navigation options.** Two are drawn: a progress ring on the quick-log button (today's
   check-ins, 3 of 4) and the travelling indicator. The rest are not recommended for P1.
2. **Extended FAB label.** "Log".
3. **Desktop shortcuts.** Ctrl or Cmd with 1, 2, 3 for Today, Illnesses, Insights; Ctrl or Cmd
   with N for quick log. Shown in the rail tooltips ("Illnesses · Ctrl+2").
4. **Back to today.** A "Today" chip in the top bar while a past day is open.
5. **Status dot.** "Logged today" (a `primary` dot) or "Not yet today" (an `outline` dot). Neutral
   wording; no severity or flare in the switcher.
6. **Hidden people.** Not drawn. Proposed: the switcher gives no hint that hidden people exist;
   unlocking is reached from Settings (brief 16), after which they join the same list.
7. **Switcher on wider windows.** A menu anchored to the avatar.
8. **No entries yet.** The picker opens with every day but today disabled, "No entries yet" and
   "A range starts at the first entry", and "Apply" disabled.
9. **Adding to old days.** The past day is read-and-edit. A tonal "Add entry" button marks where
   adding would go; show it only if the rule allows it.
10. **Fourth destination.** Three are drawn.
11. **Desktop rail.** Drawn by window size: docked rail at large width, the pill at the 400 x 600
    minimum. That departs from "on desktop the rail is always docked" (DS 9). Proposed: desktop
    follows the window size class like every other platform.

## 4. Deviations

| # | Where | This design | Reason |
|---|---|---|---|
| 1 | Frames | Grouped on sheets, with the frame name under each | The canvas has a file limit; one artboard per frame would exceed it over 17 briefs |
| 2 | Destination content | Placeholder cards | Owned by briefs 4, 12 and 14 |
| 3 | Rails | Sizes in section 2 | DS 9 gives none |
| 4 | Switcher menu | 320dp, `medium` corners, level 3 shadow | DS 5.1 and DS 6 for menus |
| 5 | Active person row | Ring, check and a 4% `onSurface` tint | Never colour alone; the tint is new |
| 6 | Range picker | 40dp day cells, a bottom action bar with an `outlineVariant` top line, disabled days at 38% `onSurface` | Not in the reference |
| 7 | Progress ring option | A 3dp rounded-square ring around the FAB, track `outlineVariant`, progress `primary` | Option only |
| 8 | Tooltip | `inverseSurface` / `inverseOnSurface`, `medium` corners | Not in the reference |
| 9 | Larger windows, right-to-left, 200% | Light theme only | As brief part 10 asks |

## 5. Spoken labels

| Control | Spoken label |
|---|---|
| Avatar in the top bar | Switch person (add the name: "Switch person, Sam") |
| `ic_calendar`, `ic_settings` | Go to date; Settings |
| Navigation items | Today, Illnesses, Insights, each a tab with its selected state |
| Quick-log button | Quick log (with the ring option: "Quick log, 3 of 4 check-ins done") |
| Switcher row | "Sam, logged today, selected" |
| `ic_close` in the range picker | Cancel |
| Day button | The full date, for example "Monday 23 November"; today is announced as today |

No chart is owned by this brief.

## 6. Motion and taps

| Moment | Motion | Reduced motion |
|---|---|---|
| Destination change | Content cross-fades. With the travelling-indicator option the active pill slides to the new item on the default spatial spring while labels cross-fade | The active pill swaps with a cross-fade |
| Quick-log button | The FAB morphs into the check-in sheet (brief 6) | The sheet fades in |
| Person switch | The sheet closes and content cross-fades to the new person's data | Cross-fade only |

Switching person takes two taps: the avatar, then the person.

## 7. Not verified

- The artboards were published without being opened or rendered.
- The Arabic is a machine draft.
- The 200% frame shows one card and two rows; the full Today layout at 200% belongs to brief 12.
