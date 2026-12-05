# P2 part B: care, Coach, engagement, privacy and platform (draft)

- Date: 2026-12-05. Status: **draft, not approved**. It will change once P1 is built.
- Scope: F1, F2, F4, F5, F6, G1 (the first P2 milestone), G3, H1, H2, I2, I4, J1, J2, J5.
- Not in scope: P2 part A (B4 cycle and weather, B7, B8, B9, C3 overview, D2 lists, D3 snapshot, D4, D5, D7, D9,
  D10 inbox, D11, E1 overlay, E2, E4, E5, E7), P3, and P1. Each has its own plan.
- P1 baseline: `docs/plans/2026-12-05-p1-features.md` ("the P1 plan"), itself proposed and not yet approved. It
  appeared while this draft was being written; section 1 was then checked against it. Every assumption about P1 is
  listed there as `PA-n`, with what the P1 plan says today.
- Nothing here is decided for the owner. Behaviour, data, scope, naming, defaults and dependencies are questions
  in sections 8 and 9 (PROC-01, PROC-04). Module names and file layout are proposals.
- No version, model size or memory figure is stated: none could be checked (no network in this task). Each is
  "to verify at approval".

## 1. Assumptions about P1

"P1 plan" is `docs/plans/2026-12-05-p1-features.md`; numbers such as "decision 3" and "Q14" are its own.

| # | Assumption | P1 plan today | Used by | If it changes |
|---|---|---|---|---|
| PA-1 | The shell lives in `:composeApp`, with a stack per top-level destination; a fourth destination is a change by the shell's writer | Decision 4, lane S (S1, S2, S6): the shell is a Store in `:composeApp` with shortcuts for 1, 2, 3 and N. Adding a destination is not described | G1 | G1-10 grows |
| PA-2 | Every shared record and repository is public in `core:data`, takes a `personId`, and returns `Outcome` or `Flow` | Decision 1, section 4.2 | all | An ADR is needed before any feature here |
| PA-3 | The statistics are pure code in `core:analysis` (baseline, episodes, association engine, insight rules, range aggregation, analytics statistics), reached through `InsightRepository` and `BaselineRepository` | Decision 2 | F1, G1, G3, H1, H2 | The affected features wait |
| PA-4 | Each gate is a named parameter of `core:analysis`. That a caller can read "required" and "current" for a gate is **not** in the P1 plan | X6, Q14, Q15: values still open | H1 | H1-01 adds it, as planned here |
| PA-5 | Today's cards are keyed rows in `today_card`; a new card is a new key plus a composable in the `today` feature | Section 4.1. No card registry is described | F5, F6, H2 | Each card is a change in the `today` lane, not in its own feature |
| PA-6 | Settings is the `settings` feature with one route per section; a new section is a new route and row by that lane | Section 3 | G1, I2, I4, J1, J5 | |
| PA-7 | `core:platform` holds one interface per capability with a "not available" result, implemented in `:composeApp` platform source sets: notifications, device lock, haptics, photo capture, file export, screen masking | Decision 3, lane P. File export is a save dialog on desktop; a share dialog appears only as an option in its Q21, and no capability shares text or an image | F1, F2, F4, F6, I2, I4, J1 | This plan adds a share capability (F1-01) |
| PA-8 | `ActivePerson` is one flow in `core:data`; the people repository filters hidden people while locked | Decision 9 | all | Every query here needs its own check |
| PA-9 | `DataInventory` owns counts, export and "delete everything"; the export is one JSON file plus a CSV per category; every per-person table cascades on person delete | Section 4.1, 4.2, step D10, Q21. Re-import is proven by a test; no import function for other callers is described | I4, every new table | I4-02 makes the codec reusable |
| PA-10 | The toast library exists, with Retry and Undo | Blocker X1, Q2 | all failure paths | Inline notices (MVI-10) |
| PA-11 | The leave-while-running confirmation dialog exists (infrastructure plan, section 0 item 12) | Not found in the P1 plan (searched) | F1, G1, I4 | Designed here |
| PA-12 | Notification text names no illness, person or medicine (15-b8), with a public lock-screen version (10-b5) | Lane P3 and the reminders lane | I2 | I2 grows |
| PA-13 | A treatment can be created through `TreatmentRepository` | Section 4.2 | F2 | |
| PA-14 | `night` is unique per person and wake day; it can take a source and an external id by migration | Section 4.1 | J5 | J5-02 is agreed with lane D |
| PA-15 | Charts are `core:designsystem` components, and their summaries come from `core:analysis`, so both can be reused outside a screen | Section 3, decision 2 | F1 | F1 writes its own fallback text |
| PA-16 | The database is at version 10 after P1, and lane D is its only writer | Section 4.3, section 5 | all | Section 3, "Room versions" |
| PA-17 | Every P1 screen is built on window size classes and Navigation 3 scenes | SPEC J2 note; UI-09 | J2 | J2 becomes a rewrite |
| PA-18 | Ids are text from `IdGenerator`; a timed record stores instant, zone id and local day | Decisions 6 and 7 | every new table | |
| PA-19 | One scaffold commit creates all module pairs, and each feature registers its routes and entries in its own files, so later lanes do not edit the Koin application or the route registry | Decision 5, section 5 | all | Section 3's shared-file list grows |

## 2. Per feature: what it extends and its modules

New entities all follow one checklist: `person_id` with a cascading foreign key, or an allowlist entry (DATA-04);
text ids and the three time columns (PA-18); a migration, schema JSON and migration test in one commit, landed by
the database's single writer (DATA-03, PA-16); a place in `DataInventory`'s counts, export and delete (PA-9), in
I4's backup, and under the hidden-people rule (PA-8). Section 6 calls this "the entity checklist".

