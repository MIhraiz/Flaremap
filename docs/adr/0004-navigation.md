# 0004: Navigation 3 with a DI-owned back stack

- Status: Accepted for Navigation 3, one DI-provided `Navigator`, routes as classes, navigation only
  from the Processor through `<Feature>Navigation`. Proposed for the contract and the adaptive wiring. Back stack restore through saved state is accepted (plan, D3).
  Accepted by the owner, 2026-12-14 (S630): a back belongs to one entry (the amendment of that date; it replaces the
  shape of S593).
  Accepted by the owner, 2026-12-17: the menu role, `AppModalRole.menu()` (the amendment of that date; S719, S720
  and S722; S721 is the integrator's choice; built in lane `app` on 2026-12-17).
  The start over and a root alone (the amendment of 2026-12-20) carry out ADR 0014, decision 4.
- Date: 2026-11-25
- Rules: NAV-01 to NAV-06, MVI-14, UI-02, UI-09, MOD-02, BUILD-05.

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

## Amendment, 2026-12-14: a back belongs to one entry (accepted; replaces the shape of S593)

- Status: Accepted by the owner, 2026-12-14, as written, NAV-06 included (S630); the gesture on a form that would ask
  shows no pop preview and asks when it completes (option (a), S631); a second "Add person" while an editor is on top
  is ignored (S632). Built with the person editor lane. It was written after the code it judges: the lane had added
  `AppBackInterception`, `ProvideAppBackInterception` and `AppBackInterceptor` to `core:designsystem` and wired
  `AppNavHost` and the form scenes to them (S593) with no approved design first (PROC-02, PROC-03). This is that
  design, and it changed the shape.
- Rules: PROC-02, PROC-03, NAV-02 to NAV-05, MVI-11, MVI-14, UI-11, UI-12, MOD-03, TEST-01.
- Sources: the review of S593; `AppBackInterception.kt`, `AppModalSceneStrategy.kt`, `AppNavHost.kt`,
  `AppNavigator.kt`, `AppPeopleNavigation.kt`, `PersonEditorProcessor.kt` at `af2f37d`; the sources of
  `navigation3-runtime` 1.2.2 and `navigationevent` 1.1.1. The sources of `navigation3-ui` were not at hand, so what
  `NavDisplay` does inside is not asserted here (see "Not verified").

### What is wrong with S593

1. The interceptors are one app-wide list and the latest registered is asked; the sheet reads one app-wide
   `isIntercepting`. Neither names the entry the back would pop. A screen under a form that registers later takes the
   form's back, and the DS2 amendment says a leaving entry keeps composing until its exit ends, so a form on its way
   out can take the next back.
2. A sheet drag asks on every settle. On an unchanged form each ask becomes `navigation.back()`, and
   `AppNavigator.goBack()` pops whatever is on top when its change runs, so two asks can pop the editor and then the
   list under it. `IntentPolicy.Once` does not prevent this: it ignores an intent only while one with its key runs, and
   the first back has finished by then.
3. No test shows that an interceptor that left the composition stops taking backs.
4. The interceptor is always on, so the navigation event system cannot know before a gesture ends whether the form
   will ask. A predictive back gesture would preview a pop that then does not happen.

### What the libraries give (read in their sources)

- `NavEntry.key` is private. A `NavEntryDecorator` and a scene see `contentKey` and `metadata` only; `contentKey` is
  what the saveable-state and ViewModel-store decorators already scope by. `defaultContentKey` is internal, so the
  host cannot work a content key out of a route by itself, but the entry provider returns a `NavEntry` whose
  `contentKey` is public.
- `NavEntryDecorator(onPop, decorate)`: `decorate` wraps an entry's content, `onPop` is called with the content key of
  an entry that left the stack, once it is also out of the composition.
- Navigation event handlers are asked last added first, among the enabled ones; setting `isBackEnabled` does not
  move a handler. The compose `NavigationBackHandler` is to be called unconditionally with `isBackEnabled`, and its
  documentation warns that a gesture can arrive in the frame before a changed `isBackEnabled` is seen.

### Decision

Every back names the entry it leaves, and a pop happens only if that entry is still on top when the pop runs.

**1. Identity.** An entry is named by its content key wherever Compose is (decorator, scenes, interceptor), and by its
route and its place in the list wherever the navigator is. The host is the one place that has both: it reads the top
route from `navigator.backStack` and gets its content key from the entry provider (`provider(top).contentKey`; nothing
is composed by that call). It reads them when a back happens, not only when it composes, so a back never acts on a
top that a finished pop has already replaced.

**2. The public surface of `core:designsystem`** (two declarations, replacing the three of S593):

```kotlin
/**
 * Host side: wraps `NavDisplay`. [topContentKey] gives the content key of the entry a back would pop, read at each
 * back; [pop] pops that entry. [content] gets the decorator for `entryDecorators` and the `onBack` for `NavDisplay`.
 */
@Composable
public fun <T : Any> AppBackInterceptionHost(
    topContentKey: () -> Any,
    pop: () -> Unit,
    content: @Composable (entryDecorator: NavEntryDecorator<T>, onBack: () -> Unit) -> Unit,
)

/** Screen side: while [enabled], a back that would pop this screen's entry calls [onBack] instead. */
@Composable
public fun AppBackInterceptor(enabled: Boolean, onBack: () -> Unit)
```

- `AppBackInterception` becomes internal: a registry from content key to the one interceptor of that entry, held in
  snapshot state so that "does the top entry intercept" can be read in composition. `ProvideAppBackInterception` and
  the public `back(pop)` are removed.
- `LocalAppBackInterception` stays the only composition local (same name, so ADR 0009's allowlist entry keeps its
  name and count). Its value becomes the registry plus the content key of the entry it is read in: the host provides
  it with no key, for the scenes; the decorator provides it again around each entry's content with `entry.contentKey`.
  The screen cannot be handed a key (MVI-14, NAV-03), so the binding has to be ambient, and the decorator is how
  Navigation 3 scopes things to an entry.
- `AppBackInterceptor` registers under the key it finds and removes itself when it leaves the composition; the
  decorator's `onPop` removes whatever is left for a popped key. With no key (a preview, a host without the
  decorator) it registers nothing and nothing fails.
- `enabled` has no default: each screen says when it would not simply leave. The person editor passes one pure
  function of its State and the pending input, the same function its Processor uses to decide, so the two cannot
  drift: true while a write runs (the back is swallowed, MVI-11) or while something typed would be lost (UI-12).
  The Processor stays the authority; `enabled` only tells the host and the sheet in advance.

**3. One keyed back.** Inside the registry there is one function every back ends in, `back(contentKey)`:

1. `contentKey` is not `topContentKey()` now: nothing happens. The back was for an entry that is no longer on top.
2. That entry has an enabled interceptor: it is asked, and nothing is popped.
3. Otherwise `pop()`.

Resolution is always by key, never by who is composed.

| Back | Path | Key it names |
|---|---|---|
| System Back, a completed back gesture, Escape (already sent as a navigation event by `rememberBackOnEscape`) | `NavDisplay`'s own handler calls the `onBack` the host was handed, which is `back(topContentKey())`. | the top, read then |
| Scrim tap, tap outside the dialog, the container's own dismissal | The form scenes' `onDismissRequest` calls `back(form.contentKey)`, not the scene's `onBack`. | the scene's own form |
| Sheet drag | `confirmValueChange(Hidden)` refuses, and calls `back(form.contentKey)`, only while the form is not leaving and its interceptor is enabled; otherwise the sheet hides and its dismissal is the row above. The app-wide `isIntercepting` is removed. | the scene's own form |

So a screen under a form, beside it in a pane, or still composing while it leaves is never asked for a back that is not
its own, and a dismissal that arrives after its form was popped (a sheet still hiding, a second settle) pops nothing,
whatever Material's count of dismissals is. A clean form (not enabled) is dismissed by its container as any sheet is.
An enabled form may be asked more than once in one drag; asking twice shows one question.

The ask lives in `back`, so it does not depend on the order of navigation event handlers. A second piece does, and
only for what a gesture shows: see 5.

**4. A pop is idempotent per entry.** On `AppNavigator`, class only, as `navigateReplacing` and `openCheckIn` are:

```kotlin
/** Pops the shown stack only if, when this change runs, the host's list has [size] entries and ends in [route]. */
fun goBackFrom(route: NavKey, size: Int)

/** Pops the shown stack only if [leaving] accepts its top when this change runs. */
fun goBackFrom(leaving: (NavKey) -> Boolean)
```

- Both judge inside the queued change, after every change queued before it (NAV-04), never when called: two callers
  can both pass a call-time check before either pop runs. Otherwise they behave as `goBack()` does, including Back at
  another destination's root.
- The host's `pop` calls the first with the last route and the size of `navigator.backStack` (every kept stack, the
  shown one last), both read in the event, so two equal routes one above the other are still two entries. Two backs
  for one entry give one pop. This is the second guard behind `back(contentKey)`: it covers a pop that is queued and
  has not run yet, which the content key cannot see.
- Each `<Feature>Navigation` method that leaves a screen is implemented with the second, with that screen's route
  type: `AppPeopleNavigation`, `AppDemoNavigation`, `AppDemoDetailNavigation`. NAV-02 keeps routes out of the feature
  interface, so the app module supplies the predicate. One method cannot serve two screens: `PeopleNavigation.back()`
  is called by the list and by the editor today, so the editor gets its own `closeEditor()` and `back()` stays the
  list's.
- `Navigator.goBack()` stays on the interface, unconditional, for the contract and its fakes. Nothing in `:composeApp`
  outside `AppNavigator` calls it after this.
