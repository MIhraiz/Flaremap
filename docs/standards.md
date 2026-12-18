# Standards

Rules for Flaremap (Kotlin Multiplatform: Android, iOS, desktop JVM). Status: approved by the owner,
2026-11-25; MVI-07 to MVI-12 decided by the owner at the Store-gap gate, 2026-12-02. L10N-01 to L10N-06 were added when the owner accepted ADR 0012, 2026-12-10. Reviews cite rule IDs; a finding without a rule ID is a suggestion.

Order of authority: owner decisions, then `SPEC.md`, `DESIGN_SYSTEM.md` and
`ARCHITECTURE_REFERENCES.md`, then this file, then reference repositories. If two of them
disagree, or a document disagrees with what a library actually offers, stop and ask the owner
(PROC-01). Project instructions live in `AGENTS.md`; architecture decisions in `docs/adr/`; plans
in `docs/plans/`; unverified items in `docs/UNVERIFIED.md`.

## How to read a rule

Each row is: ID, the rule with its reason, how it is checked, source. Check codes:

| Code | Meaning |
|---|---|
| **K** | Konsist test in the architecture-test module. Konsist ships no named rules; each entry is an assertion to write. |
| **M** | Module-dependency check in `build-logic` (also convention-plugin and build-file text checks). |
| **C** | Kotlin compiler or Gradle itself fails the build. |
| **D** | detekt rule. Runs compose-rules too. Until the Phase 4 trial passes, the K or R check listed with it is the gate. |
| **L** | ktlint: formatting, and function and file names. |
| **T** | A named test must exist and pass. |
| **R** | Reviewer looks for the stated thing. |
| **H** | Git hook: `scripts/check-staged.sh`, run by `.githooks/pre-commit` on the staged files and by `.githooks/commit-msg` on the message (enable as `AGENTS.md` says). Fast text checks only; the K, D and L checks stay the full gate. |

