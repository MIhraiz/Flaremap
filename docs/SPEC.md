# Illness & Diet Tracker: Feature Spec v1.2

Working title. Every feature has a short spec and a done-when check. Phases: **P1** MVP · **P2** v1.x · **P3** later.

- Status: v1.2, 2026-11-23. Supersedes `feature-spec.html` (v1).
- The spec and done-when text of every v1 feature is carried over unchanged. Phase tags in seven headings changed, and anything else added appears as a **v1.2 note** under the feature or in a section marked as new. [Changes from v1](#changes-from-v1) lists every edit.
- Rule applied in v1.2: when a P1 feature depends on a later one, the needed part of the later feature moves into P1, in part or in full.
- Companion files: `DESIGN_SYSTEM.md` (visual design, icons, navigation shell, adaptive layout) and `ARCHITECTURE_REFERENCES.md` (code architecture and reference repos).

## Locked decisions

- Local-only and offline-first. No accounts and no analytics SDKs; crash reporting is opt-in: the user chooses Crashlytics during onboarding on Android and iOS (off unless accepted, changeable in Settings) [deferred until the owner approves a reporting SDK; until then ADR 0008 applies and neither onboarding nor Settings shows a send switch (owner, 2026-11-30; design review 16-b2, 07-b2)], and otherwise can report a crash by previewing a redacted local log and opening a GitHub issue.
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
| B5, B10 | Local notifications | Desktop behaviour. Not available on desktop in P1, shown with a neutral note; open after P1 (owner, 2026-11-30; design review 15-b7, 10-b5) |
| B8, E7 | Camera | File picker on desktop |
| B9, F4 | Widgets, tiles, lock-screen surfaces, App Intents | Desktop equivalent, if any |
| G1 | On-device model | Platform order; desktop support |
| H4 | Haptics | None on desktop |
| I1 | Biometric or device-credential lock | The OS unlock, in P1: Windows Hello or Touch ID where the device has it, otherwise the OS account password through the OS's own prompt, Linux included; the app holds no secret of its own (owner, 2026-12-13, S527; ADR 0013). This replaces "not available on desktop in P1" (owner, 2026-11-30; design review 16-b5) |
| I2 | Alternate name and icon | Per-platform support |
| J5 | Health Connect, HealthKit | No desktop source |

## Navigation and app shell

New. Visual and layout rules are in `DESIGN_SYSTEM.md` sections 9 and 10.

- Destinations: Today, Illnesses, Insights and Coach. Coach appears when G1 ships (P2); in P1 the bar has three destinations, and no fourth is added (owner, 2026-11-30; design review 03-b14).
- Quick log is an action on a floating button, not a destination. It opens the check-in (B1).
- Settings and the person switcher (A1, C3) open from the Today top bar.
- On phones the bar is a floating pill; on wider windows it becomes a rail and list screens show a detail pane.
- In flare mode (B6) the shell may collapse as well; that is an option in `DESIGN_SYSTEM.md` section 9.2, not a requirement. Decided: the flare screen replaces Today and shows no pill or FAB; "Exit flare mode" is the way out (owner, 2026-11-30; design review 11-b6, 12-b11).

## Phase map

| Phase | Features |
|---|---|
| P1 | A1 People, A2 Illness profiles, A3 Onboarding, B1 Check-in, B2 Meals, B3 Sleep, B4 Context trackers (core), B5 Treatments, B6 Flare mode, B10 Smart reminders, C1 Today, C2 Illness detail, C3 Person switcher, C4 Date range and history, D1 Analytics, D2 (engine and top suspect), D3 (episodes and detection), D8 Personal baseline, D10 (insight rules), E1 (region input), E2 (create and stop), E7 (capture and grid), H3 Gap-friendly design, H4 Theming and haptics, I1 Privacy and lock, I3 What is stored, J3 Accessibility, J4 RTL and localization |
| P2 | B4 (cycle, weather), B7 Natural-language log, B8 Photo meals, B9 OS surfaces, C3 household overview, D2 (lists, products, test action), D3 (snapshot, compare), D4, D5, D7, D9, D10 (inbox, feedback), D11, E1 (heat overlay), E2 (categories, tags, exposures), E4, E5, E7 (regions, overlay, slider), F1, F2, F4, F5, F6, G1 Coach (first P2 milestone), G3, H1, H2, I2, I4, J1, J2, J5 |
| P3 | D6, E3, E6, F3, G2, G4, G5, I5 |

## A. Foundation

### A1 · People `P1`

- **Spec:** A person has a name, color and shape; no date of birth is needed. The first person is created by onboarding, which asks for their name and whether it is the user or someone they care for; nobody is created silently (owner, 2026-12-05 and 2026-12-19). A top-bar avatar opens a switcher sheet and the last active person is remembered. Every screen, query, reminder, widget and Coach thread is scoped to the active person. A flag, 'me' or 'someone I care for', changes wording only. Deleting a person deletes all their data after a confirmation.
- **Done when:** no screen can show another person's data (covered by tests) and switching takes two taps or fewer.
- **Owner note, 2026-11-30 (design reviews):** A person's colour is one of the seven illness accents, and their shape follows the illness identity shapes (`DESIGN_SYSTEM.md` section 5.3) (owner, 2026-11-30; design review 07-b8). The last remaining person cannot be deleted; "Delete person" is disabled with a one-line reason (owner, 2026-11-30; design review 07-b9).

### A2 · Illness profiles and metrics `P1`

- **Spec:** An illness has a name, accent hue, shape and ordered metrics. Metric types: scale 0–10, yes/no, count, duration, Bristol, body area, photo, note. Each metric has a 'required in check-in' flag and a direction (lower or higher is better) for charts. Templates (eczema, IBS, migraine, asthma, acne) ship as data files, plus a blank option. Editing a metric keeps history through soft versioning. Illnesses are archived, never hard-deleted, with one exception: during onboarding, an illness that is unticked after its step was saved is removed (owner, 2026-12-19). It is removed only when no record names it (owner, 2026-12-19, S982) and only when this onboarding created it (an integrator's choice, for the owner to review, S926).
- **Done when:** a custom illness is created in under a minute and old entries survive metric edits.
- **v1.2 note:** All eight metric types ship in P1. The body-area type uses the region input pulled forward from E1, and the photo type uses the capture pulled forward from E7.
- **Owner note, 2026-11-30 (design reviews):** An illness's shape is picked from the identity shapes in `DESIGN_SYSTEM.md` section 5.3 (owner, 2026-11-30; design review 04-b1). Direction (lower or higher is better) applies to scale, count and duration metrics; for yes/no, Bristol, body area, photo and note it is stored as not applicable. A count metric has a unit, and body-area severity is always on (owner, 2026-11-30; design review 04-b5). The Bristol input shows its seven types in two rows, four and three, with targets of 48dp or more (owner, 2026-11-30; design review 04-b3).
- **Owner note, 2026-12-19:** The illness editor is a full screen on phones and Medium windows and is beside the Illnesses list from 840dp (S991), and the metric editor opens over it as a bottom sheet on phones and a 560dp dialog on larger windows, so two sheets never stack (S850). A new metric starts as a scale, "Lower is better", required (S853). Changing a stored metric's type or unit says that earlier entries keep the type or the unit they were logged with (S852). "Remove metric" asks first and takes the metric off the illness when the illness is saved; its entries stay, which the question says only for a metric that was saved (S851). Two metrics of one illness cannot have the same name (S856).
- **Owner note, 2026-12-20:** Going to Today, or opening another illness or "Add illness", with unsaved changes in the illness editor asks "Discard changes?" first, on top of whatever is open. "Keep editing" changes nothing, so a check-in or metric editor stays open too; "Discard" closes them and goes on (S992, S995). Insights and a quick log never ask and keep the changes (S992, S994). Until Illness detail is built, tapping an active illness shows the blank detail (S993).
- **Owner note, 2026-12-22:** A half-filled metric in the metric editor counts as unsaved changes too, also when the illness itself is unchanged: going to Today, or opening another illness or "Add illness", asks "Discard changes?" first (S994).
- **Owner note, 2026-12-19:** An illness is hard-deleted only by the delete flow or "Clear records" of I3, with its person, or by onboarding when it is unticked after its step was saved and no record names it (S926, S982); everywhere else it is archived. The delete flow and "Clear records" are decided, not built yet (S871).

### A3 · Onboarding `P1`

- **Spec:** Six screens: name and who it is, pick illnesses, confirm metrics, pick trackers, set the work or school days, and set a reminder time (owner, 2026-12-19). The metrics screen is skipped when no illness is picked, or only "Other", which has no metrics yet (S927, for the owner to review), and the step count follows. The name is required (S912, for the owner to review). The work-days screen has no "Skip" (S928, for the owner to review): its "Next" always works, no day chosen means every day is free, and it can be edited later in Settings. The other screens are skippable with sensible defaults. No account, and no personal questions beyond the name and "Me" or "Someone I care for". Coach setup is offered later from the Coach tab, never forced.
- **Done when:** a first check-in is logged within 90 seconds of install.
- **v1.2 note:** Coach is P2, so the Coach setup offer starts when G1 ships. Nothing in P1 onboarding depends on it.
- **Owner note, 2026-11-30 (design reviews):** Step 1 lists the templates and "Other"; "Next" with nothing picked leaves no illness, and the empty state's "Add illness" is then the way in (owner, 2026-11-30; design review 07-b1). After going back, too, "Next" makes the stored illnesses match the ticks: unticked ones are removed, and nothing ticked stores none. On this step only the "Skip" button leaves what is stored, and the step after it follows the stored illnesses (S927, S929, for the owner to review). Step 3 sets the evening reminder time (B10), 8:00 PM by default; the morning and meal prompts start off and are set in Settings. The notification permission is asked when "Start" is tapped with a reminder set, never earlier. Where notifications are not available (desktop in P1) step 3 does not say "your phone" (owner, 2026-11-30; design review 07-b4, 15-b2, 15-b9). Skipping step 3 sets no reminder: "sensible defaults" never include a reminder, because it needs a permission (owner, 2026-11-30; design review 07-b5). So "Skip" there also clears a time saved earlier (S929, for the owner to review).
- **Owner note, 2026-12-19:** The note above numbers the steps of the first design: its step 1 is now the illnesses step and its step 3 the reminder step. Each step is saved when it is finished, and an onboarding closed halfway continues where it stopped. "Other" asks for the illness's name and is saved at that step with its name only; at the end the illness editor opens on it, "Save" leads to Today, and the illness stays even if the editor is closed unsaved. "Next" is off while "Other" is picked without a name (S931, for the owner to review). If the app ends or its window is destroyed right after onboarding finishes, the next start goes to Today without opening the editor (S929, for the owner to review). The work-days step is the same for everyone, worded "work or school", and asks no age. Until notifications are built, the reminder step is shown on every platform without a note; the time is saved with the person, to be used once reminders work, and no permission is asked yet. Onboarding ends on Today, with the check-in sheet open once the check-in is built. See S900 to S931 in `docs/DECISIONS-TO-REVIEW.md`, where the rows marked "integrator's choice", among them that the name is required (S912), are still for the owner to review, and `docs/adr/0014-onboarding-and-app-start.md`.

## B. Logging

### B1 · Quick check-in `P1`

- **Spec:** The center button opens a sheet showing the person's illnesses as chips, then only that illness's required metrics. Values are prefilled from the last entry and 'Same as last time' repeats it. Time defaults to now, with a backfill picker (up to 30 days). Quick context chips (stress, new product, travel) and an optional note. Several illnesses can be logged in one sheet. Saving plays a haptic and a shape morph. Entries stay editable and deletable.
- **Done when:** the median log takes three taps or fewer, fully offline.
- **v1.2 note:** Scale metrics are entered as 0 to 10, with one colour per value and five shape bands; see `DESIGN_SYSTEM.md` sections 3.4 and 11. The 'new product' chip creates a product record in P1 (pulled forward from E2).
- **Owner note, 2026-11-30 (design reviews):** 'Same as last time' shows only once a value differs from the last entry, so it is never a dead button (owner, 2026-11-30; design review 06-b1). When the Stress tracker is on, the check-in shows its level scale and no Stress chip; when it is off, the Stress chip stays, as listed above; whether it then asks for a level is open (owner, 2026-11-30; design review 05-b7, 06-b2). "Required" metrics are shown, not compulsory: they may be left empty, which is a neutral gap, and "Save" is enabled unless no illness is selected (owner, 2026-11-30; design review 06-b8).
- **Owner note, 2026-12-19 (not built):** A check-in lets the user choose whether that day was a work day or a free day, for people whose work days change from week to week (S903). Whether the choice also changes that day's sleep label (B3) is open.

### B2 · Meal and drink log `P1`

- **Spec:** Recents, favorites and saved 'usual meals' come first. Ingredient tags are user-editable, with a starter set of about 40 generic tags (dairy, gluten, nuts, spicy, and so on). Portion is S/M/L only. Time defaults to now with backfill. Optional photo and an eating-out flag. Drinks (water, caffeine, alcohol) are counter chips. A meal can be logged for several people at once. No calorie counting and no bundled licensed food database.
- **Done when:** repeating a usual meal takes two taps and tag edits propagate to history.
- **v1.2 note:** The optional meal photo uses the same private photo storage as the photo metric (pulled forward from E7).
- **Owner note, 2026-11-30 (design reviews):** In P1 a meal is logged from Today's Diet card; a "Meal" choice on the quick-log button waits for the FAB menu decision (owner, 2026-11-30; design review 08-b1). Tapping a usual meal logs it at once, for the active person, with its name, tags and portion and the time now, and offers Undo until it is used or dismissed (owner, 2026-11-30; design review 08-b2). A meal logged for several people is saved as one record per person, each editable alone (owner, 2026-11-30; design review 08-b3). A drink logged with a meal and the Caffeine, Alcohol and Water trackers are one record, counted once (owner, 2026-11-30; design review 05-b6, 08-b11).

### B3 · Sleep tracking (manual) `P1`

- **Spec:** A morning card on Today shows 'Last night' prefilled from the person's typical schedule; one tap confirms and sets quality (1–5 shape), and a dial adjusts times. Optional extras: wakings count, a 'woke because of {illness}' chip, and tags (late meal, screens, caffeine). Naps are a separate lightweight entry. A night belongs to its wake date; store instants and a time zone. Derived metrics: duration, regularity (the Sleep Regularity Index, with the spread of the sleep midpoint in minutes beside it), wakings.
- **Done when:** the default case is one tap and crossing time zones does not distort trends.
- **v1.2 note:** Sleep quality has its own 1 to 5 moon scale, separate from severity; see `DESIGN_SYSTEM.md` section 3.5.
- **Owner note, 2026-11-30 (design reviews):** The one tap is a moon on the Last night card, which confirms the night with that quality; "Confirm" stays for times without a quality (owner, 2026-11-30; design review 09-b1).
- **Owner note, 2026-12-07 (sleep timing research):** Regularity is the Sleep Regularity Index, shown as the main number with the spread of the sleep midpoint, in minutes, beside it; the index is a rolling 14 days and shows only with at least 7 valid consecutive-day pairs, and it can also be computed for a chosen range. All logged sleep, naps included, counts toward the index; the timing numbers (mean midpoint, onset and wake, and the spread) use main sleep only, and the entry type the person picks decides what is main sleep, whatever the clock time. There is no target sleep window: the app shows measured clock times only, with no good or bad judgement. Social jetlag (mean free-day midpoint minus mean work-day midpoint) is in: onboarding lets the person set their work or school days (no day chosen means every day is free: owner, 2026-12-19), a setting edits them later, and each night stores its work or free label when it is recorded, so changing the setting never relabels past nights. Solar-time timing is not in v1 (P2, with the weather city, E5). See `docs/research/2026-12-07-sleep-timing.md` and plan section 12.

### B4 · Context trackers `P1` (cycle, weather `P2`)

- **Spec:** One shared mechanism: each tracker has a type and an input style (shape scale, counter chips, duration chips, toggle). Core set: stress, exercise, caffeine, alcohol, water. Cycle is opt-in and hidden until enabled; weather is filled automatically by E5. Trackers are enabled per person. All appear as overlays in Patterns and in the Coach context.
- **Done when:** a new tracker can be added by data and appears in check-in and overlays without new screens.
- **v1.2 note:** The weather tracker and the Coach context are already P2 in this feature and are not needed by any P1 screen.
- **Owner note, 2026-11-30 (design reviews):** In P1 the overlays in Patterns (C2) and Insights (D1) are D1's four: sleep, stress, a food tag and a treatment start. Exercise, caffeine, alcohol and water are not overlays in P1 (owner, 2026-11-30; design review 13-b8, 14-b5, 05-b8). Trackers are switched on per active person in Settings, and each switch saves at once (owner, 2026-11-30; design review 05-b5). Stress is a neutral 1 to 5 level scale, never the severity shapes or colours (owner, 2026-11-30; design review 05-b2).

### B5 · Treatments and meds `P1`

- **Spec:** A treatment has a name, kind (med, cream, supplement, therapy), schedule (times, weekdays or as-needed) and a dose note. The Next med card offers one-tap taken or skipped. Local reminders support snooze and skip-if-taken. As-needed use logs time and reason. Start and stop dates feed D7.
- **Done when:** reminders fire reliably after reboot and time-zone change.
- **Owner note, 2026-11-30 (design reviews):** The card is named "Next treatment", not "Next med", because it also covers creams, supplements and therapies (owner, 2026-11-30; design review 10-b6). Snooze arrives with notification action buttons (B9, P2); in P1 a reminder tap opens Today (or the flare screen, B6), and "skip if taken" stays in P1 as a rule with no screen (owner, 2026-11-30; design review 10-b1). A treatment may be linked to one or more illnesses and shows on each one's Treatments tab (C2); the link is optional, and an unlinked treatment belongs to the person only. D7 needs the link; the data model is set in the treatments plan (owner, 2026-11-30; design review 10-b4, 13-b6). Reminders are switched per treatment; the lock screen names no medicine (owner, 2026-11-30; design review 10-b5). Deleting a treatment asks first and removes its logged doses; a stop date keeps them (owner, 2026-11-30; design review 10-b2).

### B6 · Flare mode `P1`

- **Spec:** Entered manually ('rough day') or suggested when severity passes a user threshold. The UI collapses to huge one-tap buttons and only essential metrics, with reduced animation, and notifications are paused except meds. It marks the start of a flare episode (D3). It exits by tap or automatically after N symptom-free days.
- **Done when:** a full flare check-in takes two taps or fewer.
- **v1.2 note:** Flare episodes are in P1 (pulled forward from D3), and the threshold comes from the personal baseline (D8, now P1), adjustable by the user.
- **Owner note, 2026-11-30 (design reviews):** Flare mode is per illness: with several illnesses, the one that triggered it comes first (owner, 2026-11-30; design review 11-b2). It asks at most two questions, the two most essential required metrics, one tap each; a tap saves the band's lower value, the entry is marked as a band entry so analytics can treat it as a range, and an exact value can be set later (owner, 2026-11-30; design review 11-b1). Automatic exit is after N days in a row with every logged value under the threshold, not N symptom-free days; N is 3 by default and adjustable, and a day with no entry counts neither way (owner, 2026-11-30; design review 11-b3). The manual way in ('rough day') is a chip in the check-in sheet's context row and a "Flare mode" row in Settings (owner, 2026-11-30; design review 11-b4). The suggestion's "Not now" offers it again at most once a day (owner, 2026-11-30; design review 11-b10). The threshold is set per illness in the illness editor; Settings links there (owner, 2026-11-30; design review 11-b8). When a treatment dose is due, the flare screen shows one line with "Taken", and a reminder tap opens the flare screen (owner, 2026-11-30; design review 11-b5, 10-b7). "Not a flare" removes an episode with an Undo offer and stops detection marking those days again (D3) (owner, 2026-11-30; design review 11-b7).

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
- **Owner note, 2026-11-30 (design reviews):** Reminders live in Settings, per person (owner, 2026-11-30; design review 15-b1). The notification permission is asked when the first reminder is switched on (in onboarding, on "Start"), never at first launch (owner, 2026-11-30; design review 15-b2). Onboarding sets the evening prompt; morning and meals start off (owner, 2026-11-30; design review 15-b9, 07-b4). Notification text names no illness, person or medicine, and a tap opens the matching flow (sleep card, check-in, meal log) (owner, 2026-11-30; design review 15-b8, 15-b10). In P1 the usual meal times are three rows (Breakfast, Lunch, Dinner); removing one offers Undo (owner, 2026-11-30; design review 15-b5, 15-b4). Desktop: not available in P1 (owner, 2026-11-30; design review 15-b7).

## C. Home and detail

### C1 · Today dashboard `P1`

- **Spec:** A bento grid for the active person: Today ring, Illness pulse per illness (today's value and 7-day sparkline), Diet snapshot, Sleep card, Next med, Suspect (only when confident) and a rule-based Insight one-liner. Cards can be hidden and reordered. Uses ScreenPhase (Loading, Content, Refreshing). Empty states are a shape and one action.
- **Done when:** every card answers one question and the screen renders from the local DB without a skeleton after first load.
- **v1.2 note:** The Suspect card is fed by the trigger engine pulled forward from D2. It shows the top suspect and its confidence, and opens the evidence behind it. The Test action arrives with D4 in P2. The Insight one-liner is fed by the insight rules pulled forward from D10. `ScreenPhase` is a field of the screen's State; its phases are the ones in Locked decisions (Loading, Empty, Error, and Content with a refreshing flag), which replace the v1 list in the spec line above.
- **Owner note, 2026-11-30 (design reviews):** The 'Next med' card is the Next treatment card (B5) (owner, 2026-11-30; design review 10-b6). The Today ring counts the illnesses with an entry today out of the person's illnesses; treatment doses stay on the Next treatment card (owner, 2026-11-30; design review 12-b1). Any card can be hidden, the ring included, but at least one stays on; cards are hidden and reordered on an "Edit Today" screen reached by a long press on a card and from a Settings row (owner, 2026-11-30; design review 12-b3, 12-b4). While flare mode is on, the flare screen (B6) replaces Today (owner, 2026-11-30; design review 12-b11).

### C2 · Illness detail `P1`

- **Spec:** Header with accent shape, current status and delta from baseline. Tabs: Timeline, Patterns, Treatments, Photos (only if the illness has a photo metric). Timeline merges entries, meals, sleep, meds and flares. Patterns has a heatmap calendar, weekday and time-of-day views. Range selector 7/30/90/all.
- **Done when:** any entry type is reachable and editable from the timeline.
- **v1.2 note:** Delta from baseline uses D8, now P1. The Photos tab uses the capture and grid pulled forward from E7. The range selector follows C4, including a custom range.
- **Owner note, 2026-11-30 (design reviews):** The tabs are text only (owner, 2026-11-30; design review 13-b1). With several scale metrics, the header, heatmap and charts show the first required scale metric and name it; a metric switcher may come later (owner, 2026-11-30; design review 13-b7). The delta reads "+2 vs usual", signed, with no colour and no better or worse wording (owner, 2026-11-30; design review 13-b5). In P1 the good day (D8) is not set by the user: a day is good for an illness when its level is below that person's baseline for it (owner, 2026-12-10, Q14, replacing the "at or under N" value of design review 13-b4), and the illness editor says so in one read-only line, "A good day is below your usual." (owner, 2026-12-18). The Treatments tab lists the treatments linked to this illness (B5) (owner, 2026-11-30; design review 13-b6). The minimum-data gate for Patterns is not set yet (open item below).

### C3 · Person switcher and household overview `P1` (overview `P2`)

- **Spec:** The switcher sheet lists people with a today-status dot. The P2 household overview is one compact screen showing each person's status at a glance. There is no cross-person analytics. Hidden people (I1) never show in the overview until unlocked.
- **Done when:** the overview opens in one tap from the switcher and respects hidden people.
- **Owner note, 2026-11-30 (design reviews):** The today-status dot is labelled "Logged today" when the person has at least one entry dated today, otherwise "Not yet today"; no severity or flare is shown (owner, 2026-11-30; design review 03-b6). Hidden people leave no hint in the switcher; unlocking is reached from Settings (owner, 2026-11-30; design review 03-b13).

### C4 · Date range and history `P1`

- **Spec:** Every range selector offers 7, 30, 90, All and Custom. Custom opens a date range picker that covers the first entry to today, and the chosen range is shown on the selector. A go-to-date action on Today and on the Timeline opens any past day and shows that day's entries, which stay editable. Long ranges aggregate so charts stay readable: by week beyond 90 days and by month beyond a year. Month and weekday names follow the app language, the first day of the week and the 12 or 24 hour clock follow the device, and digits are Western (J4).
- **Done when:** any range from the first entry to today renders with gaps shown as gaps, and any past day can be opened from Today.
- **v1.2 note:** New in v1.2. It applies wherever a range is chosen: C2, D1, D9, D11, E1, F1. The aggregation thresholds are proposed. New entries can still only be backfilled 30 days (B1); whether older days can receive new entries is an open item.
- **Owner note, 2026-11-30 (design reviews):** Both points above are decided. The aggregation thresholds stand: by week beyond 90 days and by month beyond a year (owner, 2026-11-30; design review 13-b10). Days older than 30 days are read and edit only: "Add entry" shows on a past day within 30 days and is hidden beyond (owner, 2026-11-30; design review 03-b10, 13-b9).

## D. Insights

### D1 · Generic analytics `P1`

- **Spec:** Severity over time with overlay toggles (sleep, stress, a food tag, a treatment start). Flare frequency and duration, weekday and time-of-day patterns, and a data-completeness meter. Per illness or all, with a range selector. No AI.
- **Done when:** gaps render as gaps and every chart has a text summary for screen readers.
- **v1.2 note:** Flare frequency and duration use the episodes from D3, now P1. The range selector follows C4.
- **Owner note, 2026-11-30 (design reviews):** "All" shows one chart per illness, stacked, each line in its illness accent with the name in the title (owner, 2026-11-30; design review 14-b1, 14-b3). With several scale metrics a chart shows the first required one, as in C2 (owner, 2026-11-30; design review 14-b4). The overlays are the four above (B4) (owner, 2026-11-30; design review 14-b5). The visible summary sentence under a chart is removed: the owner replaced the fixed-template summary line with numbers only on 2026-12-07 (plan section 12). Each chart keeps its screen-reader text summary (A11Y-03), which reads out the chart's numbers with no cause words. Written summaries are planned only for a future local AI coach the user turns on. Findings with a confidence level stay with the insight rules (D10) (owner, 2026-11-30; design review 14-b8).

### D2 · Trigger finder `P2` (engine and top suspect `P1`)

- **Spec:** Lagged association between exposures (food tags, products, context) and later severity, over windows 0–6h, 6–24h and 24–72h, adjusted for the person's baseline. A minimum-exposure gate applies (for example at least N exposures and N non-exposures). Output is a Suspects list with confidence bars and a Safe list, each with a 'test this' action that starts D4.
- **Done when:** below the gate it shows progress (H1) instead of results and synthetic-data tests recover planted triggers.
- **v1.2 note:** Pulled forward to P1: the association engine for food tags and context trackers, with the three windows, baseline adjustment and the minimum-exposure gate, plus the top suspect and its evidence for Today (C1). The synthetic-data test in the done-when check applies to P1. Still P2: the Suspects and Safe lists, products as exposures, the 'test this' action (D4) and the progress display (H1); in P1 the card is simply absent below the gate.

### D3 · Flare episodes `P1` (snapshot, compare `P2`)

- **Spec:** Detected from any single entry with severity above the threshold, until a run of calm days ends it, or marked manually. Stores start, end, peak, duration and a snapshot of the preceding 72 hours (sleep, stress, top foods). A list view supports comparing two episodes.
- **Done when:** manual edits to start and end override detection.
- **Owner note, 2026-12-07 (plan section 12):** Detection no longer needs two or more consecutive entries: any single entry above the threshold starts a flare. A flare ends only after a run of calm days, not at one calmer entry; the number of calm days is a per-illness setting (default 3, range 1 to 14; owner, 2026-12-10, Q14, replacing the 2026-12-07 default of 5). A calm day is a day whose entries are all at or below the threshold, and days without entries are neutral. A band entry is compared by its midpoint (owner, 2026-12-07; plan section 12).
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
- **Owner note, 2026-12-10 and 2026-12-18:** The good day is computed, not user-defined: a day is good for an illness when its level is below the person's baseline for it (owner, 2026-12-10, Q14); with no baseline yet no day is good (S110). The illness editor shows it as one read-only line, "A good day is below your usual." (owner, 2026-12-18; S800). The flare threshold, which derives from the baseline, is set per illness from the illness editor (11-b8).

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
- **Owner note, 2026-11-30 (design review):** "About 30" is exactly 30 regions, 15 front and 15 back: each hand is part of its forearm and each foot part of its lower leg, because smaller regions fall under the 48dp target on a phone. The region ids are frozen before code, since they are stored; the silhouette drawing is a placeholder and may be refined later without changing ids (owner, 2026-11-30; design review 04-b2).
- **Owner note, 2026-12-07 (Q9):** The answer "add hands, feet, face" gives 39 region ids, superseding the 2026-11-30 note: 16 per side (head, neck, left and right shoulder, upper arm, forearm, hand, thigh, lower leg and foot), plus front `face`, `chest`, `abdomen` and `pelvis` and back `upper_back`, `lower_back` and `buttocks`. Hands and feet are regions of their own, and the forearm and lower leg stop at the wrist and ankle. The ids are logged as S48 in `docs/DECISIONS-TO-REVIEW.md`; the frames and the silhouette still show 30 and are redrawn from this note.

### E2 · Products tracker `P2` (create and stop `P1`)

- **Spec:** Products (soap, detergent, skincare, cosmetics) with a category, ingredient tags and start and stop dates. A 'new product' chip in check-in creates one. Products count as exposures in D2.
- **Done when:** starting or stopping a product takes two taps and it appears in the trigger finder.
- **v1.2 note:** Pulled forward to P1: creating a product from the check-in chip (name and start date) and stopping it. Still P2: categories, ingredient tags and counting products as exposures in D2.
- **Owner note, 2026-11-30 (design review):** In P1 a product starts today and is stopped from its own chip in the check-in with "Stop today"; an earlier stop date and a product list come with the P2 products feature (owner, 2026-11-30; design review 06-b4).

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
- **Owner note, 2026-11-30 (design review):** Settings has a Haptics switch, on by default and hidden on desktop (owner, 2026-11-30; design review 16-b9).
- **Owner note, 2026-12-02 (desktop density review):** Settings > Appearance has a Display size choice of Automatic, Compact or Default, default Automatic, as radio rows like Theme and Motion. Automatic picks the density from the input type (pointer or touch), decided once when the window opens; Compact and Default override it. It changes sizes only, never layout; a Large size is later (owner, 2026-12-02; desktop density review b1, b5; `DESIGN_SYSTEM.md` section 6.1).

## I. Privacy and data

### I1 · Privacy and app lock `P1`

- **Spec:** Biometric or device-credential lock with a timeout, local-only storage, an option to mask screenshots and the app switcher, and hidden people behind unlock.
- **Done when:** nothing leaves the device by default and hidden people never appear while locked.
- **v1.2 note:** Nothing leaves the device unless the user opts in: crash reporting (Crashlytics, or a GitHub issue the user submits), the E5 weather fetch and the G1 model download are the only network uses in this spec.
- **Owner note, 2026-11-30 (design reviews):** The lock timeout is At once, 1, 5 or 15 minutes, default 1 minute (owner, 2026-11-30; design review 16-b4). A hidden person is left out of the switcher and Today until the app is unlocked in that session, and turning the lock off unhides everyone after a confirmation (owner, 2026-11-30; design review 16-b3). Whether a hidden person's reminders still fire while locked is open. The masking option is worded per platform: Android "Hides Flaremap in the app switcher and blocks screenshots", iOS "Hides Flaremap in the app switcher", and on desktop the row is hidden (owner, 2026-11-30; design review 16-b6).
- **Owner note, 2026-12-13 and 2026-12-18 (ADR 0013):** The lock is on desktop in P1 and uses the OS unlock: Windows Hello or Touch ID where the device has it, otherwise the OS account password through the OS's own prompt, Linux included (polkit). The app holds no secret of its own (S527). Turning the lock on or off asks for the device unlock; turning it off asks after "Turn off lock" is pressed, and a failed or cancelled unlock leaves the lock on (S528). An unlock that fails without the person cancelling is treated as a cancel on all platforms (S783). On Linux the system prompt shows one fixed sentence, "Authentication is needed to unlock Flaremap" (S782), and the lock exists only in the installed package. On Windows with no account password and no Hello, the person finds out when turning the lock on (S784).

### I2 · Discreet mode `P2`

- **Spec:** Generic notification text, hidden previews, a masked app switcher, obscured widgets, and an alternate app name and icon where the platform supports it.
- **Done when:** no notification or widget reveals an illness, a person or a medication.

### I3 · What is stored `P1`

- **Spec:** A screen listing data categories with counts, export everything (JSON and CSV) and delete everything with confirmation.
- **Done when:** an export can be fully re-imported and deletion leaves no data on device.
- **Owner note, 2026-11-30 (design reviews):** P1 has no import screen; the re-import in the done-when check is proven by a data test of the export format (owner, 2026-11-30; design review 16-b8). The categories are People, Illnesses, Check-ins (tracker entries counted here), Meals, Sleep, Treatments and Photos (owner, 2026-11-30; design review 16-b14). After "Delete everything" the app returns to the first onboarding screen (owner, 2026-11-30; design review 16-b15).
- **Owner note, 2026-12-19:** The counts cover everyone on the device with no double counting (S877), and there is no Photos row until photos can be stored (S876). The export is one ZIP, saved to a folder the user chooses, with one JSON file with everything and one CSV per category; photo files join it once photos exist (S875, S898), and its "Export saved" toast has no "Open" (S878). While App lock is on, export asks for the device unlock first (S874).
- **Owner note, 2026-12-19, delete (decided, not built yet: it comes after onboarding, S871):** Delete is a flow with two steps in place of one dialog (S872). Step 1 has a checkbox per category, all ticked at first: people, illnesses, check-ins, meals, sleep, treatments, settings, logs (S873). People ticks all their records, and illnesses ticks check-ins (S888). Step 2 is a review with the counts, what else goes, and the final confirm. Check-ins takes all flare history with it (S889), meals the usual meals and, for everyone, the tag list back to the starter tags (S890); settings means app settings only (S891) and turns the app lock off and shows hidden people again (S892). While App lock is on it asks for the device unlock first (S874). When people are deleted the app returns to the first onboarding screen. A failed delete changes nothing and says so (S879). "Clear records" in the person editor opens the same steps for one person and keeps the person (S880). Integrator's choices, for the owner to review: what it offers (S881), and that it works for the last person too (S947).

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

- **Spec:** Every text comes from the app's own Kotlin strings classes, one object per language and module, never from a string resource or a literal (owner, 2026-12-07; ADR 0012), with RTL layout, mirrored directional icons, and locale-aware dates and numbers. Minimal text eases translation. First extra language to be decided.
- **Done when:** every P1 screen renders correctly in RTL with no hardcoded strings.
- **v1.2 note:** The first additional language is Arabic. Typography, digits, mirroring and icon rules for right-to-left are in `DESIGN_SYSTEM.md` sections 4.2, 8 and 12.
- **Owner note, 2026-12-07 and 2026-12-10 (ADR 0012):** The language is chosen in the app: System (default), English or Arabic, and a change applies at once with no restart. Month and weekday names come from the app's strings, the first day of the week and the 12 or 24 hour clock from the device, and digits are Western. Names taken from an illness template are copied in the language of that moment and stay as created; a starter food tag shows in the app language until someone renames it, and the typed name then stays. The choice is a row in Settings, in Appearance, under the theme, that opens a sheet listing "System default", "English" and "العربية", each language in its own script. "Flaremap" stays in Latin script in both languages. Preview samples, the debug crash screen and the demo data are in both languages too. Known gap, to solve later ("we should find a way later for the pickers"): when the app language differs from the device's, Material's own pickers may show the device language.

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
- 2026-11-30, from the design reviews (owner): no new entries for days older than 30 days (C4); the aggregation thresholds (C4); no fourth P1 destination; identity shapes and chart direction (`DESIGN_SYSTEM.md` section 15).

Added:

- Design decisions listed in `DESIGN_SYSTEM.md` section 15: severity input, identity shapes, Arabic fonts and digits, chart direction in right-to-left. Identity shapes and chart direction closed on 2026-11-30, the Arabic fonts and digits earlier.
- The minimum-data gate for Patterns (C2) and for "Not enough entries" in Insights (D1); the owner sets it (suggested: 14 days with at least 7 days with entries) (design review 13-b11, 14-b6).
- Platform specifics listed under Platforms and form factors.
- Technical choices listed in `ARCHITECTURE_REFERENCES.md`: the name of the GitHub report repository. (Key-value storage and the process-death strategy were decided on 2026-11-25.)
- Theme and font customization by users (their own fonts, design systems or themes): a future possibility, not built now.
- Privacy policy: it must state that on Android app data moves to a new phone through Android's device-to-device transfer and is never sent to a cloud backup (owner, 2026-11-28; C25 of the infrastructure plan).
- Online backup: needed, designed after P1 is finished. It revisits the "no accounts" decision.
- Developer settings screen: a dev settings screen in debug builds only, reached through a hidden entry (an easter egg)
  to be designed later; release builds must not include or reach it (infrastructure plan, section 0, item 16). Owner,
  2026-12-02: "Lets remove the gap demo now and go with 1 [the proof list becomes the start route]. But add to the
  project backlog a dev settings screen is required". This replaced the same day's earlier answer that the Store-gap
  demo would stay as that developer screen; the gap demo was deleted in C34 step 23.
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
- 2026-12-19: A2 gained the owner's answers for the metric editor (S850 to S856) as an owner note.
- 2026-12-20: A2 gained the illness editor beside the list and the question before its changes are dropped (S991 to S995) as an owner note.
- 2026-12-18: the good day in C2 and D8 follows the owner's Q14 answer (below the baseline, computed) and the illness editor's read-only line (S800), as owner notes; the C2 note's "at or under N" is replaced.
- 2026-12-18: I1 and its Platforms row say the lock is on desktop in P1 through the OS unlock (S527, S528, ADR 0013 with S780 to S784), as an owner note.
- 2026-12-02: Display size setting (Automatic, Compact, Default) added to H4 as an owner note, from the desktop density review.
- 2026-11-30: motion setting (System, Reduced, Full) added to H4 as an owner note.
- 2026-11-30: owner notes from the design reviews of steps 3 to 17 (`docs/designs/REVIEWS-03-07.md`, `REVIEWS-08-12.md`, `REVIEWS-13-17.md`) added to A1, A2, A3, B1, B2, B3, B4, B5, B6, B10, C1, C2, C3, C4, D1, E1, E2, H4, I1 and I3, to the crash-reporting locked decision, the Platforms table and the navigation section; three open items resolved and one added. Spec and done-when text is unchanged.
- 2026-11-25: theme setting (System, Light, Dark) added to H4 as an owner note; C1 note clarifies the phase list; one open item added (user theme and font customization).
