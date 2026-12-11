# Sleep design: review against the brief and the design system

- Date: 2026-11-30.
- Design: brief 9, `docs/designs/briefs/2026-11-29-sleep.md`, answered by `HANDOFF.md` in this folder
  (dated 2026-11-30; "brief 9 of 17").
- Compared against: `DESIGN_SYSTEM.md` revision 3 (DS), `SPEC.md` (B3, C1, B4), `standards.md` (UI-*,
  A11Y-*), the foundation review. The brief said Inter and 4dp; DS revision 3 says Atkinson
  Hyperlegible Next and 2dp. The frames use Atkinson Hyperlegible Next and the 6dp step. Those two
  are not deviations.
- Status: report only. No code has changed. Every (b) item needs the owner before code follows it
  (PROC-01, UI-13).

Classes (a), (b) and (c) are used as in `docs/designs/foundation/REVIEW.md`: (a) follow DS or the
standards, (b) the owner decides, (c) a new component or icon with its proposed owner. "Q1" to "Q8"
are the hand-off's section 3, equal to brief part 9.

## 1. What the design pack holds

The pack is `09-sleep/results`: 13 files. The results zip repeats them byte for byte.

| Kind | Delivered | Copied here |
|---|---|---|
| Hand-off | `HANDOFF.md` (screens, answers Q1 to Q8, 3 deviations, spoken labels, motion) | Yes, unchanged |
| Frames | 3 static HTML sheets. No PNG or PDF export | No (listed below) |
| Icon masters | 4 SVG: `ic_nap`, `ic_waking`, `ic_bedtime`, `ic_wake_time` | Yes, `icons/svg/` |
| Vector drawables | 4 XML | Yes, `icons/xml/` |
| Preview sheet | `icons/preview.png` (24 and 48px, light and dark, default and active) | Yes |
| Archive | `09-sleep-results.zip` | No |

HTML artboards found:

- `sleep-phone-light.html` and `sleep-phone-dark.html`: 12 frames each, identical text in both
  themes: `sleepcard-morning`, `sleepcard-confirmed`, `sleepcard-empty`, `sleep-new`,
  `sleep-editing`, `sleep-saving`, `sleep-failed`, `sleep-timezone`, `sleep-editing-full`,
  `nap-new`, `nap-editing`, `sleep-deleted`.
- `sleep-wide-rtl-200-light.html`: `sleep-editing-light-medium`, `sleepcard-morning-light-rtl`,
  `sleepcard-confirmed-light-rtl`, `sleepcard-morning-light-200`.

No script, event handler, iframe, image, `@import` or `url()` in any file. Each has one `<link>` to
Google Fonts only. Nothing was opened in a browser.

### Delivered against the brief's deliverables

| Brief item | Status |
|---|---|
| Every screen and state, phone, light and dark | Complete: card (morning, confirmed, empty), editor (new, editing, saving, failed, time zone, whole scroll), nap (new, editing), delete with Undo |
| Medium, expanded, large | The editor as a medium dialog only. Expanded is "the check-in's supporting pane" (deviation 3). No desktop frame, and the Today placement of the card on wide windows is brief 12's |
| Right-to-left | The card in both forms only. **Not drawn:** the editor, the dial, the quality row, the nap sheet. The brief asks that "the moon row runs from the right" and that moons and clock faces do not mirror; that is proved only on the card |
| 200% font | The morning card only. **Not drawn:** the editor, where a 248dp dial holds text (a2) |
| Tap count | "The default morning is one tap: Confirm." (`HANDOFF.md` section 5). See b1 |
| Icons, preview, deviations, questions, spoken labels | Delivered. Spoken labels cover the dial handles, moon button, edit button and wakings steppers |

## 2. Comparison

### 2.1 Tokens

- **Colours.** DS values only, apart from the disabled "Saving" button (container `#E0DBD2`, label
  `#A49F98` in light; `#2F2C28` and `#69655E` in dark): about 10% and 38% of `onSurface`. DS says 12%
  (foundation b6). The sleep moons use `ic_sleep_quality_1` to `_5` paths from the foundation set,
  coloured from DS 3.5 (`sleep.fill`).
- **Type.** DS roles only: sizes 11, 12, 14, 16, 22, 24, 28, 32 and 44. Duration in `headlineSmall`
  as the brief asks. No letter spacing on app text.
- **Shape and spacing.** DS values (radii 4 on fields, 8, 12, 16, 20, 28, 32, `full`; spacing 2, 4, 6,
  8, 12, 16, 24, 32, 48, 112). The 2dp value is not a token. Also strokes of 1 and 28 (the dial's
  hairline and track) and 1.12, which are drawing values, not tokens.
- **Elevation.** Shadows only on the navigation pill and quick-log button.
- **Icon tints.** `onSurface`, `onSurfaceVariant`, `onPrimaryContainer`, `onPrimary` (the bed and
  wake icons sit on the `primary` handles), `onErrorContainer`. No exception to DS 8.5.
- **Touch targets.** All buttons 48 or more, except 32dp chips (a3) and the 40dp "Undo" (owner
  exception). The dial handles are 48dp.

