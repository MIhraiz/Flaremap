# 0010: Proof slice patterns: the open item, specific failures and notices, the debug crash banner

- Status: Accepted by the main session on the architect's proposal, 2026-12-03. Accepted by the
  owner, 2026-12-03, for the release cut ("Build flag, code left out") and for the four choices
  first left to confirm (below, "Owner answers"): two confirmed, two changed. Nothing is built; every
  mechanism named here is proven by the plan step that builds it (plan, section 14, "C34, remaining
  work").
- Date: 2026-12-03
- Rules: NAV-01 to NAV-03, MVI-01 to MVI-04, MVI-06 to MVI-10, MVI-12 to MVI-14, MOD-01, UI-03,
  UI-06, UI-09, UI-11, UI-16, SEC-01, KT-02, KT-04 to KT-06, KT-08, DI-01, KMP-02, BUILD-01,
  PROC-04.
- Amends: ADR 0001 (a feature `api` sees coroutines; the debug-tools flag), ADR 0003 (`ScreenError`),
  ADR 0004 (the open item), ADR 0008 (a public masked report; no window exception handler).

## Note, 2026-12-20: the proof slice is deleted; where its examples live now

`feature:demo` and `feature:demodetail` are gone (owner, 2026-12-19: "Delete them"). The decisions below stand, and
their text still uses the slice's names, as do the other ADRs. Its code is in git history: commit `6ebe67e8` still has
it. Copy these instead:

| In this ADR | Real example |
|---|---|
| `DemoNavigation.openItemId`, `AppDemoNavigation` | `IllnessesNavigation.openIllnessId`, `AppIllnessesNavigation`, `AppIllnessesNavigationTest` |
| `ObserveOpenItem`, `OpenItemChanged`, `DemoListState.openItemId` | `ObserveOpenIllness`, `OpenIllnessChanged`, `IllnessesState.openIllnessId` |
| The pill beside a detail, with a host test at two panes | `IllnessesScreen` with `IllnessesListPaneTest`; `SettingsListScreen` with `SettingsScreensTest`, whose details have content |
| `DemoListFailure`, `DemoListNotice { ItemGone, RefreshFailed }` | `IllnessesFailure`, `IllnessesNotice` |
| `DemoDetailFailure { DidNotLoad, Removed }`, an item removed while its detail is shown | `PersonEditorFailure`, `PersonEditorProcessorTest` |
| `DemoItemSource`, a list observed as a stream (L11) | `IllnessRowsSource`, `PersonRepository.observeVisible()` |
| An entry with no Effect that sends notices as toasts | `IllnessesEntries`, `PeopleEntries` |

No real screen is yet a read-only detail that loads, refreshes and can be empty; `illnessdetail` row 1 is the first.

## Context

The proof slice is temporary, but the first real list-detail feature copies what it does. The
design reviews (`docs/designs/proof-slice/REVIEW.md` and `REVIEW-21.md`, owner decisions of
2026-12-03) left three mechanisms to the architect: how a list learns which item is open in the
detail pane (b3, L4), how State carries a specific failure (UI-16, L7, L8), and where the debug
crash banner's State lives, how crashes reach it and how release builds leave it out (B1 to B6).
`REVIEW-21.md` added L11: a removed item leaves the list without a manual reload.

Read in the code on 2026-12-03:

- The MVI-14 Konsist test fixes a `*Screen` function's parameters to `state, onIntent, modifier`. A
  feature `impl` may not import `Navigator` (NAV-03) or another feature's `api` (MOD-01), so a
  list's entry can see neither the back stack nor the detail's route.
- `ScreenError` is sealed in `core:mvi` (`Offline`, `Unexpected`) and carries no text. The error
  slot of `ScreenStateLayout` gets the error and `onRetry` only.
- `BuildInfo.isDebug` is a runtime value on every platform. `:androidApp` has only a `main` source
  set, with minify off; desktop debug is a property set on the run tasks; the iOS framework is
  configured once in `flaremap.composeApp`. No build today leaves code out of a release.
- `MarkerCrashStore.record` returns before it builds the report when logging is off, and
  `exceptionRecords` and `MessageMasker` are internal to `core:logging`.
- `Store.dispatch` does its bookkeeping without a lock and must be called on the main thread.
- `flaremap.feature.api` gives an `api` module `core:navigation` and serialization, and does not
  declare `kotlinx-coroutines-core`.

## Decision 1: the open item is navigation state, observed through `<Feature>Navigation`

- `DemoNavigation` gains `val openItemId: Flow<String?>`: the id of the item whose detail is open
  above this list, or null.
- `AppDemoNavigation` derives it from the back stack: the id of the top entry when that entry is a
  `DemoDetailRoute`, otherwise null. With L5 (opening replaces the open detail) the stack is
  `[list, detail]`; the rule also holds for `[list, d1, d2]`. The scene's own rule is internal to
  `core:designsystem` and reads entry metadata, so `:composeApp` states it by route type and one
  test pins the two together (below).
- The list gets a start intent `ObserveOpenItem` (policy `Once`), a partial `OpenItemChanged(id)`
  and `DemoListState.openItemId: String?`. The start intents are `Load` and `ObserveOpenItem`.
- State always carries the id; the logic never asks about the window (UI-09). The Screen draws the
  selected pill only while the list sits beside a detail. It learns that from a new read in
  `core:designsystem`, provided by the list-detail scene; `AppWindowSize` is not the scene's rule
  (partitions, hinge) and must not stand in for it.

Why:

- The back stack stays the one source of truth. Back, Escape, system back, a predictive back and a
  restored stack all set or clear the highlight with no code of their own.
- `openItemId` in State is not a stored derived value (MVI-01): it is not computed from other State
  fields, it is observed from outside, as a repository's flow is.
- A `StoreHarness` test drives it with a flow in `FakeDemoNavigation`, with no Compose host.
- Process death: State is not saved. The back stack is restored before the host reads it (ADR
  0004), so the new ViewModel's first emission is the restored id.
- The member sits on the one navigation interface, so the NAV-02 checks, the Koin binding and the
  recording fake already cover it.

Options rejected:

- The entry passes the id to the Screen as a parameter: breaks the MVI-14 check; the entry cannot
  see the stack (NAV-03) or the detail's route (MOD-01); a value the harness cannot test.
- The list remembers what it opened: stale after Back, wrong after a restore.
- A second `api` interface for the stream: a new binding, a new "only the app implements it" check
  and a second fake, for no gain.
- A composition local of the open route from the scene: the list cannot read another feature's
  route (MOD-01), and it is UI-only state.

L11 (a removed item leaves the list by itself): the list's source is observed as a stream.

- `DemoItemSource.items()` becomes a `Flow<Outcome<List<DemoItem>>>` (KT-06: `Flow` for change over
  time, as Room repositories give it). `Load` and `Retry` collect it under `Latest`, so `Retry` and
  the E4 toast's "Reload" subscribe again.
- Rejected: loading again when `openItemId` turns null. It ties data freshness to navigation, misses
  a removal that happens while no detail closes, and real repositories are streams anyway.
- Limit: the two sample sources are separate objects, because an `impl` may not depend on another,
  so the running slice cannot remove an item in both. A test with a fake source that emits a
  shorter list proves it; the app shows it with the first real repository.

Design check:

- Patterns: Observer as `Flow`, and the existing Mediator (`:composeApp` maps features). None new.
- SOLID: interface segregation is under pressure, one query beside the commands; accepted because
  the interface is per feature and the query is that feature's own view of navigation.
- Clean Architecture: no new type or boundary; ids only cross the `api` (NAV-01).

## Decision 2: features own their failure kinds; notices are State

Failures that leave nothing to show:

- `core:mvi`: `ScreenError` gains one member that is not sealed, the interface
  `ScreenError.Specific`. `Offline` and `Unexpected` stay. `Unexpected` is only for a failure the
  code has no kind for, which in practice is `failureOutput` (E6). `ScreenPhase` stays as it is.
- A feature declares its kinds as an internal sealed interface that implements
  `ScreenError.Specific`: the list `DemoListFailure { DidNotLoad }`, the detail
  `DemoDetailFailure { DidNotLoad, Removed }`. The Processor maps the source's `AppError`
  (`NotFound` to `Removed`, the rest to `DidNotLoad`).
- `core:ui`: a public `ErrorState` (icon, message, action), shaped like `EmptyState`, and one helper
  that builds the error slot for a feature's failure type. The helper holds the only type test: it
  hands the feature's composable a value of its own sealed type, and gives every other
  `ScreenError` to the default slot. The slot's signature does not change.
- The feature's `when` over its own sealed type has no `else`, so a new kind does not compile until
  it has a message and an action (UI-16).
- The slot is built inside the Screen, so it closes over `onIntent`; E3's "Back" sends the `Back`
  intent that way. `onRetry` stays for the shared cases.
- Konsist check (UI-16; planned here, built in plan step 22, `UiRulesTest`, its limits in ADR 0009):
  a feature module that declares a subtype of `ScreenError.Specific` builds its error slot through
  the helper. Without it, a kind with no mapping would quietly show
  the generic message, and the code may not throw instead (MVI-08).
- A Reducer test maps each kind to its State (UI-16, MVI-06).
- An item found removed while its detail is shown (on a refresh or a Retry) replaces the content with
  E3, "This item was removed", with Back (owner, 2026-12-03, below, "Owner answers", 5). So
  `Failed(Removed)` is always `Error(Removed)` and clears the detail, and no refresh effect or notice
  is told. This narrows MVI-02 for that one case: there is nothing left to show.

Notices (a failure or a message while content stays):

- `notice: <Feature>Notice?` in State, a feature-owned sealed type, with a `DismissNotice` intent.
  In the slice: the list's `DemoListNotice { ItemGone, RefreshFailed }` and the detail's
  `DemoDetailNotice { RefreshFailed }`. The Effect `LoadFailed` of both screens is renamed
  `RefreshFailed` as it becomes a notice, because it only ever meant a failed refresh while content
  stays; `ItemGone` keeps its name.
- A newer notice replaces the older one. A notice is cleared only by an Intent: `DismissNotice`, and
  the notice's own action (`Retry`, which is also "Reload"). The Processor emits the clearing partial
  first for those intents. No phase change clears it, so MVI-02 holds as worded ("a phase change
  never resets the other State fields"); the start `Load` has nothing to clear.
- Note, 2026-12-20 (integrator's choice; for the owner to review; S972): a notice that a refresh failed may also be
  cleared by the Processor when a later read succeeds, because it is no longer true. It emits the same clearing partial
  before the loaded one. This holds for that kind of notice only; every other notice is still cleared by an Intent
  alone. State may also hold whether what is shown is out of date (`isOutOfDate` in Today), so that the entry can
  withdraw the toast after a good read. It repeats nothing that `phase` says (MVI-01): `Content` is the phase with it
  and without it.
- `ItemGone` and `LoadFailed` stop being Effects: each carries an action now, so it is not safe to
  lose (MVI-10). `ARCHITECTURE_REFERENCES.md` says the same ("a sealed inline error", "prefer
  state", gap 6 "held as state"), and the toast design keeps an Error toast until it is closed.
- `notice` is not the error flag MVI-01 bans: it repeats nothing that `phase` says. It is MVI-02's
  sealed inline error.
- A timed message with no action may still be an Effect. The crash record's "Copied" for two
  seconds is local screen state, not Store State (`REVIEW-21.md`, B6).
- A screen with no Effect left declares no `*Effect` type, uses `Nothing` for it, and its entry
  does not call `CollectEffects`.
- The toast library draws a notice; how is for its own plan, with the owner's technical details
  (plan, section 0, item 17). Only the split is decided here: a notice whose action is a screen
  Intent lives in that screen's State and ends with its entry (NAV-05); a message that outlives a
  screen (a lost write, a cross-screen undo, UI-11) belongs to the toast library's own holder.
  Until the library exists the notices are State with tests and nothing draws them.

Options rejected:

- A generic `ScreenPhase<F>`: `Loading` and `Empty` would need the `Nothing`-based generic state
  the owner rejected (ADR 0003), and every State and check would change.
- Every feature's failure as a case of the sealed `ScreenError`: `core:mvi` would know every
  feature. This supersedes ADR 0003's "A new case is added here when a screen needs one".
- A failure field beside a `ScreenPhase.Error` without a value: allows `Error` with no failure,
  against MVI-01's non-null error.
- Text or a string resource in State: UI-03 and SEC-01; `core:mvi` has no resources.
- Notices as Effects with an action: lost when nothing collects.

Design check:

- Patterns: a sealed hierarchy with one open marker, the Kotlin idiom; Strategy is the existing
  slot. No visitor: the exhaustive `when` does that work.
- SOLID: open-closed (a feature adds failures without touching `core:*`). Liskov is the pressure
  (any `Specific` can reach any slot); the single narrowing helper and the planned check answer it.
- Clean Architecture: no domain type; failure kinds are presentation. `AppError` stays the data
  boundary's type (ARCH-03), mapped in the Processor.

## Decision 3: the debug crash banner

Masking (SEC-01):

- `core:logging` gets a public seam that turns a `Throwable` into a masked `CrashReport`, whatever
  the logging setting, because the banner's list is kept whether or not logging is on (b2).
  `MarkerCrashStore` builds its record through the same code. Built in plan step 24 as
  `CrashReportBuilder.reportOf(throwable)`, with no knowledge of the logging setting; tests prove
  it builds the same report in every setting, masks the messages, and is what the store records.
- The banner's State, its line, the record and Copy use only `CrashReport` and `CrashReport.text()`.
  No banner code holds a `Throwable` in State or reads `message`, `toString()` or
  `stackTraceToString()`. A redaction test sends a marker email and number through every source and
  finds neither in State nor in the copied text.

The feed:

- One sink interface in `:composeApp` common code is always in the Koin graph: it is told of a
  caught failure. Its debug implementation builds the masked report on the calling thread and
  appends it to a list held in a `MutableStateFlow`, updated atomically, capped (about 20, oldest
  dropped; nothing is kept without a bound, ADR 0008), with a repeat of the newest record counted
  instead of added, so a crash on every frame cannot flood it. It never calls `dispatch`, because
  its callers are the crash thread and whichever thread a Store runs on.
- The sink is called on the crash path, so it returns normally whatever it is told, with one
  exception: a `CancellationException` raised by its own work is passed on (KT-04; owner,
  2026-12-04, below). Building the masked report reads the throwable's `message` and `cause`, which
  a subclass can override to throw anything, so its throws cannot be limited to specific types.
  The feed is therefore one of KT-08's named last-resort boundaries (one `runCatching`, listed in
  `ALLOWED_CATCH_ALL`): it rethrows a `CancellationException`, and otherwise drops that record and
  logs `CrashFeedEvent.RecordDropped` with no cause, because logging the cause would read the same
  throwable again. The do-nothing sink throws nothing.
- As built in plan step 26 (main session's calls, 2026-12-04): `CrashSink` in `commonMain`;
  `CrashFeed` in the on directory, a Koin single bound as the sink, whose records are newest first;
  `NoCrashSink` in the off directory. A repeat is a report whose exceptions (type, masked message
  and frames) equal the newest record's, whatever its time; it adds one to that record's count and
  keeps its first report. The cap is 20. The feed keeps nothing unless `BuildInfo.isDebug`. Its
  tests are in `composeApp/src/commonDebugToolsTest/kotlin` (below). The redaction test covers the
  Store source end to end through the feed; the crash hook's path is proven in two halves, the hook
  telling the sink the crash itself (`DesktopCrashHookTest`) and the feed keeping only a masked
  report of it (`CrashFeedTest`).
- Sources, each calling the sink after its own record or log line: `DesktopCrashHook` and the Store
  failure reporter, and nothing else (owner, 2026-12-03): the banner shows only crashes and Store
  failures. Android and iOS have the Store source only; a real crash there still ends the process
  (b1).
- A lost write does not feed the banner (owner, 2026-12-03; below, "Owner answers", 1). It is
  logged, and the user is told by a toast (plan, section 0, items 11 and 12).
- There is no window exception handler (owner, 2026-12-03: "remove it totally lets just be same as
  mobile"). A crash inside the desktop window goes to Compose's default handler: its error dialog,
  then the app closes. So that crash never reaches the banner. The dialog shows the exception's raw
  message, which is not masked. Asked "Today, without it, a crash inside the desktop window shows
  Compose's own error dialog with the raw error text (it may contain private details), then closes
  the app. Phones just close. Which?", the owner answered "Keep Compose's dialog". SEC-01 names that
  dialog as its one exception. No `WindowExceptionHandlerFactory` is written and KT-02 gets no
  exception for one.

State at the window root:

- A plain `core:mvi` `Store`, not a ViewModel: there is no navigation entry at the root. It is a
  Koin single for the life of the process, on a main-dispatcher scope created in the DI file
  (KT-05), so it also survives an Android activity being recreated. A root ViewModel was rejected
  because a root `ViewModelStoreOwner` on desktop and iOS is unchecked.
- State: the records, whether the banner is shown, whether the record is open. A start intent
  observes the feed (`Once`); intents dismiss, open and close the record. Dismiss only hides; a
  different crash shows the banner again. Copy copies every record of this run, newest first, as masked
  text.
- This State is not a screen's: it has no `ScreenPhase`, and MVI-01's check covers `impl` modules.
- Its `StoreConfig` logs a failure and does not tell the sink, so the banner cannot feed itself.
- As built in plan step 31 (main session's calls, 2026-12-04): the State, intents, Reducer and
  Processor are in the on directory, with their tests in `commonDebugToolsTest`. The Store is the
  `@Single` class `CrashBannerStore` in `CrashBannerStore.kt` (a class of its own implementing
  `StateStore` by delegation since 2026-12-07, DI-03; it was a function and a typealias); it is found by
  the scan like the feed. Its config is
  `crashBannerConfig`, which takes only a logger. A new newest record shows the banner, also after
  a dismissal; a repeat of the newest crash only raises its count and leaves the banner as it is
  (owner, 2026-12-04, below, 3). Dismissing leaves an open record open; there is no record to open
  without records. Copy and its states are plan step 33.
- The copied text, as built in the first half of plan step 33 (main session's calls, 2026-12-05):
  `crashCopyText(records)` in the on directory joins each record's `CrashReport.text()` in the
  feed's order, newest first. Records are divided by a `---` line with a blank line on each side,
  because a single blank line is ambiguous if `text()` ever holds one. A record whose count is
  above 1 gets one more line after its text, `Repeated N times`, so a bug report keeps the repeat
  count. Both are English and not string resources: the text is a pasted debug report, like
  `text()`. Its tests include a redaction test (SEC-01).
- The crash loop (owner, 2026-12-05, below, 4): no guard. On desktop a crash in the overlay's own composition
  or in its event handling goes to Compose's default window handler, which shows its dialog and closes the app (the
  owner's "Keep Compose's dialog", 2026-12-03), so the banner is never drawn again to crash again; on Android and iOS
  the crash ends the process; and the banner's Store logs its own failures without telling the sink. Instead the
  overlay is total: `CrashOverlayBannerTest` draws a report with no exceptions, a null message, no frames, a 2,000-frame
  trace and a 5,000-character message, as the banner and as the open record, as a sheet and as a dialog.
- As built in plan step 32 (main session's calls and the owner's answers, 2026-12-05):
  - `CrashOverlay` in the on directory reads the banner's Store from the graph once, a composition root on the DI-02
    list, and draws `CrashOverlayContent` for the current window size; `CrashOverlay` in the off directory draws
    nothing. The runtime gate is the feed's: in a release build it keeps nothing, so the banner never shows.
  - `App()` composes the overlay first inside a `Box` and draws it above `AppNavHost` with `zIndex`, so the banner's
    controls come first in the tab order (`HANDOFF.md` section 6) while it sits over the content.
  - The banner sits 8dp under the top and side system-bar insets, the window less the screen margin wide, centred
    and 560dp at most; it enters from the top on the theme's spatial spring while fading in and leaves by fading out,
    and with reduced motion the slide snaps and the fade stays. Its title counts records (below, 1) and its line is
    the newest record's first exception, its simple type name and masked message, always left to right.
  - The record is `AppBottomSheet` on a compact window and `AppDialog` on wider ones, titled "Crash record" or "Crash
    records". Each record shows its time, its first exception's simple type name and message, and "Repeated N times"
    when its count is above 1; only the newest shows its trace, in `AppCodeBlock` named "Stack trace"; `AppDivider`
    divides each pair, 12dp from the records on each side. The records scroll together inside the modal.
  - The trace is `CrashReport.traceText()`, public in `core:logging` (main session, 2026-12-05): the exceptions as
    `text()` writes them, without its header, with messages masked again. The type and message lines show the
    report's messages as `CrashReportBuilder` masked them; `CrashOverlayBannerTest` proves no email or number reaches
    the screen through that builder. `CrashOverlayRecordTest` covers the sheet and the dialog, the trace of the
    newest record only, the divider and the repeat line.
  - The time is `crashTimeText`, with `kotlinx-datetime` (ADR 0002), in the device's time zone: "3 Dec 2026,
    00:12:05", English month names and Western digits in every locale (below, 3).
  - The words are `:composeApp` string resources in `commonMain`; the two counts are plurals. The Arabic drafts are
    in `UNVERIFIED.md`. The strings and `kotlinx-datetime` ship in every build, release included (release cut,
    below; `DECISIONS-TO-REVIEW.md` S12). Copy is plan step 33's second half (below).
- As built in the second half of plan step 33, Copy (owner, 2026-12-05 and 2026-12-07; `DECISIONS-TO-REVIEW.md` S46
  and S47):
  - `CrashCopyButton` in the on directory is `AppCopyButton` at the top of the record's content, above the entries
    (S47). A press puts `crashCopyText(records)` on the clipboard; the button reads "Copied", or "Couldn't copy" when
    the clipboard refused, for 2 seconds, then "Copy" again; a press meanwhile starts over. The three words are
    `:composeApp` string resources; the Arabic drafts are in `UNVERIFIED.md`.
  - Everything is in the on directory, so nothing ships in release. The call is `LocalClipboardManager.setText`,
    which is deprecated for `Clipboard`, because common code cannot build a text `ClipEntry` (`expect class
    ClipEntry` in Compose Multiplatform 1.12.2); a compile warning is accepted (S46). Move to `Clipboard.setClipEntry`
    once common code can build one.
  - Only the two Kotlin-common types the call can throw are caught (KT-08): `IllegalStateException` and
    `UnsupportedOperationException`, each logged with its own event (`CrashCopyEvent`, no user data) and shown as
    "Couldn't copy". The call does not suspend, so no `CancellationException` can come from it. Android's
    `SecurityException` and other platform-only errors are not caught, so they would crash the app (debug builds only)
    (`UNVERIFIED.md`).
- As built in plan step 34, the Escape order (L6; main session's calls, 2026-12-05; `DECISIONS-TO-REVIEW.md` S23 and S24):
  - The open record closes first. It is Material's modal, which closes on Back; on desktop an Escape that nothing
    used is Back (ADR 0004). `DesktopCrashOverlayTest` proves on the root, with a detail open, that Back closes the
    record and leaves the detail, and that the next Back closes the detail.
  - Then the banner, while focus is inside it: an Escape press there dismisses it and is used up, so it never
    becomes Back. An Escape with focus elsewhere is left to the screen. Last, the open detail (ADR 0004).
  - When the record closes, focus goes to "Details", whether a pointer or the keyboard closed it (S23); when the banner
    was dismissed meanwhile, "Details" is not there and focus moves nowhere (S24). A banner whose record never opened takes no
    focus. `CrashOverlayEscapeTest` covers each case; the tests send Back through the window's back input, as
    `DialogTest` does.
- `App()` draws the overlay above `AppNavHost`, inside the theme.

Release cut (owner, 2026-12-03: "Build flag, code left out"):

- `flaremap.composeApp` reads one build flag. On, `:composeApp` compiles a debug-tools source
  directory: the feed, the banner's Store and the overlay. Off, it compiles an empty directory in
  its place, which holds only what the rest of the module names: a sink that does nothing and an
  overlay that draws nothing. Both are found by `AppModule`'s scan, so the flat `@KoinApplication`
  list is the same in either build.
- The overlay's code is left out of a release build, but its strings ship: the string resources of plan step 32 are in
  `commonMain`, as is the `kotlinx-datetime` dependency, which the P1 features use as well (`DECISIONS-TO-REVIEW.md`
  S12).
- A guard fails every release packaging task while the flag is on (Android release assemble and
  bundle, desktop packaging and `runRelease`, the iOS Release framework). One Gradle run can ask for
  debug and release together; it then fails instead of shipping the code.
- The runtime gate stays too: with the code compiled in, the feed and the overlay still do nothing
  unless `BuildInfo.isDebug`.
- The developer settings screen (plan, section 0, item 16) uses the same directory and flag. Its
  route, entries and Koin module are for its own plan.
- As built in plan step 25 (main session's calls, 2026-12-03):
  - The flag is the Gradle property `flaremap.debugTools`, `true` or `false`; any other value fails
    the build's configuration. It is on unless set, so a developer's build has the tools and a
    release must be built with `-Pflaremap.debugTools=false`. A guard cannot be forgotten that way:
    on Android and desktop, a release asked for without the setting fails. On iOS, Xcode's Release
    configuration sets it; only a direct Gradle `link*ReleaseFramework*` call without it fails.
  - The directories are `composeApp/src/commonDebugTools/kotlin` (on) and
    `composeApp/src/commonNoDebugTools/kotlin` (off), added to `commonMain` by `flaremap.composeApp`.
    Their names start with `common` and have no "test" in them, so the architecture tests read both
    as common code whatever the flag. Each also holds `DebugTools.IS_COMPILED_IN`, which a desktop
    test compares with the flag the build gives it.
  - The debug tools' own tests are in `composeApp/src/commonDebugToolsTest/kotlin`, which joins
    `commonTest` only while the flag is on; with it off, `detektInactiveDebugTools` reads it with the
    on directory (owner, 2026-12-04, below; TEST-01).
  - The guard is a task, `checkDebugToolsOff`, that fails while the flag is on, and the guarded tasks
    depend on it, so it holds when the configuration cache is reused and when one run asks for debug
    and release together. Guarded: on Android (`flaremap.checks` on the application),
    `assembleRelease`, `bundleRelease`, `packageRelease`, `packageReleaseBundle`,
    `packageReleaseUniversalApk` and `signReleaseBundle`; the release compilation, lint and detekt
    stay open. On desktop (`flaremap.desktopApp`), every packaging task, because every packaged app
    is a release build there: each task whose name starts with `package` or `notarize`, and
    `createDistributable`, `createReleaseDistributable`, `runDistributable`, `runRelease`,
    `runReleaseDistributable` and `proguardReleaseJars`; `run` and the hot runs stay open. On iOS
    (`flaremap.composeApp`), each `link...ReleaseFramework...` task, which Xcode's embed task and
    any XCFramework depend on. Xcode's build phase (`iosApp/iosApp.xcodeproj/project.pbxproj`) adds
    `-Pflaremap.debugTools=false` to its Gradle call when `CONFIGURATION` is `Release`, and nothing
    otherwise, so a Release build from Xcode leaves the tools out and a Debug one keeps them. An
    archive made with the Debug configuration is not guarded.
  - Because the guarded tasks are part of them, `assemble` and `build` of `:androidApp` and of
    `:composeApp` fail while the flag is on; `:desktopApp:build` does not package and passes. The
    release commands are `./gradlew :androidApp:assembleRelease -Pflaremap.debugTools=false` (or
    `bundleRelease`), `./gradlew :desktopApp:packageReleaseDistributionForCurrentOS
    -Pflaremap.debugTools=false`, and Xcode's Release configuration on iOS. A whole-project check
    with the flag on uses `jvmTest`, `detektAll` and the like, not `build`.
  - `DebugToolsDirectoryTest`, in `:composeApp`'s `jvmTest`, is a TEST-01 exception: it reads the
    flag from a system property the build sets on the desktop test task. Common code has no system
    properties, and the directory it checks is the same on every platform.
  - Limits: a new Android build type or a new packaging task needs its name added. detekt reads the
    directory the flag compiles with type resolution, and the one left out through
    `detektInactiveDebugTools`, a plain run like the iOS source sets', which `detektAll` includes.
- Until the banner's code is in the on directory (steps 26 to 32), no document may say a release
  build leaves the banner out.

Options rejected:

- A runtime gate alone: a release cannot reach the code but still includes it.
- A debug-only module linked by the shells: clean on Android only; desktop has no variants, the iOS
  framework cannot link by configuration, and the flat annotation-only Koin list cannot take it.
- The banner as a navigation entry or an Effect: it sits over every screen and must be seen.
- Sources dispatching to the Store: `dispatch` is main-thread only.
- Keeping several saved records: decided against in b2; the saved record is unchanged.
- A window exception handler that records the crash and keeps the window open, in `:desktopApp` or
  in `:composeApp`: withdrawn by the owner (2026-12-03). It needed an experimental API and a KT-02
  exception, and a window that keeps drawing after a swallowed composition crash was unproven.
- The lost-write reporter as a banner source: rejected by the owner (2026-12-03).

Design check:

- Patterns: Observer (the feed as a `StateFlow`), Null Object (the sink and overlay of the empty
  directory), Adapter (the platform hooks, as before). No event bus: one typed sink is enough.
- SOLID: dependency inversion (sources know only the sink); single responsibility (the feed masks
  and bounds, the Store presents).
- Clean Architecture: the sink is a boundary worth its cost, because it is the line the release
  cut follows. No domain type beyond the existing `CrashReport`.

## Owner answers (2026-12-03)

The four main-session choices put to the owner, one later question (5), and the answers.

1. Lost writes: changed. The proposal was that the lost-write reporter feeds the banner; it does
   not. In the owner's words: "We should tell the user if he leaves the save will fail so it needs a
   confirmation dialog. and if he choose to leave we show toast of failure but we can't be 100% sure
   since the API request is already out unless if we are talking about a DB write which we know for
   sure will fail, however as I said before it could be done on global scope with retry toast cta."
   Recorded as:
   - Work that must finish runs on the application scope (MVI-11), and its failure shows a toast
     with Retry (plan, section 0, item 11; waits for the toast library, item 17).
   - Screen-scoped work the user abandons gets the leave confirmation dialog (item 12). If the user
     leaves anyway, a failure toast shows.
   - The app is local-only, so the writes are database writes. The owner takes a database write
     the user abandons as certain to fail; that a cancelled Room write is never applied is not
     verified (`UNVERIFIED.md`), so the dialog's and the toast's wording wait for that proof. The
     owner's caveat is for any later remote work: a request already sent may still succeed, so that
     toast cannot claim the failure for certain.
   - The banner shows only crashes and Store failures.
2. Window exception handler: removed. The proposal was to move it from `:desktopApp` to
   `:composeApp` `jvmMain`. Owner: "remove it totally lets just be same as mobile". Asked "Today,
   without it, a crash inside the desktop window shows Compose's own error dialog with the raw error
   text (it may contain private details), then closes the app. Phones just close. Which?", the owner
   answered "Keep Compose's dialog". Plan item 14 is withdrawn; a crash inside the desktop window
   shows Compose's dialog and the app closes.
3. The pill on phones. Asked "(3) on phones, no highlight on the list while you swipe back from a
   detail", the owner answered "ok".
4. A feature `api` may use `kotlinx-coroutines-core`'s `Flow` for live read-only values: confirmed
   ("Allow it"). `flaremap.feature.api` declares the approved artifact (ADR 0001, ADR 0002).
5. A removed item while its detail is shown (asked after plan step 14, 2026-12-03, because no document
   covered it): the owner answered "Show 'removed' screen". The content is replaced with E3, "This
   item was removed", with Back; MVI-02 carves this case out.

## Owner answers (2026-12-04)

Asked while building plan step 26:

1. Where the feed's tests live. Asked "Crash banner (debug builds only): the code that collects
   crashes exists only when debug tools are compiled in. Its tests need somewhere to live that also
   compiles with the tools left out. Which approach?", the owner chose "Separate test folder
   (Recommended)": `composeApp/src/commonDebugToolsTest/kotlin`, added to `commonTest` only while
   the flag is on, read by `detektInactiveDebugTools` while it is off. TEST-01 and its Konsist check
   accept that one name.
2. Cancellation in the sink. Asked "The crash collector must never crash the app itself, so it
   catches everything ... But our rule KT-04 says a catch-everything must let 'cancellation'
   through ... Which wins?", the owner answered "we go with 1", "Let cancellation through
   (Recommended)": the sink is a named last-resort boundary that follows KT-04.
3. What brings the banner back. Asked after plan step 31 "Debug crash banner: after you dismiss
   it, what brings it back?", the owner answered "A different crash only (Recommended)": a repeat
   of the newest crash only raises its count, and the banner stays dismissed until a different
   crash comes.

## Owner answers (2026-12-05)

Asked before plan step 32:

1. The banner's count. Asked "What does the banner count? Count records, which matches the list in the record
   ('Something crashed' for 1, 'N crashes' otherwise). A repeat leaves the title unchanged, and Copy already carries
   'Repeated N times'. Alternative: count every crash, repeats included. Or show 'Repeated N times' in the record as
   well.", the owner answered "Records + repeat line": the title counts records, and in the record each record whose
   count is above 1 also shows "Repeated N times", in Copy's words, as a plural string resource.
2. Older records. Asked "As drawn: the newest shows its trace; the older ones show time, type and message only, and
   can't be expanded. Copy gives every trace. Alternative: tap an older record to show its trace.", the owner
   answered "As drawn, not expandable (Recommended)".
3. The time. Asked whether to add `kotlinx-datetime`, format per platform, or show `Instant.toString()`, the owner
   answered "Add kotlinx-datetime (Recommended)", in the device's time zone. Asked "Device time zone, the frame's
   format, month names in English in both locales, like the copied text. Alternative: localised month names and
   digits in Arabic.", the owner answered "English months, Western digits (Recommended)".
4. The crash loop. Asked whether to guard the overlay against a crash of its own (proposed: no guard, because Compose's
   window handler closes the app on such a crash, and an overlay that draws any report, with tests), the owner
   answered no guard: "it is hard to imagine this flow as possible which I believe doesn't need to waste our time
   with it". The overlay is total instead (decision 3, "The crash loop").
5. The trace's lines. Asked "the stack trace box shows the trace as the copied text writes it … slightly different
   from the design mock-up's lines … Keep it matching Copy?", the owner answered "Match Copy (Recommended)": the
   record's trace is `CrashReport.traceText()`, the same lines as Copy's ("exception", "caused by", "    at").

6. A copy that fails. Asked "copying to the clipboard can occasionally fail ... What should the user see?", the owner
   answered "Show 'Couldn't copy' briefly": the button reads "Couldn't copy" for 2 seconds, then "Copy" again,
   announced politely like "Copied". Asked how to catch the failure, the owner chose to catch common errors only
   (2026-12-07): see "As built in the second half of plan step 33".

## Not verified, and what proves each

| Claim | Proof |
|---|---|
| A snapshot-backed back stack can be read as a `Flow` outside a composition | Answered by plan step 17: it cannot. With no Compose host, `snapshotFlow` over the stack saw only the start route, because nothing sends the snapshot apply notifications. So `AppNavigator` mirrors the stack into an app-internal `StateFlow` in the same main-thread block, and `AppDemoNavigation` reads that; `AppDemoNavigationTest` proves it on the JVM |
| The pill names the item the pane shows | One `:composeApp` host test at two panes: open, back, and a restored stack |
| The restored stack gives the first `openItemId` | Proven by plan step 17: `theRestoredBackStackGivesTheFirstOpenItem` in `SavedBackStackTest`, through `restoreBackStack` |
| The narrowing helper can be written as one function that takes a composable for a feature's type | Proven on the JVM by plan step 3 (`SpecificErrorSlotTest`): `specificErrorSlot<F>`, an inline function whose only work is the type test, handing over to an internal `@PublishedApi` function that holds the composable; iOS with the rest of iOS |
| An entry with `Nothing` as its Effect type passes the MVI checks | Proven by plan steps 15 and 16: `:architecture-tests:test` passes with both proof slice entries on `Nothing` |
| Whether a crash inside the desktop window is also recorded by `DesktopCrashHook` before Compose's dialog closes the app | The owner, by hand (`UNVERIFIED.md`) |
| The overlay draws above dialogs and sheets on every platform | Superseded by the owner, 2026-12-04 (ADR 0007, C34 step 28): sheets and dialogs are Material 3's own layers, so an open one covers the overlay; how it looks is checked by hand (`UNVERIFIED.md`) |
| The flag's two directories compile under Koin `strictSafety`, and Konsist reads the new directory as common code | Proven by plan steps 25 and 26: each flag value compiles and tests `:composeApp`, Konsist names a rule broken in either directory, and with each directory's sink not a Koin definition the graph check fails the build under that directory's flag value |
| The guard stops every release packaging path | Proven on Windows by plan step 25 for Android and desktop: with the flag on, `assembleRelease`, `bundleRelease`, `assembleDebug` with `assembleRelease`, `packageMsi`, `createReleaseDistributable` and `runRelease` fail at `checkDebugToolsOff`, also on a configuration-cache hit; with it off, `assembleRelease` and `createReleaseDistributable` build. On iOS, `linkReleaseFrameworkIosArm64` fails at the guard here, but the link itself is skipped on Windows, so the Xcode path waits for a Mac |
| A cancelled Room write is never applied, so "the save will fail" is true when the user leaves | A `core:data` test, or by hand, before the leave dialog (plan, section 0, item 12) is worded |
| Everything on iOS | A Mac build |

The same rows are in `UNVERIFIED.md`, each with the build step that proves it, until that step has run.

## Consequences

- `standards.md`: NAV-02, MVI-01 and MVI-10 carry the new text; the Konsist check for the error
  slot is listed as planned under UI-16, and the one for `*Navigation` members under NAV-02; MVI-04
  and MVI-14 allow a screen with no Effect type; MVI-11 says how a failed or abandoned write
  reaches the user; SEC-01 names Compose's default desktop window error dialog as its one exception
  (owner, 2026-12-03). KT-02 is unchanged: no window exception handler is written.
- A feature that has a list beside a detail copies Decision 1; every screen copies Decision 2.
- `core:mvi` and `core:ui` change before any screen is written (plan, "C34, remaining work").
- A release is built with the debug-tools flag off; the release steps of every platform say so
  once the flag exists.

## Amendment: the crash screen's words are strings objects (ADR 0012, owner, 2026-12-10)

- The debug crash overlay's words (10 texts and 2 counted texts) are the crash part (`ShellStrings.Crash`) of `ShellStrings`, the one
  strings interface of `:composeApp`, with its English and Arabic objects in `commonMain`, not resources; the counted texts go through the plural
  helpers of `core:localization`. They still ship in every build (S12), and the overlay's code is still left out of
  a release.
- The copied report stays English and unlocalized, as decided here.
- "Text or a string resource in State" stays rejected. Where this ADR allows a timed plain message as an Effect, the
  message is a `LocalizedText`, never a `String` (L10N-05).
- The proof slice's sample items are text and get both languages (owner, ADR 0012, Q3).
