# P2 part A: logging and insights (draft build plan)

- Status: **draft**, 2026-12-05. Not approved. Nothing here is built until P1 exists and the owner answers
  section 9.
- Scope: B4 (cycle, weather), B7, B8, B9, C3 (household overview), D2 (lists, products, test action), D3 (snapshot,
  compare), D4, D5, D7, D9, D10 (inbox, feedback), D11, E1 (heat overlay), E2 (categories, tags, exposures), E4, E5,
  E7 (regions, overlay, slider). Source: `docs/SPEC.md` v1.2, Phase map.
- Out of scope: P1, P2 part B (F, G, H, I, J; `docs/plans/2026-12-05-p2b-care-coach-platform.md`) and P3. Where this
  plan needs one of them it says so in sections 1 and 2 and does not design it.
- Baseline: `docs/plans/2026-12-05-p1-features.md` (the "P1 plan"; itself proposed, not approved). It appeared while
  this draft was being written, so section 1 was checked against it; its own numbers are cited as "P1 decision 2",
  "P1 Q14", "P1 lane D". Every statement about P1 is still an assumption (**PA-n**): when the P1 plan changes or P1 is
  built, revise section 1 first. The rest cites the PA numbers.
- Read with: `docs/standards.md` (rule IDs cited), `docs/ARCHITECTURE_REFERENCES.md`, ADR 0001 to 0010 and
  `docs/plans/2026-11-25-infrastructure.md` (module graph in section 2, core contracts in section 4, commit style in
  section 14).
- Behaviour that `SPEC.md` does not settle is not decided here (PROC-01). Each such point is an owner question
  (**Q-n**, section 9) with the recommended option first. A commit that depends on an answer names it under "Needs".

## 1. Assumptions about P1