### 2.2 Screens

| Part | Design | Reference | Class |
|---|---|---|---|
| Morning card | 2 x 1 bento; "Last night", duration in `headlineSmall`, "11:10 PM to 6:30 AM", tonal "Confirm" with `ic_check`, five moons beneath | Brief 3.1, SPEC B3 | b1, b2 |
| Confirmed card | Same head with an edit button; a 32dp moon, "Good · 4", "2 wakings" with `ic_waking` | Brief 3.1 | match |
| Empty card | Dashed shape and tonal "Log sleep" | Brief 3.1, UI-10 | match |
| Editor | The check-in's sheet, pinned "Save"; tonal "Delete" when editing | Brief 3.2 | match |
| Dial | 248dp, 24-hour ring, 12 AM at the top; 28dp track in `surfaceContainerHigh`, `primaryContainer` arc, two 48dp `primary` handles; centre shows the duration and "asleep" | Brief 3.2, Q2 | b3, c2 |
| Time fields | "Bed" and "Wake", always present under the dial | Brief part 4 (screen reader) | match |
| Quality | Five moons; selected has a 3dp `primary` ring; "4 · Good" beneath | DS 3.5, 11 | b2 |
| Extras | "Wakings" count, "Woke because of" chip per illness, "Before bed" chips Late meal, Screens, Caffeine | SPEC B3 | match |
| Time zone | One line under the times: "Bed time was in another time zone. The duration counts the real hours slept." | Brief Q3 | b5 |
| Nap | Short sheet: `ic_nap`, "Started" (default now), "How long" chips 20 min, 30 min, 45 min, 1 h, Other | Brief 3.3 | b8 |
| Delete | Undo snackbar "Night deleted" | UI-11, Q7 | b6 |
| Failed save | Banner "Couldn't save. Your changes are still here." and input kept | UI-12 | match |
| Copy | No guilt or loss wording | UI-14 | match |

## 3. The lists

### (a) Follow the design system, standards or brief

| # | Item |
|---|---|
| a1 | The disabled "Save" container is at about 10%. Build 12% and 38% (DS 11, foundation b6). |
| a2 | The dial's 248dp box holds the four clock labels and the centre text ("7h 20m", "asleep"). The box is a graphic and may keep its size, but the text in it must reflow at 200% font (UI-15, A11Y-05). The 200% editor frame is missing, so this is not shown. |
| a3 | Chips are drawn 32 high; the code gives each a 48dp touch area (DS 6, A11Y-01). |
| a4 | The dial labels "12 AM", "6 AM", "12 PM", "6 PM" and "asleep", the durations and all times come from the locale formatter and the app's strings objects (UI-03 as reworded by ADR 0012; it was "string resources"). The Arabic frames show Arabic times on the card only. |
| a5 | The dial and the moons do not mirror in right-to-left (DS 12). The "Wakings" steppers and chips do. |
| a6 | The dial has an adjustable role and state text for each handle ("Bed time, 11:10 PM", 5-minute steps), and the two time fields stay as the plain alternative (A11Y-03). Already in the hand-off; follow it. |
| a7 | Colours and strokes follow DS 3.5: unlit part `surface` with a 1.5dp `primary` outline. |

### (b) Needs the owner

| # | Item | Design | Recommendation |
|---|---|---|---|
| b1 | One tap on the morning card (Q1) | "Confirm" saves the times alone; quality is optional and set by a separate tap on a moon. SPEC B3 says "one tap confirms and sets quality" | Tapping a moon also confirms the night with that quality, so one tap can do both; "Confirm" stays for times without quality. Ask the designer to draw the moon tap as the primary path |
| b2 | Moon buttons are 48dp with a 36dp moon (deviation 1) | DS 11 says five 56dp buttons. The hand-off says they do not fit the card | Five 56dp buttons and four 4dp gaps are 296dp, the inner width of a 2 x 1 tile on a 360dp phone (328 less 32 padding). Use 56 in the editor (it fits there). Accept 48 on the card; add "compact moon button 48dp" to DS 11 |
| b3 | The dial (Q2): a 24-hour ring with two handles and plain time fields | New component with sizes in the hand-off | Accept, with the plain fields kept. Add the sizes to DS 6 and 11. Labels come from the formatter (a4); 12-hour and 24-hour locales both work on a 24-hour ring |
| b4 | When the card shows (Q6) | The morning form from the usual wake time until confirmed or the day ends; the confirmed form for the rest of that day | Accept. After the day ends unconfirmed, the card goes and the night is a neutral gap (H3) |
| b5 | Night across time zones (Q3) | Each time as the clock read where the person was, and one line of explanation | Accept the behaviour. The line is long for "1 to 3 words"; recommend "Time zone changed. Duration is real hours slept." |
| b6 | Deleting a night (Q7) | Undo by snackbar | Accept (UI-11); the Undo state lives in State |
| b7 | Regularity (Q8) | Not on the card; proposed for Insights in words such as "Bed time varied by about 40 minutes" | Accept; the words belong to brief 14. Keep the wording neutral |
| b8 | Nap (Q4) | Start time (default now) and length chips; "Other" is not drawn | Accept. Ask for the "Other" duration input frame |
| b9 | `ic_waking` is an eye | `ic_hide` (brief 12) is the same path plus a slash, so one glyph carries "wakings" and "hidden" | Keep `ic_hide`. Ask the designer for a distinct `ic_waking` (for example a bed with a raised head). Low priority; both have text labels |
| b10 | Card is 2 x 1 on phone (Q5) and stays 2 x 1 on wide windows (12, deviation 5) | As drawn | Accept |