Proposed shared modules and capabilities. New capabilities follow the P1 plan's decision 3: the interface in
`core:platform`, the implementations in `:composeApp` platform source sets, a fake in `core:testing`.

| Where | Holds | First needed by | Also used by |
|---|---|---|---|
| `core:network` (new) | The one HTTP client and a resumable download (SEC-02; deferred until now by ADR 0001) | G1 | part A (E5) |
| `core:llm` (new) | `LocalModel` (availability, streamed generation, cancel), the model catalogue, the model manager, device gating; `FakeLocalModel`. Platform runtimes are annotated classes in `:composeApp` platform source sets (KMP-02) | G1 | G3, part A (B7, B8) |
| `core:document` (new) | `ReportDocument`: a platform-free description of pages (headings, tables, a chart with its text fallback) | F1 | F6, H2 |
| `core:platform` (P1's) | New interfaces: `PdfWriter` and `ImageWriter` (draw a `ReportDocument`), `Share` (text, image or file through the system sheet), `Cipher` (passphrase to key, encrypt, decrypt, typed wrong-passphrase result), `HealthImport`, `AppIdentity` (alternate name and icon), `DeviceInfo` (memory, free storage, metered link, thermal state). The lock-screen surface F4 needs is part A's (B9), not defined here | F1, F6, I4, J5, I2, G1 | |

| Feature | Extends from P1 | Own modules | New data |
|---|---|---|---|
| **G1 Coach** | Shell (fourth destination, PA-1), people scope, stats (PA-3), Settings row, onboarding offer (A3 note) | `feature:coach:api`, `:impl`; `core:llm`; `core:network` | Threads and messages (per person); installed-model record (app-level, allowlist) |
| **G3 Explain and summary** | Every chart (C2, D1, and part A's), F1's report | No module. An "Explain" route in `feature:coach:api`; each chart feature gains `openExplain(...)` on its own `<Feature>Navigation` (NAV-02) and `:composeApp` maps it | Summary text on the report draft |
| **F1 Doctor report** | Stats, flares, treatments, sleep, notes, C4 range, share capability | `feature:report:api`, `:impl`; `core:document`; `PdfWriter`, `Share` | Report draft (questions, optional name, optional summary) |
| **F2 Visit mode** | Treatments (B5), notifications | `feature:visits:api`, `:impl` | Appointment, question, visit note, medication change |
| **F4 Emergency card** | People, treatments (to offer, never to copy silently), lock (I1) | `feature:emergency:api`, `:impl` | Card items and contacts |
| **F5 Routine checklist** | Today cards (PA-5), Illness detail (adherence line), H3 | `feature:routine:api`, `:impl` | Routine item, routine check |
| **F6 Handoff summary** | Today's data, share capability, hidden people | `feature:handoff:api`, `:impl`; `core:document`; `ImageWriter`, `Share` | None (computed) |
| **H1 Data unlock** | The gates (PA-4); Today's Suspect card, Patterns, Insights | No module. A progress-ring component in `core:designsystem`; a "needs" value from `core:analysis` | None |
| **H2 Weekly recap** | Stats, D10 rules, share capability | `feature:recap:api`, `:impl` | "Seen" marker per person and week |
| **I2 Discreet mode** | I1 masking, B5 and B10 notification text, Settings | No feature module. A section in the `settings` feature; `AppIdentity` | Settings keys |
| **I4 Encrypted backup** | I3 export codec (PA-9), photo storage, share capability | `feature:backup:api`, `:impl`; `Cipher` | None (a file format, versioned) |
| **J1 Template packs** | Illness templates as data files (A2), illness editor | Codec in `core:data`; screens inside the P1 `illnesses` feature | None (a file format, versioned) |
| **J2 Adaptive layouts** | Every P1 screen (PA-17), the list-detail scene | No module | None |
| **J5 Health import** | Sleep (B3), context trackers (B4), Settings | `HealthImport`; a section in the `settings` feature | Sleep source fields; steps (see Q24) |

## 3. Build order and parallel work

```mermaid
flowchart TD
    S["Spikes S1 to S7 (section 7)"] --> G1a["G1: core:network, core:llm contract, Coach on a fake model"]
    G1a --> G1b["G1: platform runtimes, model manager, red-flag rules, tools"]
    G1b --> G3["G3"]
    F2["F2 Visits"] --> F1["F1 Report"]
    PA["part A: D2 lists, E4 adherence"] -.-> F1
    F1 --> G3
    F5["F5 Routine"]
    F4["F4 Emergency card"]
    F6["F6 Handoff"]
    H1["H1 Data unlock"] --> H2["H2 Recap"]
    I4["I4 Backup"] --> J1["J1 Template packs"]
    I2["I2 Discreet"]
    J5["J5 Health import"]
    J2["J2 Adaptive pass (last)"]
```

1. **Spikes first** (section 7). S1 decides whether G1 is one platform or three.
2. **G1** is the first milestone. Its first half needs no model: the feature is built and tested against
   `FakeLocalModel`, while the runtime lanes work only in `:composeApp` platform source sets.
3. **Beside G1, if the owner allows it (Q30).** Lanes work in worktrees only if the P1 plan's Q29 is approved
   (PROC-06). Three groups:
   - **Independent** (own modules, plus requests to the data and platform lanes): F2, F4 (the card and editor),
     I4's format and cipher work (I4-01 to I4-03), J5's capability and rules (J5-01, J5-02), `core:document`.
   - **Queue on the `today` lane** (PA-5): F5's card, F6's card, H2's entry card, H1's ring on the Suspect card.
     `today:impl` cannot depend on another feature's `impl` (MOD-01), so each card is drawn in `today` from
     `core:data` and opens the other feature through `TodayNavigation`.
   - **Queue on the `settings` lane** (PA-6): the sections for Coach, discreet mode, backup and health import.
     **On `illnessdetail` and `insights`:** F5's adherence line, H1's ring, G3's "Explain". **On `illnesses`:** J1.
   So at most one of F5, F6, H1, H2 changes Today at a time, and at most one of G1, I2, I4, J5 changes Settings.
4. **After their inputs:** F1 after F2 (the questions list) and after part A's D2 lists and E4 adherence, or
   earlier without them (Q12). H2 after H1 (it uses the same gates). J1 after I4 (same file-import boundary,
   ARCH-04). G3 after G1 and F1.
5. **J2 last**, because it audits every screen, the new ones included.

**Single-writer files.** The P1 plan's section 5 applies unchanged: an integrator lands shared-file changes on
`main`, lanes rebase, and requests are queued in arrival order. This plan adds to it:

- `settings.gradle.kts`, the `@KoinApplication` list and the route registry: one **P2 scaffold commit** creates
  every module of section 2 (part A's too, if the two plans agree), as P1's lane K did. After it no feature lane
  edits them.
- `gradle/libs.versions.toml`, `build-logic/**`: the integrator, after an owner approval (section 8).
- The database (`AppDatabase.kt`, `core/data/schemas/**`, entities, DAOs, migrations, `SettingKey.kt`,
  `DataInventory`): the data lane, as in P1. **Room versions:** P1 ends at 10. A feature lane does not pick a
  number; it hands its tables to the data lane, which lands them as the next version. Part A does the same, so
  the two plans share **one** queue for schema commits.
- `core:platform` and the capability fakes in `core:testing`: the platform lane. This plan asks it for seven
  interfaces (section 2); each is one file and one commit.
- The shell and `Navigator` (the fourth destination, G1-10): the shell's writer.
- The `today` feature (cards for F5, F6, H2, and H1's ring on the Suspect card), the `settings` feature (sections
  for Coach, discreet mode, backup, health import), `illnesses` (J1), `illnessdetail` and `insights` (F5's
  adherence line, H1's ring, G3's "Explain"): each is a P1 feature with one lane, so these changes queue there.
  This is the main limit on running part B in parallel.
- `core:designsystem` and `AppIcons`: the design-system lane.
- `core:llm` contracts once part A's B7 and B8 depend on them: the Coach lane.
- `:architecture-tests` allowlists, `docs/standards.md`, `docs/UNVERIFIED.md`, `docs/SPEC.md`, `docs/adr/**`: the
  integrator.

## 4. Design check (PROC-03)

- **Patterns.** Strategy as interfaces for every capability (`LocalModel`, `PdfWriter`, `Cipher`, `HealthImport`,
  `AppIdentity`), each with a fake. Builder for `ReportDocument`, so F1, F6 and H2 describe content once and two
  writers render it. Chain of responsibility for Coach: red-flag rules, then tools, then the model, in a fixed
  list. Rejected: a plugin system for model runtimes (three fixed platforms), a generic "shareable card" base class
  (composition through `ReportDocument` is enough), an event bus between features (navigation interfaces do it).
- **SOLID.** Dependency inversion is under the most pressure: G3 must reach Coach from every chart without an
  `impl` depending on another feature, so each chart feature states the wish in its own navigation interface and
  `:composeApp` connects it (NAV-02, MOD-01). Interface segregation: `core:llm` exposes generation and the model
  manager as separate interfaces, so B7 and G3 never see downloads.
- **Clean Architecture.** A use-case layer earns its cost in two places only: Coach's turn (rules, context,
  tools, model; pure and table-tested) and the report builder (stats in, `ReportDocument` out). Elsewhere a
  Processor calling a repository is enough (ARCH-01).

## 5. Rules every feature commit meets

Not repeated in the tables below: a Reducer table test and a Processor test with the fake navigation (MVI-06,
MVI-07); an exhaustive intent policy (MVI-12); writes that must finish on the application scope (MVI-11); the four
phases through `ScreenStateLayout` (UI-06); previews (UI-07); a specific message per failure (UI-16); strings in
English and Arabic (UI-03); a capability test with "not available" (ARCH-02); a "never shows another or a hidden
person" test (DATA-04, A1 done-when); iOS items added to `UNVERIFIED.md` (PROC-05). The first screen commit of each
feature needs its approved design (UI-13).

## 6. Commit sequences

Roles: SE = senior engineer, E = engineer. Each commit is one Conventional Commit on `main`, tests first, verified
with the narrowest task named. "Needs" is what must be answered or approved before it starts.

### G1 Coach core

| # | Commit | Done when (narrowest check) | Role | Needs |
|---|---|---|---|---|
| G1-01 | `feat(network): add core:network with the client and a resumable download` | Fake-server tests: resume after a cut, storage-full, unmetered-only refusal, each a typed failure (ARCH-03); `:core:network:jvmTest`, `checkCatalog` | SE | Q4, S2 |
| G1-02 | `feat(llm): add the local model contract, availability states and fake` | Availability is the sealed Unsupported, NotInstalled, Downloading(progress), Ready; `:core:llm:jvmTest` | SE | S1 result |
| G1-03 | `feat(llm): add the model manager` | Tests for device gating, storage check, download, resume, delete, with fakes for device info and network; a deleted model returns to NotInstalled | SE | Q2, Q3 |
| G1-04 | `feat(data): add coach threads and messages` | Entity checklist; migration test; person delete removes threads | SE | Q5, Q23 |
| G1-05 | `feat(coach): add the red-flag rules and the seek-care result` | Table test: every rule fires before the model and the model is not called; rules are data | SE | Q7 |
| G1-06 | `feat(coach): add the context summary and the three tools` | Tests: the prompt holds summaries and tool results only, never raw logs; a second person's data never appears (planted data test) | SE | PA-3, Q8 |
| G1-07 | `feat(coach): add the coach turn (rules, tools, model, data-used chips)` | Table test of the turn against `FakeLocalModel`: streaming, cancel, a failed generation keeps the question (MVI-02), thermal pause and resume | SE | |
| G1-08 | `feat(coach): add the conversation screen, thread list and prompt chips` | `:feature:coach:impl:jvmTest`; previews; two panes at Expanded | SE | design, Q5 |
| G1-09 | `feat(coach): add the model manager screen and the setup offer` | Every availability state has its screen state; download failures each have their message and action | E | design |
| G1-10 | `feat(composeApp): add Coach as the fourth destination` | Shell test: four destinations when G1 is present; the tertiary role on the Coach item; shortcut per Q6 | SE | PA-1, Q6, Q9 |
| G1-11 | `feat(composeApp): add the Android model runtime` | Device run by the owner; "declines to diagnose" and "works offline" checked on a device; entry in `UNVERIFIED.md` until then | SE | Q1, Q2 |
| G1-12 | `feat(composeApp): add the desktop model runtime` | Same, on the desktop | SE | Q1, Q2 |
| G1-13 | `feat(composeApp): add the iOS model runtime` | Compiles as far as the host allows; everything else in `UNVERIFIED.md` ("needs a Mac") | SE | Q1, Q2, S1 |
| G1-14 | `test(coach): add the diagnosis-refusal and people-isolation suite` | A curated prompt set run against the real model on one platform; results recorded, not a build gate | SE | Q7 |

### G3 Explain chart and doctor summary

| # | Commit | Done when | Role | Needs |
|---|---|---|---|---|
| G3-01 | `feat(coach): add the explain use case over chart stats` | Test: the prompt holds only the supplied stats; a checker rejects an answer that contains a number not in them and the screen shows the rejected state, not the text | SE | G1, PA-3 |
| G3-02 | `feat(coach): add the explain route and sheet` | Route carries the chart key, ids and the range only (NAV-01; P1's `ChartRoute(chartKey)`); stats are recomputed from them | E | design |
| G3-03 | `feat(<chart feature>): add the Explain action` (one commit per chart feature, each in that feature's own lane) | The action shows only when Coach is Ready (Q25); Processor test asserts on the fake navigation | E | Q25 |
| G3-04 | `feat(report): add "Write summary"` | The draft is editable, labelled as generated, and absent from the PDF unless the user keeps it | E | F1 |

### F1 Doctor report

| # | Commit | Done when | Role | Needs |
|---|---|---|---|---|
| F1-01 | `feat(document): add the report document model and the PDF and share capabilities` | Model tests; a fake writer; "not available" handled | SE | S3, Q10 |
| F1-02 | `feat(report): add the report builder` | Table test: each section appears only above its data gate; every chart has its text fallback; no generated text; name only when chosen | SE | PA-3, PA-15, Q12 |
| F1-03 | `feat(composeApp): add the PDF writers per platform` | JVM test writes a file and reads back its text; Arabic and right-to-left page checked by the owner (`UNVERIFIED.md`) | SE | S3, Q11 |
| F1-04 | `feat(report): add the setup screen (person, illness, range, name, questions)` | Reducer and Processor tests; C4 custom range | E | design |
| F1-05 | `feat(report): add generate, preview and share` | Generation on the application scope; cancel asks first (PA-11); each failure (storage full, writer failed, nothing in range) has its message | E | design |

### F2 Visit mode

| # | Commit | Done when | Role | Needs |
|---|---|---|---|---|
| F2-01 | `feat(data): add appointments, questions, visit notes and medication changes` | Entity checklist; migration test | SE | Q13 |
| F2-02 | `feat(visits): add the appointment list and editor with a reminder` | Reminder through the notification capability; "not available" on desktop shows the neutral note | E | design |
| F2-03 | `feat(visits): add the pre-visit summary and questions list` | Summary built from stats with gates; test for a range with too little data | E | PA-3 |
| F2-04 | `feat(visits): add post-visit notes and medication changes in one flow` | One save writes notes and creates or stops treatments, in one transaction; failure keeps input (UI-12) | SE | PA-13, Q13 |

### F4 Emergency card

| # | Commit | Done when | Role | Needs |
|---|---|---|---|---|
| F4-01 | `feat(data): add emergency card items and contacts` | Entity checklist | E | Q14 |
| F4-02 | `feat(emergency): add the card and its editor` | Shows only what the user entered; works offline | E | design |
| F4-03 | `feat(emergency): add lock-screen access (opt-in)` | Test: with the switch off nothing is published to the lock screen; with it on, only the card's content is | SE | Q15, part A (B9) |

### F5 Routine checklist

| # | Commit | Done when | Role | Needs |
|---|---|---|---|---|
| F5-01 | `feat(data): add routine items and checks` | Entity checklist; adherence computed with gaps as gaps (H3) | SE | Q16 |
| F5-02 | `feat(routine): add the item editor per illness` | Reducer and Processor tests | E | design |
| F5-03 | `feat(today): add the routine checklist card` (in the `today` lane) | One card key, added by the `today` lane (PA-5); check and uncheck in submission order (MVI-12) | E | design |
| F5-04 | `feat(illnessdetail): show routine adherence` | No guilt wording (UI-14) | E | the `illnessdetail` lane |

### F6 Handoff summary

| # | Commit | Done when | Role | Needs |
|---|---|---|---|---|
| F6-01 | `feat(handoff): add the today-so-far builder` | Table test: hidden people and private items never appear (Q17) | SE | Q17 |
| F6-02 | `feat(handoff): add the preview and share as text or image`, then `feat(today): add the handoff card` (in the `today` lane) | Two taps from Today to the share sheet; image through `ImageWriter` | E | design, S3 |

### H1 Data-unlock progression

| # | Commit | Done when | Role | Needs |
|---|---|---|---|---|
| H1-01 | `feat(analysis): expose each gate as required and current` | Test: the "needs" value and the gate read the same constant, so they cannot differ | SE | PA-4, Q18 |
| H1-02 | `feat(designsystem): add the progress ring` | Wraps Material's progress indicator (UI-17); semantics and 200% tests | E | design |
| H1-03 | `feat(<each gated screen>): show what is needed below the gate` (one commit per screen, each in that screen's own lane) | No streak or loss wording | E | design, Q18 |

### H2 Weekly recap

| # | Commit | Done when | Role | Needs |
|---|---|---|---|---|
| H2-01 | `feat(recap): add the recap builder` | Table test: a card below its gate is skipped; a week with nothing gives no recap | SE | Q19 |
| H2-02 | `feat(recap): add the story cards`, then `feat(today): add the recap entry card` (in the `today` lane) | Swipe, keyboard and screen-reader paths; reduced motion gives cross-fades (A11Y-06) | E | design |
| H2-03 | `feat(recap): add the redacted share image` | Test: the default image holds no person or illness name | E | Q19 |

### I2 Discreet mode

| # | Commit | Done when | Role | Needs |
|---|---|---|---|---|
| I2-01 | `feat(settings): add the discreet mode setting and section` | Setting stored; rows hidden where the capability is missing | E | Q20, design |
| I2-02 | `feat(notifications): hide previews and use generic text in discreet mode` | Test over every notification the app can post: none carries an illness, person or medicine | SE | PA-12 |
| I2-03 | `feat(composeApp): add the alternate name and icon` | Android and iOS behind `AppIdentity`; "not available" on desktop; device checks in `UNVERIFIED.md` | SE | Q20, S6 |
| I2-04 | `feat(surfaces): obscure widgets in discreet mode` | With part A's B9 | E | part A (B9) |

### I4 Encrypted backup

| # | Commit | Done when | Role | Needs |
|---|---|---|---|---|
| I4-01 | `feat(platform): add the cipher capability` | Known-answer tests shared by every platform; wrong passphrase is a typed result, never a throw across the boundary | SE | S4, Q21 |
| I4-02 | `feat(data): add the backup container format` | Versioned header; test: a newer version is refused with its own failure; a damaged file is refused (ARCH-04) | SE | PA-9 |
| I4-03 | `feat(backup): add create backup (people, photos optional)` | Round-trip test on a fresh database reproduces the selected people and nothing else | SE | Q22 |
| I4-04 | `feat(backup): add restore` | Tests: wrong passphrase, damaged file, newer version, not enough storage, each with its message; restore is all-or-nothing | SE | Q22, design |

### J1 Template packs

| # | Commit | Done when | Role | Needs |
|---|---|---|---|---|
| J1-01 | `feat(data): add the template pack codec` | Round-trip test; a pack with unknown fields, a newer version or personal data fields is refused; nothing in it is executed | SE | Q29 |
| J1-02 | `feat(illnesses): add export and import as a file` | Import shows a preview before saving | E | design |
| J1-03 | `feat(illnesses): add export and import as a QR code` | Size limit has its own message | E | S5, Q29 |

### J2 Adaptive layouts

| # | Commit | Done when | Role | Needs |
|---|---|---|---|---|
| J2-01 | `docs(plans): record the adaptive audit` | A table of every screen at Compact, Medium, Expanded and Large, with what fails | E | Q26 |
| J2-02 | `fix(<feature>): ...` (one per finding) | The screen's previews at each width; no platform or device check (UI-09) | E | |
| J2-03 | `feat(designsystem): split two panes at a hinge` | Posture behind an interface; "not available" off Android | SE | Q26, S7 |

### J5 Health import

| # | Commit | Done when | Role | Needs |
|---|---|---|---|---|
| J5-01 | `feat(platform): add the health import capability and fake` | Permission states are sealed; "not available" on desktop | SE | S7 |
| J5-02 | `feat(data): add sleep source fields and the import rules` | Table test: an import never overwrites a manual night; the same session from two sources is stored once; a manual edit of an imported night wins | SE | PA-14, Q24 |
| J5-03 | `feat(settings): add the health import section and rationale screens` | Revoking permission stops imports and says so | E | design |
| J5-04 | `feat(composeApp): add the Android and iOS health sources` | Device checks by the owner; `UNVERIFIED.md` | SE | Q24, dependencies |

## 7. Heavy risks and spikes

Each spike is a small kept commit or a written result, with a pass and a fail, as in section 12 of the
infrastructure plan. None may add a dependency before the owner approves it (PROC-04).

| # | Risk | Spike | Pass means | If it fails |
|---|---|---|---|---|
| S1 | **The local model on three platforms.** Unknown: which runtime runs a small Gemma-family model on Android, iOS and the desktop JVM; file size; memory needed; speed; the model's licence and whether an app may download it. iOS is the hardest: a native runtime usually needs C interop or a Swift bridge, while KMP-02 allows no new `expect`/`actual`, Apple targets compile on this Windows host only without cinterop, and nothing iOS can be run here | A written comparison from the publishers' own pages, then one throwaway run per platform outside the repository | A runtime per platform that fits behind `LocalModel` as an annotated class in `:composeApp`, with measured size, memory and speed on one real device each | The platform reports Unsupported (Q1). A KMP-02 exception goes to the owner |
| S2 | **A multi-gigabyte download.** Resume, unmetered-only, storage check, the app closed mid-download, where the file may live per platform, and whether it is kept out of platform backups | Download a large test file with the candidate client on Android and desktop | Resume after a kill; refusal on a metered link; file outside backup | Platform download services behind an interface (Q4) |
| S3 | **PDF and image output.** No common PDF writer is in the project. Charts must draw the same in the PDF as on screen, offline, in a few seconds, and Arabic text must shape and run right to left | Try the drawing engine the app already ships for PDF and image output on desktop and Android; check iOS on paper | One code path that draws `ReportDocument` to PDF and PNG on two platforms, Arabic included | Platform PDF writers behind `PdfWriter`; the desktop then needs a library (Q11) |
| S4 | **Backup cryptography.** The same passphrase must open the same file on all three platforms. A wrong choice of key derivation or cipher cannot be changed without a format version. No cryptography may be hand-written | Known-answer vectors run on JVM and Android; iOS on paper | One implementation or library that passes the same vectors everywhere | Narrow to the primitives every platform provides, and record it in an ADR |
| S5 | **QR packs.** A code holds little data; scanning needs the camera and a decoder | Encode the largest shipped template; count the bytes | It fits in one code at a readable size | File only (Q29) |
| S6 | **Alternate name and icon.** Android can switch launcher entries but may drop shortcuts or close the app; iOS can switch the icon only, with a system alert; desktop has none | Read the platform rules; try on one Android device | The switch survives a restart and an update | Icon only, or Android only (Q20) |
| S7 | **Health sources and store rules.** Health Connect needs a store declaration and a privacy policy; HealthKit needs an entitlement and usage text; hinge posture needs a window library on Android | Read the current store and SDK requirements | A list of what the owner must file | J5 or the hinge work waits |
| R8 | **Sequencing against part A and P1.** F1 needs D2 lists and E4; F4 and I2 need B9; B7 and B8 need `core:llm`; both plans bump the database | One merge queue for single-writer files (section 3) | | |
| R9 | **Coach safety.** "Declines to diagnose" and "only cites supplied numbers" depend on a model's behaviour, which a unit test cannot prove | Rules and checkers in code around the model (G1-05, G3-01), plus a recorded prompt suite (G1-14) | | The owner sees the suite's results before release |
| R10 | **Store and platform polish.** Three stores or channels, each with privacy labels, health and AI declarations, and desktop packaging and signing | Not planned here (Q27) | | |

## 8. New dependencies, models and services (owner questions, PROC-04)

Nothing below is approved. Names are candidates; **every version, size and licence is to verify at approval**.

| # | What | Purpose | Ships | Options, recommended first |
|---|---|---|---|---|
| D-1 | An HTTP client for `core:network` | G1 model download; part A's E5 | yes | (a) Ktor client with one engine per platform, as `ARCHITECTURE_REFERENCES.md` section 5 expects; (b) no library: platform download services behind an interface, which covers G1 but not E5 |
| D-2 | An on-device model runtime per platform | G1, G3, B7, B8 | yes | Decided after S1. Candidates to compare: the model publisher's own on-device runtime for Android and iOS; a llama.cpp-based runtime for the desktop JVM |
| D-3 | The default model (a small Gemma-family model, SPEC G1) and its licence | G1 | downloaded, not bundled | Decided after S1: which variant, and whether a second, smaller one is offered on low-memory devices |
| D-4 | A host for the model file | G1 download | service | See Q3 |
| D-5 | A PDF writer for the desktop, if S3 fails | F1 | yes (desktop) | (a) none, the shipped drawing engine writes PDF; (b) a JVM PDF library |
| D-6 | A cryptography library | I4 | yes | (a) one multiplatform library that wraps each platform's own provider; (b) platform APIs behind `Cipher`, no library |
| D-7 | A QR encoder and a decoder with camera scanning | J1 | yes | (a) none: file only at first; (b) one multiplatform QR library plus the platform scanners |
| D-8 | Health Connect client (Android); HealthKit entitlement (iOS) | J5 | yes | Needed if J5 is built; no alternative |
| D-9 | A window library for hinge posture (Android) | J2 | yes | (a) none: skip hinge splitting; (b) the platform's window library |
| D-10 | `kotlinx-serialization-json` | I4, J1, Coach tool calls | yes | Asked for by the P1 plan (its Q3); nothing new if that is approved |

## 9. Open owner questions

Recommendation first in every list. "Write your own" is always an option.

**Order of work**

- **Q30. Other lanes while G1 is being built.** G1 is "the first P2 milestone"; part A asks the same as its Q-1.
  (a) the independent lanes of section 3 run beside G1, since they need no model; (b) nothing else in part B
  starts until G1 is done; (c) only the spikes run beside G1.

**Coach (G1, G3)**

- **Q1. Platforms for the first Coach milestone** (open in SPEC: "Whether Coach ships on iOS in v1 or Android
  first"; desktop support). (a) Android first; iOS and desktop report Unsupported until their spike passes;
  (b) Android and desktop together, iOS later; (c) all three before the milestone counts as done.
- **Q2. Model and runtime.** Approve after S1 reports sizes, memory and licences: (a) wait for S1, then choose from
  its table; (b) name a model and runtime now.
- **Q3. Where the model is downloaded from.** (a) the publisher's official host, with its licence shown before
  the download; (b) a host the owner runs; (c) no download: the user imports a model file. Also: on desktop, does a
  wired connection count as "Wi-Fi only"? Recommended: yes, the rule is "not metered".
- **Q4. HTTP client** (D-1): (a) Ktor; (b) platform download services only.
- **Q5. Threads.** SPEC says "chat is per person" and "threads"; `DESIGN_SYSTEM.md` section 10 shows a thread list.
  (a) several threads per person with a list; (b) one thread per person. And clearing: (a) per thread and "clear
  all"; (b) "clear all" only.
- **Q6. Desktop shortcut for Coach.** `DESIGN_SYSTEM.md` section 10 says "shortcuts for the four destinations" but
  defines three. (a) Ctrl or Cmd with 4; (b) none.
- **Q7. Red-flag rules.** Nobody owns their content or the "seek care" text. (a) the plan's author drafts a short,
  conservative list and the owner approves it, with a named medical reviewer before release; (b) the owner
  supplies it; (c) the list ships empty until reviewed, and Coach stays off.
- **Q8. Tools in the first milestone.** (a) exactly SPEC's three (trend, meals before a flare, sleep summary);
  (b) more, named by the owner.
- **Q9. Coach on a device that cannot run it.** (a) the destination shows, with the Unsupported state and one line
  why; (b) the destination is hidden and the bar keeps three.
- **Q25. "Explain" when Coach is not Ready.** (a) the action is hidden; (b) it shows and opens Coach setup.

**Care (F1, F2, F4, F5, F6)**

- **Q10. Report formats.** (a) PDF only, as SPEC says; (b) PDF plus a data file.
- **Q11. Report language and direction.** (a) the app's language, with a choice of English in the setup screen,
  since a clinician may not read Arabic; (b) always the app's language.
- **Q12. F1 before part A.** It needs the Suspects list (D2) and adherence (E4). (a) build F1 after them;
  (b) build it now and leave those sections out until they exist.
- **Q13. Medication changes in F2.** (a) structured rows (start, stop or change a named treatment) that one tap
  turns into treatments; (b) free text, with a button that opens the treatment editor.
- **Q14. Emergency card owner.** (a) one card per person; (b) one card for the device. And: may it copy the
  person's current treatments in on request? (a) yes, as an offer; (b) no, typed only.
- **Q15. Lock-screen access for F4.** It needs part A's B9 surfaces. (a) ship the in-app card first and the
  lock-screen part with B9; (b) an ongoing notification on Android now; (c) wait and ship both together. And: a
  hidden person's card (I1): (a) never on the lock screen; (b) allowed if the user turns it on for that person.
- **Q16. Routine items.** (a) an item has a target count per day or week ("moisturise twice"), ticked up to it;
  (b) a plain tick per day or week.
- **Q17. "Marked private" in F6.** SPEC has no per-item private flag; only hidden people exist. (a) a "private"
  switch per illness, left out of handoffs and share images; (b) hidden people and all notes are left out, no new
  flag; (c) a private flag per entry.

**Engagement (H1, H2)**

- **Q18. Gates.** The Patterns and Insights gate is still open in SPEC and is Q14 of the P1 plan (suggested: 14 days with at least 7 days
  with entries). H1 shows it, so it must be set. And where the ring shows: (a) on every gated surface (Suspect
  card, Patterns, Insights, baseline delta); (b) on Insights only.
- **Q19. Recap.** When it appears: (a) a Today card on the first day of the locale's week, no notification;
  (b) with a notification, counted in B10's three a day. What "one win" is: (a) the largest improvement against
  the baseline, above its gate; (b) defined by the owner. What "redacted" removes: (a) person and illness names
  and notes; (b) names only.

**Privacy (I2, I4)**

- **Q20. What discreet mode adds.** P1 notifications are already neutral (15-b8) and I1 has a masking option.
  (a) one switch that hides notification previews, forces masking on, obscures widgets and offers the alternate
  name and icon; (b) separate switches for each. The alternate name and icon themselves are brand work: who
  supplies them, and how many? Per platform: Android name and icon, iOS icon only, desktop none (to confirm in S6).
- **Q21. Cryptography** (D-6): (a) one library; (b) platform APIs. And the passphrase: (a) a minimum length with a
  strength hint and a plain warning that a lost passphrase cannot be recovered; (b) no minimum.
- **Q22. Restore on a device that already has data.** (a) add the chosen people; ask per person when one already
  exists (replace or skip); (b) replace everything after a confirmation; (c) only into an empty app.
- **Q23. Coach threads and the new records in I3 and backups.** (a) new I3 categories (Visits, Routines, Emergency
  card, Coach) and all of them in a backup, with Coach threads optional like photos; (b) the owner names the
  categories.
- **Q28. Online backup.** SPEC's open items say it is "needed, designed after P1"; I4 is a file and I5 is P3.
  (a) not in this plan: I4 stays a file, and online backup gets its own design document; (b) add it here.

**Platform (J1, J2, J5)**

- **Q29. Template packs.** (a) file first, QR after S5; (b) both together; (c) file only. And "tags" in a pack:
  (a) the ingredient tags the illness's metrics refer to; (b) the person's whole tag list.
- **Q26. What J2 still is.** P1 screens are already built on size classes (PA-17). (a) an audit of every screen at
  four widths, its fixes, and Coach's two panes; hinge splitting only if D-9 is approved; (b) new tablet layouts
  beyond the P1 designs.
- **Q24. Health import.** Steps have nowhere to go in P1. (a) steps become a read-only context tracker and
  overlay; (b) steps are stored but not shown yet; (c) sleep only. Sleep stages: (a) stored and shown on the
  night's detail; (b) stored only. An import that meets a manual night: (a) the manual night stays and the import
  is dropped silently; (b) it stays and a line offers the imported times.
- **Q27. Store and platform polish.** (a) only the declarations these features force (health, on-device AI,
  alternate icon), listed in S7; a separate release plan covers store listings, privacy labels and desktop
  packaging and signing; (b) all of it here.

**Documents that disagree or leave a gap** (PROC-01), each already a question above: `DESIGN_SYSTEM.md` section 10
"four destinations" with three shortcuts (Q6); SPEC G1 "chat is per person" against the thread list in section 10
(Q5); SPEC F6 "marked private" with no such flag (Q17); SPEC I2 "masked app switcher" against I1's masking option
(Q20); SPEC open item "online backup" against I4 and I5 (Q28); SPEC G1 "Wi-Fi-only" on a wired desktop (Q3); SPEC
J5 "steps" with no P1 home (Q24).

## 10. Design needs

No P2 design exists. One brief per row, in the brief format of `docs/designs/briefs/README.md`. Every brief asks
for: phone frames in light and dark for every state; one right-to-left and one 200% frame of the primary state;
Medium and Expanded frames; **desktop frames at Compact density** (`DESIGN_SYSTEM.md` section 6.1) at 1280 x 800
and a narrow window; and **a specific message and action for every failure** listed (UI-16), never a generic
error screen. Coach surfaces use the tertiary role only.

| Brief | Screens and frames | Failures that need their own message |
|---|---|---|
| Coach (G1) | Destination with the fourth bar item, rail and docked rail; setup offer; model manager (Unsupported, NotInstalled, Downloading, paused, Ready, delete confirm); thread list and conversation (two panes at Expanded); prompt chips as the empty state; streaming with Stop; "data used" chips; "generated" label; seek-care card; thermal pause; clear thread | Not enough memory; not enough storage; metered connection; download interrupted; download damaged; model failed to load; generation failed; device too hot |
| Explain and summary (G3) | "Explain" on a chart; the explanation sheet or pane; "Write summary" in the report, editable, labelled | Coach not installed; answer rejected because it cited a number not in the data; generation failed |
| Doctor report (F1) | Setup (person, illness, range, name, questions); generating; preview; the PDF pages themselves, including a right-to-left page and each chart's text fallback | Nothing in the range; storage full; could not write the file; sharing not available |
| Visits (F2) | Appointment list and editor; pre-visit summary; questions; post-visit flow with medication changes; reminder note on desktop | Save failed; reminders not available; a treatment could not be created |
| Emergency card (F4) | Card; editor; lock-screen opt-in with its warning; the lock-screen surface | Save failed; lock-screen access not available on this device |
| Routine (F5) | Item editor; Today card (none, some, all done, gap day); adherence line on Illness detail | Save failed |
| Handoff (F6) | Today card; preview as text and as image; the shared image | Nothing logged today; could not make the image |
| Data unlock (H1) | The ring and its line on each gated surface, at several progress values | None |
| Recap (H2) | Today entry card; each of the five story cards; a short week; the share image | Could not make the image |
| Discreet mode (I2) | Settings section; alternate name and icon picker; a notification and a widget in discreet mode | Could not change the icon; not available on this platform |
| Backup (I4) | Create (people, photos, passphrase twice); progress; done; restore (pick file, passphrase, choose people, per-person conflict, progress, done) | Wrong passphrase; damaged file; made by a newer version; not enough storage; passphrases do not match |
| Template packs (J1) | Export (file, QR); import preview; scan | Not a pack; newer version; too large for a QR code; camera not available |
| Health import (J5) | Settings section; rationale screens; pick the person; source list; an imported night beside a manual one | Permission denied; permission revoked; source not installed; not available (desktop) |
| Adaptive pass (J2) | Only the screens the audit finds broken, plus two panes split at a hinge | None |

## 11. Not verified

Everything in this draft. In particular: every P1 assumption in section 1; every candidate in section 8; whether
any model runtime exists for iOS and the desktop JVM that fits KMP-02; whether the shipped drawing engine can
write PDF; whether one cryptography implementation runs on all three platforms; the store rules for health data
and on-device models; all iOS behaviour (no Mac). These move to `docs/UNVERIFIED.md` when the plan is approved.

## 12. Cross-plan notes

Read from `docs/plans/2026-12-05-p2a-logging-insights.md` (part A, also a draft) after this draft was written:

- **`core:network` has two creators.** Part A creates it for E5 (its E5-1) and this plan for G1 (G1-01). Whichever
  feature is built first creates it; the other adds to it. Both ask for the same client (D-1 here, DEP-1 there).
- **The statistics module has two names.** The P1 plan calls it `core:analysis`; part A calls it `core:insights`.
  This plan follows the P1 plan. The plans need one name before any of them is approved.
- **What part A expects from this plan:** the local model as a "parse this text to this schema" call with
  availability states (its XD-1), whether the model takes images (XD-2), the discreet-mode flag for widgets (XD-3),
  the progress ring (XD-5), backup with photos optional (XD-6). `core:llm` must therefore offer a
  schema-constrained call beside free text; G1-02 covers both.
- **What this plan expects from part A:** the widget and lock-screen surfaces of B9 (F4-03, I2-04), D2's lists and
  E4's adherence (F1), and one migration queue across all plans.
- **The P3 plan read an earlier state of this draft.** `docs/plans/2026-12-05-p3-features.md` (its A-P2-6) cites
  `core:crypto` for the `Cipher` capability. This draft now puts `Cipher` in `core:platform`, following the P1
  plan's decision 3. The P3 plan uses `core:analysis`, as this one does.
