# 0004: Navigation 3 with a DI-owned back stack

- Status: Accepted for Navigation 3, one DI-provided `Navigator`, routes as classes, navigation only
  from the Processor through `<Feature>Navigation`. Proposed for the contract and the adaptive wiring. Back stack restore through saved state is accepted (plan, D3).
- Date: 2026-11-25
- Rules: NAV-01 to NAV-05, MVI-14, UI-02, UI-09, MOD-02, BUILD-05.

## Context

Verified on 2026-11-25 in Gradle module metadata: `org.jetbrains.androidx.navigation3:navigation3-ui`
1.2.0, `androidx.navigation3:navigation3-runtime` 1.2.2,
`org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-navigation3` 2.11.0 and
`org.jetbrains.compose.material3.adaptive:adaptive-navigation3` 1.3.0 all publish Android, desktop
JVM, iosArm64 and iosSimulatorArm64. Navigation 3 is stable. There is no JetBrains
`navigation3-runtime`; the androidx one is multiplatform.

Constraints found:

- Outside Android, the back stack serializer needs every route registered for polymorphic
  serialization of `NavKey` (Kotlin Multiplatform Navigation 3 documentation).
- The published scene strategies are list-detail, supporting pane and dialog. A bottom-sheet scene is
  a recipe only.
- The adaptive APIs live in a `compose.material3.adaptive` package, which UI-02 forbids outside
  `core:designsystem`.
- No reference keeps the back stack in DI and also restores it.

## Decision

`core:navigation` (no Compose plugin; depends on `navigation3-runtime`):

```kotlin
public interface Navigator {
    public val backStack: List<NavKey>          // snapshot-backed; read by the NavDisplay host
    public val canGoBack: Boolean               // snapshot-backed
    public fun navigate(route: NavKey)
    public fun goBack()
}

// added with back stack restore (plan, D3, accepted)
@Serializable
public data class NavigationSnapshot(val stack: List<NavKey>)
// Navigator gains: fun snapshot(): NavigationSnapshot; fun restore(snapshot: NavigationSnapshot)
```

Serialization (owner, 2026-11-26): the compiler plugin and `kotlinx-serialization-core` 1.13.0 come
together from the `flaremap.serialization` convention plugin, which adds the library to `commonMain`
as `api` because each feature `api` exposes its types in its route registration function.
`flaremap.feature.api` applies it; `core:navigation` applies it in C24, when `NavigationSnapshot`
arrives. `checkModuleRules` fails a module whose sources name serialization without it, and
`checkBuildFile` fails a module build file that mentions serialization other than by applying it
(BUILD-05). These are text checks; what they miss is listed in `docs/UNVERIFIED.md`.

- One back stack. At its root `canGoBack` is false, `goBack` does nothing and the platform handles
  back. Calls return nothing because they may be queued to the main dispatcher (NAV-04).
- `SPEC.md` gives P1 three top-level destinations, so P1 will need a stack per destination. That
  needs the navigation shell, which is not in the foundation; both are added by the first P1
  feature plan. Nothing here is persisted to disk, so the later change costs no migration.
- `snapshot` and `restore` are called only by the `:composeApp` root, on the main dispatcher.
- `AppNavigator` in `:composeApp` implements it and moves every call to the main dispatcher (NAV-04).
- Feature `api`: `@Serializable` routes implementing `NavKey`, the `<Feature>Navigation` interface,
  and one function that registers its routes for polymorphic serialization.
- Feature `impl`: one public function on the entry-provider scope that adds its entries. It is on
  the MOD-03 allowlist.
- `:composeApp` hosts `NavDisplay` with the saveable-state and ViewModel-store entry decorators, composes
  the routes into one serializers module, and implements every `<Feature>Navigation`.