- Rule, added to `docs/standards.md` on acceptance: "NAV-06. A back names the entry it leaves
  and pops only if that entry is on top when the change runs: the host names the top it read, a scene its own entry,
  and a `<Feature>Navigation` method that leaves a screen is implemented as a pop of that screen's route only. One
  such method per screen. T: two leaves of one entry queued before the main dispatcher runs give one pop; R: no
  `goBack()` call in `:composeApp` outside `AppNavigator`."
- Assumed, not solved here: equal routes are never both in the list. They share one content key, so they would
  share one interceptor here as they already share saved state and a ViewModel, and two leaves by route type would
  close both (two `PersonEditorRoute()` after a double tap on "Add person"). Opening such a route should ignore the
  tap when one is on top, as `openCheckIn` does. The owner chose that for "Add person" (S632); it is built as
  `AppNavigator.navigateUnlessOnTop`, judged in the queued change (S635). Opening a person's editor from the list
  does the same (S641, 2026-12-15).

**5. Predictive back** (the visible part confirmed by the owner, 2026-12-14: no preview on a form that would ask, S631).

- `AppBackInterceptionHost` composes one `NavigationBackHandler` after `content`, so it is newer than `NavDisplay`'s
  own, enabled only while the entry of `topContentKey()` has an enabled interceptor. It draws nothing; on completion
  it calls `back(topContentKey())`; cancelled, it does nothing. Its only job is to keep the gesture away from
  `NavDisplay` so that no pop is previewed that will not happen. If it ever is not the one asked (the order, or the
  stale frame the library warns of), `NavDisplay` previews the pop and its `onBack` still asks: the question is never
  skipped.
- Top entry not intercepting: nothing changes. `NavDisplay`'s handler gets the gesture and previews the pop as today.
- Top entry intercepting, in the pane or a plain screen: the screen stays still during the gesture and is asked when
  it completes.
- Sheet and dialog: where the platform gives the container its own window and back (Material's sheet and dialog), the
  gesture ends in the container's dismissal, which is the scene path of 3; elsewhere it is the host path. Either way
  it ends in `back` with the form's key.
- Rejected: leaving `NavDisplay` to preview and asking on completion (a preview of a pop that is then refused).

### Tests the implementation must have

Common tests, fakes only (TEST-01). Each names the plant that must fail it.

`BackInterceptionTest` (`core:designsystem`, the test host with `AppBackInterceptionHost` and its decorator):

- The existing cases keep passing: Back and Escape ask in the sheet, the dialog and the pane; the scrim and the tap
  outside ask; a form leaving its own way still slides the sheet away.
- A disposed interceptor stops taking backs: the interceptor leaves the composition while its entry stays, then Back
  pops and nobody is asked; the same with `enabled = false`; and a form that was popped and is still composing in its
  exit is not asked for the next Back, which goes to the entry now on top. Plants: no removal on dispose; `enabled`
  ignored; resolving by the latest registered instead of the top key.
- A dismissal from a scene whose form is already popped pops nothing: with the stack at `[screen, form]`, the form
  is popped and then the sheet's and the dialog's `onDismissRequest` run again; the stack stays `[screen]` and the
  pop ran once. Plant: the scene calling its `onBack` instead of `back(form.contentKey)`.
- A screen composed under a form does not steal its back, at Compact, Medium and Expanded, with the screen's
  interceptor registering after the form's: Back, Escape, the scrim and a drag go to the form (asked, or popped when
  it has no interceptor) and the screen is never asked. The other way round: with the form gone, the screen is asked.
  Plants: the sheet reading any interceptor; `back` asking any enabled interceptor instead of the top's.
- A drag of a clean form (not enabled) asks nobody and calls the pop exactly once. A drag of an enabled form keeps
  the sheet where it is. Plant: the veto not checking `enabled`.
- A back gesture (started, progressed, completed through `DirectNavigationEventInput`) on an intercepting top entry
  leaves both screens in place while in progress and asks once on completion; cancelled, it asks nobody; on a top
  entry that does not intercept, the pop is previewed as before. Plant: the host handler never enabled.
- With that handler taken out of the test host, Back on an intercepting form still asks, because `onBack` asks.
  Plant: `onBack` popping without `back`.

`AppNavigatorTest`:

- Two `goBackFrom` for one entry, queued before the main dispatcher runs, give one pop; by route and size and by
  predicate; with equal routes one above the other the route-and-size form pops one. A `goBackFrom` whose entry is no
  longer on top changes nothing. At another destination's root it returns to the start destination once. Plants: the
  guard judged at call time; the guard removed.

`PersonEditorBackTest` (`:composeApp`, the real `AppNavigator`, `AppNavHost`, people entries, fake repository):

- Dragging an unchanged editor down leaves exactly `[..., PeopleRoute]`. Also with an editor whose interceptor is
  forced on and that leaves on every ask: the stack is still exactly `[..., PeopleRoute]`, which is the case that
  fails without the guard. Plants: `closeEditor()` calling `goBack()`; the host popping without naming its top.
- The existing cases keep passing with `enabled`: a changed editor asks on Back, Escape, scrim and drag; an unchanged
  one closes. Added: a back while a write runs does nothing, by each of the four.

`PersonEditorProcessorTest` and the screen test: the Processor and the screen's `enabled` use one function, so a
table of State and pending input gives the same answer to both. Plant: `enabled` true only for changes, not while a
write runs.

As built (2026-12-14, S640): detekt's limit of 11 functions per class left no room for two new members on
`AppNavigator`, so the class has one, `goBackIf(applies)`, judged in the queued change, and the two `goBackFrom` above
are extension functions on `AppNavigator` built on it, with the same names and behaviour. `goBackIf` is `internal`
(Kotlin has no file-private member), so NAV-06's review check also says only those two call it. `goBack()` pops on
its own and does not call `goBackIf`. `DemoNavigation.back()`, which no screen called, is removed with its
implementation and tests (owner, 2026-12-17, S638), so `AppDemoNavigation` has no way out. `AppBackInterception.kt` is
on KT-03's allowlist for `Any` (S639): Navigation 3's content keys are typed `Any`, and the interceptors are keyed by
them.

Amended (2026-12-18, illnesses row 3, S806): `goBackIf` now takes `pops`, which reads the stack in the queued change
and says how many entries to pop, 0 for none; the two `goBackFrom` above give 1 or 0. A third extension,
`goBackFrom(leaving, alsoLeaving)`, pops the top named by `leaving` and, when the entry directly under it is named by
`alsoLeaving`, that one too, so a saved new illness's editor and the templates that opened it leave together in one
change. NAV-06's rule and its review check name the third (`AppNavigatorTest`).

### What the implementer changes

`AppBackInterception.kt`, `AppModalSceneStrategy.kt` and their tests; `AppNavHost.kt`, `AppNavigator.kt` and the three
`App*Navigation` classes; `PeopleNavigation` (`closeEditor()`), its fake and the editor's Processor, State function
and screen; the hosts in `PersonEditorScreenTest` and `PersonEditorBackTest`; the MOD-03 allowlist if a name on it
changes. Then the as-built lines: ADR 0007's component list (the back interception's names), ADR 0009's
`LocalAppBackInterception` entry (what it carries), `docs/UNVERIFIED.md`, and NAV-06 in `docs/standards.md` once the
owner accepts. No dependency is added: `navigationevent-compose` is already used by `core:designsystem`
(`rememberBackOnEscape`).

### Not verified

- `navigation3-ui` 1.2.0 was not read for this amendment: that `NavDisplay` registers its back handler once, so a
  handler composed after it stays newer; that it calls `onBack` once per completed back for the project's scenes
  (each has `previousEntries = entries.dropLast(1)`); and how it draws a gesture in progress. Only the preview rests
  on the first and the third; asking and popping do not. The tests above are the proof; if the order does not hold,
  the fallback is to give the host handler the overlay priority, to be raised before it is used.
- The back of Material's sheet and dialog windows on Android and iOS, and any predictive back on a device.

### Design check

- Patterns: a keyed Registry instead of a stack of listeners, with one function every back ends in. Chain of
  Responsibility is what the navigation event dispatcher already is; it is used only to keep a gesture from being
  previewed, not to decide who is asked. A
  Mediator between scenes and screens was not needed: the key is the whole contract. Kotlin idiom: a guard evaluated
  in the queued change, as `navigateReplacing` does.
- SOLID: single responsibility was under pressure, because S593 let any composed screen answer any back; now the
  registry decides by key who is asked, a scene speaks only for its own form, and the navigator alone decides whether
  a pop still applies. Interface segregation: `Navigator` does not widen, the guarded pops are on the app's class, and
  features see only an intent-named method.
- Clean Architecture: presentation only, no domain type or use case. The boundaries hold: routes stay out of
  `core:designsystem` (content keys only), content keys stay out of the navigator (routes only), and the host is the
  one place that maps one to the other.

## Amendment, 2026-12-17: the menu role (accepted; built)