| ID | Assumed of P1 | P1 plan today | Used by |
|---|---|---|---|
| PA-1 | Feature pairs `today`, `people`, `onboarding`, `illnesses`, `illnessdetail`, `checkin`, `meals`, `sleep`, `treatments`, `flare`, `insights`, `reminders`, `settings`, `lock`; each registers its own routes and entries | Section 3, decision 5 | everything |
| PA-2 | Every table, DAO and repository is in `core:data`; public repositories take a `personId` and return `Outcome` or `Flow` (ARCH-03, KT-06, DATA-04). Features share data only through `core:*` (MOD-01) | Decision 1, section 4.2 | everything |
| PA-3 | The statistics are pure code in `core:analysis` (baseline, episode detection, association engine, insight rules, range aggregation), taking plain series and reached through repositories in `core:data` | Decision 2, P1 lane A | D2, D3, D4, D7, D9, D10, D11, E4 |
| PA-4 | Each gate is a named parameter of `core:analysis`; values are still open | X6, P1 Q14, P1 Q15 | D2, D4, D7, D9, D11 |
| PA-5 | The engine's exposures are food tags and context trackers. That the exposure is a sealed type a product can join is **not** stated | P1 lane A, step A3 | D2, E2, D4 |
| PA-6 | Trackers are a definition file in `core:data` plus `tracker_switch` and `tracker_entry` (a number per entry); no `trackers` feature; inputs are `core:designsystem` components keyed by input style; the switches are a Settings route | Section 3, 4.1, P1 lane D, step D4 | B4 |
| PA-7 | Only `insight_seen` (rule key, finding key, day) is stored; the insight line is computed on read. There is **no** stored insight with text, confidence and date | Section 4.1 | D10 (needs a new table) |
| PA-8 | `episode` has start day, end day, peak, source and edited flags; `episode_exclusion` holds "Not a flare". The `flare` feature owns `EpisodeRoute` | Section 3, 4.1 | D3, D9, D11 |
| PA-9 | `treatment_illness` links a treatment to illnesses; `dose` has scheduled instant, time, status (taken, skipped) and reason | Section 4.1 | D7, E4 |
| PA-10 | `product` has name, start day, stop day; it is created and stopped inside the `checkin` feature | Section 3, 4.1 | E2 |
| PA-11 | `photo` has a file name, time, and an optional metric-value or meal link; files are in private storage with location data removed; capture is a `core:platform` capability, a file chooser on desktop | Section 4.1, P1 lane P, step P4 | B8, E7 |
| PA-12 | Capture uses the system camera on Android and iOS (P1 Q20, recommended there). The system camera cannot draw a ghost overlay | P1 Q20, open | E7 (Q-33) |
| PA-13 | Notifications are a `core:platform` capability; the plan of prompts (skip if logged, quiet hours, three a day) is a pure function behind `ReminderRepository`; reminder kinds are five fixed keys | P1 lane P, step P3; P1 lane D, step D9; section 4.1 | B9, D4, E4 |
| PA-14 | Today's cards are keyed rows in `today_card`; a new card is a new key plus a composable inside the `today` feature. There is no card registry | Section 4.1 | B8, D4 |
| PA-15 | The check-in sheet belongs to the `checkin` feature, with the tracker context section inside it | Section 3 | B4, B7 |
| PA-16 | Charts, the heat-map calendar, the body-area input and the range selector are `core:designsystem` components with a text-summary slot | Section 3, P1 lane DS | D7, D9, D11, E1 |
| PA-17 | Insights has `InsightsRoute` and `ChartRoute(chartKey)`; the evidence screen is `EvidenceRoute` in `today` | Section 3 | D2, D9, D10, D11 |
| PA-18 | `DataInventory` owns counts, export and "Delete everything"; an export-then-import test must reproduce every table | P1 lane D, step D10; P1 Q21 | every schema change |
| PA-19 | The database is at version 10 after P1 and the data lane is its only writer | Section 4.3, section 5 | section 4 |
| PA-20 | Where the iOS database file lives is not stated. A widget extension can read only a shared container | Not in the P1 plan | B9 |
| PA-21 | The toast library exists, with Undo and Retry | Blocker X1, P1 Q2 (the owner's details are still pending) | all screens |
| PA-22 | `kotlinx-serialization-json` arrives with P1 for the export | P1 Q3 (2), awaiting approval | B7, E5 |
| PA-23 | Ids are text from `IdGenerator`; a timed record stores instant, zone id and local day | Decisions 6, 7 | every new table |
| PA-24 | Food tags are one list shared by all people | P1 Q10, open | E2 (Q-31), D4 |
| PA-25 | People are filtered for "hidden" in the people repository; the `people` feature owns the switcher | Decision 9, section 3 | C3, B9 |

## 2. What this plan needs from, and gives to, the other plans

| ID | Item | Other plan | Effect here |
|---|---|---|---|
| XD-1 | `core:llm` (`LocalModel`, `FakeLocalModel`) | Part B, G1 | B7 ships its rules-based parser first; the model path is a later commit against that contract |
| XD-2 | Whether the installed model takes images | Part B, G1, spike S1 | B8 tag suggestions wait (Q-14) |
| XD-3 | `core:network` | Part B creates it for G1; E5 is its second user | E5 does not create the module unless it comes first; one writer either way |
| XD-4 | Discreet mode "obscures widgets" | Part B, I2 | B9 widgets read one flag, off until I2 exists |
| XD-5 | Emergency card on the lock screen (`LockScreenSurface`) | Part B, F4, its Q15 | Shares B9's widget and notification hosts. The two capability interfaces should be agreed as one set before either is built |
| XD-6 | Progress ring below a gate | Part B, H1 | D2's lists show a plain not-enough line until H1 lands |
| XD-7 | Backup with photos optional | Part B, I4 | E7's backup choice (Q-2) |
| XD-8 | Doctor report needs the Suspects list and adherence | Part B, F1, its Q12 | D2-1 and E4-2 are the commits F1 waits for |
| XD-9 | Steps as a read-only tracker | Part B, J5, its Q24 | Same "read-only, auto-filled tracker" shape as weather (B4-1); build it once |
| XD-10 | "Explain" on every chart | Part B, G3 | Each chart screen added here gains `openExplain` on its navigation interface when G3 lands |
| XD-12 | Tracker values for the Coach context (SPEC B4) | Part B, G1 | Not built here. Cycle and weather are readable through `TrackerRepository`, which is all G1 needs |
| XD-11 | One schema queue and one P2 scaffold commit | Part B, section 3 | Section 4.4 |

## 3. Per feature: what it extends and what is new

"Extends" is work inside P1 modules, done through that module's single lane. "New" is modules this part owns. Every
new table follows part B's entity checklist: `person_id` with a cascading foreign key (DATA-04), text ids and the
three time columns (PA-23), migration with schema JSON and test in one commit by the data lane (DATA-03, PA-19), a
place in `DataInventory` (PA-18), and the hidden-people rule (PA-25). Table names are proposals.

| Feature | Extends from P1 | New modules | New data |
|---|---|---|---|
| **E2** Products | `product` (PA-10); the engine's exposures (PA-5): a product is an exposure on each day from start to stop; the check-in chip is unchanged | `feature:products` (`api`, `impl`): list, editor with category, tags and an earlier stop date (06-b4) | `product.category`; product tags and links (or the food tags, Q-31) |
| **D2** Lists, test action | `core:analysis` returns the full ranked result, not only the top one; `insights` gains the Suspects and Safe lists; rows open P1's evidence screen | None. "Test" is a member of `InsightsNavigation` that `:composeApp` maps to the experiment start route (NAV-02) | None |
| **D3** Snapshot, compare | `core:analysis` builds the 72-hour snapshot (sleep, stress, top foods); `flare` gains the snapshot on an episode, pick-two and a compare screen | None | None if computed on read (Q-23) |
| **D9, D11, D7** | `core:analysis` gains period deltas, overlap of two illnesses (shared days, flare-overlap percentage) and before/after around a treatment start or stop with a "confounded" flag; `insights` gains D9 and D11; `treatments` gains D7 (Q-29) | None | None |
| **D10** Inbox, feedback | The rules' selection step reads feedback; `insights` gains the inbox | None | `insight` (rule key, finding key, parameters for its text, confidence, day, state) and feedback; `insight_seen` is folded in by migration (PA-7) |
| **D4, D5** Experiments, ladder | `core:analysis` gains the result (improved, no clear change, worse, with confidence); a reminder kind (PA-13, Q-27); a Today card key (PA-14) | `feature:experiments` (`api`, `impl`); D5 lives in it | `experiment`, `experiment_day`, `ladder`, `ladder_step`. "One running experiment per illness" is a repository rule with its own failure kind (UI-16) |
| **E4** Medication specifics | `core:analysis` gains adherence (PA-9); `treatments` gains refill, side effects, weekly limit; `illnessdetail`'s Treatments tab shows adherence; a refill reminder kind | None | Refill and limit columns on `treatment`; `side_effect` |
| **E1** Heat overlay | A count-per-region query; the body-area component gains a read-only overlay mode (PA-16); `illnessdetail` shows it (Q-30) | None | None |
| **E7** Regions, ghost, slider | `photo` gains an optional region id; `illnessdetail` groups by region and compares two dates; the capture capability gains "previous photo as ghost" (PA-12, Q-33) | None | `photo.region_id`; a backup-choice setting (Q-2) |
| **E5** Environment | `core:network` (XD-3): responses validated at the boundary (ARCH-04), each call a sealed result (ARCH-03), no bodies logged (SEC-01); a "Weather" section in `settings` for the city and opt-in | None (a section in `settings`, as part B does for I2) | `environment_snapshot` (day, temperature, humidity, air quality, pollen, fetched at); the city (Q-18) |
| **B4** weather, cycle | Tracker definitions gain weather (read-only, auto-filled; same shape as XD-9) and cycle (opt-in, hidden until enabled) (PA-6); overlays gain their series (Q-16) | None | Definition rows; `tracker_entry` holds cycle values if Q-15(a) |
| **B8** Photo meals | `meal` gains a pending state; `meals` opens a pending meal for tagging; `today` gains the "to tag" tray card (PA-14) | None | `meal.pending` |
| **B7** Text log | Saves through the existing repositories; the entry point is Q-9 | `core:textlog`: the draft schema (sealed, `@Serializable`), the validator ("never invents values": every value must trace to the text), the rules-based parser, and `TextLogParser` with two implementations (rules now, `core:llm` later). `feature:quicklog` (`api`, `impl`): field, draft cards, confirm | None |
| **C3** Overview | The people repository gains "today status per visible person", filtered in the repository so no screen can leak a hidden person; the switcher gains one action | None: a `HouseholdRoute` in the `people` feature | None |
| **B9** OS surfaces | `core:platform` gains `HomeWidgets`, `QuickTile` and notification actions, each with "not available" (ARCH-02; agree with XD-5); `core:data` gains a read model "surface snapshot for the active person" and one write entry "log a check-in from outside the UI" on the application scope (MVI-11) | Platform code only (KMP-02): Android receivers, tile service and widgets; iOS widget extension and App Intents as Swift targets, which cannot be compiled on this machine; desktop per Q-6 | Settings keys |

## 4. Build order, lanes and single-writer files

### 4.1 Gates before any code

1. P1 is built and section 1 is revised against it.
2. The owner has answered the questions a feature's commits name.
3. The feature's design is approved and exported to `docs/designs/` (UI-13, PROC-07). Section 6.
4. Dependencies are approved by name and version (PROC-04). Section 8.
5. The feature's spike (section 7) has a recorded result.

### 4.2 Order

| Wave | Features | Why here |
|---|---|---|
| 1 | E2, then D2 lists; D3 snapshot and compare; D10 inbox; C3 overview; E1 heat overlay | Data, statistics and screens only: no new capability, network or dependency |
| 2 | D9, D11, D7; D4, then D5; E4 | Build on wave 1's `core:analysis` changes and on E2 (experiments target products) |
| 3 | E5, then B4 weather; B4 cycle; E7; B8 | First network use here; camera work; each has a spike or a dependency |
| 4 | B7 (rules parser, then the model path after G1); B9 (Android, then iOS when a Mac is available) | Highest risk; depend on part B (XD-1, XD-4, XD-5) |

Part B's F1 waits for D2-1 and E4-2 (XD-8); pulling E4-2 into wave 1 is possible, because it needs only P1 data.
Whether wave 1 starts while G1 is being built is Q-1.

### 4.3 Lanes

The P1 plan's lanes continue (its section 5): one lane per shared core area and one per feature module. Part A adds
three feature lanes. Parallel lanes use worktrees as PROC-06 describes, only with the owner's agreement (Q-3; P1
Q29 asks the same for P1).