- Adaptive: `core:designsystem` wraps window size class and pane roles (`AppWindowSize`,
  `AppPaneRole.list()`, `AppPaneRole.detail()`, `rememberAppSceneStrategies()`), so features and
  `:composeApp` never import a Material package. `AppWindowSize` is an enum (Compact, Medium, Expanded,
  Large) with one composable reader. `AppPaneRole` returns the metadata type that `entry(...)`
  expects; if that type contains `Any`, this one file goes on the KT-03 allowlist by this ADR,
  because the type is the library's. Window size is read once in the `:composeApp` root (UI-09).
  As built in C20: `AppPaneRole.list()` and `.detail()` return the library's `Map<String, Any>`, so
  `AppPaneRole.kt` is on the KT-03 allowlist; `rememberAppSceneStrategies()` gives the dialog and
  list-detail strategies to `NavDisplay`'s `sceneStrategies` (only the list-detail API is experimental, opted
  into at its use sites inside `core:designsystem`; `navigation3-ui` is an `api` dependency of the module,
  because the strategies' type is in its public API);
  `AppNavHost` reads the size once with `currentAppWindowSize()` (Material's `currentWindowAdaptiveInfoV2`,
  which knows the 1200dp large class) and provides it through `AppWindowSizeProvider`. Tests show a wide
  window putting a list beside its detail and a compact one showing the detail alone (`AppNavHostScenesTest`).
- A bottom-sheet scene is written when the check-in screen needs it, not now.
- `koin-compose-navigation3` is not used: every API in it is experimental, and two plain functions
  per feature do the same job.

## Built in C11

- `AppNavigator` holds the stack in a snapshot state list that starts at `DemoRoute`. Each
  `navigate` and `goBack` hands one block to `AppDispatchers.main` with `dispatch`, so it needs no
  coroutine scope (there is none before C30, KT-05); blocks run in call order. Tests: a call from the
  io or default test dispatcher changes nothing until the main dispatcher runs it, and the main
  dispatcher gets exactly one block per call (NAV-04); a mutation that applies the change at once
  fails them. A host test shows the real `AppNavigator` driving `NavDisplay`, which proves the
  snapshot clause.
- The host, `AppNavHost`, passes the saveable-state and ViewModel-store entry decorators and turns
  all three transition specs off (`EnterTransition.None togetherWith ExitTransition.None`). Tests:
  an entry's ViewModel is cleared when the entry leaves the stack, and its saved state outlives an
  entry shown on top of it. The library's desktop default already has no transition, so on the JVM
  the transitions test cannot tell "off" from the default; its iOS default (500 ms) would fail it on
  the simulator.
- The demo's `impl` adds its entries through `EntryProviderScope<NavKey>.demoEntries()` (MOD-03
  allowlist), whose entry wrappers call `koinViewModel()` (DI-02 allowlist).
- Not done in C11: composing the routes into one serializers module. Nothing here needs it, because
  the back stack is not saved, and the code would import `kotlinx.serialization`, which BUILD-05
  allows in `:composeApp` only once `flaremap.composeApp` applies `flaremap.serialization` (C24,
  ADR 0001). Raised with the owner.
- On Android, the constraint of `navigation3-runtime` 1.2.2 raises androidx `navigation3-ui` from
  1.2.0 to 1.2.2 under the approved JetBrains `navigation3-ui` 1.2.0.

## Built in C23

- The host's three transition specs follow `AppTheme.motion` (owner, 2026-11-30; A11Y-06). Full motion is a
  full-width push on `spatial(MotionSpeed.Default)`: forward, the new screen enters from the end edge while the old
  one leaves past the start edge; pop and predictive back reverse it; start and end follow the layout direction
  (UI-05). Reduced motion is a cross-fade on `effects(MotionSpeed.Default)` both ways, a branch of its own, because a
  push whose movement snaps leaves no animation at all. How reduced motion is decided is in ADR 0007 (C23).
- Tests (`AppNavHostTest`, with the clock paused a few frames into the change): with full motion the new screen is
  between its place and a full width towards the end and the old one towards the start, reversed going back and in
  right-to-left; with reduced motion both are shown in place; each ends with only the new screen, in place. Test
  entries fill the window, as screens do. C11's "transitions off" test is replaced by these, because the behaviour it
  pinned is the one C23 changes. Planted, each reverted: the branches swapped failed all four; ignoring the layout
  direction failed the right-to-left test; back the same as forward failed the back test; no transition at all with
  reduced motion failed the cross-fade test (the old screen is gone after about 4 frames without a transition, about
  14 with the fade; the tests look at 8).

## Built in C24

- `core:navigation` applies `flaremap.serialization` and adds `NavigationSnapshot` as decided above; it cannot be
  empty (its `init` fails, on decoding too), because a back stack always has its root. `flaremap.composeApp` applies
  `flaremap.serialization` (BUILD-05).
