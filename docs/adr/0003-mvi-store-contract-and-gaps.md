# 0003: MVI Store contract and the six Store gaps

- Status: Accepted for the State shape (`phase: ScreenPhase`, starts `Loading`, shared composable,
  no `Nothing`-based generic state) and for "no MVI library". Accepted for the six gap fixes at the
  gate, 2026-12-02 (MVI-07 to MVI-12; see "Gate decision"). The final signatures are proven in C29
  to C31.
- Date: 2026-11-25
- Rules: MVI-01 to MVI-14, NAV-05, KT-04, KT-05, TEST-02.

## Context

`ARCHITECTURE_REFERENCES.md` has an uncompiled Store sketch with six open gaps. The owner decides
each one after watching it fail and then pass. Nothing may be built on an undecided part.

## Decision

### Gate decision (owner, 2026-12-02)

After watching the demo the owner chose the candidate for all six gaps ("yes use the candidate"), and
accepted the main session's recommendations ("go with your recommendations"):

- Gaps 1 to 6: the fix shown in the demo's `candidate` package, as in the gaps table below, with the C26
  change to gap 1 (`failureOutput` as a Processor member).
- Fail fast (gap 2) is on in debug builds only: `StoreConfig.failFast` is `BuildInfo.isDebug`, never on in
  a release build. It applies to Reducer failures; a Processor failure is always caught and reported (gap 1).
  Changed by the owner, 2026-12-02 ("never to crash"; "crashes should be minimal even in debug mode; they are ways to find issues, not the solution"): the app never fails fast, debug builds included. `:composeApp` provides `StoreConfig(failFast =
  false)`, whose `onFailure` logs a typed event; fail fast stays in `core:mvi` for tests (`StoreHarness`, on by
  default), so a test still fails on a Reducer bug (MVI-08).
- Accepted with the gate (not confirmed separately), from the choices left "for the owner to confirm": the case 6 sequence of the demo
  (plan, section 13); `failureOutput` as a default member of the `Processor` and no `startIntents` on the
  demo's candidate Store (below, "Changed in C26"); the C27 screen as built (plan, section 14, "As built in
  C27").
- No `startIntents` is accepted for the demo's candidate Store only. The decided `StoreViewModel` keeps
  startup intents as a constructor parameter (MVI-13).

`standards.md` MVI-07 to MVI-12 are no longer provisional and name the decided mechanism.

### Split the contract by how settled it is

| Part | Where before the gate | Why |
|---|---|---|
| `ScreenPhase`, `ScreenError`, `Reducer` | `core:mvi` | No gap touches them |
| `Output`, `Processor`, `Store` as sketched | `feature:demo:impl`, package `sketch` | Shows each gap |
| `Processor`, `Store`, a longer-lived scope and an effect collector with the proposed fixes | `feature:demo:impl`, package `candidate` | Shows each fix |
| `Output`, `Processor`, `Store`, `StoreViewModel`, harness tests; the application scope in `core:common`; the effect collector in `core:ui` | only after the gate | The decided version |

Invariant surface (the only MVI code in `core:*` before the gate):

```kotlin
public sealed interface ScreenPhase {
    public data object Loading : ScreenPhase
    public data object Empty : ScreenPhase
    public data class Error(val error: ScreenError) : ScreenPhase
    public data class Content(val isRefreshing: Boolean = false) : ScreenPhase
}

public sealed interface ScreenError {
    public data object Offline : ScreenError
    public data object Unexpected : ScreenError
}

public fun interface Reducer<S, in P> {
    public fun reduce(state: S, partial: P): S
}
```

Changed in C17 by the owner's decision of 2026-11-28: `ScreenPhase` is a sealed interface, not a sealed
class, because detekt's default `AbstractClassCanBeInterface` rejects a sealed class without a concrete
member and no check may be relaxed (BUILD-04). Exhaustive `when` behaves the same.

`Output` is not here: it contains `Effect`, and how effects are delivered is gap 6. The scope for
writes that must finish is gap 4 and is also absent from `core:*` until the gate.

