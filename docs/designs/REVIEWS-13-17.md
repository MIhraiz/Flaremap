# Design reviews 13 to 17: owner decisions in one place

- Date: 2026-11-30. Status: report only; nothing in the code or the design documents has changed.
- Areas: 13 illness detail, 14 analytics (Insights), 15 reminders, 16 settings, 17 toasts. Each has a full
  `REVIEW.md` in its own folder (`illness-detail/`, `analytics/`, `reminders/`, `settings/`, `toasts/`),
  with the designer's `HANDOFF.md` and the new icons (SVG masters, XML drawables, preview sheet).
- Area 18 (gap demo) was not reviewed. The pack holds `18-gap-demo/results/` with `HANDOFF.md`,
  `frames/gapdemo-phone-light.html` and `frames/gapdemo-phone-dark.html`, and a results zip. It may still be
  in progress.
- The frames already use Atkinson Hyperlegible Next, the 2dp grid and the 6dp step. The briefs the designer
  saw said Inter and 4dp. Those two differences are expected, not deviations.
- IDs are `<area>-bN`. Answer by ID. "Accept" means follow the design as drawn.

## Do these first

| ID | Why |
|---|---|
| 17-b1 | The coloured toast is not recorded anywhere in the repository and adds 18 untested colours that collide with teal, clay and the accents. Recommend the same card with existing roles |
| 16-b1 | The Motion setting (SPEC H4, owner 2026-11-30) is missing from the Settings design |
| 16-b2 | The crash-reporting screen contradicts ADR 0008 (local log on by default, previewed report, no SDK now) |
| 17-b2, 17-b3 | Swipe and "leaving the screen" can lose an undo offer, against UI-11 |

## Cross-area items (stated once)

- **X1. No image exports.** Every area delivered static HTML only. The briefs asked for PNG or PDF exports
  (same as foundation N8). No HTML contains a script, an event handler, an image or an external URL other
  than Google Fonts. Artboards found, 17 files: `detail-phone-light|dark`, `detail-wide-rtl-200-light`,
  `insights-phone-light|dark`, `insights-wide-rtl-200-light`, `reminders-phone-light|dark`,
  `reminders-wide-rtl-200-light`, `settings-phone-light|dark`, `settings-wide-rtl-200-light`,
  `toast-phone-light|dark`, `toast-spec-light|dark`, `toast-wide-rtl-200-light`. None was opened in a
  browser. The HTML was not copied into the repository.
- **X2. Sizes.** Areas 13 to 16 draw one larger window (1024 x 768, light). 1440 x 900 is missing; 720 x 1024
  needs no frame where DS 10 keeps one pane. Right-to-left and 200% frames are light only. Recommendation:
  accept, and prove each in the build with the UI-07 previews.
- **X3. Right-to-left and 200% frames are partial.** In 13 and 14 only the header and chips are Arabic and
  the chart body is English; in 13 and 14 the 200% frame scales only some elements. 15 and 16 are better (15
  fully Arabic). Recommendation: do not re-run for these; the build previews are the proof.
- **X4. Chart direction in Arabic (DS 15.5).** 13 draws time left to right, 14 draws it right to left;
  neither draws both for the same chart as the briefs asked. Recommendation: keep time left to right in
  charts (digits are always Western; both axis end labels shown), and close DS 15.5.
- **X5. Shared answers.** One answer closes both: overlays (13-b8 with 14-b5), which metric a chart shows
  (13-b7 with 14-b4), the minimum-data gate (13-b11 with 14-b6), the bar chart card (13 c1, reused by 14).
- **X6. Icons from other briefs.** The frames use `ic_time` (brief 6), `ic_tag` (brief 8), `ic_cream`
  (brief 10), `ic_crash_report` (brief 7) and `ic_flare_exit`, `ic_product`, `ic_repeat`, `ic_travel` (briefs
  6 and 11) with no master in these packs. They belong to those briefs and are not invented here.