### (c) New components and icons

| # | Item | Proposed owner |
|---|---|---|
| c1 | `ic_nap` (two Zs), `ic_waking` (eye), `ic_bedtime` (bed), `ic_wake_time` (sunrise). One path each, 24 x 24, `#000000`, two decimals, inside the central 20 x 20 by path points, XML equals SVG for all four. `ic_bedtime` ends with a 0.01dp dot (see 6) | One icon commit, as foundation c8; run `checkDrawables` (UI-04) |
| c2 | Sleep dial (248dp ring, 28dp track, arc, two 48dp handles, centre text, ticks); time fields; extras chips ("Woke because of", "Before bed"); nap sheet with duration chips; the Last night card in its three forms | The sleep commit (B3). The card is placed by the Today commit (12) |
| c3 | The sleep quality input of five moons, with `ic_sleep_quality_1` to `_5` | The sleep commit (foundation c5) |
| c4 | Dependencies, not copied: `ic_time` and `ic_caffeine` (brief 6 and starter set), the count input of brief 5 | Their own lanes |

## 4. Questions: the design's answers and new questions

| Brief Q | Design's answer | Class |
|---|---|---|
| Q1 one tap | "Confirm" saves times; quality optional | b1 |
| Q2 dial | 24-hour ring, two handles, plain fields | b3 |
| Q3 time zones | Local clocks and one line | b5 |
| Q4 nap | Start and length | b8 |
| Q5 card size | 2 x 1 | b10 |
| Q6 when the card shows | Morning until confirmed; confirmed for the rest of the day | b4 |
| Q7 delete | Undo | b6 |
| Q8 regularity | Insights, in plain words | b7 |

New questions:

- **n1.** Handle steps are 5 minutes. Is that the right grain for typical sleep, and can the plain
  fields take any minute?
- **n2.** May a night be edited after the day it belongs to (the 30-day backfill of B1)? Not stated.
- **n3.** Can two naps overlap a night? Not stated.

## 5. Invented beyond SPEC

Nothing contradicts SPEC. Beyond it:

- The "asleep" label in the dial.
- The time-zone sentence and the choice to count real hours.
- The nap's length chips (20 min, 30 min, 45 min, 1 h, Other).
- The "Before bed" group name (SPEC calls them tags).
- Regularity wording for Insights.

## 6. Not verified

- **No frame was rendered.** The hand-off says only the dial's arc was drawn once on its own.
  Clipping, overlap and order in the RTL and 200% frames are not confirmed.
- **The 200% frame is partly scaled.** In `sleepcard-morning-light-200` the duration goes from 24 to
  48sp, but the frame shows the card only, and the Today background stays at 100%. Ask for the editor
  at 200%.
- **Icons** were read by eye and by script (see c1); `checkDrawables` and Android Studio were not
  run. `ic_bedtime` and `ic_skip` draw a dot as a 0.01dp round-capped line, as `ic_tag` does;
  confirm the converter keeps it.
- **Arabic** is a machine draft.
- **Dark frames** have the same text as light; colours were checked by token scan only.
- No PNG or PDF export of the frames exists; those are still owed.

## 7. Owner decisions (2026-11-30)

The owner took every recommendation on 2026-11-30 ("go with your recommendations on the design
decisions"), including every "accept as proposed" item. Outcomes:

- 09-b1: a moon tap confirms the night with that quality; "Confirm" stays for times only. SPEC B3.
- 09-b2: 56dp moon buttons in the editor, the compact 48dp form on the card. DS 11.
- 09-b3: the 24-hour dial with two handles and the plain time fields. DS 11 (sleep dial, with its
  sizes).
- 09-b4: the card shows from the usual wake time until confirmed or the day ends; then a neutral
  gap.
- 09-b5: the time-zone behaviour, with the shorter line "Time zone changed. Duration is real hours
  slept."
- 09-b6: delete with Undo; the offer is State.
- 09-b7: regularity goes to Insights, in neutral words.
- 09-b8: a nap is a start and a length; the "Other" frame is asked for.
- 09-b9: `ic_hide` is kept; a distinct `ic_waking` is asked for (low priority).
- 09-b10: the card stays 2 x 1.

Still open: none of the (b) items. The section 4 questions n1 to n3 (5-minute handle steps, editing a
night after its day, naps overlapping a night) remain open.

Design follow-ups (`docs/designs/FOLLOW-UPS.md`): the moon tap as the primary path (F6), the
Duration "Other" input (F7), the editor at 200% and in right-to-left (F13), `ic_waking` redraw (I2),
exports (F14). Owner test DR1 covers the compact moons.