`ScreenError` carries no text (UI-03, SEC-01); `core:ui` maps it to strings. A screen that needs a
different message overrides the error slot. A new case is added here when a screen needs one.
Superseded for that last sentence (2026-12-03, ADR 0010; UI-16): a feature's failures are its own
sealed type implementing the open `ScreenError.Specific`, mapped to words in the feature's error
slot; a case is added to `ScreenError` itself only for a failure every screen words the same way.
A message shown while content stays is a sealed `notice` field in State, not an Effect, once it
carries an action (ADR 0010; MVI-10).

#### `core:ui` as built in C21

- `ScreenStateLayout(phase, onRetry, modifier, slots, content)`: one exhaustive `when` over `ScreenPhase` (UI-06) and
  one over `ScreenError` for the default message (Offline "No connection", Unexpected "Something went wrong"), with a
  "Try again" button that calls `onRetry`. The loading, empty and error slots are one `ScreenStateSlots` value
  (`ScreenStateSlots(empty = { ... })` overrides one; `ScreenStateSlots.Default` keeps all), and the error slot is
  given the error and `onRetry`. Only those slots are centred; content gets `isRefreshing` and lays itself out from
  the top start. Changed from the plan's signature, for the owner to confirm: the plan listed the three slots as
  parameters, which gives seven, and detekt's default `LongParameterList` fails six or more (no check may be relaxed,
  BUILD-04); the design system's `AppTextFieldOptions` is the same pattern.
- The loading slot, the default or an override, appears after `LoadingIndicatorDelay`, 300 ms; leaving the phase and
  entering it again starts the wait again. The default is `AppProgressIndicator` described as "Loading".
- `DebouncedTextField(value, onValueChange, sync, label, modifier)` keeps its own text in `rememberSaveable`, so it
  survives recreation.
  - Filled once: from `value` when it first appears. That holds while the screen stays in `Content`, refreshing
    included; a reload through `Loading` removes the field, so it is filled again when content returns. A screen that
    resets a form after a save wraps the form in `key(generation)` with a generation counter in State.
  - Sent: with `snapshotFlow`, `collectLatest` and `delay(TextInputDebounce)`, 300 ms, when the text differs from what
    this field last sent (at first, what it was filled with), not from the live `value`. An untouched field, or typing
    undone within the pause, sends nothing; with a Store that applies changes later, typing "Adam" and then back to
    "Ada" sends both, so State ends on the text shown. Text still pending when the field leaves the composition is
    sent at once, so the sync never settles over text State was not given.
  - The sync: `InputSync.isSettled` is true when every field's text equals the `value` it is given, read from snapshot
    state at the moment of a tap, so it is already false in the event that changed the text. Each field is a
    `RememberObserver` member of the sync: it joins while composing (a restored field whose text differs from State
    disables a submit button after it on the first frame), and leaves when forgotten or when its composition is
    abandoned.
  - Submit: changed from the plan's signature, for the owner to confirm, `onSubmit` moved from the field to
    `rememberInputSync(onSubmit)` for the same detekt rule (six parameters). A screen writes its button as
    `AppButton(..., onClick = sync::submit, enabled = sync.isSettled && <State valid>)`; each field's keyboard action
    calls `sync.submit()` too, and `submit()` does nothing while not settled, so a tap or a keyboard action in the
    event that changed the text is ignored. The keyboard path does not see State's validity, so the Processor still
    checks it.
- Default strings are resources in English and Arabic (UI-03); the Arabic is unreviewed. The layout tests read the
  expected texts from the same resources, so they pass in any machine locale.
- Tests (`:core:ui` common tests, run on the JVM), 22: 11 for the layout (each phase, each error case, slot overrides,
  the delay before, after, for an override, a fast load and loading again, the error state at 200% font in a narrow
  width, and content at the top start while the other slots are centred) and 11 for the field (the two UI-12 tests
  "submit disabled until typed text reaches State" and "failed save keeps input", a tap and a keyboard submit in the
  typing event, an untouched field, typing undone, a burst, typing back with a Store that applies later, a field
  leaving within the pause, filled once, and recreation within the pause with a Store that applies later). Each of 19
  plants failed at least one test: no delay, the delay only for the default slot, the two messages swapped, retry not
  wired, `isRefreshing` lost, the empty slot ignored, a fixed text height, content centred, no debounce, sending an
  unchanged text, comparing with the live `value`, no send on leaving, always settled, `submit()` ignoring the sync,
  `remember` instead of `rememberSaveable`, joining the sync in an effect or when remembered, and the text following
  State. Leaving the sync when abandoned or forgotten has no test of its own (an abandoned composition cannot be made
  in a test here).
