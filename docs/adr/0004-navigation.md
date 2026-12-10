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
  The list-detail strategy is the project's own since the detail pane motion (below); the wrappers' signatures did
  not change.
- A bottom-sheet scene is written when the check-in screen needs it, not now. Built in DS2 as the project's own form
  scenes: see the DS2 amendment below.
- `koin-compose-navigation3` is not used: every API in it is experimental, and two plain functions
  per feature do the same job.

## Built in C11

- `AppNavigator` holds the stack in a snapshot state list that starts at `DemoListRoute`. Each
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
- Changed in C27 (main-session choice, 2026-12-01, for the owner to confirm): C27 removes `DemoDetailRoute`, so the
  app has one route and the tests above have no second, registered route with an argument. `encodeBackStack`,
  `decodeBackStack`, `restoreBackStack` and `SavedBackStack` take a `serializers` module that defaults to
  `routeSerializers`; the app never passes one. The tests use `TestDetailRoute(itemId)`, `@Serializable`, registered
  with the app's routes in `testRouteSerializers` (`composeApp` `commonTest`), so entries are still told apart and
  each keeps its own saved state. "A snapshot of every route" now checks the app's module (only `DemoRoute`), and a
  new test round-trips a stack with route arguments through the test module. `AppNavigatorTest`, `AppNavHostTest`
  and `AppDemoNavigationTest` use the same test route. Planted, each reverted: the format ignoring the given module
  failed four tests, the composable passing the app's module failed three, and `DemoRoute` left out of
  `demoRoutes()` failed the route tests and every test that starts the app.

## Detail pane motion: the project's own list-detail scene (owner, 2026-11-30)

Decision by the owner: in the list-detail scene, opening and closing a detail animate both ways. With full motion
the detail enters from the end edge, sliding and fading in, and leaves the same way reversed; start and end follow
the layout direction (UI-05). With reduced motion it only cross-fades (A11Y-06). The list stays put.

What the libraries offer (read in the sources of `adaptive-navigation3` 1.3.0, `adaptive-layout` 1.3.0,
`navigation3-ui` 1.2.0 and 1.2.2, `navigation3-runtime` 1.2.2):

- `NavDisplay` animates between scenes by scene class and key. The library's list-detail scene has one key for a
  list with or without its detail, so `NavDisplay` animates nothing when a detail opens or closes.
- Inside that scene the detail pane composes `lastDetail?.Content() ?: detailPlaceholder()`. At two panes the
  scaffold value is the same with and without a detail, so the pane's own enter and exit never run
  (`ListDetailSceneStrategy.paneAnimation` only feeds them), and a closed detail leaves composition in the same frame.
  None of this is reachable from outside: the scene and its metadata classes are internal.
- A `SceneDecoratorStrategy` can only wrap a scene's whole content; it cannot reach into the detail pane.
- An entry that left the back stack keeps its saved state and ViewModel store for as long as something still
  composes it (`rememberDecoratedNavEntries` calls `onPop` only once it is off the stack and out of composition).
  This is how `NavDisplay` animates a whole scene out, and it is public behaviour a scene of our own can use.

Design, all in `core:designsystem` (D9: the only place the experimental adaptive API is opted into):

- `AppListDetailSceneStrategy` (internal), a `SceneStrategy`, replaces the library's `ListDetailSceneStrategy` in
  `rememberAppSceneStrategies()`. It takes the same `PaneScaffoldDirective` the library strategy used
  (`calculatePaneScaffoldDirective(currentWindowAdaptiveInfoV2())`) and returns a scene only when the directive
  allows two or more horizontal partitions (840dp and wider); otherwise `null`, so compact and medium windows fall
  through to the single-pane scene exactly as before.
- Roles: `AppPaneRole.list()` and `.detail()` now put the project's own role under a typed `NavMetadataKey`; the
  library's role classes are internal and cannot be read. Their return type is still the library's metadata map.
- Which entries: the top entry must have a role. The list is the last list entry in the unbroken run of role entries
  at the top of the stack; the detail is the last detail entry after it, if any. No list in the run gives `null`.
- The scene (private): `entries` are the list and the detail; `key` is derived from the list's content key, so a
  list with and without its detail is one scene to `NavDisplay` (the list stays put) and two different lists are two
  scenes (the C23 push runs between them). It has value equality over its entries and previous entries.