Rule names marked "(docs only)" come from the compose-rules documentation and were not
cross-checked in the static-check research. Other detekt and compose-rules names were confirmed
there. Source codes are listed in [Sources](#sources). No source means the rule is an owner rule,
comes from the three documents, or was added during synthesis (DI-02, MVI-08, MVI-09, MVI-12,
the logging wrapper in SEC-01, the baseline clause in KT-02).

## PROC: process

| ID | Rule | Check | Src |
|---|---|---|---|
| PROC-01 | Unclear, missing or contradictory behaviour is put to the owner with options and a recommendation before design or code, because a wrong guess builds the feature twice. | R: every behaviour not in `SPEC.md` traces to a recorded owner answer or an assumption in the ADR. | |
| PROC-02 | A change touching more than three files or a public API has an approved plan first, so direction is agreed before cost is spent. | R: plan in `docs/plans/` or an ADR predates the commits. | |
| PROC-03 | Every plan, ADR and non-trivial delegated brief carries a design check of at most three lines each for patterns (Gang of Four, Kotlin idiom preferred), SOLID and Clean Architecture; the three are considered every time, not applied every time, and "none needed" with a reason is valid. | R: the design check exists and the code matches it. | |
| PROC-04 | No library, Gradle plugin, Gradle wrapper or version is added or changed without owner approval naming artifact, version, purpose and whether it ships in the app; versions are the latest stable, never copied from a reference repository, and a pre-release needs approval by name. | R: version-catalog and wrapper diffs match an approval recorded in an ADR. | |
| PROC-05 | Each change is verified with the narrowest Gradle task that covers it, never a full build, and anything not verified (everything iOS for now) is added to `docs/UNVERIFIED.md`, so claims stay honest. | R: the hand-off names the task run; `UNVERIFIED.md` is current. | |
| PROC-06 | Work lands on `main` only through a pull request on the GitHub repository `MIhraiz/Flaremap`, merged by rebase or fast-forward, never by a merge commit or a squash; the integrator opens and merges the pull requests after review (owner, 2026-12-17). Each commit is one logical change in Conventional Commits form and builds and passes its narrowest check on its own, because a rebase keeps every commit. `main` is protected (pull request required, linear history, no force-push, no deletion) and its history is never rewritten. Work happens on short-lived branches; parallel work runs in git worktrees outside the project folder, each on a `lane/<name>` branch that is rebased onto `main` before its pull request and deleted after the merge (owner, 2026-11-28). | R: `git log` and the pull request; commit scope matches one change; H: the commit message is a Conventional Commit with no AI attribution, and no staged file carries an attribution line. | |
| PROC-07 | Nothing is published online except the repository itself, which is public on GitHub (owner, 2026-12-17); reports, plans, explanations and reviews are files in the repository, never hosted elsewhere. The one named exception: a screen design draft may be made in a hosted design service, using sample data only and never secrets or real health data, and the approved design is exported into `docs/designs/`. | R: no hosted links to project material in docs or commits other than design drafts; an approved design has its export in `docs/designs/`. | |
| PROC-08 | A change is the smallest diff that fixes the root cause in the existing pattern, with no drive-by refactors and no weakened tests (deleted, disabled or loosened assertions). | R: diff contains only the stated change; test diffs do not remove assertions. | |
| PROC-09 | Project docs and files are agent-neutral: instructions live in `AGENTS.md`, with no tool-specific instruction files, folders or syntax, so any person or tool can follow them. | R: file names and doc text. | |

## ARCH: layering

| ID | Rule | Check | Src |
|---|---|---|---|
| ARCH-01 | Dependencies point inward (UI to presentation to data contracts) and are enforced by module boundaries; a domain type or use case is added only where the design check says it earns its cost. | M (MOD-01); R: design check states the decision. | A3 |
| ARCH-02 | Every platform capability (notifications, biometric lock, haptics, camera, file export, health import) is an interface in common code with an explicit "not available" result, so a feature degrades instead of assuming a platform. | T: feature test with the capability fake returning "not available"; R. | |
| ARCH-03 | Fallible data and domain operations return a sealed result; exceptions do not cross a module boundary, so every failure is handled by type. | R: public repository functions return a sealed result or `Flow` of one; T: failure cases. | |
| ARCH-04 | Data entering from outside (import files, network, platform APIs) is parsed and validated into project types at the boundary, so invalid data never reaches state or the database. | T: boundary test with invalid input; R. | |

## MVI: presentation

MVI-07 to MVI-12 were decided by the owner on 2026-12-02 after watching the Store-gap demo: the
candidate fix for each of the six gaps; fail fast was then removed from the app, debug builds included (owner,
2026-12-02; ADR 0003).

Harness tests named below live in `core:mvi` `commonTest` and run against the real `Store`.

| ID | Rule | Check | Src |
|---|---|---|---|
| MVI-01 | Each screen has one immutable State, a data class exposed as a single `StateFlow`, whose `phase: ScreenPhase` field starts as `Loading`; `ScreenPhase` is the one shared sealed interface (owner, 2026-11-28, C17: detekt's `AbstractClassCanBeInterface` rejects a sealed class without a concrete member; behaviour is the same) of `Loading`, `Empty`, `Error` (non-null `ScreenError`: `Offline`, `Unexpected`, or the feature's own sealed failure type implementing `ScreenError.Specific`; ADR 0010) and `Content` (with `isRefreshing`), and no separate loading or error flag or other stored derived value exists beside it, so the UI has one source of truth. | K: each `*State` in an `impl` module is a data class with only `val` members and a `phase` defaulting to `Loading`, and each ViewModel exposes one `StateFlow`; C: exhaustive `when`. | AL |
| MVI-02 | `Error` is used only when there is nothing to show; a failed save or refresh stays in `Content` and is reported by an Effect or a sealed inline error, and a phase change never resets the other State fields, so user input is never wiped. One exception (owner, 2026-12-03, "Show 'removed' screen"; ADR 0010): an item found removed while its detail is shown replaces the content with its removed error and clears the detail, because nothing is left to show. | T: reducer table has "failure partial in `Content` returns `Content`". | |
| MVI-03 | All four phases always exist; a screen passes its content and `onRetry` to the shared screen-state composable, overrides only the loading, empty or error slots it needs, and never writes an empty block for a phase it does not use. | T: the shared composable has a test per phase; R: no empty slot or branch. | KC1 |
| MVI-04 | Intent (user actions plus startup and system events), Partial and the Effect type, if any, are sealed types, and every State, result and model is immutable (`val`, read-only collections), so handling is exhaustive and nothing changes behind the Reducer. | K: sealed; no `var` in `*State`, `*Partial`, `*Intent`, `*Effect` and model packages; C. | |
| MVI-05 | The Reducer is a pure, total, synchronous `(State, Partial) -> State` with no `suspend`, IO, clock or throw, because it is the only state writer. | K: `Reducer` implementations have no `suspend` function and import no coroutine, repository or clock type; T (MVI-06). | BW1 |
| MVI-06 | Every Reducer has a table test over every partial in each phase the screen uses, including no-ops and the `Content`/`Empty` moves when the last item goes or the first arrives, because the compiler does not tie data fields to the phase. | K: each `*Reducer` has a `*ReducerTest`; R: table covers the pairs. | BW2 |
| MVI-07 | The Processor never writes state and never throws: every failure becomes a Partial or an Effect and `CancellationException` is rethrown, so one failure cannot crash or cancel the screen. If a throw escapes anyway, the Store catches it (never `CancellationException`), reports it to `StoreConfig.onFailure` and emits the Processor's `failureOutput(intent, failure)` if it gives one; later intents still run. | T: harness "processor throws"; K: each `*Processor` has a `*ProcessorTest` and declares no `MutableStateFlow`; R: catch blocks. | A5 |
| MVI-08 | A failure in a Processor or Reducer never leaves the Store silently frozen and never crashes the app: later intents still reduce and the failure is reported. A Processor failure always continues (MVI-07). A Reducer failure leaves State unchanged, is reported to `StoreConfig.onFailure` (the app logs it) and the loop continues; the app never rethrows it, debug builds included. Fail fast (`StoreConfig.failFast`, rethrow and stop the Store) is for tests only, so a test fails on a Reducer bug (owner, 2026-12-02). | T: harness "processor throws, next intent reduces" and "reducer throws". | |
| MVI-09 | The Processor reads current state only through the Store's read-only accessor, the `state: () -> S` argument of `process(intent, state)`, never from a snapshot carried in an intent or its own copy, because a stale copy races with reduction. | K: Processor classes have no `var` and no state-typed constructor property; R. | |
| MVI-10 | An Effect is only fire-and-forget UI output that is safe to lose (snackbar text, haptic); anything the user must see or act on is State, in one of two ways: a sealed `notice` field cleared by an Intent (ADR 0010, decision 2), and a screen where two notices can arrive together holds a list of a sealed notice type, gives each a sequence number in the Reducer and removes each by naming that number; or, for a write failure whose end the screen must follow, an Error toast that the Processor sends through `Toaster` and awaits (ADR 0011, decision 8, accepted by the owner on 2026-12-13/14), which `ToastCenter` holds as State. Navigation is never an Effect. A message that stays until closed or carries an action is State; a timed plain message may be an Effect (ADR 0010). The first way fits a message with no wait behind it (a refresh failure, a write that threw); the second fits a write failure whose end changes what the screen shows (the kept choice returns to the stored value when its toast ends). | T: harness "effect without collector is delivered once, not replayed"; R: each Effect type is safe to lose. | A2 |
| MVI-11 | Work that must finish (save, delete, export) runs in the repository on the injected application scope, not the Store scope, because the Store is cancelled when its entry leaves the back stack. Its failure after the caller left shows a toast with Retry; screen-scoped work the user is about to abandon asks for confirmation first, and a failure toast shows if the user leaves anyway (owner, 2026-12-03; plan section 0, items 11 and 12). That a cancelled database write is certain not to be applied is unverified (`UNVERIFIED.md`). | T: harness "cancel mid-save, write completes". | A5 |
| MVI-12 | Every Intent that can repeat has a declared policy (collect once, cancel previous, or submission order), so observation flows are not duplicated and conflicting actions on one entity apply in order. The Store takes `policy: (I) -> IntentPolicy`, an exhaustive `when` per screen returning `Concurrent`, `Once(key)`, `Latest(key)` or `Ordered(key)`. | T: harness "repeated observe intent, one subscription"; a test per ordered screen; K: a feature function returning `IntentPolicy` is a `when` over the intent without `else`, and a `StoreLogic` gets its policy as a function reference. | |
| MVI-13 | Initial state and startup intents are constructor parameters, never hardcoded in `init`, so restoration and tests can start anywhere. | T: Store test starts from a non-default state; R. | |
| MVI-14 | A screen composable takes `(state, onIntent, modifier)` only; one entry wrapper per screen owns the ViewModel and collects state and effects, if any, and no ViewModel, Store, Processor or Navigator is passed below it. | K: parameter types of `*Screen` functions; D: `ViewModelForwarding`, `ViewModelInjection`. | A6, CR |

## NAV: navigation

| ID | Rule | Check | Src |
|---|---|---|---|
| NAV-01 | Routes are `@Serializable` classes in the feature's `api` module that carry only ids and small values, so the back stack can be saved and features load from the source of truth. | K: `NavKey` implementers are `@Serializable`, in an `api` package, with primitive or id parameters. | A4, A3 |
| NAV-02 | Each feature declares one `<Feature>Navigation` interface in `api`, with methods named for what the user wants (`openDetail`, `back`); only the app module implements it, making the app the single map of how features connect. It may also expose read-only navigation state as a `Flow` of ids (for example the item whose detail is open), never routes or the back stack (owner, 2026-12-03; ADR 0010). | K: implementers of `*Navigation` are in the app module, except one recording `Fake<Feature>Navigation` per feature for tests; R: Processor tests assert on the fake, and a `String` or number a `*Navigation` member carries is an id, not an encoded route or stack; K: the members of a `*Navigation` interface are only functions that return nothing and take ids or small values, and `val` properties typed `Flow<T>` of an id or a small value (no `var`, no suspend function, no nested declaration). | |
| NAV-03 | Only the Processor navigates, through its injected `<Feature>Navigation`; composables receive no navigation callbacks, routes or `Navigator`, and `impl` code never imports `Navigator`. | K: no `Navigator` import in `feature` modules; `*Screen` parameters (MVI-14). | |
| NAV-04 | There is one DI-provided `Navigator` (an interface in `core:navigation`), and navigation calls are moved to the main dispatcher inside the app-module implementation, whatever dispatcher the Processor ran on. | T: Navigator test called from a non-main test dispatcher. | |
| NAV-05 | Each ViewModel is scoped to its navigation entry, and after its scope is cancelled a Store neither navigates nor writes state, so a screen that left the back stack cannot act. | T: harness "dispatch after cancel does nothing"; R: the ViewModel-store decorator is on every `NavDisplay`. | A4 |
| NAV-06 | A back names the entry it leaves and pops only if that entry is on top when the change runs: the host names the top it read, a scene its own entry, and a `<Feature>Navigation` method that leaves a screen is implemented as a pop of that screen's route only, or of it and the screen directly under it that opened it when both are on top as named (S806: a saved new illness's editor and the templates). One such method per screen. | T: two leaves of one entry queued before the main dispatcher runs give one pop; R: no `goBack()` call in `:composeApp` outside `AppNavigator`, and `goBackIf` called only by the `goBackFrom` functions in `AppNavigator.kt` (S640; the third, which also pops the screen under, S806). | A4 |

