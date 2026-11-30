# Illness & Diet Tracker: Feature Spec v1.2

Working title. Every feature has a short spec and a done-when check. Phases: **P1** MVP · **P2** v1.x · **P3** later.

- Status: v1.2, 2026-11-23. Supersedes `feature-spec.html` (v1).
- The spec and done-when text of every v1 feature is carried over unchanged. Phase tags in seven headings changed, and anything else added appears as a **v1.2 note** under the feature or in a section marked as new. [Changes from v1](#changes-from-v1) lists every edit.
- Rule applied in v1.2: when a P1 feature depends on a later one, the needed part of the later feature moves into P1, in part or in full.
- Companion files: `DESIGN_SYSTEM.md` (visual design, icons, navigation shell, adaptive layout) and `ARCHITECTURE_REFERENCES.md` (code architecture and reference repos).

## Locked decisions

- Local-only and offline-first. No accounts and no analytics SDKs; crash reporting is opt-in: the user chooses Crashlytics during onboarding on Android and iOS (off unless accepted, changeable in Settings), and otherwise can report a crash by previewing a redacted local log and opening a GitHub issue.
- Hierarchy is Person → Illness → Metrics. Every record carries a personId.
- Illnesses are data (metric sets), never hardcoded.
- Sleep is manual-first. Health Connect / HealthKit import is P2. A night belongs to its wake date; store instants plus a time zone.
- Statistics are computed in code. The local LLM only narrates and never does math. Red-flag rules run before the LLM.
- Every insight carries a confidence level and a minimum-data gate. Association is never presented as causation.
- Not medical advice and no diagnosis.
- Minimal text: labels of 1–3 words, one-line insights, icon + color + number first.
- Presentation is MVI, not MVVM: each screen has a Store with a Processor and a Reducer, as defined in `ARCHITECTURE_REFERENCES.md`. Each State is a data class with a `phase: ScreenPhase` field, a sealed interface (owner, 2026-11-28, C17): Loading (always the start), Empty, Error (with a non-null `ScreenError`; offline is one) and Content (with `isRefreshing`). (Changed from v1; revised 2026-11-24.)
- Built with Kotlin Multiplatform and Compose Multiplatform. Every feature targets every platform; Android, iOS and desktop are developed together (revised 2026-11-24). See [Platforms and form factors](#platforms-and-form-factors). (New.)
- Navigation uses Navigation 3: one Navigator, routes as classes, and navigation called from the Processor through a per-feature interface. (New.)
- Visual design follows Material 3 Expressive with a floating navigation bar, using the original palette and tokens, as specified in `DESIGN_SYSTEM.md`. (New.)
- Arabic is the first additional language, and every screen supports right-to-left. (New.)
- Scale metrics are 0 to 10. Sleep quality is a separate 1 to 5 scale. (New.)
- Icons and illustrations ship as vector drawables converted from SVG. No icon font and no built-in icon set. (New.)
- History is never truncated: any range or day since the first entry can be viewed (C4). (New.)

## Platforms and form factors

New. Every feature is intended for every platform. Android and iOS phones and desktop (Windows, macOS, Linux) are developed together (revised 2026-11-24); tablets and foldables follow through adaptive layouts. Compose Multiplatform and Navigation 3 both support desktop.

Platform specifics are decided feature by feature. Two things are fixed now, because they are expensive to retrofit:

- Every platform capability sits behind an interface in common code (notifications, biometric lock, haptics, camera, health import, widgets, file export), with an explicit "not available" result. A feature hides or degrades when its capability is missing; it never assumes a platform.
- Every screen is built on window size classes and Navigation 3 scenes from the start.

Capabilities to settle in that later pass:

| Feature | Capability | Open question |
|---|---|---|
| B5, B10 | Local notifications | Desktop behaviour |
| B8, E7 | Camera | File picker on desktop |
| B9, F4 | Widgets, tiles, lock-screen surfaces, App Intents | Desktop equivalent, if any |
| G1 | On-device model | Platform order; desktop support |
| H4 | Haptics | None on desktop |
| I1 | Biometric or device-credential lock | Desktop mechanism |
| I2 | Alternate name and icon | Per-platform support |
| J5 | Health Connect, HealthKit | No desktop source |

## Navigation and app shell

New. Visual and layout rules are in `DESIGN_SYSTEM.md` sections 9 and 10.

- Destinations: Today, Illnesses, Insights and Coach. Coach appears when G1 ships (P2); in P1 the bar has three destinations.
- Quick log is an action on a floating button, not a destination. It opens the check-in (B1).
- Settings and the person switcher (A1, C3) open from the Today top bar.
- On phones the bar is a floating pill; on wider windows it becomes a rail and list screens show a detail pane.
- In flare mode (B6) the shell may collapse as well; that is an option in `DESIGN_SYSTEM.md` section 9.2, not a requirement.

## Phase map

| Phase | Features |
|---|---|
| P1 | A1 People, A2 Illness profiles, A3 Onboarding, B1 Check-in, B2 Meals, B3 Sleep, B4 Context trackers (core), B5 Treatments, B6 Flare mode, B10 Smart reminders, C1 Today, C2 Illness detail, C3 Person switcher, C4 Date range and history, D1 Analytics, D2 (engine and top suspect), D3 (episodes and detection), D8 Personal baseline, D10 (insight rules), E1 (region input), E2 (create and stop), E7 (capture and grid), H3 Gap-friendly design, H4 Theming and haptics, I1 Privacy and lock, I3 What is stored, J3 Accessibility, J4 RTL and localization |
| P2 | B4 (cycle, weather), B7 Natural-language log, B8 Photo meals, B9 OS surfaces, C3 household overview, D2 (lists, products, test action), D3 (snapshot, compare), D4, D5, D7, D9, D10 (inbox, feedback), D11, E1 (heat overlay), E2 (categories, tags, exposures), E4, E5, E7 (regions, overlay, slider), F1, F2, F4, F5, F6, G1 Coach (first P2 milestone), G3, H1, H2, I2, I4, J1, J2, J5 |
| P3 | D6, E3, E6, F3, G2, G4, G5, I5 |

## A. Foundation

### A1 · People `P1`

- **Spec:** A person has a name, color and shape; no date of birth is needed. 'Me' is created silently at first launch. A top-bar avatar opens a switcher sheet and the last active person is remembered. Every screen, query, reminder, widget and Coach thread is scoped to the active person. A flag, 'me' or 'someone I care for', changes wording only. Deleting a person deletes all their data after a confirmation.
- **Done when:** no screen can show another person's data (covered by tests) and switching takes two taps or fewer.

### A2 · Illness profiles and metrics `P1`

- **Spec:** An illness has a name, accent hue, shape and ordered metrics. Metric types: scale 0–10, yes/no, count, duration, Bristol, body area, photo, note. Each metric has a 'required in check-in' flag and a direction (lower or higher is better) for charts. Templates (eczema, IBS, migraine, asthma, acne) ship as data files, plus a blank option. Editing a metric keeps history through soft versioning. Illnesses are archived, never hard-deleted.
- **Done when:** a custom illness is created in under a minute and old entries survive metric edits.
- **v1.2 note:** All eight metric types ship in P1. The body-area type uses the region input pulled forward from E1, and the photo type uses the capture pulled forward from E7.

### A3 · Onboarding `P1`

- **Spec:** Three screens: pick illnesses, confirm metrics, set a reminder time. Skippable with sensible defaults. No account and no personal questions. Coach setup is offered later from the Coach tab, never forced.
- **Done when:** a first check-in is logged within 90 seconds of install.
- **v1.2 note:** Coach is P2, so the Coach setup offer starts when G1 ships. Nothing in P1 onboarding depends on it.

## B. Logging

### B1 · Quick check-in `P1`

- **Spec:** The center button opens a sheet showing the person's illnesses as chips, then only that illness's required metrics. Values are prefilled from the last entry and 'Same as last time' repeats it. Time defaults to now, with a backfill picker (up to 30 days). Quick context chips (stress, new product, travel) and an optional note. Several illnesses can be logged in one sheet. Saving plays a haptic and a shape morph. Entries stay editable and deletable.
- **Done when:** the median log takes three taps or fewer, fully offline.
- **v1.2 note:** Scale metrics are entered as 0 to 10, with one colour per value and five shape bands; see `DESIGN_SYSTEM.md` sections 3.4 and 11. The 'new product' chip creates a product record in P1 (pulled forward from E2).

### B2 · Meal and drink log `P1`

- **Spec:** Recents, favorites and saved 'usual meals' come first. Ingredient tags are user-editable, with a starter set of about 40 generic tags (dairy, gluten, nuts, spicy, and so on). Portion is S/M/L only. Time defaults to now with backfill. Optional photo and an eating-out flag. Drinks (water, caffeine, alcohol) are counter chips. A meal can be logged for several people at once. No calorie counting and no bundled licensed food database.
- **Done when:** repeating a usual meal takes two taps and tag edits propagate to history.
- **v1.2 note:** The optional meal photo uses the same private photo storage as the photo metric (pulled forward from E7).

### B3 · Sleep tracking (manual) `P1`

- **Spec:** A morning card on Today shows 'Last night' prefilled from the person's typical schedule; one tap confirms and sets quality (1–5 shape), and a dial adjusts times. Optional extras: wakings count, a 'woke because of {illness}' chip, and tags (late meal, screens, caffeine). Naps are a separate lightweight entry. A night belongs to its wake date; store instants and a time zone. Derived metrics: duration, regularity (variation of sleep midpoint), wakings.
- **Done when:** the default case is one tap and crossing time zones does not distort trends.
- **v1.2 note:** Sleep quality has its own 1 to 5 moon scale, separate from severity; see `DESIGN_SYSTEM.md` section 3.5.

### B4 · Context trackers `P1` (cycle, weather `P2`)

- **Spec:** One shared mechanism: each tracker has a type and an input style (shape scale, counter chips, duration chips, toggle). Core set: stress, exercise, caffeine, alcohol, water. Cycle is opt-in and hidden until enabled; weather is filled automatically by E5. Trackers are enabled per person. All appear as overlays in Patterns and in the Coach context.
- **Done when:** a new tracker can be added by data and appears in check-in and overlays without new screens.
- **v1.2 note:** The weather tracker and the Coach context are already P2 in this feature and are not needed by any P1 screen.

### B5 · Treatments and meds `P1`

- **Spec:** A treatment has a name, kind (med, cream, supplement, therapy), schedule (times, weekdays or as-needed) and a dose note. The Next med card offers one-tap taken or skipped. Local reminders support snooze and skip-if-taken. As-needed use logs time and reason. Start and stop dates feed D7.
- **Done when:** reminders fire reliably after reboot and time-zone change.

### B6 · Flare mode `P1`

- **Spec:** Entered manually ('rough day') or suggested when severity passes a user threshold. The UI collapses to huge one-tap buttons and only essential metrics, with reduced animation, and notifications are paused except meds. It marks the start of a flare episode (D3). It exits by tap or automatically after N symptom-free days.
- **Done when:** a full flare check-in takes two taps or fewer.
- **v1.2 note:** Flare episodes are in P1 (pulled forward from D3), and the threshold comes from the personal baseline (D8, now P1), adjustable by the user.

### B7 · Natural-language quick log `P2`

- **Spec:** A text or dictation field ('itchy, bad night, pasta at 8') is parsed by the local LLM, with a rules-based fallback, into editable draft cards. Output is schema-constrained JSON; invalid output is repaired or rejected. Nothing saves without confirmation and the parser never invents values that are not in the text.
- **Done when:** at least 85% of a curated phrase set parses correctly and every result requires confirmation.

### B8 · Photo meal capture `P2`

- **Spec:** Snap first, tag later: a photo becomes a pending meal in a 'to tag' tray on Today. If the installed model supports images it may suggest tags, always editable and labeled 'suggested'. Photos stay in private app storage and location EXIF is stripped.
- **Done when:** capture takes two taps and uses no network.

### B9 · OS surfaces `P2`

- **Spec:** Home and lock-screen widgets (quick log, today ring), an Android quick-settings tile, notification action buttons that log severity directly, and iOS App Intents and Shortcuts. Widgets show only the active person's data and respect discreet mode (I2).
- **Done when:** a check-in can be logged without opening the app.

### B10 · Smart reminders `P1`

- **Spec:** Time-aware prompts: morning asks about sleep, evening about symptoms, and meals are prompted only near the person's usual meal times (learned from history, user-editable). Skip if already logged, quiet hours, at most three prompts a day, gentle tone, per person.
- **Done when:** no reminder fires for something already logged and quiet hours are always respected.

## C. Home and detail

### C1 · Today dashboard `P1`

- **Spec:** A bento grid for the active person: Today ring, Illness pulse per illness (today's value and 7-day sparkline), Diet snapshot, Sleep card, Next med, Suspect (only when confident) and a rule-based Insight one-liner. Cards can be hidden and reordered. Uses ScreenPhase (Loading, Content, Refreshing). Empty states are a shape and one action.
- **Done when:** every card answers one question and the screen renders from the local DB without a skeleton after first load.
- **v1.2 note:** The Suspect card is fed by the trigger engine pulled forward from D2. It shows the top suspect and its confidence, and opens the evidence behind it. The Test action arrives with D4 in P2. The Insight one-liner is fed by the insight rules pulled forward from D10. `ScreenPhase` is a field of the screen's State; its phases are the ones in Locked decisions (Loading, Empty, Error, and Content with a refreshing flag), which replace the v1 list in the spec line above.

### C2 · Illness detail `P1`

- **Spec:** Header with accent shape, current status and delta from baseline. Tabs: Timeline, Patterns, Treatments, Photos (only if the illness has a photo metric). Timeline merges entries, meals, sleep, meds and flares. Patterns has a heatmap calendar, weekday and time-of-day views. Range selector 7/30/90/all.
- **Done when:** any entry type is reachable and editable from the timeline.
- **v1.2 note:** Delta from baseline uses D8, now P1. The Photos tab uses the capture and grid pulled forward from E7. The range selector follows C4, including a custom range.

### C3 · Person switcher and household overview `P1` (overview `P2`)

- **Spec:** The switcher sheet lists people with a today-status dot. The P2 household overview is one compact screen showing each person's status at a glance. There is no cross-person analytics. Hidden people (I1) never show in the overview until unlocked.
- **Done when:** the overview opens in one tap from the switcher and respects hidden people.

### C4 · Date range and history `P1`

- **Spec:** Every range selector offers 7, 30, 90, All and Custom. Custom opens a date range picker that covers the first entry to today, and the chosen range is shown on the selector. A go-to-date action on Today and on the Timeline opens any past day and shows that day's entries, which stay editable. Long ranges aggregate so charts stay readable: by week beyond 90 days and by month beyond a year. Dates, month names, the first day of the week and digits follow the locale.
- **Done when:** any range from the first entry to today renders with gaps shown as gaps, and any past day can be opened from Today.
- **v1.2 note:** New in v1.2. It applies wherever a range is chosen: C2, D1, D9, D11, E1, F1. The aggregation thresholds are proposed. New entries can still only be backfilled 30 days (B1); whether older days can receive new entries is an open item.

## D. Insights

### D1 · Generic analytics `P1`

- **Spec:** Severity over time with overlay toggles (sleep, stress, a food tag, a treatment start). Flare frequency and duration, weekday and time-of-day patterns, and a data-completeness meter. Per illness or all, with a range selector. No AI.
- **Done when:** gaps render as gaps and every chart has a text summary for screen readers.
- **v1.2 note:** Flare frequency and duration use the episodes from D3, now P1. The range selector follows C4.

### D2 · Trigger finder `P2` (engine and top suspect `P1`)

- **Spec:** Lagged association between exposures (food tags, products, context) and later severity, over windows 0–6h, 6–24h and 24–72h, adjusted for the person's baseline. A minimum-exposure gate applies (for example at least N exposures and N non-exposures). Output is a Suspects list with confidence bars and a Safe list, each with a 'test this' action that starts D4.
- **Done when:** below the gate it shows progress (H1) instead of results and synthetic-data tests recover planted triggers.
- **v1.2 note:** Pulled forward to P1: the association engine for food tags and context trackers, with the three windows, baseline adjustment and the minimum-exposure gate, plus the top suspect and its evidence for Today (C1). The synthetic-data test in the done-when check applies to P1. Still P2: the Suspects and Safe lists, products as exposures, the 'test this' action (D4) and the progress display (H1); in P1 the card is simply absent below the gate.

### D3 · Flare episodes `P1` (snapshot, compare `P2`)

- **Spec:** Detected from severity above threshold for two or more consecutive entries, or marked manually. Stores start, end, peak, duration and a snapshot of the preceding 72 hours (sleep, stress, top foods). A list view supports comparing two episodes.
- **Done when:** manual edits to start and end override detection.
- **v1.2 note:** Pulled forward to P1: the episode record (start, end, peak, duration), detection, manual marking and manual override. Still P2: the 72-hour snapshot and the list view that compares two episodes.

### D4 · Experiments (N-of-1) `P2`

- **Spec:** A guided protocol: pick a food or product, avoid for a set number of days, then reintroduce. Daily prompts during the run. The result card says improved, no clear change or worse, with a confidence label. Can be paused or aborted. One experiment per illness at a time.
- **Done when:** 'no clear change' is a first-class result and aborting never loses logged data.

### D5 · Reintroduction ladder `P2`

- **Spec:** After an avoidance phase, an ordered ladder of foods with portion escalation (small, then normal, over about three days), a wait window and an outcome per step. Built on D4.
- **Done when:** each step records its outcome and the ladder can be reordered or skipped.

### D6 · Pre-flare signature `P3`

- **Spec:** Opt-in. From at least three flares, find common factors in the 48 hours before each. When the current pattern matches, show a 'watch day' hint, never a prediction.
- **Done when:** it stays silent below the data gate and the hint can be dismissed permanently.

### D7 · Treatment effect `P2`

- **Spec:** Before and after view around a treatment's start date (default window 14 days), showing mean change, variability and a short caveat. Supports stop dates.
- **Done when:** overlapping treatments are flagged as confounded.

### D8 · Personal baseline `P1`

- **Spec:** Rolling 28-day median per metric plus a user-defined 'good day'. Values are shown relative to baseline and the flare threshold derives from it.
- **Done when:** new users see absolute values until enough data exists.
- **v1.2 note:** Moved to P1 in full, because C2 and B6 depend on it.

### D9 · Period compare `P2`

- **Spec:** This week vs last, this month vs last, and a flare vs the previous flare, shown as delta chips on key metrics.
- **Done when:** periods with too little data say so instead of showing a delta.

### D10 · Insight inbox `P2` (insight rules `P1`)

- **Spec:** A queue of generated insights with a confidence label and date. Useful / not-useful feedback tunes which insight types appear. Deduplicated, with at most one new insight a day.
- **Done when:** a dismissed insight type is shown less often and never repeats the same finding twice.
- **v1.2 note:** Pulled forward to P1: the rule engine that produces insights with a confidence label, a minimum-data gate and deduplication, surfacing one on Today (C1). Still P2: the inbox queue and the useful / not-useful feedback.

### D11 · Cross-illness view `P2`

- **Spec:** Overlay two illnesses of the same person with severity lines and a flare-overlap percentage within a chosen range.
- **Done when:** it only offers illnesses with enough shared days of data.

## E. Illness-specific

### E1 · Body map `P2` (region input `P1`)

- **Spec:** A neutral front and back silhouette with about 30 predefined regions. Tap or brush regions and set severity per region. A heat overlay shows frequency over a chosen range. Stored as region IDs, so it works for rashes and pain alike; it backs the body-area metric type.
- **Done when:** a region can be logged in two taps and the overlay works for any range.
- **v1.2 note:** Pulled forward to P1: the silhouette, its regions, tap or brush selection and severity per region, because the body-area metric type (A2) needs them. Still P2: the heat overlay over a range.

### E2 · Products tracker `P2` (create and stop `P1`)

- **Spec:** Products (soap, detergent, skincare, cosmetics) with a category, ingredient tags and start and stop dates. A 'new product' chip in check-in creates one. Products count as exposures in D2.
- **Done when:** starting or stopping a product takes two taps and it appears in the trigger finder.
- **v1.2 note:** Pulled forward to P1: creating a product from the check-in chip (name and start date) and stopping it. Still P2: categories, ingredient tags and counting products as exposures in D2.

### E3 · Questionnaires `P3`

- **Spec:** Optional periodic instruments (such as POEM for eczema or IBS-SSS) as scheduled check-ins with score history. Ship an instrument only if its license allows it; otherwise offer generic custom scales.
- **Done when:** every shipped instrument has a verified license note and scores are computed exactly as published.

### E4 · Medication specifics `P2`

- **Spec:** Adherence percentage, refill tracking (quantity and reminder), a side-effect log, and optional weekly limits for as-needed meds (informational only, not a medical threshold).
- **Done when:** a refill reminder fires before supply runs out, based on logged use.

### E5 · Environment `P2`

- **Spec:** A daily temperature, humidity, air-quality and pollen snapshot from a free provider (for example Open-Meteo; check coverage and terms), using a manually chosen city so no location permission is needed. Cached daily, optional, and it feeds the weather tracker (B4).
- **Done when:** the app works fully with no city set and no network.

### E6 · Travel mode `P3`

- **Spec:** A toggle with a date range. Entries are time-zone aware and flagged as travel for analysis; eating-out defaults on.
- **Done when:** trips can be excluded from, or compared in, analytics.

### E7 · Skin photo journal `P2` (capture and grid `P1`)

- **Spec:** Photos per body region with a ghost overlay of the previous photo for consistent framing, and a before/after slider. Stored privately, kept out of the device gallery and out of backups unless chosen, with location EXIF stripped.
- **Done when:** comparing two dates takes two taps and no photo is visible outside the app.
- **v1.2 note:** Pulled forward to P1: capturing a photo for a photo metric, private storage outside the device gallery, stripping location EXIF, and a Photos tab that shows them by date. Still P2: organising by body region, the ghost overlay, the before/after slider and the backup choice.

## F. Care and doctor workflow

### F1 · Doctor report `P2`

- **Spec:** Choose person, illness and range (30, 90 or custom). The PDF has a summary, severity chart, flares, top suspects with confidence, meds and adherence, sleep, notes and a questions list. No generated text unless the user adds it (G3). Shared through the system share sheet; the person's name is optional.
- **Done when:** a report generates offline in a few seconds and every chart has a text fallback.

### F2 · Visit mode `P2`

- **Spec:** Appointments (date, clinician, reminder), an automatic pre-visit summary, a questions list, post-visit notes, and a one-tap way to turn medication changes into treatments (B5).
- **Done when:** a visit's notes and medication changes are saved in one flow.

### F3 · Test results log `P3`

- **Spec:** Entries with date, type, value or note, and a private attachment (image or PDF). No OCR in v1.
- **Done when:** results can be attached and viewed offline and are included in export.

### F4 · Emergency card `P2`

- **Spec:** Allergies, conditions, meds and contacts, all entered by the user, available offline and optionally reachable from the lock screen through a widget or notification (opt-in). It shows only what the user added.
- **Done when:** lock-screen access works only when the user enabled it.

### F5 · Routine checklist `P2`

- **Spec:** Daily or weekly care-plan items (for example moisturize twice) as checkboxes on Today, with adherence stats, per illness.
- **Done when:** missed items show as neutral gaps (H3) and adherence appears in the illness detail.

### F6 · Handoff summary `P2`

- **Spec:** A 'today so far' card for a caregiver (symptoms, meals, meds given, sleep) shared as text or image through the share sheet. Anything marked private is excluded.
- **Done when:** it is generated in two taps and never includes hidden or private items.

## G. Coach (local AI)

### G1 · Coach core `P2`

- **Spec:** Availability states: Unsupported, NotInstalled, Downloading(progress), Ready. A model manager with a default small Gemma-family model, RAM-based gating, Wi-Fi-only resumable download, storage check and delete. Chat is per person, with streaming and cancel. The model receives a compact context summary and tool calls (trend, meals before a flare, sleep summary) instead of raw logs. Red-flag rules run before the model and show a static 'seek care' card. Answers show 'data used' chips. Prompt chips replace the empty state. Threads are stored locally and can be cleared. Generation pauses under thermal pressure.
- **Done when:** it works fully offline, never mixes people's data (tested), and declines to diagnose.
- **v1.2 note:** Coach surfaces use the tertiary colour role only.

### G2 · Weekly check-in conversation `P3`

- **Spec:** A scheduled two-question chat. Answers become notes or context tags only after the user confirms.
- **Done when:** nothing is saved without confirmation and the prompt can be disabled.

### G3 · Explain chart and doctor summary `P2`

- **Spec:** An 'Explain' action on any chart sends that chart's computed stats to the model. 'Write summary' drafts text for the doctor report (F1), always editable and labeled as generated.
- **Done when:** explanations only cite numbers present in the supplied stats.

### G4 · Meal ideas `P3`

- **Spec:** Suggestions drawn from the Safe list and the person's preferences, labeled as suggestions, with no nutrition claims.
- **Done when:** no suggestion contains a food on the person's Suspects list.

### G5 · Knowledge base `P3`

- **Spec:** Bundled, reviewed notes per illness retrieved into the prompt and shown as source chips, versioned. Needs a content review process before shipping.
- **Done when:** every statement the model draws from it is traceable to a source chip.

## H. Engagement

### H1 · Data-unlock progression `P2`

- **Spec:** Insight features show what they need ('7 more days') as a progress ring, using the real thresholds from the insights engine. No streak penalties.
- **Done when:** the displayed requirement always matches the actual gate in code.

### H2 · Weekly recap `P2`

- **Spec:** Four or five swipeable story cards a week (best day, worst day, sleep, one suspect, one win), rule-based. An optional share image is redacted by default.
- **Done when:** weeks with too little data skip cards instead of showing weak ones.

### H3 · Gap-friendly design `P1`

- **Spec:** Missed days are neutral gaps. No guilt copy, no loss-framed streaks, and every analysis handles missing data explicitly.
- **Done when:** no screen or notification uses failure or loss wording about missed logging.

### H4 · Per-illness theming, shape morphs and haptics `P1`

- **Spec:** An accent per illness, a severity shape that morphs with the value, haptics for selection and save, and reduced-motion respected.
- **Done when:** every severity input uses the shape scale and reduced-motion mode removes all morphs.
- **v1.2 note:** Shapes, colours and motion are specified in `DESIGN_SYSTEM.md` sections 3.4, 5 and 7. Owner-added, 2026-11-25: Settings offers a theme choice of System, Light or Dark, default System, in P1. Owner-added, 2026-11-30: Settings also offers a motion choice of System, Reduced or Full, default System; System follows the device's reduce-motion setting, and Reduced or Full override it (flare mode still reduces motion).

## I. Privacy and data

### I1 · Privacy and app lock `P1`

- **Spec:** Biometric or device-credential lock with a timeout, local-only storage, an option to mask screenshots and the app switcher, and hidden people behind unlock.
- **Done when:** nothing leaves the device by default and hidden people never appear while locked.
- **v1.2 note:** Nothing leaves the device unless the user opts in: crash reporting (Crashlytics, or a GitHub issue the user submits), the E5 weather fetch and the G1 model download are the only network uses in this spec.

### I2 · Discreet mode `P2`

- **Spec:** Generic notification text, hidden previews, a masked app switcher, obscured widgets, and an alternate app name and icon where the platform supports it.
- **Done when:** no notification or widget reveals an illness, a person or a medication.

### I3 · What is stored `P1`

- **Spec:** A screen listing data categories with counts, export everything (JSON and CSV) and delete everything with confirmation.
- **Done when:** an export can be fully re-imported and deletion leaves no data on device.

### I4 · Encrypted backup `P2`

- **Spec:** A passphrase-encrypted file saved or shared through the system sheet, with a restore flow that checks the version, selectable people, and photos optional.
- **Done when:** restore on a fresh install reproduces all selected data and a wrong passphrase fails cleanly.

### I5 · End-to-end encrypted sync `P3`

- **Spec:** Not designed yet. Requirements: zero-knowledge, multi-device, multi-caregiver. Decide after v1 feedback.
- **Done when:** a design doc exists and has been reviewed before any build starts.

## J. Platform and polish

### J1 · Template packs `P2`

- **Spec:** Export and import illness definitions (metrics and tags) as a file or QR code. Versioned and validated, never executable, and containing no personal data.
- **Done when:** a pack made on one device imports identically on another.

### J2 · Adaptive layouts `P2`

- **Spec:** Window-size classes, bento reflow, list-detail on tablets and foldables, and a navigation rail.
- **Done when:** every P1 screen is usable at phone, foldable and tablet sizes.
- **v1.2 note:** Still P2 as a feature, with one P1 constraint: every P1 screen is built on window size classes and Navigation 3 scenes from the start, so J2 is a layout pass and not a rewrite. Layout rules are in `DESIGN_SYSTEM.md` sections 9.3 and 10.

### J3 · Accessibility `P1`

- **Spec:** Screen-reader labels and text summaries for charts, large-text support, AA contrast (check the severity ramp), non-color cues (shapes), 48dp touch targets and reduced motion.
- **Done when:** the check-in flow is completable with a screen reader and at the largest text size.
- **v1.2 note:** The palette was checked against these targets; see `DESIGN_SYSTEM.md` section 3.7. Pale severity shapes gain a stroke, and text on a severity fill is always large.

### J4 · Localization and RTL `P1`

- **Spec:** String resources, RTL layout with mirrored directional icons, and locale-aware dates and numbers. Minimal text eases translation. First extra language to be decided.
- **Done when:** every P1 screen renders correctly in RTL with no hardcoded strings.
- **v1.2 note:** The first additional language is Arabic. Typography, digits, mirroring and icon rules for right-to-left are in `DESIGN_SYSTEM.md` sections 4.2, 8 and 12.

### J5 · Health Connect and HealthKit import `P2`

- **Spec:** Opt-in, read-only sleep (sessions and stages) and steps, with per-source deduplication, manual edits winning, permission rationale screens and the store declarations handled. Mapped to one chosen person.
- **Done when:** imported sleep never overwrites a manual entry and revoking permission stops imports cleanly.

## Open items

From v1, still open:

- App icon. The name is Flaremap.
- Launch illness templates beyond the five listed.
- Whether Coach ships on iOS in v1 or Android first.
- Content ownership for templates and the knowledge base (G5).

Resolved in v1.2:

- First extra language: Arabic.

Added:

- Whether new entries can be added for days older than the 30-day backfill limit (B1, C4).
- Aggregation thresholds for long ranges (C4).
- Whether P1 has a fourth destination while Coach is absent.
- Design decisions listed in `DESIGN_SYSTEM.md` section 15: severity input, identity shapes, Arabic fonts and digits, chart direction in right-to-left.
- Platform specifics listed under Platforms and form factors.
- Technical choices listed in `ARCHITECTURE_REFERENCES.md`: the name of the GitHub report repository. (Key-value storage and the process-death strategy were decided on 2026-11-25.)
- Theme and font customization by users (their own fonts, design systems or themes): a future possibility, not built now.
- Privacy policy: it must state that on Android app data moves to a new phone through Android's device-to-device transfer and is never sent to a cloud backup (owner, 2026-11-28; C25 of the infrastructure plan).
- Online backup: needed, designed after P1 is finished. It revisits the "no accounts" decision.
- Privacy policy: it must say that on iOS the app's data is included in the user's iCloud and computer backups
  (owner, 2026-11-29: "Keep in backup"), while Android leaves it out of platform backup.

## Changes from v1

- Converted from HTML to Markdown. The spec and done-when text of all 59 v1 features is unchanged.
- Locked decisions: presentation changed from Google-style MVVM to MVI, with `ScreenPhase` kept as a State field. Seven decisions added.
- Dependencies pulled into P1: D8 in full; parts of D2, D3, D10, E1, E2 and E7. Their headings carry the new phase tags, and each has a note saying what moved and what stays.
- New feature: C4 Date range and history (P1).
- New sections: Platforms and form factors, Navigation and app shell.
- v1.2 notes added to 23 features: A2, A3, B1, B2, B3, B4, B6, C1, C2, D1, D2, D3, D8, D10, E1, E2, E7, G1, H4, I1, J2, J3, J4.
- J2 gained a P1 constraint (build on window size classes from the start) without changing its phase.
- Open items: first extra language resolved as Arabic; six added.
- 2026-11-30: motion setting (System, Reduced, Full) added to H4 as an owner note.
- 2026-11-25: theme setting (System, Light, Dark) added to H4 as an owner note; C1 note clarifies the phase list; one open item added (user theme and font customization).