- Layout: the scene hosts Material's `ListDetailPaneScaffold`, each pane in an `AnimatedPane`, with the scaffold value
  computed as the library scene computed it (`calculateThreePaneScaffoldValue` over the list and the open detail), so
  pane widths, the gap, the hinge split (`DESIGN_SYSTEM.md` section 10) and focus are unchanged. Measured before and
  after in a 1024 by 768 test root: at 1000dp the list is 0 to 360 and the detail 384 to 1024; at 1300dp, 0 to 412 and
  436 to 1024. Superseded by the 2026-12-04 amendment below: widths, gap and margins are now the design's, and only
  the list pane is in an `AnimatedPane`.
- Focus (owner, 2026-11-30): a detail takes keyboard focus when it enters the pane: opened beside its list, opened
  over another detail, or returned to by back. Each detail's content sits in a focus group that asks for focus once,
  when it enters composition, so a leaving detail never takes it back; with nothing focusable inside, nothing
  happens. The library scene only focused a detail shown when the scene first appeared, because the scaffold's value
  is equal with and without a detail. After the last detail closes nothing is focused.
- Reduced motion and the panes themselves: measured, a pane's bounds jump when the window crosses a size class (1000dp
  to 1300dp) with full and with reduced motion alike, and the panes' own enter and exit cannot run, because both
  panes are expanded whenever the scene exists. So `AnimatedPane` keeps Material's defaults. Superseded in part by the
  2026-12-04 amendment below: only the list pane keeps it.
- Motion: the detail pane is an `AnimatedContent` over the detail entry, keyed by its content key, clipped to the
  pane (the clip is superseded by the 2026-12-04 amendment below: it is at the window edge). It keeps composing the
  outgoing entry until its exit ends. Specs come from `AppTheme.motion`: slide on
  `spatial(MotionSpeed.Default)` plus fade on `effects(MotionSpeed.Default)`, or the fade alone when reduced. The
  slide uses `slideIntoContainer(Start)` and `slideOutOfContainer(End)`, which take the side from the layout
  direction. Motion is read inside the scene, so `AppNavHost` does not change.
- Dependencies (owner, 2026-11-30; ADR 0002): `ListDetailPaneScaffold` is in `adaptive-layout` 1.3.0, which was already
  in the app through `adaptive-navigation3`. `core:designsystem` now declares `adaptive-layout` itself, as it does
  `window-core`, and no longer declares `adaptive-navigation3`, which nothing imports; with it `adaptive-navigation`
  leaves the app, and nothing else changes on the JVM or Android classpaths. `adaptive-navigation3` stays as a
  test-only dependency of the module for the canary below. The supporting-pane scene for check-in (section 10) is
  the project's own since DS2 (the DS2 amendment below), so `adaptive-navigation3` stays test-only.

Revisit when (owner, 2026-11-30): `LibraryListDetailCanaryTest` in `core:designsystem` fails. It hosts the library's
`ListDetailSceneStrategy` at 1000dp, with a one-second slide and fade asked for through `paneAnimation` on both
entries, and pins what the library does today: an opened detail is in its place on the second frame with no position
in between, and a closed one is gone on the second frame. Run against the project's own scene it fails both ways
(planted, reverted). It runs with `:core:designsystem:jvmTest`, so an upgrade of the adaptive library that changes
this fails the build. Then: evaluate migrating back to `ListDetailSceneStrategy`, and delete the canary and the
test-only dependency. What it cannot tell: whether the library also keeps the list in place, mirrors right to left,
follows reduced motion and moves focus; those are checked by hand when it fails.

Approved by the owner on 2026-11-30: the behaviour above and assumptions 1 to 4 below as written. Assumption 5 was
changed by the owner and is recorded as decided.

1. Back with a detail open in a wide window closes the detail (`previousEntries` is the stack without its top), in
   line with "one back stack" above. The library scene reported no previous entries there, so system back left the
   whole list-detail, which at the root means the platform handled it; no document asked for that. A predictive back
   gesture starts the same timed exit when it begins and brings the detail back if cancelled; it is not scrubbed by
   the gesture.
2. A detail opened over a detail (`[list, d1, d2]`) replaces it in the pane: `d1` leaves towards the end while `d2`
   enters from the end; back returns to `d1`, which also enters from the end while `d2` leaves towards it.