## MOD: modules

| ID | Rule | Check | Src |
|---|---|---|---|
| MOD-01 | A feature `impl` depends only on its own `api` and `core:*`; only app modules depend on `impl`; `core:*` never depends on a feature; any exception needs an ADR. | M: build fails on a forbidden project dependency; K: `core:model` uses only the standard library and its own package, and `core:ui` names nothing in `core:data` (ADR 0001 `core:model` amendment; ADR 0009). | A3, TB2 |
| MOD-02 | An `api` module holds only routes, the navigation interface and contract types: no Compose UI, DI definitions or repositories, so it stays cheap to depend on. | M: the `api` convention plugin applies no Compose or DI plugin. | TB2 |
| MOD-03 | Library modules use explicit API mode and `impl` declarations are `internal` unless DI or the app module needs them, to keep the public surface small. | C: explicit API mode; K: public declarations in `impl` are on an allowlist. | A3 |

## DI: dependency injection

| ID | Rule | Check | Src |
|---|---|---|---|
| DI-01 | Koin definitions use annotations through the Koin Compiler Plugin, applied with compile safety on in every module that declares definitions, because a module without it is invisible to graph checks. | M: a module with Koin annotations applies the convention plugin. | K1 |
| DI-02 | Classes receive dependencies through their constructor; `KoinComponent`, `get()` and `inject()` appear only at composition roots and entry wrappers, so every class can be built with fakes. | K: `KoinComponent` and Koin lookup imports only in allowlisted files. | |
| DI-03 | A Koin definition provides a non-generic named class or interface, never a typealias of a generic type, because Koin keys a definition by the erased class and two Stores would replace each other. Each Store is its own class implementing the shared `StateStore` interface of `core:mvi`, and builds its own scope from the injected dispatchers (KT-05) (owner, 2026-12-07). A Store is bound to its own class only (`@Single(binds = [])`), and a lookup uses that class, never `StateStore<` or `Store<`. | K: no `typealias ... = Store<`; every `@Single`, `@Factory` or `@Scoped` function declares its return type, and it has no type arguments; no Koin lookup with a `StateStore<` or `Store<` type argument in production code. T: no Store answers to `StateStore`. | |

## KT: Kotlin