| Lane | Part A work, in order |
|---|---|
| Data (`core:data`, schema, `DataInventory`, `SettingKey`) | E2-1, D10-1, D4-1, D4-4, E4-1, E1-1, E7-1, B8-1, E5-2, E5-3, B4-1, B4-2, C3-1, B9-1 |
| Analysis (`core:analysis`) | E2-2, D2-1, D3-1, D10-2, D9-1, D11-1, D7-1, D4-2, E4-2 |
| Platform (`core:platform`, `:composeApp` platform source sets, shells) | E7-3, B9-2 to B9-6 |
| Components (`core:designsystem`) | Delta chip, body overlay mode and legend, before/after slider wrapper, draft card, any new tracker input |
| `insights` | D2-2, D2-3, D10-3, D9-2, D11-2 |
| `flare` | D3-2, D3-3 |
| `treatments`, then `illnessdetail` | D7-2, E4-3, E4-4; E1-3, E7-2 |
| `today` | B8-3, D4-5 |
| `meals`, `checkin`, `settings`, `people`, `reminders` | B8-2, B8-4; B4-2's input in the check-in, B7's entry action; E5-4, E7-4, B4-2's switch; C3-2; the Settings rows for the new reminder kinds |
| New: `products`, `experiments`, `quicklog` (with `core:textlog`) | E2-3; D4-3, D5-1; B7-1 to B7-5 |

What can run side by side without sharing a file: the three new lanes with each other and with any P1 feature lane;
`flare` with `insights` with `treatments`. What cannot: anything in the Data or Analysis lane with itself. Those two
lanes carry 23 of this part's commits, so they set the pace; their contracts and fakes land first so feature lanes
can build against fakes, as P1 does.

### 4.4 Files with one writer at a time

The P1 plan's section 5 table applies unchanged (the integrator lands shared-file changes on `main`; lanes rebase).
Part A's load on it:

| File or area | Part A users | Rule |
|---|---|---|
| The database: `AppDatabase.kt`, `core/data/schemas/**`, entities, DAOs, migrations (DATA-03) | E2, D10, D4 and D5, E4, E7, B8, E5; D3 only if Q-23 says stored | **One queue with part B (XD-11).** Proposed order for part A: E2, D10, D4 with D5, E4, E7, B8, E5. A feature lane never picks a version number |
| `DataInventory` (PA-18) | every new table | Same commit as the table; the export-then-import test fails if a table is missing |
| `SettingKey.kt` | E5 (city, opt-in), E7 (backup choice), B9 | Data lane |
| `core:analysis` public API and gate parameters | nine commits here; H1, H2, F1 and G1 in part B | Analysis lane; additive only |
| `settings.gradle.kts`, the `@KoinApplication` list, the route registry | `core:textlog`, `feature:products`, `feature:experiments`, `feature:quicklog` | Created in the single P2 scaffold commit part B proposes; no later edits |
| `gradle/libs.versions.toml`, `build-logic/**` | Section 8 | Integrator, after approval (PROC-04) |
| `core:platform`, capability fakes | B9, E7 | Platform lane; one file and commit per interface |
| `core:network` | E5 | Whoever creates it for G1 (XD-3) |
| The `today` feature | B8 tray, D4 card; also part B's F5, F6, H2, H1 | Its lane; this is the tightest queue across both P2 plans |
| The `checkin` feature | B4 cycle, B7 entry point | Its lane |
| The `settings` feature | E5, E7 backup row, B4 cycle switch; also part B's Coach, I2, I4, J5 | Its lane |
| The `insights` feature | D2, D9, D10, D11; also part B's H1, G3 | Its lane |
| Reminder kinds and the prompt plan | D4, E4, B9 | Data lane for the plan, platform lane for delivery; order D4, E4, B9 |
| `core:designsystem`, `AppIcons` | Section 6's shared components, `ic_snooze` (FOLLOW-UPS) | Components lane |
| Android manifest, Xcode project, entitlements | B9, E5 (internet permission), E7 (camera, if Q-33) | Platform lane |
| `:architecture-tests` allowlists, `docs/standards.md`, `docs/UNVERIFIED.md`, `docs/SPEC.md`, `docs/adr/**` | all | Integrator |

## 5. Commit sequences

Style of the infrastructure plan, section 14, and the P1 plan, section 7. Every commit: tests first (the named
tests exist, fail without the change and pass with it); one logical change; Conventional Commits; the narrowest
task that covers it (PROC-05), plus `:desktopApp:compileKotlin`, `ktlintCheck` on touched modules and
`:architecture-tests:test`. A screen commit follows the P1 plan's six steps (contract, Reducer, Processor,
navigation, screen, close). Standing definition of done, not repeated in the tables:

- Reducer table test and Processor test (MVI-06, MVI-07); intent policies declared (MVI-12).
- Each failure the user can see has its own State and message (UI-16, MVI-02); saves run on the application scope
  (MVI-11); destructive actions confirm or offer Undo (UI-11).
- Previews: light, dark, 200% font and right-to-left (UI-07), and Compact density once the density profile exists
  (P1 blocker X9, `DESIGN_SYSTEM.md` section 6.1); design matched and
  deviations listed (UI-13); components wrap Material 3 (UI-17).
- A test with each capability fake returning "not available" (ARCH-02).
- A test that another person's or a hidden person's rows never appear (DATA-04).
- iOS behaviour is not claimed; it goes to the integrator for `docs/UNVERIFIED.md` (PROC-05).

Roles: SE = senior engineer, E = engineer. Lanes as in 4.3.

### E2 Products

| # | Commit | Done when | Lane, role | Needs |
|---|---|---|---|---|
| E2-1 | `feat(data): add product category and tags` | Migration test; `DataInventory` covers the new tables | Data, E | Q-31 |
| E2-2 | `feat(analysis): count products as exposures` | A planted product trigger is recovered from synthetic data; below the gate the result is "not enough" | Analysis, SE | PA-5 |
| E2-3 | `feat(products): add the product list and editor` | Start or stop in two taps (SPEC done-when), as a Processor test; an earlier stop date is validated | products, SE | design |
| E2-4 | `feat(app): open products from its entry points` | `AppProductsNavigation` test | products, E | Q-31 |

### D2 Lists and test action

| # | Commit | Done when | Lane, role | Needs |
|---|---|---|---|---|
| D2-1 | `feat(analysis): rank suspects and build the safe list` | Ordering, confidence, gate and the Safe rule in table tests | Analysis, SE | Q-25, P1 Q15 |
| D2-2 | `feat(insights): add the suspects and safe lists` | Below the gate the screen shows the not-enough state, never an empty list (SPEC done-when) | insights, E | design, XD-6 |
| D2-3 | `feat(insights): start an experiment from a suspect` | The Processor test asserts the navigation fake; the action is absent while an experiment runs for that illness | insights, E | D4-3 |

### D3 Snapshot and compare

| # | Commit | Done when | Lane, role | Needs |
|---|---|---|---|---|
| D3-1 | `feat(analysis): build an episode's 72-hour snapshot` | Missing sleep or stress is a gap, not a zero (H3); local days respected (KT-07) | Analysis, SE | Q-23 |
| D3-2 | `feat(flare): show the snapshot on an episode` | Editing start or end changes it (SPEC done-when: manual edits override) | flare, E | design |
| D3-3 | `feat(flare): compare two episodes` | Pick-two rules tested; an episode with too little data says so | flare, E | design, Q-24 |

### D10 Inbox and feedback

| # | Commit | Done when | Lane, role | Needs |
|---|---|---|---|---|
| D10-1 | `feat(data): store insights and their feedback` | Migration test moves `insight_seen` rows without losing deduplication | Data, SE | PA-7 |
| D10-2 | `feat(analysis): weight insight types by feedback` | A dismissed type appears less often; the same finding never repeats; one new a day with an injected clock (SPEC done-when) | Analysis, SE | Q-26 |
| D10-3 | `feat(insights): add the inbox` | Feedback is a State change; removal offers Undo | insights, E | design |

### D9, D11, D7

| # | Commit | Done when | Lane, role | Needs |
|---|---|---|---|---|
| D9-1 | `feat(analysis): compute period deltas` | Too little data returns "not enough", never a delta (SPEC done-when); week start from the locale | Analysis, SE | Q-24, Q-28 |
| D9-2 | `feat(insights): show period compare` | Chips show sign and number, no colour-only meaning (A11Y-04), no better or worse wording (13-b5) | insights, E | design, Q-38 |
| D11-1 | `feat(analysis): compute the overlap of two illnesses` | Only pairs above the shared-days gate are offered (SPEC done-when) | Analysis, SE | Q-28 |
| D11-2 | `feat(insights): add the cross-illness view` | Text summary present (A11Y-03); range follows C4 | insights, E | design |
| D7-1 | `feat(analysis): compute treatment effect` | Overlapping treatments are flagged as confounded (SPEC done-when); stop dates supported | Analysis, SE | Q-28 |
| D7-2 | `feat(treatments): show treatment effect` | The caveat line is always shown; an unlinked treatment shows the state Q-29 decides | treatments, E | design, Q-29 |

### D4 and D5

| # | Commit | Done when | Lane, role | Needs |
|---|---|---|---|---|
| D4-1 | `feat(data): add experiments and ladders` | Migration test; a second running experiment for one illness is refused with its own failure kind | Data, SE | Q-27 |
| D4-2 | `feat(analysis): compute an experiment result` | "No clear change" is a tested result (SPEC done-when); paused days are left out | Analysis, SE | Q-27, Q-28 |
| D4-3 | `feat(experiments): add setup, run and result` | Abort keeps every logged entry (SPEC done-when), tested at the repository | experiments, SE | design |
| D4-4 | `feat(data): add the experiment prompt to the reminder plan` | Obeys quiet hours and the daily cap as Q-27 decides, as a pure-function test | Data, E | Q-27 |
| D4-5 | `feat(today): show the running experiment` | No card without an experiment | today, E | PA-14 |
| D5-1 | `feat(experiments): add the reintroduction ladder` | Steps reorder and skip; each records an outcome (SPEC done-when) | experiments, E | Q-27, design |

### E4

| # | Commit | Done when | Lane, role | Needs |
|---|---|---|---|---|
| E4-1 | `feat(data): add refill, weekly limit and side effects` | Migration test | Data, E | Q-32 |
| E4-2 | `feat(analysis): compute adherence` | Q-32's definition, case by case: skipped, as-needed, before start, after stop | Analysis, SE | Q-32 |
| E4-3 | `feat(treatments): track refills and remind before supply runs out` | The reminder is due before supply ends, from logged use, with an injected clock (SPEC done-when); with notifications not available an in-app line shows | treatments, SE | Q-32 |
| E4-4 | `feat(treatments): add side effects, the weekly limit and adherence` | The limit is informational: nothing is blocked and no warning colour is used | treatments, then illnessdetail, E | design |

### E1 and E7