- Assumptions for the owner (PROC-01): both 300 ms values (proposed in the plan). Fill-once as above (kept; the
  alternative was to follow State while the field is settled): a later change of the text in State while content
  stays shown leaves the field on its own text, unsettled, so submit stays disabled until the user types it again
  (tested), unless the screen uses `key(generation)`. A field leaving with unsent text sends it, also when the screen
  is being closed. The default empty slot is one line of text, "Nothing here yet", without the design's shape and
  action; the error and offline states have no icon: `ic_warning`, `ic_retry` and `ic_offline` wait for the owner's
  approval of the icon designs. No right-to-left test: the text-only slots are centred and hold nothing directional,
  so it waits for the icons. No transition between phases yet.

### The gaps

| Gap | Kind | Proposed fix shown in `candidate` | Alternative shown or described |
|---|---|---|---|
| 1. Processor throws (in the sketch the Store's scope dies and every later intent is ignored) | Inside the Store, plus one optional constructor parameter | Store catches everything except `CancellationException`, reports to `onFailure`, and emits the Output returned by `failureOutput(intent, throwable)` if any | Let it crash (fatal and visible) |
| 2. Reducer throws | Inside the Store | State unchanged, loop continues, failure reported. With `StoreConfig.failFast` on, the failure is rethrown instead | Always continue; always crash |
| 3. Processor cannot read State | **Changes `Processor`** | `fun process(intent: I, state: () -> S): Flow<Output<P, E>>` | A `StateReader<S>` injected into the Processor |
| 4. Leaving cancels a save | Outside the Store | Repository runs the write on an application scope and the caller awaits it; the scope is in `core:common` from C30 | none |
| 5. Repeated or racing intents | **Changes the `Store` constructor** | `policy: (I) -> IntentPolicy`, an exhaustive `when` per screen returning `Concurrent`, `Once(key)`, `Latest(key)` or `Ordered(key)` | One policy for the whole Store |
| 6. Lost Effects | A rule plus `core:ui`; the Store's channel is unchanged | Anything the user must see is State cleared by an acknowledging Intent; an Effect stays fire-and-forget with one collector tied to the entry lifecycle | A queue of pending effects held in State for everything |

```kotlin
public sealed interface IntentPolicy {
    public data object Concurrent : IntentPolicy                // the sketch's behaviour
    public data class Once(val key: String) : IntentPolicy      // ignored while one with this key runs
    public data class Latest(val key: String) : IntentPolicy    // cancels the previous one with this key
    public data class Ordered(val key: String) : IntentPolicy   // results applied in submission order per key
}
```

Only gaps 3 and 5 change what a feature writes. They gate every Processor and ViewModel outside
the demo.

Changed in C26, accepted with the gate (2026-12-02): in the demo's `candidate` package, `failureOutput` (gap 1) is a default
member of the `Processor`, `fun failureOutput(intent: I, failure: Throwable): Output<P, E>? = null`, not an optional
Store constructor parameter, and the candidate Store has no `startIntents` (no gap touches them; the demo dispatches
its start intent after building either Store). With either one as a parameter, the candidate Store's constructor has
seven (initial state, processor, reducer, policy, config, scope and that one), and detekt's default
`LongParameterList` fails a constructor with seven; this was seen on a planted parameter, and no check may be relaxed
(BUILD-04). This supersedes, for the candidate: "plus one optional constructor parameter" in the gap 1 row of the
table above; "Only gaps 3 and 5 change what a feature writes", because gap 1 now touches the Processor contract too
(a Processor that wants a failure output overrides `failureOutput`, so a lambda or SAM-converted Processor cannot
supply one and must be written as a class or object); and, in the design check below, `failureOutput` as an injected
Strategy function and "behaviour varies by injected functions" for that one behaviour, which now varies by overriding
a Processor member. The same count affects C29: the `StoreViewModel` below has six parameters, so adding
`failureOutput` as a parameter makes seven.

### After the gate (decided 2026-12-02; signatures proven in C29)

The sketch before C29, kept for the record; C29 changed it as below.

```kotlin
public abstract class StoreViewModel<S, I, P, E>(
    initialState: S,
    processor: Processor<I, S, P, E>, // reads State through `state: () -> S` (gap 3)
    reducer: Reducer<S, P>,
    policy: (I) -> IntentPolicy,     // per gap 5
    config: StoreConfig,             // per gaps 1 and 2
    startIntents: List<I> = emptyList(),
) : ViewModel() {
    public val state: StateFlow<S>
    public val effects: Flow<E>
    public fun dispatch(intent: I)
}
```

#### `core:mvi` as built in C29

Main-session choices (2026-12-02, delegated at the gate; not owner decisions):

```kotlin
public sealed interface Output<out P, out E> {
    public data class Partial<out P>(public val value: P) : Output<P, Nothing>
    public data class Effect<out E>(public val value: E) : Output<Nothing, E>
}

public fun interface Processor<in I, in S, out P, out E> {
    public fun process(intent: I, state: () -> S): Flow<Output<P, E>>
    public fun failureOutput(intent: I, failure: Throwable): Output<P, E>? = null
}

public sealed interface IntentPolicy { Concurrent; Once(key); Latest(key); Ordered(key) } // as in the gaps table

public class StoreConfig(public val failFast: Boolean, public val onFailure: (StoreFailure) -> Unit)
public sealed interface StoreFailure { InProcessor(cause); InReducer(cause) }

public class StoreLogic<S, I, P, E>(
    public val processor: Processor<I, S, P, E>,
    public val reducer: Reducer<S, P>,
    public val policy: (I) -> IntentPolicy,
)

public class Store<S, I, P, E>(
    initialState: S,
    logic: StoreLogic<S, I, P, E>,
    config: StoreConfig,
    scope: CoroutineScope,
    startIntents: List<I> = emptyList(),
) {
    public val state: StateFlow<S>
    public val effects: Flow<E>
    public fun dispatch(intent: I)
}

public open class StoreViewModel<S, I, P, E>(
    initialState: S,
    logic: StoreLogic<S, I, P, E>,
    config: StoreConfig,
    main: CoroutineDispatcher,
    startIntents: List<I> = emptyList(),
) : ViewModel() {
    public val state: StateFlow<S>
    public val effects: Flow<E>
    public fun dispatch(intent: I)
}
```

- Changed from the pre-C29 sketch above: the Processor, Reducer and policy are one `StoreLogic`, so the Store and the
  ViewModel have five constructor parameters each. Flat, the Store with its scope has seven, which detekt's default
  `LongParameterList` fails (BUILD-04). Initial state and start intents stay constructor parameters of their own
  (MVI-13); the Store dispatches the start intents in order when it is built.
- `StoreViewModel` takes the main dispatcher, because dispatchers are injected (KT-05) and `core:mvi` cannot see
  `AppDispatchers`; the Store runs on `viewModelScope` plus that dispatcher, as `DemoListViewModel` does. A feature
  ViewModel passes `dispatchers.main`.
- `StoreViewModel` is `open`, not `abstract`: it has no abstract member, and detekt's default
  `AbstractClassCanBeConcreteClass` fails an abstract class without one (BUILD-04). Features subclass it to construct it
  and to give Koin one type per screen.
- `Store` is public, so the Store test helper (C32) and the harness tests run against it. Its `dispatch` is called on
  the thread of its scope's dispatcher, the main thread, so its policy bookkeeping needs no lock.
- `core:mvi` has `kotlinx-coroutines-core` and `lifecycle-viewmodel` as `api` (both approved, ADR 0002) and
  `kotlinx-coroutines-test` in `commonTest`; it still depends on no project module.
- With fail fast (tests only since the owner's change of 2026-12-02), a Reducer failure stops the Store
  (main-session decision, C29 review): the Processors run in a
  child scope of the Store's own, which is cancelled, so every running Processor ends and `dispatch` launches nothing
  from then on; then the failure is rethrown from the reduce loop, which ends it, to the scope's uncaught-exception
  handling. On desktop that is `DesktopCrashHook`, which records it and itself never ends the process (owner,
  2026-12-02; ADR 0008), though a crash inside the Compose window still closes the app through Compose's default
  window handler (the follow-up of plan section 0, item 14, was withdrawn by the owner, 2026-12-03; ADR 0010);
  on Android the platform's handler ends the process after the record; iOS is unverified. The
  app never fails fast, so this is reached in tests only.
- The Reducer is synchronous, so a `CancellationException` it throws is a failure, not a cancellation
  (owner decision, 2026-12-02; `standards.md` KT-04): it is reported as `StoreFailure.InReducer`, and under fail fast rethrown wrapped
  in an `IllegalStateException`, so it is not taken for cancellation and does not end the loop silently.
- Not in C29: providing `StoreConfig` in `:composeApp`. Done after C33 (owner, 2026-12-02): `AppModule.storeConfig`
  with `failFast = false` in every build, and `onFailure` logging `StoreFailureEvent.ProcessorFailed` or
  `ReducerFailed` as an error with the cause (`LogTag.Store`, an enum in `:composeApp`, no user data, SEC-01).
  `StoreFailureReporterTest` checks the events and `AppKoinTest` that the app graph's one `StoreConfig` never fails
  fast; planted `failFast = true`, swapped events and a warning instead of an error each failed a test.
- A `failureOutput` that throws (after C33, review): the Store reports that failure to `onFailure` as well, as
  `StoreFailure.InProcessor`, and emits nothing for the intent; a `CancellationException` is rethrown as before
  (`StoreTest.aFailureOutputThatThrowsIsReportedTooAndNothingIsEmitted`; planted without the report and without the
  guard, each failed it).
- Tests (`core:mvi` `commonTest`, run on the JVM), 26: the harness names of `standards.md` ("processor throws",
  "processor throws, next intent reduces", "reducer throws", "effect without collector is delivered once, not
  replayed", "cancel mid-save, write completes", "repeated observe intent, one subscription", "dispatch after cancel
  does nothing", "starts from a non-default state"), fail fast on and off for each failure (with fail fast, a running
  Processor cancelled and nothing launched afterwards), a Reducer's cancellation reported and, under fail fast,
  rethrown wrapped, a Processor's cancellation not reported, State read at the moment the Processor asks, start intents in order, each policy on a queued and an eager
  dispatcher, an ordered intent after an earlier one failed, and the ViewModel (start intents on the injected
  dispatcher, effects, nothing after it is cleared). "cancel mid-save, write completes" uses a test scope that outlives
  the Store, because `core:mvi` does not depend on `core:common`'s `ApplicationScope` (C30). Each of 19 plants failed at least one test: no Processor catch, no failure
  output, a cancellation reported, fail fast ignored, always rethrown, fail fast without cancelling the Processors,
  fail fast that only rethrows, a Reducer's cancellation ending the loop, that cancellation rethrown unwrapped, a State snapshot, `Once`, `Latest` and `Ordered`
  each ignored, no start intents, start intents reversed, an effect dropped, an effect replayed, the ViewModel's scope
  not `viewModelScope`, and the injected dispatcher ignored.

`StoreConfig(failFast: Boolean, onFailure: (StoreFailure) -> Unit)` is one object provided by
`:composeApp`. Superseded by the owner, 2026-12-02: `failFast` is `false` in every build (above, "Gate decision");
what follows on `BuildInfo.isDebug` is kept for the record; `DesktopCrashHook` no longer reads it (it never ends the
process, owner, 2026-12-02; ADR 0008). Before that change, `failFast` was `BuildInfo.isDebug`, which each platform entry supplies: the debuggable flag
on Android, a system property set by the Gradle run task on desktop (absent in a packaged build),
the debug-binary flag on iOS. On iOS, C11 reads the `FlaremapDebugBuild` key of `Info.plist`, set from
the Xcode build setting `FLAREMAP_DEBUG_BUILD` (YES in Debug, NO in Release), because the Kotlin
debug-binary flag is an experimental API (KT-02). Changed in C11, for the owner to confirm: a module build file may not
configure a `JavaExec` task (BUILD-04), so the run task sets nothing; desktop is a debug build when
the packaged launcher's `jpackage.app-version` property is absent, which is also where
`BuildInfo.appVersion` comes from. Changed before C29 (plan section 0, item 8, option (b)): `flaremap.desktopApp` sets
`flaremap.debug=true` on the `run` and hot run tasks only, and desktop is a debug build only when it is `true`. Any
other launch (a packaged app, `runRelease`, a test JVM, an IDE run of `main`) is a release build, so a launch the
absence rule would have taken for debug (an uber jar, say) no longer fails fast. `onFailure` writes a typed log event. The demo has a switch for
`failFast`, so the owner sees both behaviours of gap 2.

Initial state and startup intents are constructor parameters (MVI-13). The Store scope is the
ViewModel scope plus the injected main dispatcher, so it ends with the navigation entry (NAV-05).

#### Gap 4 as built in C30

- `ApplicationScope(scope: CoroutineScope, onLostFailure: (Throwable) -> Unit)` in `core:common`, with
  `suspend fun <T> finish(work: suspend () -> T): T`, as in the demo's candidate: the work runs in `async` on the
  scope and the caller awaits it, so cancelling the caller stops the wait, not the work. The writes run in a supervised child of the given scope (as the Store's Processors
  do, C29), so one failed write does not stop the others, whatever scope it is given.
- Provided once in `:composeApp`'s `AppModule` (ADR 0005), as long as the process: `SupervisorJob()` on
  `AppDispatchers.default`. The dispatcher is an assumption for the owner to confirm (PROC-01): no document named it;
  it is the demo's.
  `core:data`'s test application has a stand-in, like its `AppDirectories` one.
- `RoomSettingsStore.put` runs through `finish`, with its `SQLiteException` mapping inside, so a setting written from a
  screen that leaves is still written. The demo's copy is removed and the gap demo used this one
  until it was deleted (C34 step 23).
- A failure in a write whose caller has already left must not vanish, and must not crash the app, debug builds
  included (owner, 2026-12-02: "crashes should be minimal even in debug mode; they are ways to find issues, not the
  solution"); the user is to see a toast with Retry. `ApplicationScope(scope, onLostFailure: (Throwable) -> Unit)`:
  when the caller's wait is cancelled, `finish` registers `invokeOnCompletion` on the write, and a failure other than
  a cancellation goes to `onLostFailure`; a waiting caller gets the failure itself and nothing is reported. `async`
  stays, because it never calls a `CoroutineExceptionHandler`. In `:composeApp` the reporter, `lostWriteReporter`,
  logs `ApplicationScopeEvent.LostWriteFailure` as an error with the cause (`LogTag.Data`, no user data, SEC-01), with
  no fail fast. Toasts do not exist yet: the toast with Retry is a follow-up with the reporter as its hook (plan,
  section 0, item 11). A write still returns its expected failures as an `Outcome` (ARCH-03).
- Tests: `ApplicationScopeTest` (a caller cancelled mid-write, the write still done and nothing reported; a failure
  after the caller left reported once; a write cancelled after the caller left not reported; a result and a failure
  reach a waiting caller, nothing reported; after a failure the next write runs, on a scope with a plain `Job`),
  `LostWriteReporterTest` (the typed error with its cause) and
  `RoomSettingsStoreTest.aWriteFinishesWhenItsCallerIsCancelled` (a fake DAO that takes 100 ms; real Room cannot be
  paused deterministically). Planted, each reverted: `finish` calling the work directly, no supervised child, `put`
  without `finish`, a lost failure not reported, a failure reported while the caller waits, a cancellation reported
  as lost, and a reporter that logs nothing each failed a test.

#### `core:ui` as built in C31

`CollectEffects(effects, onEffect)` is the one collector of a screen's effects (MVI-14). It collects inside
`repeatOnLifecycle(STARTED)` of `LocalLifecycleOwner` and stops when it leaves the composition, so an effect sent
while the entry is stopped waits in the Store's channel and is delivered once on the next start, never replayed
(MVI-10). The latest `onEffect` is called. Its 5 tests run on the JVM only; a real lifecycle owner is unproven
(`UNVERIFIED.md`). It declares `lifecycle-runtime-compose` in `core:ui` (owner, 2026-12-02; ADR 0002).

#### `core:testing` as built in C32

- `StoreHarness(testScope, initialState, logic, failFast = true, startIntents = emptyList())` builds a real `Store` on
  a `StandardTestDispatcher` of the test's scheduler, in a supervised child of `backgroundScope`'s job, so it ends with
  the test (TEST-02). It is the screen's one effect collector from the start, and records every effect and every
  failure given to `onFailure`; a test dispatches, advances the scheduler and asserts `state`, `effects` and
  `failures`. `cancel()` ends the Store's scope (NAV-05). The Store itself is not exposed, because a second collector of its
  effects would split them away from `effects`.
- `failFast` is on by default, so a test fails on a Reducer bug (the app never fails fast): a Reducer failure is rethrown, and `runTest` fails the test with
  it, because coroutines-test collects an uncaught exception while a test runs (`byDefaultAReducerFailureFailsTheTest`
  pins it). A test that expects a Reducer failure turns it off and asserts `failures`. Main-session choices (C32): the
  name, the default, and recording effects and failures as lists rather than a turbine-like API (no new library,
  PROC-04).
- `core:testing` now has `core:mvi` as `api` (ADR 0001 lists the dependency).
- Tests (`StoreHarnessTest`, run on the JVM), 6: a Reducer failure failing `runTest` by default, an intent applied and its effect recorded only once the scheduler
  advances, the given state and start intents, a Processor failure recorded with the Store going on, a Reducer failure
  recorded with fail fast off, and nothing after `cancel()`. Planted, each reverted: no effect collector, failures not
  recorded, `cancel()` doing nothing, start intents dropped, fail fast always on, and fail fast always off each failed a test.

## Options rejected

- Put the candidate Store in `core:mvi` now: later work would silently depend on undecided parts.
- Adopt FlowMVI or MVIKotlin: decided against by the owner.
- A generic `ScreenState<T>` with `Nothing`: decided against by the owner.

## Consequences

- Unblocked by the gate (2026-12-02), in order: `Output` and the Store in `core:mvi` (C29), the application
  scope (C30), the effect collector (C31), the Store helper in `core:testing` (C32), the Konsist checks for
  MVI-07, MVI-09 and MVI-12 (C33), and the proof slice (C34).
- Not blocked: every other `core:*` module, `:composeApp`, navigation, the shared screen-state composable.
- The demo packages `sketch` and `candidate` are deleted in the proof-slice commit. Superseded by the owner, 2026-12-02:
  the gap demo stays as a developer screen in debug builds only, reached through a hidden entry built later, so the
  packages it runs on stay with it unless the owner decides to rebuild it on the decided contract (plan, section 14).
  The owner approved the C27 demo screen's layout with its listed deviations on 2026-12-02 (UI-13). Superseded the
  same day (owner, 2026-12-02: "Lets remove the gap demo now and go with 1 [the proof list becomes the start route]. But add to the project backlog a dev settings screen is required"; the backlog item is plan section 0, item 16): the gap demo and the `sketch` and `candidate` packages are deleted in the step that lands the
  proof list screen, which becomes the start route (plan, section 14).
- The exhaustive `when` in the policy function makes MVI-12 a compiler check for sealed intents.

## Amendment: the default texts are strings objects (ADR 0012, owner, 2026-12-10)

`ScreenError` still carries no text. `core:ui` maps it, inside composition, to its own `UiStrings` (an English and an
Arabic object) instead of string resources, and the layout tests read the expected texts from `EnglishUiStrings`, so
they depend on neither resources nor the machine's language. This replaces the two sentences above that name
resources (UI-03 as reworded, L10N-01).

## Design check

- Patterns: Strategy as function types (`Reducer`, `policy`; `failureOutput` is an overridable `Processor`
  member since C26, accepted at the gate); Observer is `Flow`;
  State is the sealed `ScreenPhase`. Template Method (`StoreViewModel`) is kept to construction only.
  Plugin chains as in FlowMVI were rejected as more than six fixed gaps need.
- SOLID: single responsibility is the pressure (Processor must not write state, Reducer must not do
  IO); separate types plus the Store as only writer answer it. Open-closed: behaviour varies by
  injected functions, not subclasses, except `failureOutput`, which a Processor overrides (gap 1).
- Clean Architecture: `core:mvi` depends on coroutines and the lifecycle ViewModel only. No use-case
  layer is added; a Processor calls repositories directly until a feature plan shows shared logic.