3. A detail whose list is not below it shows alone, full width, at every size. The library showed it beside an empty
   list pane.
4. With no detail open the detail pane is empty; a placeholder is added by the first screen that designs one.
   Superseded by the 2026-12-04 amendment below: the list entry supplies the placeholder.
5. Decided, replacing the assumption that focus stays as the library left it: when a detail opens, keyboard and
   screen-reader focus moves to it, also on back to a previous detail (the Focus item above). Screen-reader focus is
   expected to follow keyboard focus; no common test can drive it (`docs/UNVERIFIED.md`).

Tests: `AppListDetailSceneStrategyTest` in `core:designsystem` (which entries make the scene, its key, previous
entries, `null` below two partitions); `AppNavHostPaneMotionTest` in `:composeApp` at 1000dp (open, close with back,
both also right-to-left, reduced motion, the closing detail keeping its state and its ViewModel until its exit ends,
the list in place on every frame, the pane bounds at 1000dp and 1300dp (their values superseded by the 2026-12-04
amendment below), a detail over a detail and back, a detail's
saved state kept while another is over it, focus on a detail shown first, opened beside its list, opened over a
detail and returned to, and a detail with nothing focusable) and at compact width (opening a detail is still the C23
push); `AppNavHostScenesTest` unchanged. Each was planted and reverted: no exit, a fixed direction, the slide with
reduced motion, no partition gate, a key that includes the detail, no previous entries, a fixed scaffold value, no
focus request, a constant content key. Back is driven through the navigator; the system back event and the
predictive gesture are not driven by a test (`docs/UNVERIFIED.md`).

### Amendment, 2026-12-04: the proof slice's two panes (plan C34 steps 8 to 10)

Sources: `docs/designs/proof-slice/REVIEW.md` c9, a1, a2, a3, d10, d12 and d13, and `HANDOFF-21.md` section 3.3.
This replaces the Layout item's widths, the `AnimatedPane` on the detail pane, the clip to the pane, assumption 4
and the pane bounds the tests pinned; everything else above stands.

- Bounds: the list pane is `AppSpacing.listPaneWidth` (320dp at Default; a1) on the leading side, the gap is
  `AppSpacing.paneGap` (16dp, no divider; a2), and the detail takes the rest. Outside each pane the scene puts
  `screenMargin - x4` (32 - 16 = 16dp at Expanded and larger), because a pane's own content keeps 16dp inside its
  edge (d10, owner 2026-12-03, "Follow the frames"). In a 1024 by 768 test root at 1000dp and at 1300dp alike: list
  16 to 336, detail 352 to 1008; right to left, list 688 to 1008 and detail 16 to 672. A vertical hinge still splits
  the panes at the hinge, with the outer margins kept (`HingedSceneTest`).
- Insets: the scene pads for the side system bars around both panes and consumes them, so the panes' top bars pad
  only for the top (`UNVERIFIED.md`).
- `AnimatedPane` wraps the list pane only. The library's `AnimatedPane` clips at its pane, and in this scene the
  detail pane is always shown, so its pane animations never ran; the detail pane is the `AnimatedContent` alone.
- Clip: the scaffold clips at the scene's bounds, the window edge, so a sliding detail runs through the margin as
  the frames draw it (d13, owner 2026-12-03, "Window edge").
- Placeholder slot: `AppPaneRole.list(detailPlaceholder)` stores a composable in the list entry's metadata; the
  detail pane shows it, at full size, while no detail is open, and it enters and leaves exactly as a detail does
  (d12, owner 2026-12-03, "Slide like a detail"). It sits outside the entry decorators, so it must be stateless.
- Focus: unchanged in effect; an entering detail takes focus through `FocusedOnEntry`, not through the scaffold.
- The read: `isListBesideDetail()` is true inside the list pane of this scene, so a list draws its selected item
  only there (ADR 0010, decision 1).