| # | Commit | Done when | Lane, role | Needs |
|---|---|---|---|---|
| E1-1 | `feat(data): count body regions over a range` | Any range from the first entry works (SPEC done-when) | Data, E | none |
| E1-2 | `feat(designsystem): add the body overlay mode` | Semantics per region with its count; a contrast test for the ramp (A11Y-02) | Components, SE | Q-30, design |
| E1-3 | `feat(illnessdetail): show the body heat overlay` | Text summary present; an empty range shows the empty state | illnessdetail, E | Q-30 |
| E7-1 | `feat(data): add a body region to photos` | Migration test; old photos have no region | Data, E | none |
| E7-2 | `feat(illnessdetail): group photos by region and compare two dates` | Compare in two taps (SPEC done-when) | illnessdetail, E | design, Q-34, Q-39 |
| E7-3 | `feat(platform): show the previous photo as a ghost while capturing` | "Not available" where there is no preview; nothing reaches the gallery | Platform, SE | Q-33, S4 |
| E7-4 | `feat(settings): choose whether photos are in backups` | As Q-2 decides | settings, E | Q-2, XD-7 |

### E5 and B4

| # | Commit | Done when | Lane, role | Needs |
|---|---|---|---|---|
| E5-1 | `feat(network): add the weather client` | With a fake engine: timeout, offline, bad payload and "no data for this place" are distinct failures; nothing from a body is logged | network, SE | Q-19, DEP-1, S1, XD-3 |
| E5-2 | `feat(data): add the environment snapshot and the city` | Migration test | Data, E | Q-18 |
| E5-3 | `feat(data): fetch and cache the daily snapshot` | With no city or no network: no request, no error, the app unchanged (SPEC done-when); at most one fetch per city and day | Data, SE | Q-20, Q-21 |
| E5-4 | `feat(settings): add the weather section` | The opt-in text says what is sent; each failure has its own message | settings, E | design |
| E5-5 | `feat(analysis): add solar-midnight sleep timing` | Moved from P1 (owner, 2026-12-07): the sleep midpoint relative to solar midnight, from the chosen city's coordinates with the offline NOAA solar equations; shown only when a city is chosen; clock time stays beside it | analysis, SE | E5-2, P1 A7, research `2026-12-07-sleep-timing.md` section 4 |
| B4-1 | `feat(data): add the weather tracker` | Read-only; appears as an overlay with no new screen (B4 done-when) | Data, E | Q-16, Q-17, Q-37, XD-9 |
| B4-2 | `feat(data): add the cycle tracker`, then its switch and input | Hidden until enabled, per person | Data, then settings and checkin, E | Q-15, design |

### B8 and B7

| # | Commit | Done when | Lane, role | Needs |
|---|---|---|---|---|
| B8-1 | `feat(data): add pending meals` | Migration test; analysis tests treat a pending meal as Q-13 decides | Data, E | Q-13 |
| B8-2 | `feat(meals): capture a photo as a pending meal` | Two taps and no network (SPEC done-when); desktop per Q-13 | meals, SE | Q-9, design |
| B8-3 | `feat(today): add the to-tag tray` | No tray when empty; removing a pending meal offers Undo | today, E | design |
| B7-1 | `feat(textlog): add the draft schema and validator` | Invalid output is repaired or rejected; a value absent from the text is rejected | quicklog, SE | PA-22, Q-36 |
| B7-2 | `test(textlog): add the curated phrase set` | A reviewed data file of phrases with expected drafts | quicklog, E | Q-10, Q-12 |
| B7-3 | `feat(textlog): add the rules-based parser` | 85% or more of the set parses correctly (SPEC done-when), as a test that reports the score | quicklog, SE | S3 |
| B7-4 | `feat(quicklog): add the text field and draft cards` | Nothing is saved without confirm (SPEC done-when), enforced at the save call as well as the screen | quicklog, SE | Q-9, Q-11, Q-36, design |
| B7-5 | `feat(textlog): parse with the local model when it is ready` | The same phrase-set test through `FakeLocalModel` and a recorded real run; falls back to rules when the model is not Ready | quicklog, SE | XD-1 |
| B8-4 | `feat(meals): suggest tags for a pending meal` | Suggestions are labelled and never applied without a tap | meals, SE | XD-2, Q-14 |

### C3

| # | Commit | Done when | Lane, role | Needs |
|---|---|---|---|---|
| C3-1 | `feat(data): read today's status for visible people` | A hidden person is absent while locked | Data, E | Q-22 |
| C3-2 | `feat(people): add the household overview` | Opens in one tap from the switcher (SPEC done-when) | people, E | design |

### B9

| # | Commit | Done when | Lane, role | Needs |
|---|---|---|---|---|
| B9-1 | `feat(data): add the surface snapshot and the outside-UI check-in` | Active person only; the lock respected per Q-5; the write completes when the caller goes away (MVI-11) | Data, SE | Q-5 |
| B9-2 | `feat(platform): add the surface capabilities` | Desktop and tests resolve "not available" | Platform, E | Q-6, XD-5 |
| B9-3 | `feat(android): add notification actions` | A check-in is logged with the app closed (SPEC done-when): an Android host test where possible, otherwise an owner check listed in `UNVERIFIED.md`; `ic_snooze` imported | Platform, SE | Q-4, S5 |
| B9-4 | `feat(android): add the quick-log and today widgets` | Obscured when the discreet flag is on (XD-4); active person only | Platform, SE | DEP-5, design, S5 |
| B9-5 | `feat(android): add the quick-settings tile` | Per Q-7 | Platform, E | Q-7 |
| B9-6 | iOS widget, App Intents and notification actions | Not started until S2 has a result and a Mac is available | Platform, SE | Q-8, S2 |

## 6. Design needs

P2 has no designs. Proposed briefs, self-contained like the P1 set (`docs/designs/briefs/README.md`). Every brief
asks for: phone, light and dark; loading, empty and each error with its own message and action (UI-16); desktop
1280 x 800 at Compact density (`DESIGN_SYSTEM.md` section 6.1) and Compact in a narrow window (FOLLOW-UPS F16); a
right-to-left and a 200% frame of the primary state; new icons against the icon rules; PNG or PDF exports
(FOLLOW-UPS F14); motion where it helps, with its reduced form (UI-13, A11Y-06).

