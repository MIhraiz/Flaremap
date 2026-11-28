# 0003: MVI Store contract and the six Store gaps

- Status: Accepted for the State shape (`phase: ScreenPhase`, starts `Loading`, shared composable,
  no `Nothing`-based generic state) and for "no MVI library". Proposed for everything else. The
  gap fixes stay provisional until the owner decides from the demo (MVI-07 to MVI-12).
- Date: 2026-11-25
- Rules: MVI-01 to MVI-14, NAV-05, KT-04, KT-05, TEST-02.

## Context

`ARCHITECTURE_REFERENCES.md` has an uncompiled Store sketch with six open gaps. The owner decides
each one after watching it fail and then pass. Nothing may be built on an undecided part.

## Decision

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

### The gaps

| Gap | Kind | Proposed fix shown in `candidate` | Alternative shown or described |
|---|---|---|---|
| 1. Processor throws (in the sketch the Store's scope dies and every later intent is ignored) | Inside the Store, plus one optional constructor parameter | Store catches everything except `CancellationException`, reports to `onFailure`, and emits the Output returned by `failureOutput(intent, throwable)` if any | Let it crash (fatal and visible) |
| 2. Reducer throws | Inside the Store | State unchanged, loop continues, failure reported. With `StoreConfig.failFast` on, the failure is rethrown instead | Always continue; always crash |
| 3. Processor cannot read State | **Changes `Processor`** | `fun process(intent: I, state: () -> S): Flow<Output<P, E>>` | A `StateReader<S>` injected into the Processor |
| 4. Leaving cancels a save | Outside the Store | Repository runs the write on an application scope and the caller awaits it; the scope is added to `core:common` only after the gate | none |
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

### After the gate (shape depends on the decision)

```kotlin
public abstract class StoreViewModel<S, I, P, E>(
    initialState: S,
    processor: Processor<I, P, E>,   // signature per gap 3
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

`StoreConfig(failFast: Boolean, onFailure: (StoreFailure) -> Unit)` is one object provided by
`:composeApp`. `failFast` is `BuildInfo.isDebug`, which each platform entry supplies: the debuggable flag
on Android, a system property set by the Gradle run task on desktop (absent in a packaged build),
the debug-binary flag on iOS. On iOS, C11 reads the `FlaremapDebugBuild` key of `Info.plist`, set from
the Xcode build setting `FLAREMAP_DEBUG_BUILD` (YES in Debug, NO in Release), because the Kotlin
debug-binary flag is an experimental API (KT-02). Changed in C11, for the owner to confirm: a module build file may not
configure a `JavaExec` task (BUILD-04), so the run task sets nothing; desktop is a debug build when
the packaged launcher's `jpackage.app-version` property is absent, which is also where
`BuildInfo.appVersion` comes from. `onFailure` writes a typed log event. The demo has a switch for
`failFast`, so the owner sees both behaviours of gap 2.

Initial state and startup intents are constructor parameters (MVI-13). The Store scope is the
ViewModel scope, so it ends with the navigation entry (NAV-05).

## Options rejected

- Put the candidate Store in `core:mvi` now: later work would silently depend on undecided parts.
- Adopt FlowMVI or MVIKotlin: decided against by the owner.
- A generic `ScreenState<T>` with `Nothing`: decided against by the owner.

## Consequences

- Blocked until the gate: `Output` and the Store in `core:mvi`, the application scope, the effect
  collector, the Store helper in `core:testing`, the Konsist checks for MVI-07, MVI-09 and MVI-12,
  and the proof slice.
- Not blocked: every other `core:*` module, `:composeApp`, navigation, the shared screen-state composable.
- The demo packages `sketch` and `candidate` are deleted in the proof-slice commit.
- The exhaustive `when` in the policy function makes MVI-12 a compiler check for sealed intents.

## Design check

- Patterns: Strategy as function types (`Reducer`, `failureOutput`, `policy`); Observer is `Flow`;
  State is the sealed `ScreenPhase`. Template Method (`StoreViewModel`) is kept to construction only.
  Plugin chains as in FlowMVI were rejected as more than six fixed gaps need.
- SOLID: single responsibility is the pressure (Processor must not write state, Reducer must not do
  IO); separate types plus the Store as only writer answer it. Open-closed: behaviour varies by
  injected functions, not subclasses.
- Clean Architecture: `core:mvi` depends on coroutines and the lifecycle ViewModel only. No use-case
  layer is added; a Processor calls repositories directly until a feature plan shows shared logic.