- The format is saved state's own: `SavedStateConfiguration` with `encodeToSavedState` and `decodeFromSavedState`
  from `androidx.savedstate:savedstate` 1.4.0 (a `Bundle` on Android, a map elsewhere). No JSON or other format
  library is used. `:composeApp` declares the approved `org.jetbrains.androidx.savedstate:savedstate-compose` 1.4.0
  (owner, 2026-11-30), which has `savedstate` as an `api` dependency; Compose's `runtime-saveable` already resolved
  both at 1.4.0, so declaring it moved no version on any target.
- `routeSerializers` in `:composeApp` (`SavedBackStack.kt`) composes every feature's route registration into one
  serializers module; each new feature adds its function there and its routes to the test's list of every route.
- `SavedBackStack(navigator, logger)`, composed by `App` before the host, keeps one `rememberSaveable` whose `Saver` encodes
  `navigator.snapshot()` when the platform saves and, when the root starts from saved state, decodes it and calls
  `navigator.restore()`. `AppNavigator.restore` replaces the stack at once, not through the main dispatcher: it runs
  in the root's composition, on the main thread, before `NavDisplay` reads the stack, so the start route is never
  shown first and each restored entry gets its own saved state back. A saved stack that cannot be read must not
  crash the app (owner, 2026-11-30): `restoreBackStack` catches the decoder's `SerializationException` and any other
  `IllegalArgumentException` (saved state's decoder throws one for a missing key; an empty stack fails
  `NavigationSnapshot`'s check with one), logs a warning `SavedBackStackEvent.UnreadableSerialization` or
  `UnreadableIllegalArgument` under `LogTag.Navigation` without the exception, whose message can quote saved values
  (SEC-01), and leaves the navigator as it is, which at a cold start is the start route. Restoring onto the same navigator (the Koin single outlives an Android
  activity) leaves its stack as it was. `AppNavHost` is unchanged.
- Tests (`SavedBackStackTest`, common, run on the JVM): the list of every route matches what the module registers;
  a snapshot of every route comes back unchanged; an unregistered route cannot be saved; a new `AppNavigator`
  whose main dispatcher never runs, composed with only the values a `SaveableStateRegistry` saved, starts on the saved
  stack with the detail's own saved state, and goes back to the entry below with its state; the same navigator keeps
  its stack; with nothing saved the navigator starts at its root. Unreadable saved values: a composed root whose
  saved back stack was replaced by another value starts at the start route and logs one warning; a value that is not
  a back stack, a stack naming an unregistered route and an empty stack each leave a navigator as it was and log one
  warning, with its event and no cause. `NavigatorTest` covers `snapshot` and `restore` on the contract. Planted, each
  reverted: the detail route left out of the module failed four tests; a `Saver` that decodes without restoring
  failed the new-navigator test; saving the start route instead of the current stack failed both restore tests; a
  restore queued to the main dispatcher failed the new-navigator test; rethrowing the `SerializationException` failed
  the unregistered-route test; logging the exception as the cause failed the other three unreadable-value tests.
- Android process death, activity recreation on a device and the iOS run of the common tests are in
  `docs/UNVERIFIED.md`. iOS and desktop start cold (plan, D3).

## Options rejected

- Back stack created in composition with `rememberNavBackStack`: a Processor could not reach it.
- Navigation as an Effect collected by the screen: forbidden by MVI-10.
- A stack per top-level destination now: nothing in the foundation can exercise it.

## Consequences

- Each new feature touches `:composeApp` in three places: entries, route registration, navigation
  implementation. That is the intended "single map".
- Restore needs the serializers module at save time; a forgotten registration fails on iOS and
  desktop only. A common test in `:composeApp` round-trips a snapshot containing every route to catch it.
- Unverified until a Mac is available: iOS swipe-back driving `goBack`. Unverified until run:
  whether Escape maps to back on desktop.

## Design check

- Patterns: Mediator (`:composeApp` maps features to each other); Memento (`NavigationSnapshot`); Facade
  over the adaptive API. Command objects for navigation were rejected: intent-named interface
  methods already say what the user wants.
- SOLID: dependency inversion (features depend on their own interface, `:composeApp` on all of them);
  interface segregation (one small interface per feature instead of exposing `Navigator`).
- Clean Architecture: routes carry ids only, so screens load from the source of truth. The
  `Navigator` boundary is worth its cost because it is what makes Processors testable with a fake.