- **X7. Where the frames disagree with an owner answer already given, DS wins and is not reopened:** the
  empty-state square is drawn in `outline` (DS 11: `outlineVariant`); disabled containers are 10% (DS 11:
  12%); tab labels are weight 600 (DS 4.1: `labelMedium`).
- **X8. Icon import list.** Import with their screens: `ic_baseline`, `ic_good_day` (13); `ic_chart`,
  `ic_completeness` (14); `ic_quiet_hours` (15); `ic_theme`, `ic_haptics`, `ic_privacy`, `ic_hidden`,
  `ic_mask`, `ic_storage`, `ic_biometric` (16). `ic_heatmap` comes with the Insights screen. Not
  recommended: `ic_timeline` (used by no frame) and `ic_notification` (an Android shell resource, 15-b3).
  All 15 SVG and XML pairs match, and meet DS 8.2 by script; `checkDrawables` has not been run.

## 13 Illness detail

| ID | Decision | Recommendation |
|---|---|---|
| 13-b1 | Tabs are text-only; the brief's `ic_timeline` and `ic_heatmap` are unused | Keep text-only; do not import `ic_timeline` |
| 13-b2 | New sizes: 112dp status shape, 40dp row shapes, 20dp delta icon, 40dp heatmap cell (foundation answer was 32dp) | Accept 112, 40 and the 40dp month cell; add to DS 6; delta icon 18 or 24dp |
| 13-b3 | Tab labels at weight 600 | Weight 500, as DS and the foundation answer say |
| 13-b4 | Good day: one value per illness, "at or under N" | Accept for the metric shown in the header |
| 13-b5 | Delta wording "+2 vs usual", no colour | Accept (real minus sign, bidi isolate) |
| 13-b6 | Treatments linked to illnesses (SPEC B5 silent) | Accept the link; decide the data model in the treatments plan |
| 13-b7 | Header and charts show the first required scale metric | Accept for P1 |
| 13-b8 | Overlays: the D1 four (B4 says every tracker) | Four in both places; fix B4 in SPEC |
| 13-b9 | Backfill: read and edit only after 30 days | Accept |
| 13-b10 | Aggregation: weekly beyond 90 days, monthly beyond a year | Accept both |
| 13-b11 | Patterns gate "about two weeks of entries" is invented | Owner sets it; suggest 14 days and 7 days with entries |
| 13-b12 | Photo viewer: a fixed dark ground in both themes | Accept; add a theme-independent token |
| 13-b13 | Gaps: no refreshing frame, no Treatments states, partial Arabic and 200% frames | Accept; build from the shared states and previews |

## 14 Analytics

| ID | Decision | Recommendation |
|---|---|---|
| 14-b1 | "All" = one chart per illness, stacked | Accept |
| 14-b2 | Expanded: a list of charts beside the chosen chart | Accept |
| 14-b3 | Line colour = the illness accent, name in the title | Accept |
| 14-b4 | Several scale metrics: first required one | Accept (same as 13-b7) |
| 14-b5 | Overlays: the D1 four | Same as 13-b8 |
| 14-b6 | Dotted guides at 5 and 10 plus the dashed baseline | Accept; add to DS 11 |
| 14-b7 | Axis labels keep their size at 200% | Reject; they scale (A11Y-05), show fewer ticks if needed |
| 14-b8 | Summary lines read like insights without a confidence level | Fixed templates, numbers only, shown above the data gate |
| 14-b9 | Flare track with `secondary` bands | Accept as a new component |
| 14-b10 | 18dp icons in card titles (DS allows 18dp only in chips) | Accept and add to DS 6, or use 24dp |
| 14-b11 | Time direction in Arabic (drawn right to left) | Keep left to right (X4) |

## 15 Reminders