| Brief | Covers | Screens and frames | Errors to word (each its own message) |
|---|---|---|---|
| P2A-1 Products | E2 | List (active, stopped), editor with category and tags, earlier stop date, list and detail on desktop | Save failed (input kept); product was removed |
| P2A-2 Trigger lists | D2 | Suspects list, Safe list, row with confidence bar and "Test", below-gate state | An experiment is already running for this illness |
| P2A-3 Episodes | D3, D9's flare chip | Episode list, snapshot section, pick two, compare (side by side on desktop, stacked on phone) | Too little logged in the 72 hours; episode was removed |
| P2A-4 Inbox | D10 | Inbox list, insight row with confidence and date, useful and not useful, empty inbox | Feedback not saved |
| P2A-5 Compare views | D9, D11, D7 | Delta chips, period choice, cross-illness chart with the overlap figure, pair picker, treatment effect with caveat and confounded flag | Too little data for this period; no pair with enough shared days; treatment not linked to an illness |
| P2A-6 Experiments | D4, D5 | Pick a target, lengths, Today card, daily prompt, pause, abort confirmation, the three results, ladder with reorder, step outcome | One experiment per illness; could not start; answer not saved |
| P2A-7 Medication specifics | E4 | Adherence on a treatment and on the Treatments tab, refill fields, low-supply line, side-effect list and entry, weekly-limit line | Refill reminders not available on this device; notifications denied |
| P2A-8 Body and photos | E1, E7 | Heat overlay with range and legend, its list form for screen readers, photos by region, region picker, ghost capture, before/after compare, backup row | Camera not available; photo file missing; no earlier photo for this region |
| P2A-9 Weather and cycle | E5, B4 | City search and results, opt-in text, weather row, weather overlay on a chart, cycle switch, cycle input in the check-in | Offline (last values kept, with their date); city not found; the service did not answer; no data for this place |
| P2A-10 Photo meals | B8 | Capture entry, "to tag" tray (one, several), tagging a pending meal, suggested-tag label | Camera permission denied; storage full; photo not saved |
| P2A-11 Text log | B7 | Field with examples, parsing state, each kind of draft card, edit and remove a card, confirm, nothing recognised | Nothing recognised; part of the text not understood (shown per part); one card not saved |
| P2A-12 Household | C3 | Overview (one person, several), its entry in the switcher sheet and in the desktop menu | One person could not be loaded |
| P2A-13 OS surfaces | B9 | Android widgets (quick log, today ring; two sizes; light, dark, obscured, locked), tile states, notification with actions, iOS widget and lock-screen frames, Shortcuts names. OS widgets have no Compact-density frame; the desktop frame is whatever Q-6 decides | Saved; could not save; app locked, as widget and notification states |

Shared components, one owning brief each: delta chip (P2A-5), heat-overlay legend and before/after slider (P2A-8),
draft card (P2A-11).

## 7. Risks and spikes

Each spike is the first kept commit of what it proves, or a written result. None adds a dependency before approval.

| # | Risk | Spike | Pass means | If it fails |
|---|---|---|---|---|
| S1 | **E5's service.** Terms of use (commercial or not), coverage (air quality and pollen are regional), limits, city search. Nothing was checked: this draft used no network | Read the terms and API pages; then E5-1 with one manual call | The terms fit this app; one call returns the four values for a test city | Another provider or fewer fields (Q-19) |
| S2 | **B9 on iOS.** A widget extension and App Intents are Swift targets with a small memory budget; the database is not in a shared container (PA-20); nothing can be built or run on this machine | On a Mac: a widget showing one number the app wrote, and an intent that writes one check-in | Both work with the app closed | iOS surfaces stay out of P2 |
| S3 | **B7's rules parser at 85%**, in Arabic too if Q-10 says so | B7-2 with 30 phrases per language and a first pass of B7-3 | 85% on the sample without per-phrase rules | Narrow what the field promises, or wait for the model path |
| S4 | **E7's ghost overlay** needs an in-app preview, while P1 leans to the system camera (PA-12, P1 Q20). If P1 picks the system camera and P2 picks the ghost, capture is built twice | One Android preview with a translucent image over it | Capture works, location removed, nothing in the gallery | Q-33 (b) |
| S5 | **B9 on Android.** Widgets and receivers start the process cold: Koin and Room must start without the UI; widget UI is not Compose Multiplatform and cannot use `core:designsystem`, so tokens are copied or generated | A receiver that writes one row with the app closed and a widget that shows it | Works after a reboot and with the app swiped away | Widgets only open the check-in |
| R6 | **On-device ML for B7 and B8** is G1's (part B, its S1): size, speed, image input, iOS and desktop support are unknown | None here (XD-1, XD-2) | | B7 stays rules-only; B8 has no suggestions |
| R7 | **Two core lanes carry everything.** Data and Analysis hold 23 of about 60 commits, and part B queues on them too | Contracts and fakes first; agree the queue with part B before wave 1 | | Waves stretch; nothing breaks |
| R8 | **The `today`, `settings` and `insights` features become queues** for both P2 plans (PA-14 has no card registry) | If the queue hurts, an ADR for a card contribution point, before wave 2 | | |
| R9 | **Health meaning of new statistics.** Six gates and confidence rules (D4, D7, D9, D11, Safe list, adherence), and "Safe" as a word | Q-25, Q-28, Q-32 before any Analysis commit | | |
| R10 | **UI-17.** No Material 3 component is a before/after slider, a body overlay or a home-screen widget | Slider wraps Material's; the overlay is a drawing mode of P1's body component; widgets are outside Compose and need a recorded note | | Owner decides the exception |
| R11 | **Notification actions.** Android shows only a few action buttons and iOS has its own limit (both to verify), so eleven severity values cannot be buttons, and neutral text cannot say which illness | Q-4 | | |
| R12 | **First data to leave the device.** E5 sends a city name or coordinates; the privacy policy and "What is stored" must say so (SEC-02, I1 note) | Q-20; wording in P2A-9 | | |

## 8. New dependencies and services

None is added by this plan (PROC-04); each is an owner question. No version is proposed: the latest stable is
looked up when approval is asked. Licences, terms and platform limits were not checked.