- Status: Accepted by the owner, 2026-12-17, with the answers under "Answered by the owner" below (S719, S720 and
  S722; S721 is the integrator's choice).
  Built in lane `app` on 2026-12-17 (see "As built" below). The owner decided the behaviour it starts from on 2026-12-17: the person
  switcher is a bottom sheet at Compact and a 320dp menu from Medium up, styled as a Material menu (level 2 shadow,
  `surfaceContainerHighest`), under Today's avatar (03-b7); Today is not built, so until it is the menu opens at the
  window's top-start corner. The small choices are S710 to S718 in `docs/DECISIONS-TO-REVIEW.md`; the two questions
  and three disagreements between documents it raised are answered (below).
- Rules: PROC-01 to PROC-03, NAV-01 to NAV-03, NAV-06, MVI-14, UI-02, UI-05, UI-09, UI-13, UI-17, A11Y-01, A11Y-03,
  A11Y-06, MOD-01, KT-02, KT-03, TEST-01.
- Sources: `DESIGN_SYSTEM.md` sections 3.2, 5, 6, 6.1 and 11 (person switcher); app-shell `REVIEW.md` a1, b6, b7;
  desktop-density `REVIEW.md` b6 and c4; onboarding-people `REVIEW.md` b10; the DS2 and 2026-12-14 amendments above;
  ADR 0011, "Accepted: option A′". Read in the sources of JetBrains `material3` 1.12.0-alpha03 (`Menu.kt`,
  `MenuPosition.kt`, `SkikoMenu.skiko.kt`) and `ui` 1.12.2 (`Popup.skiko.kt`); for Android, androidx `material3`
  1.5.0-alpha22 (`AndroidMenu.android.kt`), which the JetBrains artifact's module file requires, and androidx
  `ui-android` 1.12.1 (`AndroidPopup.android.kt`), the copy in the Gradle cache, whose resolved version was not
  checked. No code was run for this amendment: each library fact below is "read", and the tests are the proof.
- It proposes an answer to the P1 plan's unverified item "whether a switcher menu anchored under the avatar can be a
  Navigation 3 scene; the fallback is a dialog scene": an overlay scene. `MenuSceneTest` is the proof; until it
  passes, the dialog fallback stays the fallback.

### What Material gives (read)

- `DropdownMenu(expanded, onDismissRequest, modifier, offset, scrollState, properties, shape, containerColor,
  tonalElevation, shadowElevation, border, content)`. `modifier` goes on the content column, so
  `Modifier.width(320.dp)` sets the width (a `DropdownMenuItem`'s 280dp cap is only its intrinsic preference). The
  column scrolls by itself. Shape, colour and shadow are parameters; the default shadow is already level 2 (3dp).
- Not parameters: 8dp padding above and below the content, and a `DropdownMenuItem`'s 48dp minimum height
  (`UNVERIFIED.md` DR18).
- Placement: the menu is a `Popup` placed against its parent layout. It tries its start on the parent's start, then
  end on end, then the window edge, by layout direction; and its top on the parent's bottom, then its bottom on the
  parent's top. It keeps 48dp from the window's top and bottom and no margin at the sides (Android and skiko alike).
- Motion: scale and fade on the theme's fast spatial and fast effects specs, so with reduced motion `AppTheme`
  already gives it a snap and a fade (A11Y-06). Once `expanded` is false the popup and its content leave the
  composition when that exit ends.
- The popup is focusable by default. On desktop and iOS a focusable popup takes every press outside it (the press is
  consumed and `onDismissRequest` is called on the press), holds key focus, and registers its own handler on the
  window's navigation event dispatcher, so a Back and an unused Escape call `onDismissRequest`. On Android the popup
  window handles the Back and Escape keys and a touch outside it the same way. Up and Down move focus between rows.

### Options

**The container** (the scene is the same for each):

| | (a) `DropdownMenu` | (b) `DropdownMenuPopup` holding one `DropdownMenuGroup` | (c) `Popup` holding a `Surface` |
|---|---|---|---|
| Material 3 (UI-17) | The menu component itself, parameters only | Material's newer menu parts; the group stands in for the container | Hand-built menu: against UI-17 |
| Width, shape, colour, shadow | Parameters | Parameters on the group | Own code |
| Padding above and below | 8dp, fixed | `contentPadding`, so 4dp at Compact is reachable | Own code |
| Scrolling, placement, motion, keys | Material's | Placement and motion Material's; scrolling added by us; 8dp side margin from the window | Own code |
| Risk | None new; the same code path on Android, iOS and desktop | Newer API in an alpha library; the group morphs its shape on hover, which must be turned off by passing one shape twice | Everything |

Recommended: **(a)**. It is the component Material ships for this, with nothing of ours inside it. Its one gap is the
Compact padding (8dp where `DESIGN_SYSTEM.md` section 6.1 said 4dp), which the owner accepted (S719). (c) is rejected.

**Where the menu lives:**

| | (1) An overlay scene for a role, `AppModalRole.menu()` | (2) A menu composed by the screen that owns the avatar, driven by its State | (3) The form dialog scene, 320dp wide, at the top-start |
|---|---|---|---|
| One entry at every size | Yes: a sheet at Compact, the menu above it, re-hosted on a size change like a form (S99) | No: a route for the sheet and State for the menu, or the sheet also as State, outside the back stack | Yes |
| Back (NAV-06) | The scene names its own entry, as the form scenes do | A second back path outside `back(contentKey)` | As a form |
| Switcher's own state and ViewModel | Scoped to its entry | Inside Today's Store, though it is the people feature's (MOD-01) | Scoped to its entry |
| Look | A menu, no scrim | A menu, no scrim | A dialog: scrim, platform motion, centred window on Android |

Recommended: **(1)**. (2) is the natural home for a row's More menu, which is why `AppMenu` below is also usable on
its own; it is wrong for the switcher. (3) is the plan's fallback and is not a menu.

**How a later anchor is named** (the avatar is in Today's entry, the menu in the switcher's):

- (i) *A named anchor.* The control marks itself with a modifier and a name; the role names the same anchor; the scene
  reads the control's live bounds. Recommended.
- (ii) Bounds in the route: against NAV-01, and stale after a resize, a scroll or a language change.
- (iii) The screen passes its bounds or a callback down: against MVI-14 and NAV-03.
- (iv) "Whatever was pressed last": nothing to restore from after the back stack is restored.

### Decision

**1. The role.** In `AppPaneRole.kt` (already on the KT-03 allowlist):

```kotlin
public object AppModalRole {
    public fun form(): Map<String, Any>                                 // unchanged
    public fun isForm(metadata: Map<String, Any>): Boolean              // unchanged

    /**
     * A short list of choices drawn with [AppModalMenu]: a bottom sheet in a compact window, a 320dp menu in a medium
     * or larger one, under [anchor] where a control marked with it is on screen and at the top-start otherwise.
     */
    public fun menu(anchor: AppMenuAnchor? = null): Map<String, Any>

    /** Whether an entry's [metadata] declares it a [menu], for the shell. */
    public fun isMenu(metadata: Map<String, Any>): Boolean
}
```

`ModalRole` gains `Menu`; the anchor has its own metadata key. The single-pane and list-detail strategies test for
`Form` only, so a menu never goes to the supporting pane: at Expanded and Large it is still the menu (owner: "Medium
and up").

**2. The scenes.** `AppModalSceneStrategy` handles both roles; the strategies' order and
`rememberAppSceneStrategies()` do not change.

| Window | Scene | Overlay key | Container |
|---|---|---|---|
| Compact | The form's sheet scene, reused for the role | `menu-sheet:` + content key | `ModalSheetContainer` |
| Medium, Expanded, Large | `MenuScene` (new, private) | `menu:` + content key | `ModalMenuContainer` (new, internal) |
| Entry alone on the stack | none: it shows as a screen, as a form does | | |

- The two keys differ so that `NavDisplay`, which keeps overlays by key, swaps the container when the size class
  crosses Compact; the entry keeps its saveable state and is re-hosted as S99 describes.
- `MenuScene` is an `OverlayScene` over the entries below, with `previousEntries = entries.dropLast(1)`. Its content
  fills the scene, draws nothing itself, and holds one invisible anchor box with the container as that box's child,
  because Material places a menu against its parent. The screen below stays composed and is not dimmed: a menu has no
  scrim.
- Leaving: `onRemove` sets `expanded` to false and suspends until the menu's content has left the composition, which
  is when Material's exit has ended, so Close, a pick, Escape, Back and an outside press all end with the same exit
  (S716). The sheet leaves as the form's sheet does.
- The shell (`:composeApp`, `appEntryRole`) reads `isMenu` and treats a menu above the root as it treats a form: the
  rail stays, and the pill gives way to the sheet (S715). Without this a menu would count as a screen and hide the
  navigation.

**3. The container and the public API** (`AppMenu.kt`, `core:designsystem`):

```kotlin
/** The content of an entry marked [AppModalRole.menu]. Make it the entry's root. */
@Composable
public fun AppModalMenu(
    title: String,
    close: AppModalClose,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
)

/** A menu on its own, placed against the layout it is called in, for a screen that opens one from its State. */
@Composable
public fun AppMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
)

/** What both share: Material's `DropdownMenu` with the menu's look, the toast copy and the nested toast layer. */
@Composable
internal fun ModalMenuContainer(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
)
```

- `ModalMenuContainer` wraps `DropdownMenu` as `ModalSheetContainer` wraps `ModalBottomSheet`: 320dp wide,
  `AppTheme.shapes.medium` (12dp), `surfaceContainerHighest`, `onSurface`, tonal elevation 0, Material's level 2
  shadow, Material's popup properties and scrolling untouched. Inside the column it composes
  `ToastLayerNested { content() }` and `ToastSurfaceCopy()` (section 8).
- `AppModalMenu` is to a menu what `AppModalForm` is to a form: the feature writes one content and the container
  decides the frame. In the sheet (and as a screen, when alone) it draws the title row, [title] and the Close button,
  as every sheet does (n4), then [content]. In the menu it draws [content] only and names the menu [title] for screen
  readers (`paneTitle`, A11Y-03), as S105 does for the pane. It learns which from an internal composition local set
  by `ModalMenuContainer`, `LocalInMenu`, the counterpart of `LocalInSupportingPane` (ADR 0009's allowlist gains it).
  The feature decides what Close does; in the menu there is no Close button, and Escape, Back and an outside press
  close it.
- `content` is rows the feature composes from existing components: for the switcher, `AvatarAppListRow` and a last
  action row. The container sets no row height and no row order, so this amendment does not depend on what the rows
  are. A text-only menu item (`AppMenuItem`, wrapping `DropdownMenuItem`; 48dp, 32dp at Compact by DR18) is not part
  of this amendment: nothing needs it until a row's More menu (desktop-density c4, F17).
- `AppMenu` is the container made public for a menu that is a screen's own State, such as a row's More menu. It is in
  this amendment because the component tests and the UI-07 preview need a host without `NavDisplay`, and it costs one
  line. The switcher does not use it.

**4. The anchor hook** (option (i); S711):

```kotlin
/** The controls a menu can open under. */
public enum class AppMenuAnchor { PersonAvatar }

/** Marks this control as [anchor]: an [AppModalRole.menu] that names it opens under it. */
public fun Modifier.appMenuAnchor(anchor: AppMenuAnchor): Modifier
```

- The modifier reports the control's bounds in the window, each time it is placed, to a registry in snapshot state,
  and removes them when the control leaves the composition. The registry is window-level, in an internal composition
  local (`LocalAppMenuAnchors`, a second allowlist entry in ADR 0009) provided by `AppWindowSizeProvider`, the
  design system's window-root provider, so `:composeApp` and the test hosts add no wiring. Without a registry the
  modifier does nothing.
- `MenuScene` reads the anchor's bounds when it lays out and gives the anchor box those bounds, converted to its own
  coordinates. It reads them live, so a resize, a scroll or a change of layout direction moves the menu with the
  control. Material then puts the menu's top on the anchor's bottom and its start on the anchor's start.
- No anchor named, or none on screen (its entry is not composed, or it is scrolled away): the fallback of section 5.
- Later, Today marks its avatar: `AppAvatarButton(..., modifier = Modifier.appMenuAnchor(AppMenuAnchor.PersonAvatar))`,
  and the people feature's entry says `AppModalRole.menu(anchor = AppMenuAnchor.PersonAvatar)`. Neither feature knows
  the other; no route, bounds or callback crosses between them (NAV-01, NAV-03, MVI-14, MOD-01). Two controls with
  one name at once: the last placed wins.
- The enum is the one piece of shared naming. It lives in `core:designsystem` because both features already depend
  on it and neither `api` module may hold Compose (MOD-02); a new anchored menu adds one entry.

**5. Placement and right to left.**

- Fallback (until Today marks its avatar; S712): the anchor box is a zero-height box at the top-start of the screen
  area: inside the safe-drawing insets and the shell's start inset, so beside the rail and not over it, and
  `screenMargin` in from the start. Material's own 48dp margin from the window's top then puts the menu's top 48dp
  down, which is under a Compact top bar (48dp) and inside a Default one (64dp).
- Start and end only (UI-05): the fallback is aligned top-start, and Material aligns start to start, so in a
  right-to-left layout the menu sits at the top right with its end edge on the margin. An anchored menu's box is
  placed at the control's window bounds, which are already mirrored because the control is.
- The numbers are pinned by tests, left to right and right to left, not asserted here.
- Tall content: Material keeps 48dp from the window's top and bottom and the menu scrolls inside.

**6. Escape, outside press and back: one entry per back.** Every dismissal of the menu is its container's
`onDismissRequest`, and the scene gives it the form scenes' own function: `back(menu.contentKey)`, the row "the
container's own dismissal" of the 2026-12-14 table. So a dismissal that arrives after the entry was popped pops
nothing, an entry with an enabled `AppBackInterceptor` is asked, and the screen under the menu is never asked.

| Input | Path (read; pinned by tests) | Result |
|---|---|---|
| Escape | Desktop: unused by the focused control, it becomes a back event; the popup's handler is the newest on the dispatcher. Android: the popup window's key handler | `back(menu.contentKey)`: one pop |
| System Back, a completed back gesture | Android: the popup window. iOS and desktop: the popup's handler | The same. No pop preview: the popup takes the gesture (as a sheet and dialog do, 2026-12-14 section 5) |
| Press outside the menu | The popup: `onDismissRequest` on the press, and the press is consumed | The menu closes; the control under the press does not act (S717) |
| A pick, or the sheet's Close | The feature's Processor | Its own `<Feature>Navigation` method, a pop of its own route only (NAV-06) |

- No `rememberBackOnEscape` is added around the menu: the popup already turns Escape into its dismissal. It is added
  only if the Escape test fails without it.
- A control inside the menu that uses Escape itself gets it first, as in the forms.
- At Compact the sheet behaves exactly as a form's sheet: scrim, drag, Back and Escape.
- For the people feature (its lane's work, stated here so the contract is whole): `PeopleNavigation` gets one method
  that leaves the switcher, implemented as `goBackFrom { it is PersonSwitcherRoute }`; opening the switcher uses
  `navigateUnlessOnTop`, so a double tap on the avatar opens one.

**7. Focus** (S714).

- Material's, unchanged. Opening the menu moves key focus into the popup with no row focused; Down or Tab focuses the
  first row; Up, Down and Tab move between rows and do not leave the menu while it is open; Enter or Space acts.
- When the menu closes, focus is back on the control that had it in the window. If the popup does not restore it by
  itself, `MenuScene` does, as the supporting pane does.
- The toasts' copy takes no focus, so under this design Tab does not reach the toasts while a menu is open; a
  pointer does. The owner accepted that for dialogs (S601), for sheets (S659) and, on 2026-12-17, for menus (S720).
- Screen readers: the popup is announced as a popup, named by `title`.

**8. The toast layer** (ADR 0011, "Accepted: option A′").

- A menu is a surface of the layer. `ModalMenuContainer` composes `ToastSurfaceCopy()` inside the popup, beside its
  content wrapped in `ToastLayerNested`, exactly as the sheet and dialog containers do.
- Depth: `NavDisplay` composes a scene's content at the window's level, depth 0, so the switcher's menu, like its
  sheet, is a surface of depth 1, and anything it opens reads depth 1 and is a surface of depth 2. An `AppMenu`
  opened inside a sheet is depth 2 by the same rule. Two surfaces as deep (a menu over a form's dialog): the last
  opened shows the toasts, which is the menu.
- Why a menu needs it though it has no scrim: its popup consumes every press outside it, so without the copy the
  first press on a toast's Undo would only close the menu, and a tall menu would cover the stack.
- Two things differ from a sheet and a dialog. The copy's popup is a popup inside a popup, which on Android ADR
  0011 has not looked at (its finding 11 is about a popup that is not nested). And the copy's anchor sits inside
  Material's scrolling column, so it moves as the rows scroll; the copy is placed from the anchor each time, as in a
  dragged sheet, and a test pins that the toasts do not move.
- A press on the copy is the toast's and leaves the menu open, as over a sheet (ADR 0011, decision 5 of the layer
  amendment). Read for desktop and iOS: layers are hit from the last attached, and the copy's layer is above the
  menu's. Not established for Android (see "Not verified").
- Leaving: the copy leaves with the popup, at the end of the menu's exit, and the window's copy shows again in the
  next frame (S660).

**9. Compact density and sizes.**

- 320dp wide at both densities: the density sheet has no row for it (S713).
- Padding above and below the rows: Material's 8dp at both densities (owner, 2026-12-17, S719), a recorded
  deviation from the 4dp `DESIGN_SYSTEM.md` section 6.1 gave at Compact (its section 14, M5).
- Rows keep their own density rules (the switcher's `AppPersonSwitchRow`: two lines high, a 52dp minimum and the
  28dp avatar at Compact, S731; A11Y-01). No fixed height anywhere (UI-15): at 200% text the rows grow and the menu scrolls.
- The sheet at Compact width is `ModalSheetContainer` unchanged, at either density.

### Tests the implementation must have

Common tests, fakes only (TEST-01), in `core:designsystem` unless named. Each names the plant that must fail it.

`ModalSceneStrategyTest`:

- A menu entry on top gives the sheet scene at Compact and the menu scene at Medium, Expanded and Large; the two keys
  differ and differ from the form's; alone on the stack it gives none; a form still gives sheet, dialog, pane.
  Plants: a menu sent to the pane at Expanded; one key for both; an overlay for a menu alone.

`MenuTest` (the container through `AppMenu`, no `NavDisplay`):

- 320dp wide with a narrow row and with a row that wants more; `surfaceContainerHighest`; the 12dp shape; a 3dp
  shadow; 200% text grows the rows and the menu scrolls inside the window less 48dp top and bottom. Compact density:
  the same width, the rows' Compact sizes. Plants: no width; `surfaceContainerLow`; a fixed height.
- `AppModalMenu` in the menu shows no title row and names the popup; in a sheet it shows the title and Close.
  Plant: the local never set.
- With reduced motion the menu's bounds are final on its first frame and its alpha still rises. Plant: a theme with
  the full scheme.

`MenuSceneTest` (hosts `NavDisplay` with `rememberAppSceneStrategies()` and `AppBackInterceptionHost`):

- Placement without an anchor at 700dp, 1000dp and 1300dp, left to right and right to left, with and without a shell
  start inset: the bounds, pinned. Plants: an absolute offset; the inset ignored.
- Placement with a marked control: the menu's top on its bottom and start on its start, both directions; it follows
  the control after a resize; with the control removed it falls back. Plants: bounds read once; the name ignored.
- Escape, Back (`DirectNavigationEventInput`), a press outside and a press on the screen's own button under the menu:
  each closes the menu, pops exactly once, and the button does not act. Plants: the scene calling its `onBack`;
  `rememberBackOnEscape` added on top (two pops without the guard must still be one, and one ask).
- A dismissal after the entry was popped pops nothing; a screen under the menu with an enabled interceptor is never
  asked; a menu entry with an enabled interceptor is asked and stays. Plant: resolving by the top instead of the
  scene's own key.
- Leaving by a pop plays the exit: the menu is still drawn in the frame after the pop and gone when `onRemove`
  returns; the entry keeps its state until then. Plant: `onRemove` that returns at once.
- Focus: after opening, Down focuses the first row, Tab never reaches the screen below, and after closing focus is on
  the opener. Plants: a popup that is not focusable; no focus return.
- Compact to Medium and back with the menu open: sheet, menu, sheet, the entry's saveable state kept. Plant: one key.
- The list-detail scene under a menu at 1000dp keeps both panes. Plant: the menu strategy after the list-detail one.

`ToastLayerTest` and the toast host test in `core:toast`:

- A toast keeps the same window bounds with no menu, with the menu open, and after it closes, frame by frame through
  opening and closing: drawn exactly once per frame. Plant: the container without `ToastSurfaceCopy`.
- A press on Undo while the menu is open acts once and the menu stays open. Plant: the copy composed outside the
  popup.
- A menu over a form's dialog shows the toasts from the menu's copy, and a dialog opened from a menu's content from
  the dialog's. Plant: content not wrapped in `ToastLayerNested`.
- Scrolling the menu's rows leaves the toast's window bounds unchanged. Plant: the copy placed once.
- Tab with the menu open never focuses a toast (S720).

`:composeApp`, the shell's tests: a menu above the root keeps the rail and counts as a form for the pill. Plant:
`isMenu` not read. The architecture tests: the two new locals are on the allowlist and nothing outside
`core:designsystem` imports a Material menu (UI-02, already checked).

### Answered by the owner (2026-12-17)

The questions below were put to the owner and are kept as the record. The answers:

1. Padding: (a), Material's 8dp at both densities, recorded as a deviation (S719).
2. Tab and the toasts while a menu is open: (a), accepted; S659 widens to menus (S720).
3. The last row is "Add person" at every size (S671, logged by the people lane). The active person's row has both
   the 4% tint and the check (S722). The Compact sizes are not an answer of the owner's: the integrator chose the
   built row minimum (S721), which for the switcher's two-line row is 52dp (S731), with the 28dp avatar the owner set
   on 2026-12-10; both rows are for the owner to review. `DESIGN_SYSTEM.md` sections 6.1, 11 and 14 and desktop-density `REVIEW.md` 3.4 are corrected to match.

### The questions as asked (PROC-01)

1. **The padding above and below the menu's rows at Compact density.** `DESIGN_SYSTEM.md` section 6.1 says 4dp;
   Material's `DropdownMenu` has 8dp built in. Options: (a) keep Material's 8dp at both densities and record the
   deviation (UI-13, UI-17), recommended; (b) build the container from `DropdownMenuPopup` and `DropdownMenuGroup`,
   which reaches 4dp with Material parts but on a newer API.
2. **The keyboard and the toasts while a menu is open.** With the copy in a popup that takes no focus, Tab cannot
   reach a toast's Undo, Try again or Close while a menu is open; a pointer or a finger can, and with the menu closed
   Tab reaches them as before. Options: (a) accept, as for sheets and dialogs (S659), recommended: a menu is open for
   a moment; (b) not accepted, which needs another mechanism for menus than the layer's.

Documents that disagree (`AGENTS.md`: the owner decides). They are about the switcher's rows, which this amendment
leaves to the content, so it does not depend on the answers:

- The last row. `DESIGN_SYSTEM.md` section 6.1 and desktop-density `REVIEW.md` 3.4 say "Manage people";
  onboarding-people `REVIEW.md` b10 says the switcher's "Add person".
- Compact sizes. The same two places say 40dp rows and a 24dp avatar; the list row as built has a 44dp Compact
  minimum and the avatar is 28dp at Compact (owner, 2026-12-10).
- The active row. App-shell `HANDOFF.md` tints it 4%; `DESIGN_SYSTEM.md` section 11 says "no row tint".

### Not verified

- Nothing was run. In particular: that `Modifier.width(320.dp)` wins over the items' 280dp cap; that the popup's back
  handler is asked before `NavDisplay`'s; that Escape reaches it on desktop; that focus returns to the opener; that
  the content's leaving the composition is a dependable end-of-exit signal. Each has a test above.
- Android: a touch on the toasts' copy while the menu is open. The menu's popup window watches touches outside it,
  so it may close on that touch even though the toast's window takes it. Device check; if it closes, the owner is
  asked whether that is acceptable.
- Android: where the copy lands when its popup is inside the menu's popup. ADR 0011's placement (S665) was worked
  out for a popup in a sheet's or a dialog's window; a popup nested in a popup was not read. Device check.
- Android and iOS: the order of the copy's popup above the menu's popup; the menu's place under an anchored control
  with the system bars; the popup's layout direction when the app's language differs from the device's
  (`UNVERIFIED.md`, the ADR 0012 row). TalkBack and VoiceOver on the menu.
- The builder moves what is still open to `docs/UNVERIFIED.md`.

### What the implementer changes

`AppPaneRole.kt` (the role, `isMenu`, the anchor key), `AppModalSceneStrategy.kt` (the role in the sheet scene,
`MenuScene`), a new `AppMenu.kt` (`AppModalMenu`, `AppMenu`, `ModalMenuContainer`, the anchor enum, modifier and
registry), `AppWindowSize.kt` (the registry's provider), the design-system strings for the preview, and the tests
above; in `:composeApp`, `appEntryRole` and the shell's rule. Then ADR 0007's component list, ADR 0009's allowlist
(two locals), `DESIGN_SYSTEM.md` section 11 (a Menu row) and `docs/UNVERIFIED.md`. No dependency is added.

### Design check

- Patterns: Strategy, one more scene behind the existing Facade (`rememberAppSceneStrategies`); Template Method in
  Kotlin form for `AppModalMenu` (fixed frame, feature slot), as `AppModalForm`; a small keyed Registry for anchors.
  Mediator rejected: the anchor's name is the whole contract between the two entries.
- SOLID: single responsibility, the scene owns the container and placement, the feature its rows and state;
  open-closed, a feature adds a role and a new anchored menu adds an enum entry, with no host change; dependency
  inversion, Today and the switcher both depend on the name, not on each other.
- Clean Architecture: presentation only, no domain type or use case. The boundaries hold: no Material type leaves
  `core:designsystem` (UI-02), no route or bounds cross features (NAV-01), and the role stays a metadata map.

### As built (2026-12-17, lane `app`)

Built in `core:designsystem` and `:composeApp` as decided above, with the tests above. Where the build differs from
the text, or the text could not be proven as written:

- Tall content (section 5): a menu taller than the window less 48dp above and below is centred and as tall as the
  window, and its rows scroll (`MenuPosition.kt`, the last vertical candidate). The 48dp margins hold only for a menu
  that fits. Pinned by `MenuTest`; the owner keeps it (2026-12-17, S723).
- Escape (section 6): the Escape test failed without `rememberBackOnEscape`, so the menu scene has it, as the form
  scenes do (S724). With no row focused, the key reaches the popup's own handlers, and an unused Escape becomes a back
  only in the desktop window; `UNVERIFIED.md`.
- Plants that cannot fail on the JVM: "the menu strategy after the list-detail one" (the list-detail strategy gives
  no scene with a menu on top, so the order makes no difference there; the order itself is pinned by
  `ModalSceneStrategyTest`), replaced by a menu scene that overlays nothing; and "the copy composed outside the
  popup" after the menu (a press on a later layer is the toast's on desktop either way), replaced by the copy
  composed before the menu, which `ToastLayerTest` catches. The Android difference is in `UNVERIFIED.md`.
- Focus return: the window keeps its focused control while the popup has the keys, so the test sends keys (Enter with
  the menu open does not reach the opener; after it closes it does).
- The 1300dp placement is tested with the Large size class and a 1000dp host, the test window being 1024 pixels wide
  (S727).
- `MenuAnchorOwner` (internal): the register tells two controls with one name apart by identity (S725).
- The switcher's rows (section 3, `content`; section 9): not `AvatarAppListRow` but `AppPersonSwitchRow` (owner,
  2026-12-17, S730), which draws the ring, the status dot, the check and the tint. It is two lines high, 64dp and 52dp
  at Compact density, with the 28dp avatar (S731).

## Amendment, 2026-12-19: the dialog role, and the illness editor as a screen (accepted; built)

The owner: "lets make illness editor full screen and the metric editor bottomsheet so we never have two bottomsheets on
top of each others", with a 560dp dialog for the metric editor in Medium and Expanded windows (S850). With DS2's form
role alone this could not be drawn: from 840dp a form is a pane beside the screen, which would narrow the illness
editor, and two forms in a compact window are two sheets.

Decision:

- `AppModalRole.dialog()` beside `form()` and `menu()` in `AppPaneRole.kt`: the same container contract
  (`AppModalForm`), a bottom sheet in a compact window and DS2's 560dp dialog at every other size. It is never a pane.
  `AppModalSceneStrategy` builds it from the two scenes it already had; `isForm` is true for it, so the shell, the
  toast layer and the back interception treat it as they treat a form.
- `IllnessEditorRoute` has no role: it is a plain screen at every size, over the templates screen or the list.
  `MetricEditorRoute` has the dialog role. The templates are a plain screen too, so no path opens a form over a form;
  a question (`AppDialog`, State of its screen) is the only layer over the metric editor.
- Nothing changes in how a back is asked or popped (amendment of 2026-12-14): both editors have their interceptor, and
  `closeMetric()` leaves through `goBackFrom` naming `MetricEditorRoute` (NAV-06).

Tests: `ModalSceneStrategyTest` and `ModalScenesTest` (the sheet at Compact, the dialog at the other sizes and no
pane), `ShellProcessorTest` (the roles), and `IllnessEditorFlowTest` on the app's own host: the illness editor is no
modal and no pane at four widths, the metric editor is the only modal at three, and the system back, Escape and a tap
outside ask first in the sheet and in the dialog.

Options rejected: the form role for the metric editor (a 400dp pane that squeezes the editor it belongs to); a role
with a size for each window class (no second user for it); the metric editor drawn by the illness editor's screen as
State (it would hold two forms, and the route of S802 was already there).

Design check: Strategy, as the other roles; no new pattern. Open-closed: a new role is new metadata and one branch in
the strategy that owns modals, and no host code changes. Presentation only; the role stays a metadata map at the edge.

## Note, 2026-12-19: the start route is Today (ADR 0014, build step 1)

- `StartRoute` is `TodayRoute`. `feature:demo` was deleted on 2026-12-20, and with it `DemoListRoute` and the rule of
  S974 in `restore`. A back stack that still names a deleted route cannot be read: `restoreBackStack` logs one warning
  and leaves the whole saved navigation out, so the app starts on Today (S975).
- `TodayNavigation` has `openPersonSwitcher()` and `openSettings()`, both of which do nothing while either
  screen is on top (S973). Today's avatar is marked `AppMenuAnchor.PersonAvatar`, so the switcher's menu opens under it.
- The "start over" and the change for a lone onboarding root, which ADR 0014 asks for, are not part of this.

## Amendment, 2026-12-20: the start over, and a root alone (ADR 0014, build step 3)

- Status: accepted as part of ADR 0014, decision 4 (owner, 2026-12-19). The details marked S1000 to S1003 are the
  integrator's choice, for the owner to review.
- Rules: NAV-04, NAV-05, NAV-06, MVI-07.

Onboarding is shown by the host as the only stack, `[[OnboardingRoute]]`. The amendment of 2026-12-05 cannot say that:
it puts the start stack under every other root, in `restore` and in Back. Nothing calls the new functions yet; build
step 4 does, and `OnboardingNavigation.finish` in step 5.

Decision:

- **`startOver(root, from)`** is a new member of `AppNavigator`, not of `Navigator`. It puts `[[root]]` in place of every
  stack if `from` accepts the shown destination's root. It is queued on the main dispatcher (NAV-04) and `from` is asked
  when it runs, after every change queued before it, so a second call finds the first one done and changes nothing.
  Every entry leaves the host's list in that one change, so each loses its ViewModel and its saved state (NAV-05).
- **Two extensions name its uses.** `enterOnboarding()` goes to `OnboardingRoute` unless it is the shown root already.
  `leaveOnboarding()` goes to `StartRoute` only while `OnboardingRoute` is the shown root. A screen opened right after
  `leaveOnboarding()` is queued behind it and so opens over Today.
- **The app's own resets are never held (S1000).** The next amendment adds a hold: a navigation by the user that would
  drop an illness editor with unsaved changes waits for an answer. That is for what the user asks for. `startOver`, and so both extensions, run when their turn on the main dispatcher comes, also while a change
  is held, and they drop the held change: it was meant for stacks that are gone. So `startOver` does not go through
  `change`, the path of the user's navigation, but queues its own block. When `from` refuses, nothing changes and the
  held change stays. The hold and the tests of both cases came with the next amendment (`HeldChangeTest`).
- **While onboarding is the shown root, no other change applies (S1003).** `change`, which every call but the start over
  and `restore` goes through, does nothing then. It is judged when the change runs, so it also stops what was queued
  before onboarding was shown: a tab or a quick log just picked, or a late tap on a screen that is still sliding out.
  Any of them would put the app's screens over onboarding with nobody in the app. Onboarding itself pushes nothing over
  its root: its steps are State (ADR 0014, decision 3), and the illness editor of the hand-over is queued behind
  `leaveOnboarding()`, so it opens over Today.
- **Back at onboarding changes nothing,** by the same rule. `canGoBack` is false there, as the host's list has one entry,
  so on Android the "Press Back again to exit" of S15 answers the Back.
- **`restore` brings a shown onboarding back alone,** as `[[OnboardingRoute]]`: nothing saved above it or beside it is
  kept, and an onboarding stack that is not the shown one is dropped. The app never writes such state (S1001). Any other
  saved state is restored as before this change, also one without the start stack.
- **The shell hides for onboarding.** The bar is drawn only for the three destinations, but the desktop shortcuts do not
  depend on the bar. `ShellProcessor` sends `HiddenChanged(Onboarding, ...)` from the observation it already has, true
  while the shown root is `OnboardingRoute`. It sends it before the destination, so there is no State with a
  destination's bar and onboarding at once. It is built here and not with the start, because it needs only the
  navigator (S1002).
- **`navigateUnlessOnTop` becomes an extension** over `navigateReplacing` with nothing replaced, which is what it did.
  That keeps the class at detekt's limit of 11 functions.

Known limit: an entry is let go when its exit animation ends, not when it leaves the stacks, because `NavDisplay` still
draws it. The same root put back before that is the old entry, with its ViewModel and its text. Measured with full motion
in `OnboardingHostTest`. The app cannot do it: between leaving onboarding and entering it again someone has to delete
everybody, and between entering and leaving are the steps, while an exit takes well under a second. If that ever changes,
`OnboardingRoute` needs a number for each run, as `CheckInRoute` has one for each opening.

Tests: `OnboardingRootTest` (the stacks), `OnboardingHostTest` (the host: what leaves, Back, process death) and
`ShellProcessorTest`.

Options rejected, besides those of ADR 0014, decision 4:

- `startOver` through `change` with a flag that skips the hold: every later rule for the user's navigation would have to
  remember the flag.
- The rule of S1003 in `switchTo` and `openCheckIn` only: `navigate` and the functions over it can put a screen over
  onboarding in the same way.
- `restore` keeping any single stack alone: a stack saved without the start stack would lose the way to Today that the
  amendment of 2026-12-05 gives it.

Design check:

- Patterns: none added. `startOver` is one more command of the Mediator, with its condition as a function, as
  `goBackIf` and `navigateReplacing` have theirs. A State machine for "onboarding or app" was rejected: the stacks
  already say which one is shown, and a second record could differ from them.
- SOLID: interface segregation holds, because `Navigator` does not widen and features still see only their own
  `<Feature>Navigation`. Single responsibility is under pressure in `AppNavigator`, now at its function limit, so the two
  uses are extensions in a file of their own.
- Clean Architecture: presentation only, in `:composeApp`. The navigator knows the onboarding route as it knows Today's,
  and nothing about people or the stored step: the start rule stays in `core:data`.
## Amendment, 2026-12-20: the illness editor beside the list, and a change that waits for an answer (accepted)

- Status: the layout is the owner's (2026-12-19, S991), and so are "Ask first" for Today (S992), the blank detail for an
  active illness (S993) and the question "On top of everything" (S995), all 2026-12-20. The contract in
  `core:navigation` is agreed. The rest is the integrator's choice, for the owner to review (S994, S996 to S999).
- Rules: NAV-01 to NAV-06, MVI-07, MVI-10, MVI-11, UI-09, UI-11, UI-12, L10N-02.
- Changes the amendment of 2026-12-19: the illness editor is a full screen only below two panes.

### Context

From 840dp the Illnesses list stays beside the editor and the templates (S991). So the user can now tap another illness,
"Add illness" or the rail while a draft is open, and each of these takes the editor off the stacks. Until now the editor
covered everything, and only its own Back left it; the desktop shortcuts already dropped a draft unasked. Going to Today
drops every other stack (amendment of 2026-12-05), also from Insights, where the editor is kept but not shown. The
amendment of 2026-12-14 covers a back for the top entry only.

### Decision: the panes

- `AddIllnessRoute` and `IllnessEditorRoute` get `AppPaneRole.detail()`. Where the scene shows two panes they are beside
  the list; on one pane they are full screens, as now. `ThresholdRoute` keeps no role and `MetricEditorRoute` keeps the
  dialog role, so the metric editor is still the only modal (S850).
- Opening from the list replaces what is in the pane, the editor and the templates under it included, so Back returns to
  the list. The illness already open is not opened again, whether it shows as a detail or as an editor.
- `openIllnessId` is also the illness of the editor in the pane, under the metric editor too (S997). A new illness has no
  id, so nothing is selected for it, nor after it is saved (S803).
- `ShellAbove.Details` covers details with forms over them, so the rail does not go when a dialog opens over the editor
  (S997). A detail or list alone beside a supporting pane stands clear of the rail through the scene, as the two panes do
  (S990).
- Over Today there is no list, so ADR 0014's editor for the "Other" illness is a full screen at every size. As a detail
  it keeps the rail there from Expanded up, and it pads for the rail itself, as any screen does (S120).
- Inside a pane the scene gives its content `paneInset` as its `AppTheme.screenMargin`, because it has already put the
  rest of the margin outside the pane. A screen uses one token in both places, and no composition local is added (S998).

### Decision: a change that waits

**The rule.** The user's navigation waits for an answer when it would take an editor with something to lose off the
stacks. A screen's own leave and the app's own resets never wait.

1. *An editor registers* from the making of its Store until its ViewModel is cleared, and gives a function that says what
   it has to lose: `Unchanged`, `Changed` or `Saving`. The function reads the editor's State, by the `backAction` that its
   Back uses, so there is no second record of it. An editor that is covered, or kept under Insights, answers the same.
   An editor route with no Store (restored after the process ended, and not shown since) has no draft and is not asked.
2. *The judgement* is made in `AppNavigator.change`, on the main dispatcher, after every change queued before it
   (NAV-04). It works out the new stacks first. Then:
   - the editor on top is `Saving`: the change is refused, as Close is, and nothing is kept. This holds for every change,
     also for one that would only cover the editor (Insights, quick log): a save that ended there would find another
     screen on top, and its leave would close nothing (NAV-06), so the editor would stay on "Saving";
   - an editor that has something to lose is in the stacks now and not in the new ones: nothing changes, and the new
     stacks are *held*;
   - otherwise the change applies at once, as before.
3. *What is held is the result*, not the code that made it, so "Discard" does exactly what was asked for. A newer change
   that has to wait takes the place of the held one. Any other change that is applied drops it, as it was made for stacks
   that are gone. A change that alters nothing drops nothing. It also goes when the last editor it waits for is cleared.
4. *The shell asks.* Its Store follows whether a change is held, as State (MVI-10), and the root shows one `AppDialog`,
   "Discard changes?", over the host. It is above a sheet, a dialog or the check-in pane, and it draws the toasts above
   its scrim (ADR 0011). Of two windows the one opened last is above, and a root that is recreated or resized opens the
   sheet under the question again after it. So the root shows it in `AppTopLayer` (`core:designsystem`), which opens
   its content again whenever another sheet, dialog or menu opens. "Discard" applies the held change. "Keep editing",
   Close, Back, Escape and a tap outside drop it, and nothing else changes: what covered the editor is still there
   (S995). There is one question, however many changed editors would go. It is not shown while the shell is hidden.
5. *A screen's own leave* (`goBackFrom` by route type) does not wait: the screen has asked or saved already. `closeEditor`
   stays the one leave method (NAV-06), and the editor's Close and Back keep the question they have. The host's pop is
   judged, so a back in the frame before the editor's interceptor is on asks too.
6. *Resets* (`startOver`, and so `enterOnboarding()` and `leaveOnboarding()`, and `restore`) do not go through `change`.
   They apply when their turn comes and drop the held change (S1000, ADR 0014). A `startOver` that its `from` refuses
   changes nothing, so the held change and its question stay. `restore` with the stacks as they are, as
   after a rotation, changes nothing, so the question stays. A person being deleted changes no stack by itself; the editor
   then shows its "removed" error, which has nothing to lose.
   While `OnboardingRoute` is the shown root, `change` does nothing (ADR 0014), and it decides that before it judges, so
   nothing can be held there either.
7. *Only editors ask.* What else the change drops goes with it, as before: the stack of Insights, a check-in.
8. *Nothing of it is saved.* After a process end there is no held change and no question.

**Per action**, with something to lose; with nothing to lose each happens at once:

| The user | What happens |
|---|---|
| taps another illness, active or archived, or "Add illness" | Asked; "Discard" puts it in place of the editor and the templates under it. An active illness gives the blank detail (S993) |
| taps the illness already open | Nothing |
| taps two illnesses quickly | One question; "Discard" opens the last one tapped |
| goes to Insights, or opens a quick log | Not asked; the draft is kept |
| goes to Today, also from Insights or with Back at its root | Asked where the user is |
| uses Close, Back or Escape in the editor | As before: the editor's own question |
| does any of these while the editor saves | Nothing, as Close does |

On one pane the list and the rail cannot be reached over the editor, but the desktop shortcuts can, so Ctrl+1 now asks in
every window size (S994).

**Typing.** The name field copies its text to State after a pause (UI-12). So that a letter typed just before the tap
counts, the field reports in the event that changed it that it holds text State has not, and State keeps that beside the
form (S999). Form changes have to reach State before a change that the user asked for after them, also when both events
are handled with nothing run between them. They do if they take no more turns of the main queue than it does.

**The back gesture from Insights (Android, iOS).** With nothing to lose, the usual preview of Today. With something to
lose, the host keeps the gesture from `NavDisplay`, as it does for an editor that would ask (2026-12-14): Insights stays
still, and the question opens over it when the gesture ends (S996). The host reads the answer when it draws Insights. An
editor under Insights gets no input, so its answer does not change there.

### The contract

In `core:navigation`, implemented in `:composeApp`:

```kotlin
/** What an editor would lose if it left now. */
public enum class EditorDraft { Unchanged, Changed, Saving }

public interface EditorDrafts {
    /** Registers the editor of [route] until the result is closed; [draft] is read when a change would drop it. */
    public fun register(route: NavKey, draft: () -> EditorDraft): AutoCloseable
}
```

The editor's ViewModel registers; its Processor and screen do not know of it. `IllnessesNavigation` does not change. The
held change is a class of its own in `:composeApp`, `HeldChange`, because `AppNavigator` is at detekt's limit of 11
functions. The person editor can register later; nothing is built for it now.

### The words

The shell has its own strings, as a module may not use another's. They have to be true for a half-filled check-in or
metric over the editor too, which go with "Discard" (S995, drafts, integrator's choice):

| | English | Arabic |
|---|---|---|
| Title | Discard changes? | تجاهل التغييرات؟ |
| Text | Anything you haven't saved will be lost. | سيضيع كل ما لم تحفظه. |
| Answers | Keep editing, Discard | متابعة التحرير، تجاهل |

### Tests the implementation must have

On the navigator, without Compose: each row of the table; the two quick taps; "Discard" and "Keep editing" queued twice; a
held change dropped by another change, by the editor's own leave, by its ViewModel being cleared, and by `restore` with
other stacks, and kept by `restore` with the same ones; an editor route with no Store; two live editors, each dropped or
not; a covered editor; an accepted `startOver` drops the held change, a refused one keeps it, and nothing is held while
onboarding is shown (S1000, S1003).

On the editor's Store: what it answers in each State; a letter typed, or a colour picked, then a change with nothing run
between them; it answers from its creation and no longer once cleared.

On the app's host: the question over a sheet, a dialog and the check-in pane, with the toast layer, focus and Escape, and
what "Keep editing" leaves; the root recreated with the question open; the panes at 840, 1000 and 1300dp and the full
screen at 400 and 700dp; Back, Escape and Close from the templates and from the editor over them, on one and two panes;
Escape with the focus in the list; focus into the editor when it opens; resizing 1000, 400, 1000dp with a draft; the
hinge; right-to-left; 200% text and Compact density at 840dp; the rail under the metric dialog; the back gesture from
Insights with and without changes. A blank editor discarded, then "Add illness" and "Blank" before its exit ends: the new
editor must be empty. Two blank editors have equal routes, so if this fails the route gets a number, as `CheckInRoute` has.

It failed (2026-12-21): with real taps, "Blank" is reachable three frames after "Discard" and a tap gets through a few
frames later, while the old editor still slides out, and the new one showed the discarded text. So `IllnessEditorRoute`
has an `opening`. `AppIllnessesNavigation` gives each new editor a number past every editor it opened and past every one
in the stacks when it was made, which is before a restored editor's ViewModel, as that needs it. A number taken only from
the stacks would not do: the old editor has left them by then. Integrator's choice, 2026-12-21; for the owner to
review.

Each test is planted once to prove that it can fail.

### Addendum, 2026-12-22: a leave under another screen, the metric editor, and typing at once

From the review of the panes. The metric editor rule is the owner's (2026-12-22, S994); the rest is the integrator's
choice, 2026-12-22, for the owner to review (S1041, S1042).

- **A leave that waits.** A screen's own leave pops only its screen, and only from the top (NAV-06). Saved beside the
  check-in pane, the illness editor found the check-in on top, so its leave closed nothing, it stayed "Saving", and
  rule 2 then refused every navigation, also after the check-in closed. Now `closeEditor` and `closeMetric` also leave
  when their screen is covered: the navigator keeps the route (`WaitingLeaves`), and the change that puts it on top of
  its stack takes it off there, with the templates under it after a new illness, as its leave would have. A route in no
  stack any more is forgotten. The check-in stays as it is. Before it asks to leave, the editor ends its own State
  (`hasLeft` in the illness editor, `finished` in the metric editor), so it answers `Unchanged`, takes no input and
  offers no Save while it waits, and nothing typed then can be dropped unasked. This holds for Save, Discard, a Back
  with nothing to lose and a metric removed; a failed save stays as it was. Archive and Restore keep the editor in place,
  so they wait for nothing (S1042). The saved stacks leave out the screens that wait to leave, and the templates going
  with them, so after a process end a saved new illness cannot come back in its editor and be saved twice. A restore of
  the navigator's own snapshot, as after a rotation, keeps them waiting where they are.
- **Which editor leaves** (follow-up of 2026-12-22, S1044). Each editor names its own route when it leaves:
  `closeEditor(opening, afterAdding)` with its route's number and `closeMetric(requestKey)` in `IllnessesNavigation`,
  and `closeEditor(opening)` in `PeopleNavigation`, ids and small values as NAV-02 asks. Only that route leaves or
  waits, so with two live editors of one type in a stack, such as onboarding's illness editor over Today and another,
  the other one stays. Every editor's route is unique: an opening number for the illness and person editors, given out
  by one `EditorOpenings` for each, and a request key for the metric editor. Two new-person routes were equal, so the
  host would have given a new-person editor opened while a saved one waited that one's ViewModel and saved state, and
  `HeldChange` would have asked about only one of them; the person editor's route now has its number too (integrator's
  choice, 2026-12-23; S1045). A route saved before the number existed comes back as 0.
- **The person editor waits too** (follow-up of 2026-12-22, S1043). Saved or deleted beside the check-in pane, it stayed
  "Saving" or "Deleting" for good, as the illness editor did. Its leave now waits as the illness editor's does, and it
  ends its own State first (`hasLeft`): nothing runs, Save and Delete are off, nothing it is sent changes it, and a Back
  leaves. The same for Discard and a Close with nothing changed. A new person saved there is not in the saved stacks, so
  it cannot be saved twice after a process end.
- **The person editor registers** (owner, 2026-12-22: "Yes, ask there too"; S1046). As the illness and metric editors
  do, it is in `EditorDrafts` from its ViewModel's creation until it is cleared, so a navigation by the user that would
  drop its unsaved changes, half-typed name included, asks the same "Discard changes?". Its draft is the answer of its
  `backAction`; the name field's report of typing it has not sent is kept by the ViewModel at once (S1041). The
  question's words ("Discard changes?", "Anything you haven't saved will be lost.") hold for a person as they are.
- **The metric editor registers** (owner, 2026-12-22: "Ask there too"). A half-filled metric is a change, also over an
  unchanged illness, so a navigation that would drop it asks. Its draft is the answer of its `backAction`, and
  `Unchanged` once the draft has taken its answer or it has left (S994).
- **Typing at once.** A field's report that it holds typing reaches State two turns of the main queue after it is sent,
  and a Back or Escape in the same event is judged after one. So each editor's ViewModel also keeps the report when the
  screen sends it, and the draft it registers counts the typing if State or that report has it. The report only ever
  adds to State, and State still gets it as before; the Processor and the Reducer are unchanged (MVI-05, MVI-07).
  `StoreViewModel.dispatch` is final, so this is in each editor's ViewModel and not in `core:mvi` (S1041). It covers the
  text fields only: a colour, a shape or a metric moved in the same event as a navigation still reaches State one turn
  after the navigation is judged.
- **A field that goes within its pause** (the unit field when the type has no unit) sends its text, as before, and now
  also says that nothing is pending.
- **Two live editors never share a route.** An editor is told apart from another, also one still leaving, by its route
  alone (`EditorDrafts`); a route that could repeat carries a number, as `IllnessEditorRoute.opening` does (S1040). A
  metric editor's route carries its request's key, which is new for each request.
- **The question's layer.** Could `AppTopLayer` put the question under a sheet, since it orders the surfaces by when they
  register and not by when their windows attach? Not on the desktop and iOS host: `Dialog` attaches its layer in
  `remember`, while it is composed, and composes its content in an effect after that, so a sheet's `ToastSurfaceCopy`
  registers only once its layer is attached, and the question, opened again after the registration, is attached after
  it. On Android a dialog's window is shown in an effect and its content is composed once it is attached, which gives
  the same order; that was read, not run. `itOpensOverTheMetricEditorsSheet` passed 40 runs in a row, so its one
  failure was not reproduced, and nothing was changed for it.

Tests added: a save, a discard and a plain Back beside the check-in pane, and the metric editor's answer there; the
editor gone once the check-in closes and the rail free; the illness and the metric editor each with its typing in the
draft before a turn of the queue; the pending report in every phase of both Reducers; the metric editor in the drafts
until it is cleared, its draft in each State, and a half-filled metric asked about over an unchanged illness; Enter and
Space on the question's first focus; the panes right to left and at Compact density at 840dp; an opening number through
saved state, also from a route saved without one.

### Options rejected

- The question asked by the editor's own screen, through a request with a number that goes to the editor and back (the
  first draft of this amendment): the screen may be covered or not drawn, so it had to close what covers it, or return
  from Insights, before it could ask; two live editors needed a flow each.
- An in-feature holder of the draft: it cannot cover the change to Today.
- The list reading the editor's State: the rail and the shortcuts still would not ask.
- Keeping the Illnesses stack when going to Today: nothing may sit below the start root, or Back there never reaches the
  platform (2026-12-05).
- The editor telling the navigator each time its draft changes: a second record, which can be behind it.
- A leave that finds its editor in any stack, instead of refusing changes while it saves: two illness editors can be
  live, and `closeEditor` does not say which one it leaves.
- For a save beside the check-in pane (2026-12-22): closing the check-in with the editor, which drops a check-in the user
  did not ask to close; refusing Save while the editor is covered, which leaves a Save that does nothing; popping the
  editor from under the check-in at once, which takes a screen out from under another (NAV-06).

### Not verified

- The gesture itself, and the question above a sheet, on an Android device and an iPhone. The tests run on the desktop
  host.
- The panes right to left and at Compact density at 840dp are host tests only (2026-12-22); the previews show right to
  left but were not viewed. The hinge is tested on the scene with stand-in panes only.
- A colour, a shape or a metric change in the same event as a navigation: judged one turn before it reaches State
  (S1041).
- The order of the question and a sheet on Android, where each is a window: read in the platform's code, not run.
- The Arabic words, by a native reader.

### Design check

- Patterns: Command, reduced to its result: the held change is the new stacks. Mediator as before: the app module knows
  the editors, and they do not know each other or what is being opened. Observer rejected for the draft: it is read when
  it is needed.
- SOLID: single responsibility, as `HeldChange` decides, `AppNavigator` applies and the shell asks; interface
  segregation, as a feature sees one function and no `Navigator`. Open-closed: a second editor registers itself, and no
  navigator code changes.
- Clean Architecture: presentation only. The editor alone decides whether something would be lost.

## Options rejected

- Menu role (2026-12-17): a hand-built `Popup` and `Surface`; a menu owned by the avatar's screen as State;
  the form dialog scene at 320dp; the anchor's bounds in the route or handed down by the screen (amendment above,
  "Options").
- Back interception (2026-12-14), keeping S593's list where the latest registered is asked: not tied to the entry a
  back would pop (amendment above, "What is wrong").
- Back interception, a callback on the form entry's metadata: metadata is made when the entry is, outside the
  screen's composition, so it cannot reach the screen's State or its pending input without a holder of its own.
- Back interception, a navigation event handler in each screen, or the host's handler as the only place that asks:
  the newest enabled handler wins, not the top entry's, a changed `isBackEnabled` can be a frame late, and a scrim tap
  and a sheet drag never reach the dispatcher.
- Back interception, the scenes wrapping each entry's content instead of a decorator: the library's dialog scene
  would be left out, and every new scene would have to remember it.
- Back interception, naming the top by route alone or by content key alone: the decorator cannot see the route
  (`NavEntry.key` is private) and the navigator has no content keys.
- Idempotent pop, changing `Navigator.goBack()` itself to take the entry: it widens the core contract and its fakes
  for a rule only the app module applies.
- Idempotent pop, asking once per drag in the sheet: Material settles a drag more than once, so the count would rest
  on its internals; the guarded pop holds whatever the count.
- Predictive back, previewing the pop and asking when the gesture ends: it shows a pop that is then refused.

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

### Addendum, 2026-12-23: the check-in is an editor too

Integrator's choices, 2026-12-23, for the owner to review (S1129, S1130). The owner answered "Ask there too" for the
metric editor and "Yes, ask there too" for the person editor (2026-12-22); the check-in follows them.

- **The check-in registers.** `CheckInViewModel` is in `EditorDrafts` from its creation until it is cleared, and its
  draft is the answer of its `backAction`. A navigation that would drop a half-filled check-in, half-typed notes
  included, asks "Discard changes?", and while its save runs the check-in on top refuses every navigation, so nothing
  covers it. Over an editor that has changes too it is one question: the held change names every editor it would drop,
  and "Discard" drops them all. Closing the check-in asks about the check-in alone, and the editor under it stays.
- **Its number is never used again.** `AppNavigator` counts past every check-in that was ever in its stacks, restored
  ones included, so one opened while the last still slides out is not equal to it and does not get its finished State.
  The count is in the stacks' one setter and not in an `EditorOpenings`: that one looks at the stacks when it is made,
  which for the navigator itself is before the restore, and a restored check-in's number could then come back.
  The saved stacks leave out a screen that waits to leave, while the host's saved state for it stays, so after a process
  end its number could be given again. With the note fields a host test showed the old note in the new check-in, so the
  next number is saved with the stacks (`NavigationSnapshot.nextOpening`, 0 when an older state has none; S1161).
  `EditorOpenings` still had that edge for the illness and person editors: a follow-up in the P1 features plan, done in
  the next addendum.

### Addendum, 2026-12-23: every numbered route goes on from the saved number

Integrator's choice, 2026-12-23, for the owner to review (S1220, S1221). Two host tests showed the fault first: a new
illness and a new person, each saved beside the quick log before a process end, and the next new editor got number 0
again and showed the name typed in the first (`EditorAfterProcessEndTest`).

- **What is saved.** `NavigationSnapshot.nextOpening` keeps its shape and its format. It is now past the number of every
  numbered route that was ever in the stacks: the check-in, the illness, person and treatment editors, and the as-needed
  log. One number serves all the kinds, so after a restore a kind may skip some; nothing reads a number but to tell two
  routes apart.
- **What the restore does.** `AppNavigator.restoredOpening` keeps the saved number, and no `EditorOpenings` gives a lower
  one. It is read when an editor opens, so it does not matter whether a feature's navigation was made before the restore.
  Within a process each kind counts on its own, as before.
- **A new numbered route** is added to `openingNumber`; `EditorOpeningsTest` fails for a registered route that has an
  `opening` and is not there.
- **The metric editor** needs nothing: its route carries a random UUID, which does not come back after a process end.
- **The number is still given out before the change that pushes the route.** Two opens in one turn get two numbers,
  because `EditorOpenings.next()` counts on at once and every Processor calls it on the main thread, so it was not moved
  into the change (S1221).

Design check: patterns, the Memento carries one more fact and no new pattern is needed; SOLID, `EditorOpenings` still
numbers one kind and the navigator only keeps what is saved; Clean Architecture, the numbers stay in `:composeApp` and
the routes, and no feature sees them change.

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