- Escape (L6, plan C34 step 9): while a detail is open, the scene turns an Escape press that its content leaves
  unhandled into a completed back event on the window's navigation event dispatcher
  (`LocalNavigationEventDispatcherOwner`, through `navigation3-ui`'s `api`), so `NavDisplay` closes the detail as for
  any back, wherever focus is in the scene. A focused control that uses Escape itself, such as a text field, gets it
  first. With no detail open the scene leaves Escape alone. The order with the banner and the crash record is step
  34's.
- Escape on one pane (owner, 2026-12-04, "Keep it (Recommended)"; asked: "Desktop, narrow window (one pane): Compose
  already makes Escape act as Back, so pressing Escape on any screen goes back one screen (does nothing on the first
  screen). No document asks for this. Keep it?"): on desktop Compose Multiplatform 1.12 itself sends an Escape that
  nothing handled as a back event (`BackNavigationEventInput` in the window's scene mediator), so Escape goes back one
  screen on any screen and does nothing on the first. This is kept; no project code is involved (`UNVERIFIED.md`).
- One-pane push (plan C34 step 10; `DESIGN_SYSTEM.md` section 7; proof slice `REVIEW.md` b9): below two panes the
  scene gives way, so a detail opened from its list moves as the C23 push between any two screens. No code changed;
  `AppNavHostOnePanePushTest` checks it for role entries at compact and medium widths.

Tests: `AppNavHostPaneMotionTest` pins the bounds above, the placeholder's slide both ways and its cross-fade with
reduced motion, and the clip (hosted 800dp wide inside the 1024dp root, so only the scene's own clip stops the
detail); `AppNavHostScenesTest` the placeholder and the read; `HingedSceneTest` the hinge split; `TokenTest` the two
tokens; `AppNavHostEscapeTest` Escape with focus in the detail and in the list, a control that uses Escape, and no
detail open; `AppNavHostOnePanePushTest` the one-pane push forward at compact and medium widths, back, right to
left and with reduced motion. Each was planted and reverted.

## The open item (2026-12-03, ADR 0010)

A list learns which item is open in the detail pane from its own navigation interface:
`<Feature>Navigation` may expose `openItemId: Flow<String?>`, which `:composeApp` derives from the back stack by
route type (NAV-02). The list observes it with a start intent, and its Screen draws the selected pill only beside a
detail, from a read the list-detail scene provides. ADR 0010, decision 1, has the reasons, the rejected options and
what is still unproven.

## Amendment, 2026-12-05: a stack per top-level destination (P1 plan, lane S, S1)

`SPEC.md` gives P1 three destinations, Today, Illnesses and Insights; the P1 plan (section 2, decision 4) adds a stack
per destination. This replaces "One back stack" in the Decision; everything else stands.

Behaviour (owner, 2026-12-05, "Back goes to Today", plan section 12):

- Each open destination has its own stack, named by its root route. Switching between Illnesses and Insights keeps
  both stacks. Going to the start destination (Today once S7 makes it the start; the proof list until then), by
  switching or by Back, drops every other stack and keeps its own.
- Back pops the shown stack. At the root of another destination it returns to the start destination. At the start
  destination's root the platform handles it.
- On Android the first Back at the start destination's root does not leave the app: it shows an Info toast, "Press
  Back again to exit" (S15, draft), and a second Back within the toast's 4 s leaves the app. iOS and desktop have no
  Back that leaves the app, so nothing is shown there.

What was measured (throwaway host tests on the JVM, 2026-12-05, then kept as tests):

- `NavDisplay` clears an entry's saved state and ViewModel once it is off its list and out of composition. To keep a
  destination the user left, the host gets every kept stack in one list, the shown one last. Reordering that list
  keeps each entry's state and ViewModel; the same route twice in the list does not fail.
- `NavDisplay` takes Back whenever anything is below the top of its list. So no stack may sit below the start
  destination's root, or Back there would never reach the platform. Dropping the other stacks on going to the start
  destination, the owner's choice, keeps that true.

Decision:

- `NavigationSnapshot` holds `stacks: List<List<NavKey>>` in the host's order, the shown stack last. `init` rejects no
  stack, an empty stack and two stacks with one root, so such saved state is logged and not restored, as before.
  Saved state is not persisted to disk, so the shape change needs no migration.
- `Navigator` keeps its members. `backStack` is every kept stack flattened, `canGoBack` is false only at the start
  destination's root, `goBack` follows the behaviour above.
- `AppNavigator` adds `switchTo(root)` and `activeDestination: StateFlow<NavKey>`, both on the class only, as
  `navigateReplacing` is (taken by lane S, logged for review as S22 in `docs/DECISIONS-TO-REVIEW.md`):
  only `:composeApp` switches. The start stack is the only stack or the one directly below the shown one, so a
  predictive back gesture previews it. `switchTo` goes through the main dispatcher in one block, and the list, its
  mirror and the destination change together (NAV-04). `restore` puts
  saved stacks in this order whatever order they were saved in, adding the start stack if it is missing, so no stack is
  ever below the start destination's root.
- `ExitOnSecondBack` in `:composeApp`, composed by `App` before the host, holds the second-Back rule with a Navigation
  Event back handler that is enabled only at the start root, where the platform's Back leaves the app, and not while
  it waits for the second Back. `SystemBack` (one scanned class per platform, KMP-02) says where that is: Android only.
  The message goes through `ShellMessages`, a seam the toast library's sender replaces; until then
  `ToastsPendingShellMessages` logs it.
- Not decided here: what a switch looks like (S3 and S4), tapping the shown destination again (S3), and whether the
  same route in two stacks shares state (S3, quick log). Each is in `docs/UNVERIFIED.md`.

Tests: `NavigatorTest` (snapshot shapes), `AppNavigatorTest` (switching, Back at another destination's root, going to
the start destination, the shown destination, main-dispatcher order and the mirrors, snapshot and restore),
`SavedBackStackTest` (several stacks round trip; no stack, an empty stack and a repeated root are not restored),
`AppNavHostTest` (an entry of a destination switched away from keeps its state and ViewModel until its stack is
dropped), `ExitOnSecondBackTest` (first Back shows the message and does not leave; a second within the time leaves;
after it the message again; a root restored during the wait asks again, as the wait is not saved; nothing taken where
Back never leaves or away from the root). Planted, each reverted:
Back at another root doing nothing, going to the start keeping other stacks, the host given only the shown stack,
a snapshot accepting a repeated root, the wait never ending, the handler not stepping aside while waiting, the wait saved with `rememberSaveable`.

Design check:

- Patterns: Memento (`NavigationSnapshot`) grows to several stacks; the second Back is a small State holder in a
  composable, not a Store, because it has no input but Back and a timer.
- SOLID: features still see only their `<Feature>Navigation` (dependency inversion); the shell's switching stays in
  `:composeApp`, so the `Navigator` interface does not widen (interface segregation).
- Clean Architecture: presentation only; no domain type. The toast seam keeps the shell independent of the toast
  module's implementation.

## Amendment, 2026-12-10: the form scenes (P1 plan, lane DS, DS2)

Sources: `DESIGN_SYSTEM.md` sections 6, 7 and 10; check-in `REVIEW.md` b6 and b9; the decisions taken for DS2 and
logged as S94 to S99 in `docs/DECISIONS-TO-REVIEW.md`. Read in the sources of `navigation3-ui` 1.2.0. S5 wires check-in
to it.

What the library does, measured in a spike before building (DS2 spike, JVM host, a 1000 ms push):

- `NavDisplay` animates between scenes by scene class and key. A scene of the same class and key with other
  entries is the same content to it: opening a pane inside a screen's own scene left the screen at its place on
  every frame.
- With the project's own single-pane scene only from 840dp, a plain screen crossing 840dp changed scene class and
  slid its whole width (left edge 1024, 1023, 1022 ... per frame). With the project's scene at every size it stayed
  at 0 on every frame. A list crossing 840dp already slides the same way, between the library's single pane and the
  list-detail scene; that is older than DS2 and is left as it is (`UNVERIFIED.md`; a follow-up in the plan).
- Overlay scenes are kept by key alone, and `NavDisplay` calls `content` and `onRemove` on the instance it kept. So
  the sheet and the dialog need different keys, or the sheet would stay when the window widens, and the sheet's
  state can live on the scene for `onRemove` to hide it. While a removed overlay hides, the entry stays in it, so its
  new container waits empty (S99). Entry content is movable, so the form kept even its plain `remember` state when it
  moved; the contract asks for saveable state all the same.

Decision (main-session choices, 2026-12-10, for the owner to confirm: S94 to S99 in `docs/DECISIONS-TO-REVIEW.md`;
the hinge is the owner's, below):

- Content contract: `AppModalForm(title, close, footer) { body }`, public in `core:designsystem`, draws the title
  row, a body that scrolls and a footer that does not. `close` is `AppModalClose(label, onClick)`: the Close button's
  name and action in one value, because six parameters would fail detekt's `LongParameterList` (BUILD-04), as
  `AppTextFieldOptions` does for the text field. The scene draws only the container. The feature
  draws Close and decides what it does, such as asking before dropping a changed form; the scrim, Escape and Back go
  to `NavDisplay`'s back. The scene holds no form state. `AppBottomSheet` and `AppDialog` keep their signatures and
  share their containers with the scenes (`ModalSheetContainer`, `ModalDialogContainer`).
- The role: `AppModalRole.form()` in `AppPaneRole.kt` (on the KT-03 allowlist), the library's metadata map.
- `rememberAppSceneStrategies()` keeps its signature and now gives, in order: the library's dialog strategy;
  `AppModalSceneStrategy`, a sheet at Compact and a dialog at Medium, both overlays over the entries below; the
  list-detail strategy; and `AppSinglePaneSceneStrategy`, the project's single-pane scene at every size, keyed by the
  entry's content key as the library's. The strategies are remembered by the pane directive, from
  `currentWindowAdaptiveInfoV2()`, and the size class, `AppTheme.windowSize`, which the window root read once
  (UI-09).
- Sheet: the `AppBottomSheet` container (`DESIGN_SYSTEM.md` sections 6 and 11: `surfaceContainerLow`, 32dp top
  corners, handle, scrim 35% and 55%, the 40dp top stop), keyed `form-sheet:` plus the entry's key. Its `onRemove` hides it, so Close, Escape and
  Back all slide it away; the fallback of popping without the slide was not needed.
- Dialog: the `AppDialog` container up to 560dp wide, centred, as tall as the form up to the window less 48dp, keyed
  `form-dialog:` plus the entry's key; the platform's scrim and motion (S98).
- Supporting pane, Expanded and Large: the single-pane and list-detail scenes each have a pane slot, filled when a
  form is on top of the stack. Geometry, look and motion are S94 to S96; beside a list and its detail the screen
  keeps its top entry alone (S97), with the scene's start margin and start inset, so its content starts on the
  screen margin; the list leaves and the entry moves to the start at once, without motion, while the pane slides
  in. The screen beside an open pane does not take the end system-bar inset. The pane springs in from the end edge
  by its own width, clipped at the window, and cross-fades with reduced motion. Inside it, `AppModalForm` names the
  pane for screen readers with its title (`paneTitle`, S105, through `LocalInSupportingPane`, allowlisted in ADR
  0009); Material names the sheet itself.
- Hinge (owner, 2026-12-10, "Split at the hinge"): with a vertical separating hinge inside the scene, the screen ends
  at the hinge and the pane fills the side after it, keeping `screenMargin` at its top, bottom and end; elsewhere it
  is 400dp. The scene reads its place in the window when placed, so the first frame on a hinged window shows 400dp.
- UI-17 gap: the pane is the project's own `Row`, not Material's `SupportingPaneScaffold`. The scaffold's
  `AnimatedPane` clips at the pane, not at the window edge, and the scaffold animates the screen's bounds with the
  pane, so the screen would not keep its width until the pane has left (S96); the list-detail scene's detail pane
  left `AnimatedPane` for the same reason (above). The hinge is handled from the same `PaneScaffoldDirective` the
  list-detail scaffold uses.
- Escape: inside the sheet's and dialog's content, and around the whole scene while the pane is open, an Escape that
  no control used becomes a completed back event, as in the list-detail scene. Focus: the sheet and dialog use
  Material's; the pane takes focus when it opens and gives it back to what had it in the screen when it closes.
- Size-class change while open: the same entry is re-hosted in the new container (S99). A form alone on the stack
  shows as a screen, because an overlay needs entries under it (`NavDisplay` requires them).

Tests: `ModalSceneStrategyTest` (which scene at each size, the two overlay keys, one key for a screen at every size and
with its pane, a form alone, and the order and first scene of the real `rememberAppSceneStrategies()`),
`HingedPaneTest` (the pane after a hinge, left to right and right to left, and 400dp without one), `AppListDetailSceneStrategyTest` (the top
entry alone beside the pane, the key kept, back closing the form), `ModalFormTest` (heading, Close, the scrolling body
and fixed footer, the footer at the bottom of a taller container) and `ModalScenesTest`, which hosts `NavDisplay` with
`rememberAppSceneStrategies()`: the sheet at 400dp and its slide on Close and on Back, a tall form scrolling in the
sheet under a fixed footer, Escape in the sheet and the dialog, the pane title only in the pane, the
560dp dialog and its 24dp margins with a tall form, the pane's bounds at 1000dp and 1300dp, the screen still and
narrowing at once while the pane slides in, the pane leaving before the screen widens, the reduced-motion fade,
focus into the pane and back to the opener, Escape and a control that uses it, a list and detail giving way to the
detail with its start margin and content on the screen margin, the form's state through Compact, Medium, Expanded and back with no slide, a plain screen not sliding across
840dp, and a form alone. Planted and reverted, each caught: the sheet and the dialog
sharing a key, no hide in `onRemove`, the single-pane scene only from Expanded, a 360dp pane, no exit for the pane,
the slide under reduced motion, no focus request in the pane, no focus return, no Escape around the pane, no Escape
in the sheet, the size class missing from the strategies' `remember` key, the list kept beside the pane, the footer
not pushed to the bottom, no dialog margin, an overlay for a form alone (it crashed `NavDisplay`), no Escape in the
dialog, the hinge ignored, no start margin for the lone entry, no pane title, the title named in the sheet too, and
the modal and list-detail strategies swapped.

Design check:

- Patterns: Strategy, as Navigation 3 defines it, two more behind the existing Facade (`rememberAppSceneStrategies`);
  Template Method in Kotlin form for the form (fixed frame, feature slots). Decorator rejected again: a scene
  decorator cannot reach a pane inside a scene.
- SOLID: single responsibility, the scene owns the container and the feature owns the form and its state; open-closed,
  features add `AppModalRole.form()` and need no new host code; the shared containers keep `AppBottomSheet` and
  `AppDialog` unchanged.
- Clean Architecture: presentation only; no Material or adaptive type leaves `core:designsystem` (UI-02), and the role
  stays a metadata map at the edge.

## Options rejected

- Form scenes (DS2), the project's single-pane scene only at Expanded and larger: a plain screen crossing 840dp
  would slide its whole width (spike above).
- Form scenes (DS2), one key for the sheet and the dialog: `NavDisplay` keeps overlays by key, so the sheet would stay
  in a medium window.
- Form scenes (DS2), Material's `SupportingPaneScaffold` inside the scenes: its pane is sized and animated by the
  scaffold, clipped at the pane, so the 400dp width, the margins, the window-edge clip and the screen widening only
  after the pane leaves would each be worked around, as the list-detail scaffold's detail pane was (above).

- Detail pane motion, animate opening only (an entry wrapper that animates itself in): closing would still cut.
- Detail pane motion through `ListDetailSceneStrategy.paneAnimation` metadata: read by the library but never run at
  two panes (tried, C23 hand-off).
- Detail pane motion through a `SceneDecoratorStrategy`: it would have to draw the outgoing detail as an overlay
  placed over the pane by measured bounds, a second layout to keep in step with the scaffold.
- Detail pane motion by hiding the detail pane when it is empty: rejected by the owner; the list would resize.
- Detail pane motion by handing the outgoing entry to the library scene's `detailPlaceholder`: the entry would move
  between two call sites inside an internal class, and its state would survive only by an implementation detail.
- A hand-written two-pane row instead of `ListDetailPaneScaffold`: it would need its own widths, gap and hinge
  handling, which no document specifies.
- Back stack created in composition with `rememberNavBackStack`: a Processor could not reach it.
- Navigation as an Effect collected by the screen: forbidden by MVI-10.
- A stack per top-level destination in the foundation: nothing there could exercise it (added for P1 by the
  amendment of 2026-12-05).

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

Design check for the detail pane motion (2026-11-30):

- Patterns: Strategy, as Navigation 3 defines it (`SceneStrategy`), replacing one strategy behind the existing Facade
  (`rememberAppSceneStrategies`). Decorator rejected: it cannot reach the pane. No state holder: `AnimatedContent`
  already keeps the outgoing content, which is the Compose idiom.
- SOLID: open-closed and single responsibility are under pressure, because motion could have leaked into
  `AppNavHost` or the entries. The scene owns pane layout and pane motion; callers and the facade's signatures do not
  change. Dependency inversion: the scene reads motion from the theme, not from a parameter of the host.
- Clean Architecture: no domain type or use case; this is presentation only. The boundary that matters, no Material
  or adaptive type outside `core:designsystem` (UI-02), holds; roles stay a metadata map at the edge.