| # | Artifact or service | Purpose | Ships | Alternative |
|---|---|---|---|---|
| DEP-1 | The HTTP client for `core:network` (part B's D-1: Ktor with one engine per platform), plus JSON content negotiation | E5 | yes | Part B's option (b), platform download services, does not cover E5 |
| DEP-2 | The HTTP client's fake engine | `core:network` tests | test only | A hand-written fake |
| DEP-3 | `kotlinx-serialization-json`, if P1 has not added it (PA-22; part B's D-10) | E5 payloads, B7 drafts | yes | none |
| DEP-4 | A weather service: forecast, air quality, pollen and city search (SPEC names Open-Meteo as an example) | E5 | service | Another provider; fewer fields |
| DEP-5 | Android's Glance app-widget library | B9 widgets | yes, Android | Platform remote views with no library, more code |
| DEP-6 | Android's CameraX | E7 ghost overlay, only if Q-33 (a) | yes, Android | No live ghost |
| DEP-7 | iOS widget extension target, App Group entitlement, App Intents (platform frameworks) | B9 on iOS | yes, iOS | No iOS surfaces |
| DEP-8 | Android permissions: internet (E5); camera (E7, only if Q-33 (a)) | E5, E7 | manifest | |
| DEP-9 | An image-labelling library separate from G1 | B8 suggestions, only if Q-14 (b) | yes | Wait for G1 (recommended) |
| DEP-10 | Platform speech recognition and a microphone permission | B7, only if Q-11 (b) | platform | Keyboard dictation (recommended) |
| DEP-11 | Android's background work library | E5, only if Q-21 (b) | yes, Android | Fetch when the app opens (recommended) |

## 9. Owner questions

Recommended option first. Writing your own answer is always an option.

**Order and process**

- **Q-1 Start of part A.** (a) Wave 1 runs alongside G1, since it needs no model. (b) Part A waits for G1, the
  "first P2 milestone".
- **Q-2 Photos and backups (documents disagree).** SPEC E7: photos are "kept out of backups unless chosen". Owner,
  2026-11-29: on iOS the app's data stays in iCloud and computer backups. (a) The E7 choice applies to the encrypted
  backup (I4) only; platform backups stay as decided. (b) Photos are left out of the iOS platform backup by default
  and the E7 switch includes them. (c) No choice: photos follow the rest of the data.
- **Q-3 Parallel lanes.** (a) The same answer as P1 Q29: worktree lanes as in 4.3, with the Data and Analysis lanes
  never doubled. (b) One lane at a time on `main`.

**B9 OS surfaces**

- **Q-4 Notification actions.** Notification text names no illness (15-b8) and few buttons fit. (a) The evening
  prompt gets "Same as last time" and "Change" (opens the check-in); treatment reminders get "Taken", "Snooze" and
  "Skip", with Snooze lasting 15 minutes, once. (b) Band buttons that save a band entry, as flare mode does, for the first illness. (c) As (b), only when
  the person has one illness.
- **Q-5 Widgets and the app lock.** (a) With the lock on, widgets show no values but still take a quick log; a
  hidden person never appears. (b) With the lock on, widgets only open the app. (c) Widgets ignore the lock.
- **Q-6 Desktop equivalent.** (a) None in P2; the capability is "not available". (b) A system-tray icon with
  "Quick log". (c) A global shortcut.
- **Q-7 Quick-settings tile.** (a) Opens the check-in. (b) Logs "same as last time" at once.
- **Q-8 iOS surfaces.** They cannot be built or tested on this machine. (a) Android in P2; iOS when a Mac is
  available, listed in `UNVERIFIED.md`. (b) Write the iOS code unverified now.

**B7 and B8**

- **Q-9 Entry points** (the FAB menu is undecided: `DESIGN_SYSTEM.md` 9.2 option 3, 08-b1). (a) The FAB still opens
  the check-in; the check-in sheet gets a "Type it" action that opens the text log as its own screen; photo capture is
  a camera button on the Diet card. (b) Adopt the FAB menu: Symptoms, Meal, Photo, Text.
- **Q-10 Languages of the phrase set.** (a) English and Arabic, each with its own set and its own 85%, Arabic
  second. (b) English only in P2.
- **Q-11 Dictation.** (a) The keyboard's own dictation: no microphone code or permission in the app. (b) An in-app
  microphone using the platform recogniser, only where it runs on the device (DEP-10).
- **Q-12 Who writes the phrase set.** (a) A drafted set of about 150 phrases per language from sample data, which
  the owner reviews. (b) The owner writes it.
- **Q-13 Pending meals.** (a) A pending meal counts as a meal at its capture time, has no tags, is left out of
  trigger statistics until tagged, never expires, and on desktop comes from the file chooser. (b) It is not a meal
  until tagged. (c) As (a), but not offered on desktop.
- **Q-36 What the text log understands.** "Never invents values" needs a rule for words without numbers. (a) A
  word without a number ("itchy", "bad night") becomes a draft card with the value left empty for the person to set;
  it parses check-in values, meals, sleep and trackers, not treatment doses. This also defines "parses correctly"
  for the 85%: right card kind, right illness or tracker, right time, and no value that is not in the text. (b) A
  fixed word-to-value table the owner approves ("bad" is 7). (c) As (a), with treatment doses too.
- **Q-14 Tag suggestions.** (a) Only from the G1 model if it takes images; none until then. (b) A separate
  image-labelling library (DEP-9). (c) No suggestions.

**B4 and E5**

- **Q-15 Cycle input.** (a) A "Period today" toggle with an optional 1 to 3 flow level; the cycle day is derived.
  (b) The toggle only. (c) Phases picked by the person.
- **Q-16 Overlays in P2** (P1 has four, 13-b8). (a) Any enabled tracker, cycle and weather included, can be an
  overlay, with a limit on how many show at once. (b) The four plus cycle and weather. (c) No change in P2.
- **Q-17 Weather in the trigger finder.** (a) An overlay only, not an exposure. (b) Exposures by threshold (for
  example a high-pollen day), with the owner's thresholds.
- **Q-18 City scope.** (a) One city per person. (b) One city for the app (a DATA-04 allowlist entry).
- **Q-19 Provider.** (a) Open-Meteo, if spike S1 shows its terms fit. (b) A paid plan. (c) Another provider.
  With it: is Flaremap a commercial app for the purpose of such terms?
- **Q-20 Finding the city.** (a) The provider's city search; the typed name is sent, and the opt-in text says so.
  (b) A bundled offline city list. (c) Latitude and longitude typed by hand.
- **Q-21 When to fetch.** (a) When the app opens, once a day, filling the missed days the provider still offers; no
  background work. (b) A daily background job (DEP-11). (c) As (a), plus history back to the first entry.

- **Q-37 Where the day's weather shows.** (a) Only as an overlay and in the check-in's context section as a
  read-only line; no Today card. (b) Also a Today card. (c) Overlay only.

**C3**

- **Q-22 What the overview shows.** The switcher dot shows no severity (03-b6). (a) Per person: "Logged today" and
  each illness's value today as shape and number; a tap switches to that person's Today. (b) Only "Logged today"
  and the ring. (c) As (a), plus flare state and the next treatment.

**Insights**

- **Q-23 The 72-hour snapshot.** SPEC says an episode "stores" it, while entries stay editable. (a) Computed when
  shown, as P1 does for its other statistics, so edits and backfilled entries appear. (b) Stored when the flare ends
  and rebuilt on edit. (c) Stored and frozen.
- **Q-24 D9's "flare vs previous flare" and D3's compare overlap.** (a) One compare screen: D3 compares any two
  episodes and D9's flare chip opens it with the latest two. (b) Two views.
- **Q-25 The Safe list.** "Safe" sits badly with "association is never presented as causation". Rule: (a) above the
  exposure gate, with no association, at High confidence; (b) Medium allowed. Label: (a) wording that claims less,
  such as "No link so far"; (b) "Safe", as SPEC and G4 say.
- **Q-26 Inbox.** (a) A screen under Insights that Today's insight line opens; "not useful" lowers that type, three
  in a row mute it for 30 days, and Settings can reset. (b) Another place or rule.
- **Q-27 Experiments.** (a) Accept all: avoid for 14 days by default (7 to 28), reintroduce over 3; the daily
  prompt joins the evening prompt and counts in the three-a-day cap; avoiding a product offers "Stop today" on it;
  a ladder is built by the person from their own tags, with none bundled. (b) Change some.
- **Q-28 Data gates** (the P1 gates are P1 Q14 and Q15, still open). Suggested: D7 at least 7 logged days on each
  side of 14; D9 at least 4 days of 7 per week and 10 per month; D11 at least 14 shared days; D4 at least 5 logged
  days in each phase. (a) Accept. (b) Other values.
- **Q-29 Treatment effect.** (a) Opened from the treatment; uses each linked illness's first required scale metric;
  an unlinked treatment shows "Link an illness to see this". (b) Under Insights.
- **Q-30 Heat overlay.** (a) How often each region was logged (SPEC), in a neutral single-hue ramp, on the Patterns
  tab of an illness with a body-area metric. (b) Mean severity in the severity colours. (c) A switch between both.

- **Q-38 Period compare and cross-illness: what and where.** (a) D9's chips sit at the top of an illness's
  Insights view and show the first required scale metric (as C2 and D1 do), flare days and sleep duration; D11 is
  its own item in Insights, offered only with two or more illnesses. (b) Chips also on the illness detail header.
  (c) The owner names the metrics.

**Products, treatments, photos**

- **Q-31 Products.** (a) Fixed categories (soap, detergent, skincare, cosmetics, other); product ingredients are
  their own tag list, apart from food tags (P1 Q10); the list opens from the check-in's product row and from
  Settings. (b) Editable categories. (c) One tag list for food and products.
- **Q-32 Medication specifics.** (a) Accept all: adherence is taken over scheduled doses, as-needed left out and
  skipped counted as not taken; a refill counts units per dose and reminds at 7 days of supply; a side effect is a
  note with an optional 0 to 10 value on one treatment; the weekly limit reads "N of M this week" with no warning.
  (b) Change some.
- **Q-33 Ghost overlay** (tied to P1 Q20). (a) An in-app camera preview with the ghost on Android and iOS (DEP-6,
  S4), decided together with P1 Q20 so capture is built once; desktop shows the previous photo beside the file
  chooser. (b) No live ghost: the previous photo is shown before the system camera opens.
- **Q-39 A photo's body region.** (a) Optional; picked at capture and editable later; a photo without one sits
  under "No region". (b) Required at capture. (c) Taken from the same check-in's body-area metric when there is one.
- **Q-34 Before/after control.** (a) Material's slider under the two stacked photos (UI-17). (b) A handle dragged
  on the photo, which needs a recorded UI-17 exception.
- **Q-35 "What is stored" (I3).** (a) New categories Products, Experiments and Weather; insight feedback, side
  effects and pending meals count under existing ones. (b) Other grouping (part B asks the same in its Q23).

Reminder the owner asked for: the toast library's technical details are still pending (P1 Q2); every screen here
assumes it (PA-21).

## 10. Where the documents disagree or are silent

Raised, not resolved (PROC-01). Each is a question above.

1. SPEC E7 "out of backups unless chosen" against the iOS backup decision of 2026-11-29: Q-2.
2. SPEC B9 "action buttons that log severity directly" against neutral notification text (15-b8): Q-4.
3. SPEC navigation "quick log opens the check-in" against B7 and B8 needing an entry, with the FAB menu open: Q-9.
4. SPEC D3 "stores ... a snapshot" against editable entries and P1's computed statistics: Q-23.
5. SPEC D9 and D3 both compare flares: Q-24.
6. SPEC "Safe list" against the locked decision on association and causation: Q-25.
7. SPEC E7's ghost overlay against P1 Q20's recommended system camera: Q-33.
8. SPEC B4 "all appear as overlays" against the P1 limit of four (13-b8): Q-16.
9. I1's open item (do a hidden person's reminders fire while locked) also governs B9's notification actions.
10. Part B's `LockScreenSurface` (F4) and this plan's `HomeWidgets` cover the same platform hosts: XD-5, to settle
    between the two plans, not by the owner.

## 11. Design check (PROC-03)

- Patterns: Strategy for the text parser (rules and model behind `TextLogParser`) and for capabilities with a
  "not available" implementation; Adapter at the network and OS-surface boundaries (ARCH-04). Rejected: a card or
  insight-view plugin registry (R8 revisits it only if the queue hurts), and one generic "compare" framework over
  D3, D7, D9 and D11, where four plain functions are simpler. Kotlin idiom first: sealed results, sealed drafts.
- SOLID: open-closed is under pressure in `today`, `checkin` and the engine's exposures; the answer is data (tracker
  definitions, card keys) and one sealed case per addition, checked by exhaustive `when`. Dependency inversion keeps
  features apart: "Test" and the overview go through each feature's own navigation interface (NAV-02, MOD-01).
- Clean Architecture: P1's `core:analysis` is the domain module and takes all nine statistics here; `core:textlog`
  earns a module because it is pure, testable against a phrase set and used by two parsers. No use-case layer.
  Three new feature pairs only; C3, E5, E1 and E7 fit inside P1 features and get no module of their own.

## 12. Not verified

- Section 1: the P1 plan is a proposal and P1 is not built.
- Every statement about a provider, library or platform limit in sections 7 and 8: no network was used.
- All iOS behaviour (infrastructure plan, section 10).
- Nothing was built or run for this draft. The commit count and lane shares are estimates.