| ID | Decision | Recommendation |
|---|---|---|
| 15-b1 | Lives in Settings, per person | Accept |
| 15-b2 | Permission asked when the first reminder is turned on | Accept; never at first launch |
| 15-b3 | Notification icons: design delivers `ic_notification` and relies on `ic_stat_flaremap` | Do not import `ic_notification`; the status-bar icon is an Android shell asset; import `ic_quiet_hours` for its row only |
| 15-b4 | Removing a meal time has no confirm or undo | Undo through the toast (UI-11) |
| 15-b5 | Meal-time list (Breakfast, Lunch, Dinner, "Add time", "edited") is invented | Accept the three-row form for P1 |
| 15-b6 | Row minimum height 72dp | Use the 64dp minimum (two lines fit in 60) |
| 15-b7 | Desktop: not available in P1 | Accept; keep desktop notifications open |
| 15-b8 | Notification text names no illness, person or medicine | Accept |
| 15-b9 | Onboarding's reminder sets Evening; Morning and Meals off | Accept |
| 15-b10 | Tapping a notification opens the matching flow | Accept |
| 15-b11 | RTL frame omits the meal-time list | Accept |

## 16 Settings

| ID | Decision | Recommendation |
|---|---|---|
| 16-b1 | Motion setting (System, Reduced, Full) not drawn | Ask the designer for one frame, or build a second radio group under Appearance |
| 16-b2 | "Send crash reports" switch contradicts ADR 0008 | Build ADR 0008: "Keep a local log" (default on), "Report a problem" with preview, the next-launch offer; no send switch until an SDK is approved |
| 16-b3 | Hidden people; lock off unhides everyone after a confirmation (not in SPEC, dialog not drawn) | Accept and draw the dialog |
| 16-b4 | Lock timeout: at once, 1, 5, 15 minutes; default 1 | Accept |
| 16-b5 | Desktop lock not available in P1 | Accept; keep open |
| 16-b6 | "Blocks screenshots" is not true on iOS or desktop | Per-platform wording; hide the row on desktop |
| 16-b7 | Where-data-lives lines per platform | Accept; true only after the C25 device check |
| 16-b8 | No import action in P1 (SPEC I3 says re-importable) | Accept; cover with a data test |
| 16-b9 | Haptics switch, default on, hidden on desktop | Accept |
| 16-b10 | About screen with licences | Accept |
| 16-b11 | Appearance as radio rows | Accept; reuse for Motion |
| 16-b12 | Lock screen shows the name, not the mark | Accept |
| 16-b13 | A monospace font for the redacted log | Do not bundle one; use the platform monospace |
| 16-b14 | Seven data categories | Accept |
| 16-b15 | After delete everything, return to first onboarding | Accept |

## 17 Toasts

| ID | Decision | Recommendation |
|---|---|---|
| 17-b1 | Coloured card (green, blue, yellow, red) replacing the `inverseSurface` snackbar; 18 new colours | Same card shape with existing roles: `primaryContainer` for confirmation, `secondaryContainer` for warning, `errorContainer` for error, neutral for the rest. Record the decision either way |
| 17-b2 | Swipe dismisses any toast, including an undo offer | Swipe for plain toasts only; undo and error by close button |
| 17-b3 | Leaving the screen ends the undo offer | End it only on Undo, dismissal, person switch or process end |
| 17-b4 | 4 s plain, 10 s with an action | Accept; honour the platform accessibility timeout; grow with text length |
| 17-b5 | Close button only on action or persistent toasts (phones) | Accept |
| 17-b6 | Queue rules: three waiting, two visible at most | Accept as a starting set |
| 17-b7 | Action in the message colour | Accept; check in CR2 that it reads as a button |
| 17-b8 | Warning and Error share `ic_warning` | Accept |
| 17-b9 | Polite live region for every kind | Accept |
| 17-b10 | Placement rules | Accept |
| 17-b11 | Position stays at the bottom | Keep |
| 17-b12 | Offline and Undo stay neutral | Accept |