| ID | Rule | Check | Src |
|---|---|---|---|
| KT-01 | No `!!`; model absence in the type. | K: no `!!` in source text; D: `UnsafeCallOnNullableType` (needs type resolution; JVM and Android tasks only); H: `!!` in staged Kotlin code. | |
| KT-02 | No `@Suppress`, `@SuppressWarnings`, baseline file or compiler flag that silences a diagnostic; the exceptions are Room's `expect` database constructor file, limited to the one suppression its setup needs, and single files allowlisted by an ADR that proves there is no alternative. `@OptIn` at the use site of an experimental API is allowed inside `core:designsystem` and in tests. | K: no `Suppress` annotation outside the allowlist, and `@OptIn` only in `core:designsystem` and in test source sets; M: `freeCompilerArgs` and compiler-argument opt-ins only in convention plugins; D: `ForbiddenSuppress`; H: a `Suppress` annotation outside the KT-02 allowlist, an import alias of `Suppress`, a baseline file (named `detekt-baseline*.xml`, `lint-baseline*.xml` or `baseline.xml`; a Material icon such as `baseline_arrow_back_24.xml` is not one) and the word `baseline` in a `build.gradle.kts` file; Konsist stays the full gate for the exact suppression id. | |
| KT-03 | No `Any` or `Any?` as a parameter, return or property type used as an escape hatch. | K: declared types are not `Any`, outside an allowlist. | |
| KT-04 | No empty `catch`, and a broad catch (allowed only at the KT-08 last-resort boundaries) rethrows `CancellationException`, because swallowing it breaks cancellation. The one exception (owner, 2026-12-02): the Store's synchronous Reducer call reports a `CancellationException` as `StoreFailure.InReducer` (under fail fast it rethrows it wrapped) and does not rethrow it as is, because a non-suspending Reducer cannot receive a real cancellation and passing it on would silently freeze the Store. | D: `EmptyCatchBlock` with its default name allowance removed; R until approved; H: an empty `catch` block. | A5 |
| KT-05 | Dispatchers, coroutine scopes and clocks are injected; `Dispatchers.*` and `Clock.System` appear only in DI modules and `GlobalScope` nowhere, so tests are deterministic. | K: those references only in DI files; D: `GlobalCoroutineUsage`, `InjectDispatcher` (type resolution); H: the same references in staged Kotlin code, read against the same allowlist. | A5 |
| KT-06 | Data and domain APIs expose `suspend` for one-shot calls and `Flow` for change over time, and no public member exposes a mutable flow or collection. | K: no public `Mutable*` type; K: repository return types. | A5 |
| KT-07 | Time uses `kotlin.time.Instant` and an injected `kotlin.time.Clock`; stored times are an instant plus a time zone, and local dates are computed with an explicit zone. | K: no `kotlinx.datetime.Instant` or `kotlinx.datetime.Clock` import. | TI |
| KT-08 | Catch specific exceptions and handle each one as it needs (owner, 2026-12-03: "never catch generic exception we catch specific exceptions so we can handle each one as appropriate as possible so we don't pass unexpected throws with no proper handling"). No `catch` of `Throwable`, `Exception`, `RuntimeException` or `Error` (nor detekt's other default names: `ArrayIndexOutOfBoundsException`, `IllegalMonitorStateException`, `IndexOutOfBoundsException`, `NullPointerException`), no typealias of them, and no catch-all through `runCatching`, `recoverCatching`, `mapCatching`, an unfiltered Flow `catch`, a `CoroutineExceptionHandler`, or a `retry` or `retryWhen` whose predicate does not test specific types. A Flow `catch` that catches specific types is allowed: its first statement rethrows everything but one type (`if (failure !is IOException) throw failure`), or its whole body is one `when (failure)` whose conditions are positive `is` tests of specific types and whose last branch is `else -> throw failure`. Last-resort boundary (owner, 2026-12-03): a truly unknown error is caught only at a few named top-level boundaries. There, after every specific type, a last-resort branch logs the error and shows the generic unknown-failure message (UI-16), or on a non-UI path falls back safely; it never crashes and never swallows silently. Everywhere else catches specific types only. The boundaries, each listed with its number of catch-alls in `ALLOWED_CATCH_ALL` (ADR 0009): the Store's three catch points (`core/mvi/.../Store.kt`); the reduced-motion flow (`composeApp/.../DesktopSystemReducedMotion.kt`: `orNoPreference` and the file watch's `orUnwatched`, each logging and falling back to no preference or to the regular reads); the debug crash feed (`composeApp/src/commonDebugTools/.../CrashFeed.kt`: it passes a `CancellationException` on, and otherwise drops the record and logs without the cause; owner, 2026-12-04, ADR 0010). The Store test's handler, which collects what fail fast throws, is listed too. `ApplicationScope`'s lost-failure path (an `invokeOnCompletion` handler; it catches `CancellationException` only), the crash hooks (uncaught-exception handlers, which catch nothing) and the logging sink (`IOException` only) need no entry. Throw specific types too. | K: no generic `catch` clause or typealias, `Result` catch-all, unfiltered or non-trailing Flow `catch`, `CoroutineExceptionHandler` or unspecific `retry` outside the allowlist, import aliases resolved, and each allowlisted file has exactly its recorded count; D: `TooGenericExceptionCaught` (detekt's eight default names, tests included, no name allowance), `TooGenericExceptionThrown`; H: a bare generic `catch` clause or a typealias of a generic type anywhere, boundary files included (the boundaries catch through `runCatching`, Flow `catch` or a handler, never a bare generic clause), an import alias of a checked name, and outside the allowlist `runCatching`, `recoverCatching`, `mapCatching`, `CoroutineExceptionHandler` and a Flow `catch` without a trailing lambda. | |

## KMP: multiplatform

| ID | Rule | Check | Src |
|---|---|---|---|
| KMP-01 | Code lives in `commonMain` unless it calls a platform API, and common source sets import nothing from `java.*`, `javax.*` or `android.*`. | K: `scopeFromSourceSet("commonMain")` import assertion; R: each platform file names the API it needs; H: a `java`, `javax` or `android` package in a `common*` source set. | |
| KMP-02 | Platform differences are interfaces in common code, implemented by annotated classes in the platform source sets of `:composeApp` that Koin finds by scanning; `expect`/`actual` is used only for Room's database constructor, the migration test helper in `core:data` tests (ADR 0006), and where an ADR shows an interface cannot work. | K: `expect` declarations only on the ADR allowlist; a platform class that implements a common interface is annotated for scanning and lives in `:composeApp`. | HX2 |
| KMP-03 | Targets and source sets are configured only in convention plugins, using the default hierarchy template (no manual `dependsOn`) and the `kotlin { android { } }` block, with the Android app in its own module. | M: no `dependsOn(` or `androidLibrary` in module build files. | HX1, AKP |
| KMP-04 | The desktop target has a main-dispatcher artifact (`kotlinx-coroutines-swing`) at runtime, because `Dispatchers.Main` throws without one. | M: convention plugin adds it; T: desktop smoke test. | DM |

## DATA: storage

| ID | Rule | Check | Src |
|---|---|---|---|
| DATA-01 | Room entities, DAOs and the database are declared in `commonMain` and use `BundledSQLiteDriver` with a query context from the injected dispatcher, so every platform runs the same SQLite. | K: `@Entity`, `@Dao`, `@Database` declarations are in `commonMain`; R: builder. | RK |
| DATA-02 | Every DAO function is `suspend` or returns a `Flow`. | K: functions of `@Dao` types. | RK |
| DATA-03 | The schema changes only through migrations, because a destructive fallback deletes the user's health history: schema export is on, the exported JSON is committed, every version bump ships a migration with a test, and `fallbackToDestructiveMigration*` is never called. Before the first public release the schema stays at its current version and is edited in place, with the exported JSON regenerated in the same commit and no migration (owner, 2026-12-05); from the first release every change is a version bump with a migration. | R: version bump, schema JSON and test appear in one commit; K: no destructive-fallback call in source text; M: `checkRoomSchema` fails when the schema directory is missing, the current version's JSON is missing or a database turns the export off; `checkBuildFile` fails a module build-file line that contains "room" (any case) or a word starting with "ksp", other than `id("flaremap.room")`, and in the root build file only a line with `apply false` may name either plugin; `checkModuleRules` fails a module that uses `androidx.room` (as text) or applies the KSP or Room plugin without `flaremap.room`, which sets the schema directory; H: `fallbackToDestructiveMigration*` in staged Kotlin code. | RM |
| DATA-04 | Every record entity carries a `personId` and every query is scoped to a person, so hidden people cannot leak. | K: `@Entity` classes have `personId`, outside an allowlist; R: DAO queries. | |

## UI: Compose

| ID | Rule | Check | Src |
|---|---|---|---|
| UI-01 | Colour, type, shape, size and spacing come from theme tokens on the 2dp grid (owner, 2026-11-30; it was 4dp); raw `Color(...)`, `.dp`, `.sp` and shape literals appear only in `core:designsystem`. | K: no such literal or import outside `core:designsystem` (text assertion); D: `MagicNumber` (hex literals only). | |
| UI-02 | Features use project components from `core:designsystem` (such as `AppButton`, with `PrimaryAppButton` and `SecondaryAppButton` added when a screen needs them), never Material components directly, including basics such as `Text`, `Icon` and `Scaffold`, so styling and alpha changes stay in one module; Material 2 is not used. | K: no `compose.material3.` or `compose.material.` import outside `core:designsystem`. | |
| UI-03 | All user-visible text, including content descriptions, comes from the module's strings object as the L10N rules say (ADR 0012), never from a literal or a string resource, and numbers and dates go through the formatter as `SPEC.md` J4 says: month and weekday names from the app's strings, the first day of the week and the 12 or 24 hour clock from the device, Western digits. | K: no string literal passed to `Text(` or `contentDescription`, widened by L10N-03; R. | |
| UI-04 | Icons and illustrations are vector drawables converted from SVG in `composeResources/drawable`, with literal values only; no icon library or icon font is a dependency. Platform app icons in the shells (Android launcher, iOS icon set, desktop window and packaging icons) are raster where the platform requires it; this rule covers `composeResources`. | M: no icon artifact in the catalog; M: drawable XML contains no resource reference. | RU |
| UI-05 | Layout uses start and end only (no left, right or absolute variants), and directional icons mirror in code from the layout direction. | K: no `Left`, `Right` or `absolute` layout API in source text; RTL preview; H: the same left and right names in staged Kotlin code. | |
| UI-06 | Every screen renders its phase through the shared screen-state composable in `core:ui`, whose `when` is exhaustive with no `else`: loading (shown after a short delay, so a fast load does not flash), empty, error, and offline where the screen fetches. | C; K: no `else` branch in a `when` over `ScreenPhase`; R. | |
| UI-07 | Every screen has a private preview fed by a parameter provider built on the `core:designsystem` base and wrapped in `AppPreview`: light, dark, 200% font, right-to-left and Compact density (light) for the screen's primary state, light and dark for each other state. Preview values are State data classes; no ViewModel is built in a preview. | K: each `*Screen` file has a private preview whose `@PreviewParameter` names a concrete class, either a feature-owned subclass of the `core:designsystem` base provider or, for a stateless component, the design system's own concrete provider, never the abstract base, and whose body calls `AppPreview`. | CP |
| UI-08 | Composables follow the Compose API shape: an optional `modifier` applied once at the root, required parameters first, state hoisted to the caller, no mutable types as parameters, one emitted layout node. | R: hoisting; D: `ModifierMissing`, `ModifierWithoutDefault`, `MutableParams`, `MutableStateParam`; docs only: `ParamOrder`, `MultipleEmitters`, `ModifierNotUsedAtRoot`. | CR |
| UI-09 | Layout adapts from the window size class read once near the root and from Navigation 3 scenes, never from device type or platform checks. Input type (pointer or touch) and the Display size setting may choose sizes, through an injected interface, but never layout; both are read only at the window root and inside `core:designsystem`, which provides the density, never in feature code (owner, 2026-12-02; desktop density review b1), except: the toast close button shows on every toast at Compact density (owner, 2026-12-07). | R: no platform or device branch in layout code; no input-type or density reads outside `core:designsystem` and the window root. | WS |
| UI-10 | A screen has one primary action: one filled primary button, the rest tonal. | R: previews. | |
| UI-11 | A destructive action asks for confirmation or offers undo, and the pending-undo offer is State, not an Effect, so it cannot be lost. The offer ends only on Undo, on its dismissal with the close button (Escape does not close a toast: owner, 2026-12-17), on a person switch, when a newer undoable action replaces it (the older removal stands) or when the process ends; moving between screens does not end it, and a swipe does not dismiss it (owner, 2026-11-30; design review 17-b2, 17-b3). The owner of a cross-screen undo offer (a store above the screens) is decided in the toast host's plan, with its design check (PROC-03). | T: Processor and Reducer tests for the confirm or undo path. | A2 |
| UI-12 | User input is kept when a save fails and when the screen is recreated (rotation, window resize); the field holds its own text, filled from State once when content first loads, and one shared debounce constant copies it to State. State stores the text unmodified (trimming and normalizing happen on save), and submit, including the keyboard action, is disabled (shown as disabled or loading, and ignoring taps) while any field differs from State or State is invalid. | T: "failed save keeps input", "submit disabled until typed text reaches State"; R: debounce only in the shared text field. | |
| UI-13 | A screen matches its approved design exactly and lists deviations; with no design, the layout and states are proposed as a draft (local, or hosted under PROC-07) and approved before coding. The brief asks for motion where it improves the screen and suits it, without overdoing it, and reduced motion still applies (A11Y-06). | R: design reference in `docs/designs/` and deviation list in the plan. | |
| UI-14 | Copy is 1 to 3 word labels and one-line insights, and never uses guilt, failure or loss wording about missed logging. | R: diff of the `English*Strings` and `Arabic*Strings` files. | |
| UI-15 | A container that holds text or other scalable content never gets a fixed height; its height comes from its content plus padding, and where a minimum is needed (touch targets, list rows) it uses a minimum height. Fixed sizes are only for content that does not scale: icons, images, avatars, dividers and indicators. | R: the 200% preview (UI-07); K (partial) from C28. | |
| UI-16 | Errors are specific: each failure the user can see has its own message, the message names that failure and the action fits it (owner, 2026-12-03, proof slice review b5, quoted there). A generic message is only for an unknown failure, a failure the code has no kind for, such as an unexpected exception; the rule applies to screens and to design reviews, which check that every failure a design shows has its own wording and action (reviewer's wording of the owner's direction, owner confirmed, 2026-12-03). | R: diff of the `English*Strings` and `Arabic*Strings` files; design review; T: Reducer tests map each failure kind to its own State; K (C34 step 22, ADR 0010): a feature module that declares a `ScreenError.Specific` subtype builds its error slot through the `core:ui` helper. | |
| UI-17 | Every `core:designsystem` component wraps Material 3 components and customises them only through their parameters, the theme and their slots; nothing Material 3 already provides is hand-built. Where a Material 3 component cannot meet a design value, the gap is recorded in `docs/UNVERIFIED.md` or taken to the owner, and no replacement is written (owner, 2026-12-04: "note that all components should be the m3 components we build nothing ourselves we only customize them"). | R: each component names the Material 3 component it wraps. | |

## L10N: localization

Owner, 2026-12-07 and 2026-12-10 (ADR 0012): every text is built from Kotlin strings classes, one object per language
and module, chosen by the app language; nothing is hardcoded and no string resource is used. The checks below are
written by the steps of `docs/plans/2026-12-10-localization.md` and bind from the step that adds each.
Since that plan's step L10 (2026-12-12) every K, M and H check below binds in every module; the list of modules not yet moved that
excused some of them is deleted. The hook checks are written in that plan's step L2, which adds their **H** entries here.

| ID | Rule | Check | Src |
|---|---|---|---|
| L10N-01 | All user-visible text, spoken names included, comes from a module's `*Strings` object. No string or plural XML exists under any `composeResources/values*` folder, and no code uses `Res.string`, `Res.plurals`, `stringResource`, `pluralStringResource`, `getString`, `getPluralString` or the `StringResource` types of Compose resources. The one exception is each language's own name in its own script, a constant of `AppLanguage` in `core:localization` (`AppLanguage.kt`; owner, 2026-12-10). Drawables, fonts and files stay Compose resources (UI-04); the Android app label and the iOS bundle name stay platform files. | M: `flaremap.checks` fails on any file under `src/*/composeResources/values*/`; K: an import of those names from `org.jetbrains.compose.resources` (a wildcard or aliased import included), and `Res.string` or `Res.plurals` in source text, tests included; H: a staged path under `src/*/composeResources/values*/`, and the same qualified names, wildcard import, `Res.string` or `Res.plurals` in staged Kotlin code, tests included. | |
| L10N-02 | A module with text has exactly one sub-object: one `<Module>Strings` interface whose members have no default body, exactly one `English<Module>Strings` and one `Arabic<Module>Strings` object, and one selector built on `pick`; in a feature they live in `impl`, never in `api`. The interface may group its members into parts, each a nested interface that both objects implement (the app module's holds the shell and the crash screen). A part is not named `*Strings` (the crash part is `ShellStrings.Crash`), so the check counts only the module interfaces. A language is never chosen with an `else` branch. `AppStrings` in the app module has exactly one property per module, typed by that module's interface. | C: an unimplemented member, a missing `pick` value or a missing `AppStrings` argument; K: no default bodies, the two implementations, no `else` in a `when` over `AppLanguage`, one `*Strings` interface per module, and every one is a property type of `AppStrings`. | |
| L10N-03 | No hardcoded user-facing text: outside the `English*Strings` and `Arabic*Strings` files and tests, production code passes no string literal with a letter as a text or spoken-name argument, and holds no Arabic-script character; the one exception is `AppLanguage.kt` in `core:localization`, which holds each language's own name in its own script (owner, 2026-12-10). Fake data that stands for app-written text (preview samples, the demo's items) is text and follows the same rule. | K: the UI-03 assertion, widened to a literal with a letter as a named text argument of every function and class of `core:designsystem` and `core:ui` that has a `String` parameter of a listed text name; K: an Arabic-script character outside `Arabic*Strings` files, `AppLanguage.kt` and tests; H: the same, read from the raw text of staged Kotlin; R for what a text check cannot follow (a literal passed through a variable, a constant or a model field). | |
| L10N-04 | A text with a count or a value is one interface function with typed parameters, never a format string; plural forms go through the language's helper in `core:localization` with every form given (six for Arabic); numbers are Western digits; a value the app did not write (a name, a time, a unit) is wrapped in bidirectional isolates inside the language object; callers never join translated pieces. | C: required forms; T: the plural table test and the isolate test in `core:localization`; R: no `+` or template around a strings call. | |
| L10N-05 | Text chosen outside composition (a toast, a notification) is a `LocalizedText` resolved where it is shown; its implementers are objects, enum entries or data classes, so equal messages are equal. State, Intent, Partial and Effect types hold no text taken from a strings object, except data the screen shows as content: sample items (previews, the demo) and names copied into the user's own records. | K: implementers of `LocalizedText`; K: no `*Strings` type or selector call in a class, interface or object named `*State`, `*Intent`, `*Partial`, `*Effect` or `*Reducer` (nested ones and direct subtypes included, wherever declared); R. | |
| L10N-06 | Built-in data (illness templates, starter tags, trackers) carries keys, not names; each key maps to an enum at the parser, and every key has a text in every language. Text the user typed is never translated: a name copied from a template stays as created, and a starter tag follows the app language only until someone renames it (owner, 2026-12-10). | C: a `when` over each key enum with no `else`; T: every key in each built-in file parses, and an unknown key is refused. | |

## A11Y: accessibility

| ID | Rule | Check | Src |
|---|---|---|---|
| A11Y-01 | Every interactive element has a touch target of at least 48 x 48dp, even when it looks smaller; at Compact density (chosen automatically with a pointer, or by the Display size setting) the minimum is 40 x 40dp; at Default it is 48 x 48dp (owner, 2026-12-02; desktop density review b2). Owner exception (2026-11-30): the toast's "Undo" action is 40dp high (`DESIGN_SYSTEM.md` section 12); it has a critical owner test in `UNVERIFIED.md`. | R: components come from `core:designsystem`, which enforces the minimum; T: design-system component test. | |
| A11Y-02 | Text contrast is at least 4.5:1, and large text and meaningful graphics at least 3:1, in light and dark; a new colour pair is added only with its contrast checked. | T: contrast test over the token pairs in `core:designsystem`. | |
| A11Y-03 | Icon-only controls have content descriptions, custom controls set a role and state description, and charts carry a text summary, because screen readers read semantics, not pixels. | T: semantics assertion per custom component; R. | AX |
| A11Y-04 | Meaning is never carried by colour alone: severity has shape and number, selection a ring or pill, status a label. | R: previews. | |
| A11Y-05 | Screens work at 200% font: text is in `sp`, text containers have no fixed height, and content reflows without clipping. | R: the 200% preview (UI-07); T: where a UI test exists. | SC |
| A11Y-06 | Reduced-motion and flare mode remove morphs and spatial springs, leaving cross-fades. | R: animations go through the `core:designsystem` motion wrapper; T: wrapper test. | |

## TEST: testing

| ID | Rule | Check | Src |
|---|---|---|---|
| TEST-01 | Tests use fakes, never a mocking library. Common tests live in `commonTest` and run on JVM and iOS, never as Android tests; a test of one platform's own code (Android, iOS or desktop) lives in that platform's test source set. Android host tests are switched on in `flaremap.kmp.library` with their own source-set tree, so they hold Android-specific tests only. The debug tools' own tests are common tests in `composeApp/src/commonDebugToolsTest`, which joins `commonTest` only while the debug-tools flag is on (owner, 2026-12-04; ADR 0010). Any other test that cannot be common is a named exception in an ADR (known so far: the Konsist module, ADR 0009, and `build-logic`'s own tests of its tasks' pure logic, in `build-logic/src/test`, owner, 2026-12-18, ADR 0013); Room migration tests are common too. | M: no mocking artifact in the catalog; K: a test file is in `commonTest` or `commonDebugToolsTest`, or in a platform test source set (`androidHostTest`, `androidDeviceTest`, `ios*Test`, `jvmTest`), or is a named exception; R: a test in a platform source set tests that platform's own code (`jvmTest` also holds the migration test helper's JVM actual); H: an import of a mocking library (MockK, Mockito, Mokkery, Mockative, EasyMock, PowerMock) in staged Kotlin code. | A1 |
| TEST-02 | Coroutine tests use `runTest` with a test dispatcher that shares one scheduler and is injected into the class under test; no real delays. | R: no `delay` on a real dispatcher and no `Dispatchers.IO` or `Dispatchers.Default` in tests. | A5 |

## BUILD: build

| ID | Rule | Check | Src |
|---|---|---|---|
| BUILD-01 | Shared build configuration lives only in convention plugins under `build-logic` and one version catalog; module build files hold no version literals and no `allprojects`, `subprojects` or `afterEvaluate`. | M: text check of build files. | GB |
| BUILD-02 | The configuration cache is on and stays on. | C: enabled in `gradle.properties`; the build fails on cache problems. | GC |
| BUILD-03 | Code generation uses KSP or a compiler plugin, never kapt. | M: the kapt plugin is not applied; H: kapt (plugin id, `kapt(` dependency) in a staged `.kts` file. | |
| BUILD-04 | Static checks are wired through convention plugins so every module gets them, and no module disables or relaxes one. | M: check configuration only in `build-logic`, and for ktlint in the root `.editorconfig`. | |
| BUILD-05 | The Kotlin serialization compiler plugin and `kotlinx-serialization-core` come only from `flaremap.serialization`, which applies both together, and every module that uses serialization applies it, so neither can be forgotten or drift from the other (owner, 2026-11-26). | M: `checkModuleRules` fails a module whose Kotlin files under `src` contain `@Serializable` or `kotlinx.serialization` (as text, comments included) without the convention plugin, or that applies the compiler plugin without it; `checkBuildFile` fails a module build-file line that contains "serialization" in any case, comments included, other than `id("flaremap.serialization")`; in the root build file only a line with `apply false` may name the plugin. | |

## SEC: privacy

| ID | Rule | Check | Src |
|---|---|---|---|
| SEC-01 | Logs, diagnostic output and commits carry no secrets, health data, names or notes from callers, only ids and types; exception messages are written only through the `core:logging` masker (ADR 0008: emails and numbers masked; names cannot be masked by pattern and are a review item). The one exception: Compose's default desktop window error dialog, which shows a crash's raw message before the app closes (owner, 2026-12-03: "Keep Compose's dialog"; ADR 0010). | K: Kermit imports only in `core:logging`, and no `println` or platform log call outside it; T: redaction tests in `core:logging`; R: logged arguments; diff; H: secret files (`.env`, keystores, private keys) and secret-shaped text in staged files. | |
| SEC-02 | Nothing leaves the device unless the user opts in; network code exists only in `core:network` once a feature needs it, and a reporting SDK only in its own module once the owner approves one. | M: no network or reporting artifact outside those modules. | |

## Tool coverage

| Tool | Status | Rules |
|---|---|---|
| Kotlin compiler, Gradle | In use | MVI-01, MVI-04, MOD-03, UI-06, BUILD-02, L10N-02, L10N-04, L10N-06 |
| Module-dependency check (`build-logic`) | Approved | ARCH-01, MOD-01, MOD-02, DI-01, KT-02, KMP-03, KMP-04, DATA-03, UI-04, TEST-01, BUILD-01, BUILD-03, BUILD-04, BUILD-05, SEC-02, L10N-01 |
| Konsist tests (JVM test module) | Approved: `com.lemonappdev:konsist:0.18.1` | MVI-01, MVI-04 to MVI-07, MVI-09, MVI-12, MVI-14, NAV-01 to NAV-03, MOD-01, MOD-03, DI-02, DI-03, KT-01 to KT-03, KT-05 to KT-08, KMP-01, KMP-02, DATA-01 to DATA-04, UI-01 to UI-03, UI-05 to UI-07, UI-16, TEST-01, SEC-01, L10N-01 to L10N-03, L10N-05 |
| detekt with compose-rules | Approved: `dev.detekt` 2.0.0-alpha.6 and `io.nlopez.compose.rules:detekt:0.6.8`. In use from C12: `detektAll`, settings in `build-logic/detekt.yml` (ADR 0009); iOS-only source sets run without type resolution | KT-01, KT-02, KT-04, KT-05, KT-08, MVI-14, UI-01, UI-08 (each has a Konsist or reviewer gate meanwhile) |
| ktlint | Approved: `io.github.ktlint.core:ktlint-cli:2.0.0-ALPHA-5`, run by a `build-logic` task | formatting |
| Tests (`commonTest`, harness in `core:mvi`) | In use | ARCH-02 to ARCH-04, MVI-02, MVI-03, MVI-06 to MVI-08, MVI-10 to MVI-13, NAV-04 to NAV-06, KMP-04, UI-11, UI-12, UI-16, A11Y-01 to A11Y-03, A11Y-06, L10N-04, L10N-06 |
| Git hooks (`scripts/check-staged.sh`, run by `.githooks/pre-commit` and `.githooks/commit-msg`) | In use | KT-01, KT-02, KT-04, KT-08, SEC-01, PROC-06, L10N-01, L10N-03 |
| Reviewer only | | PROC-01 to PROC-05, PROC-07 to PROC-09, TEST-02, UI-09, UI-10, UI-13 to UI-17, A11Y-04, A11Y-05 |

The Konsist assertions listed above are written and run in `:architecture-tests` (C07, C28, C33), text-based ones
included; what each cannot see is listed in ADR 0009 and in `docs/UNVERIFIED.md`. detekt type-resolution rules cover `commonMain`
through the JVM and Android compilations, and do not run on iOS-only source sets (ADR 0009).

## Sources

Only pages that were opened during research are listed.

| Code | Source |
|---|---|
| A1 | https://developer.android.com/topic/architecture/recommendations |
| A2 | https://developer.android.com/topic/architecture/ui-layer/events |
| A3 | https://developer.android.com/topic/modularization/patterns |
| A4 | https://developer.android.com/guide/navigation/navigation-3/save-state |
| A5 | https://developer.android.com/kotlin/coroutines/coroutines-best-practices |
| A6 | https://developer.android.com/topic/architecture/ui-layer/stateholders |
| AKP | https://developer.android.com/kotlin/multiplatform/plugin |
| AX | https://kotlinlang.org/docs/multiplatform/compose-accessibility.html |
| BW1 | https://raw.githubusercontent.com/bitwarden/android/cbcf887/ui/src/main/kotlin/com/bitwarden/ui/platform/base/BaseViewModel.kt |
| BW2 | https://raw.githubusercontent.com/bitwarden/android/cbcf887/docs/STYLE_AND_BEST_PRACTICES.md |
| CP | https://kotlinlang.org/docs/multiplatform/compose-previews.html |
| AL | https://newsletter.androidlead.com/p/sealed-vs-data-class-for-state-design |
| KC1 | https://github.com/JetBrains/kotlinconf-app/blob/146e891c150c/app/shared/src/commonMain/kotlin/org/jetbrains/kotlinconf/utils/ErrorLoadingContent.kt |
| CR | https://mrmans0n.github.io/compose-rules/rules/ |
| CLDR | https://www.unicode.org/cldr/charts/latest/supplemental/language_plural_rules.html (Arabic and English cardinal rules, opened 2026-12-11 for plan step L1 of `docs/plans/2026-12-10-localization.md`) |
| DM | https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines/-dispatchers/-main.html |
| GB | https://docs.gradle.org/current/userguide/best_practices_general.html |
| GC | https://docs.gradle.org/current/userguide/configuration_cache.html |
| HX1 | https://kotlinlang.org/docs/multiplatform/multiplatform-hierarchy.html |
| HX2 | https://kotlinlang.org/docs/multiplatform/multiplatform-expect-actual.html |
| K1 | https://insert-koin.io/docs/setup/compiler-plugin |
| RK | https://developer.android.com/kotlin/multiplatform/room |
| RM | https://developer.android.com/training/data-storage/room/migrating-db-versions |
| RU | https://kotlinlang.org/docs/multiplatform/compose-multiplatform-resources-usage.html |
| SC | https://developer.android.com/develop/ui/compose/accessibility/scalable-content |
| TB2 | https://raw.githubusercontent.com/thunderbird/thunderbird-android/2d88129/docs/architecture/module-structure.md |
| TI | https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.time/-instant/ |
| WS | https://developer.android.com/develop/ui/compose/layouts/adaptive/use-window-size-classes |
