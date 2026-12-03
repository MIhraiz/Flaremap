# Unverified

What has not been proven, and what proves it. Commit numbers refer to
`docs/plans/2026-11-25-infrastructure.md`. Remove a line when its proof has run; add the result to
the ADR if it changed a decision.

Last updated: 2026-12-03 (C34 step 12 added the L11 row: removal by stream is proven only with a fake source. C34 step 3 proved on the JVM that the error-slot helper is one function taking a composable; its row is removed. KT-08 added its macOS, Linux and last-resort boundary rows. ADR 0010 added its unproven items, each with the build step of the plan's "C34, remaining work" that proves it, and the Room cancellation row; the window-root handler follow-up is withdrawn. 2026-12-02: C28 wrote the MVI, NAV and UI Konsist rules and saw the detekt compose rules fire on planted files; their rows are removed and the limits are in ADR 0009. 2026-11-30: C23 proved on the JVM that navigation pushes with full motion and cross-fades with
reduced, and that the Motion setting with the device's value decides it; its device, desktop-system and
packaged-runtime rows are in the tables below. C24 proved on the JVM the round trip of every route through saved
state and the restore into a new navigator; its device and Mac rows are below. C25 added its backup row. C01 to C22 are done except C20; their proven items are removed from this list. The
rename to Flaremap added its Mac item. C11's Android items moved to the table of items no
planned commit proves; the owner's phone run showed only the start. The owner chose C13's builder
`expect` on 2026-11-26, ADR 0006. B01 added the launcher icon's by-eye row.
B02 added the iOS icon set's Mac items. B03 added the desktop icons' by-eye and Linux rows and
their Mac item, and proved half of the desktop `BuildInfo` row. The owner chose the light app icon
variant for every platform on 2026-11-27; the icon rows now name it). 2026-11-28: C14 proved
`kermit-io` with `kotlinx-io-core` 0.9.3 and SEC-01's `LogEvent` rule on real code; its iOS link
moved to the Mac list; the redaction and early-crash rows now name what C14 proves and what C16
still must; the masker and Kermit added reviewer and Mac items; after review the masker scans emails linearly and cuts messages at 2000 characters.
C15 proved on the JVM that a start with logging off or an unreadable setting writes no log line, and
compiled `DataModule` and `LoggingModule` against the real platform classes; their run on Android and
iOS, the directory locations and the iOS frames moved to the tables below. 2026-11-29: the owner kept
iOS data in backup; the Mac item now asks for the backup and restore to be seen.
C17 compiled `ScreenPhase`, `ScreenError` and `Reducer` on every local target; the owner chose
`ScreenPhase` as a sealed interface the same day (ADR 0003).
2026-11-28: C18 proved `material3` 1.12.0-alpha03's `MaterialExpressiveTheme`, Expressive shape scale
and motion schemes in common code (no opt-in needed) and added reviewer items for the contrast pairs
no document names, the composition-local allowlist and Material motion outside the motion scheme.
2026-11-29: the owner darkened light Mustard; the C18 contrast test now checks every accent on every surface tier.
C16 proved on the JVM, through the desktop crash hook and a real uncaught exception, that the early-crash
record is written while the setting is unknown, unreadable or on, none when off, masked, and handed on to
the previous handler; within the same run, not a second process, it is deleted unseen once the setting is
off and kept unoffered while it cannot be read. The Android and iOS hooks only compile, so their rows
moved to the tables below; with real frames the issue address ends inside the first exception, so a cause
never reaches it (reviewer row).
2026-11-29: C19 added rows for the previews (moved to the owner), `AppIcon` mirroring and `checkDrawables` on
real icons, which wait for the owner's icon delivery.
2026-11-30: C20 proved the window size reader, its breakpoints, the entry metadata type and the list-detail
scene on the JVM, and added the Android, iOS and resizing row.
C22 proved on the JVM that the theme starts as System, follows a stored or changed mode, stays put on a failed
read, and starts a root composed again in the last mode; seeing it on a device moved to the table below.
C21 added `core:ui` and proved its layout and text field on the JVM; their run on Android and iOS, the
icons of the empty, error and offline states, and right-to-left moved to the tables below.
2026-11-30: the icon commit added the owner-approved set of 42 icons. `checkDrawables` passed on all of them, and
`AppIcon` mirroring is proven on the JVM with `ic_back` (flips) and `ic_sleep` (does not), and the tint (given or the content
colour) in the light and dark themes, so both C19 rows are removed; the icons on
a device and on iOS moved to the tables below, and the screen states' row now names what is left.
2026-11-30: the detail pane motion (ADR 0004) replaced the list-detail scene with the project's own (C23b) and rewrote the
navigation transitions row: its motion and keyboard focus are proven on the JVM; system and predictive back, a screen
reader's focus and resizing are not. A canary test now reports when the library's own scene can animate the detail.
2026-11-30: the foundation alignment added the critical owner tests (CR1 to CR7) and its unverified items.
2026-11-30: the owner's design-review decisions (steps 3 to 17) added owner tests DR1 to DR12 and extended CR2 to the toast.

## CRITICAL: owner tests from the foundation decisions (2026-11-30)

The owner tests these on a device. Each is critical: the decision stands only once its test passes.
Plan: `docs/plans/2026-11-30-foundation-alignment.md`.

| # | Test | How | When it can run |
|---|---|---|---|
| CR1 | Focus ring: a 2dp `onSurface` ring, 2dp outside the control, appears on keyboard focus only and never on a tap or click | Desktop: press Tab to move through a screen's buttons and switches, then click one with the mouse. Android: connect a hardware keyboard (or use Tab in the emulator) and do the same. Look in light and dark | On the first screen that shows `AppButton` or `AppSwitch` |
| CR2 | Toast "Undo" at 40dp high (owner exception to A11Y-01's 48dp): it is reliably hit with a thumb, at 200% font too. The toast replaced the snackbar (DS 11); its action has the message's colour and no container, so it must also read as a button; if it does not, it gets a tonal container (owner, 2026-11-30; design review 17-b7) | Delete an entry, tap "Undo" ten times in a row on a phone; ask whether "Undo" looks like a button, in light and dark | When the toast is built (first destructive flow) |
| CR3 | Band-button colours: an unselected button shows its band's lower-value colour, the selected one the chosen value's colour; "1–2" to "9–10" are readable under each | Open the check-in, tap each band once and twice, in light and dark | With the check-in |
| CR4 | Nothing-selected severity state: a dashed circle with "–", the minus stepper disabled; it reads as "no value", not as 0 | Open a check-in with no value yet | With the check-in |
| CR5 | Tonal label and empty-state action: the tonal button's `onSurface` label reads as an action, and the empty state's one tonal action is clear on screens whose filled action is the quick-log button | Look at an empty state on Today, Illnesses and Insights | With the first screen that has an empty state |
| CR6 | One dialog for date and time, with Date and Time tabs, is understood without help | Set a check-in's date and time; the time tab must be found without a hint | With the first picker (app shell, C4) |
| CR7 | The floating navigation pill's edge stands out from `surface` in light and in dark, where its shadow is the only other separator besides `surfaceContainerHighest` | Look at the pill over scrolling content on a phone in both themes, indoors and in daylight | With the navigation shell |

Owner test notes, not critical; nothing changes for them now:

- The foundation frames exist only as HTML in the design pack (no PNG or PDF export). Whether they
  come into the repository as HTML or as an export is the owner's call (`docs/designs/foundation/REVIEW.md`).
- Screen-state copy: the design says "No entries yet" and "Couldn't load this"; the code says
  "Nothing here yet" and "Something went wrong". The code's copy stays until the owner compares them.

Unverified from the same change (not owner tests):

- The bundled fonts were loaded only by the JVM tests. Their look on Android, iOS and desktop, the
  default-font first frame before a font loads, Alexandria's weight instance from its variable file
  on each platform, and the Arabic families in an `ar` locale have not been seen.
- `withWesternDigits()` is proven on strings; no platform formatter uses it yet, because none exists.
- The six component icons passed `checkDrawables` and paint on the JVM; they were not seen on a device.

## Owner tests from the design-review decisions (2026-11-30)

The owner sees these on a device when the screen exists. Sources: `docs/designs/REVIEWS-03-07.md`,
`REVIEWS-08-12.md`, `REVIEWS-13-17.md` and each area's `REVIEW.md`. A failed test reopens its
decision.

| # | Test | How | When it can run |
|---|---|---|---|
| DR1 | The 48dp compact moon buttons on the Last night card are hit reliably, and one tap on a moon confirms the night (design review 09-b1, 09-b2) | On a 360dp-wide phone, confirm a night by tapping each moon in turn | With the Sleep card |
| DR2 | The counter rows' 48dp steps and the two-row Bristol input fit a phone card at 200% font without clipping (design review 05-b3, 04-b3) | Log caffeine and a Bristol type at 200% font | With the trackers and the metric inputs |
| DR3 | The flare buttons hold a 56dp severity shape at 200% font; if not, 48dp is used (design review 11-b11) | Open flare mode at 200% font | With flare mode |
| DR4 | Seven 40dp heatmap cells fill a phone card's month grid (the fit is arithmetic only) (design review 13-b2) | Open Patterns on a 360dp-wide phone, then at 200% font | With Illness detail |
| DR5 | Chart axis labels scale at 200% font and stay readable with fewer ticks (design review 14-b7) | Open Insights at 200% font | With Insights |
| DR6 | Charts and sparklines running left to right read naturally in Arabic, with both end labels shown (design review X4, 14-b11) | Open Insights and Today in Arabic | With Insights |
| DR7 | The "+2 vs usual" delta keeps its sign and place in Arabic (real minus sign, bidi isolate) (design review 13-b5) | Open Illness detail in Arabic with a value under and over usual | With Illness detail |
| DR8 | Toasts: 4 s and 10 s are long enough at 200% font, the platform accessibility timeout is honoured, and a toast above a dialog's scrim does not take the dialog's focus (design review 17-b4, 17-b10) | Trigger an info toast and an undo toast at 200% font, with the platform's accessibility timeout set longer; trigger one while a dialog is open and press Tab | With the toast host |
| DR9 | The chain-link `ic_suspect` is not read as a web link next to the Arabic copy (design review 12-b9) | Show the Suspect card in Arabic to an Arabic reader | With the Suspect card |
| DR10 | `ic_skip`, `ic_retry` and `ic_repeat` are told apart at 24dp; `ic_skip` always has its label (design review 10-b11) | Look at the three side by side on a phone in both themes | With the icon commit that imports them |
| DR11 | Ctrl+N (Cmd+N) for quick log does not clash with a platform shortcut on Windows, macOS or Linux (design review 03-b12) | Press it in the desktop app on each system | With the navigation shell on desktop |
| DR12 | The 48dp avatar in the Today top bar does not crowd the bar at 200% font; if it does, 40dp in the bar is the fallback (design review 03-b4) | Open Today at 200% font on a phone | With the Today top bar |
| DR13 | The desktop window opens 1280 x 800dp, centred, with the title bar on screen, and cannot be dragged below 400 x 600dp; on a small screen it opens at the usable size without the taskbar (1366 x 768 at 100%, 1920 x 1080 at 150%; and 1366 x 768 at 125%, where the usable height is under 600dp and the minimum is capped to it, so the window never reaches under the taskbar); the minimum and bounds are in AWT units, so check also 200% scaling and a second monitor of a different size or scale (owner decision 2026-12-02; the size rule is unit-tested in `core:designsystem`, `AppWindowDefaultsTest`; reading the real screen bounds is not) | Open the desktop app on each monitor, drag the edges in | With the desktop app |
| DR14 | Density switches on its own by input type, and the Display size setting overrides it: Compact sizes with a mouse or trackpad, Default sizes with touch; on a touch laptop it is decided once at window open and does not change while the window is open. Layout does not change with density (owner, 2026-12-02; desktop density review b1, b5). How "a mouse is present" is read on each platform is not yet checked | Open the desktop app with a mouse, then on a touch device; set Display size to Default and Compact on each and reopen | With the desktop app and the Display size setting |
| DR15 | 40dp pointer targets are comfortable and hit reliably with a mouse, including the controls drawn smaller (36dp buttons and icon buttons, 32dp menu items, 28dp chips, 24dp heat-map cells), and the Compact type is readable on a 2560 x 1440 display at 100% (owner, 2026-12-02; desktop density review b2, b3) | Use Today, check-in and Settings with a mouse on the desktop app; ask whether any target is missed or text is too small | With the desktop app and Compact density |
| DR16 | Material's current pointer-target figure (reported as 44dp from a secondary source) and whether `LocalMinimumInteractiveComponentSize` can be set to 40dp for Compact density; the 40dp choice rests on this (owner, 2026-12-02; desktop density review b2) | Read Material's own page and the shipped `material3` source; set the local to 40dp in a preview | Before the Compact density code |
| DR17 | The custom 40 x 24dp Compact switch is hit reliably (40dp target) and holds at 200% font; the icons scaled to 20dp keep a 2dp stroke readable (about 1.7dp) (owner, 2026-12-02; desktop density review b10) | Use the switch with a mouse at 200% font; look at the scaled icons on a 2560 x 1440 display | With the desktop app and Compact density |
| DR18 | `material3` component heights (button, text field, list row, menu item, switch, segmented control) can reach the Compact sizes in `DESIGN_SYSTEM.md` section 6.1, or need their own sizing in `core:designsystem` (owner, 2026-12-02; desktop density review) | Build the Compact components in previews at the proposed sizes | Before the Compact density code |

## Proven by a planned commit

| Item | Proof |
|---|---|
| iOS targets compile to libraries on this Windows host with Compose, Navigation 3, Koin, Room and Kermit. Proven in C03 for `core:common` with `kotlinx-coroutines-core` only (both targets, klibs written, no Gradle property needed); C04 adds `kotlinx-coroutines-test` for `core:testing`, C05 Compose for `:composeApp`, C08 `koin-core` and `koin-annotations` with the Koin Compiler Plugin for `core:common` (test compilations, which hold a Koin start, included), C09 `navigation3-runtime` 1.2.2 for `core:navigation` (test compilations included), C10 the serialization compiler plugin and `kotlinx-serialization-core` 1.13.0 for `feature:demo:api` and Compose with Koin for `feature:demo:impl` (test compilations included), C11 `navigation3-ui`, `lifecycle-viewmodel-navigation3`, `koin-compose-viewmodel` and a Koin start for `:composeApp` (test compilations included), C13 `room3-runtime` 3.0.3, `sqlite-bundled` 2.7.1 and `room3-testing` 3.0.3 with KSP run for each iOS target for `core:data` (test compilations included), C14 `kermit`, `kermit-io` 2.2.0 and `kotlinx-io-core` 0.9.3 for `core:logging` (test compilations included), C18 `material3` 1.12.0-alpha03 for `core:designsystem` (test compilations included), same result | each commit that adds the dependency |
| The migration harness validating a schema. C13 shows on the JVM that the common test with the per-platform helper (created by hand, connections closed by the caller) creates version 1 from the exported JSON and reopens it with its rows; reopening at the same version does not validate (a planted extra column passed), and the helper's file is never opened with a built `AppDatabase` (the `SettingsStore` tests open their own file through `appDatabaseBuilder`) | the first schema version bump (validation and opening the migrated file with the current database) |
| Reduced motion reaches Material components through the theme's motion scheme (C18 test). C19 proves it for the first components that move in space: the `AppSwitch` thumb and the `AppTextField` label are at their end a few frames after a toggle or a focus with reduced motion, and still moving with full motion (both read Material's fast spatial spec from the scheme, seen in the 1.12.0-alpha03 sources). `AppButton` and `AppScaffold` have no spatial animation of their own. A later component whose Material part animates with its own spec instead of the scheme would still move; each new component wrapper needs the same test | each later component |
| Every proposed contract signature in the plan and ADRs | the commit that adds it |
| The app never fails fast (owner, 2026-12-02): `StoreConfig(failFast = false)` from `:composeApp`, each Store failure logged as `StoreFailureEvent` (JVM tests of the app graph and of the reporter). That no Store failure crashes the app is run on no device; a crash elsewhere is recorded and the hook itself never ends the desktop process in any build (`DesktopCrashHook`, owner, 2026-12-02; JVM test); a crash inside the Compose window still closes the app through Compose's default `WindowExceptionHandlerFactory`, for good: the follow-up that would have changed it is withdrawn (owner, 2026-12-03; plan, section 0, item 14; ADR 0010). Not run in the real app | the first feature run on a device, by the owner |
| The proof slice's screens (C34): the list and detail entries own their ViewModels (the detail collects its effects; the list has none, its notices are State) but show nothing, because the screens wait for the results of design brief step 20 (UI-13); `DemoListRoute` is not the start route yet, so the proof slice is not reachable in the app. The ViewModels (`DemoListViewModel`, and `DemoDetailViewModel` with `parametersOf(id)`) are not resolved by a test: they are `internal` to their modules, and a test there would need a new DI-02 allowlist entry; the Koin compile-time graph check of `:composeApp` covers their definitions, not a resolution with the parameter | the commit that adds the screens after step 20 (entries run in a UI test) |
| Themed images through `AppTheme.images` follow the app theme | the first themed image (not in this plan) |
| The six gap fixes: shown in the demo (C26, C27) and decided by the owner at the gate, 2026-12-02 (candidate for all six). Gaps 1, 2, 3 and 5 are in `core:mvi` from C29, gap 4 in `core:common` from C30 and gap 6 in `core:ui` from C31 (JVM tests) | the first iOS test run on macOS |
| `CollectEffects` (C31): its 5 tests run only on the JVM (iOS compiles, does not run them). It never ran against a real lifecycle owner (an Android activity that stops, an iOS `ComposeUIViewController`, a minimised desktop window), and that `LocalLifecycleOwner` inside a `NavDisplay` entry is the entry's own lifecycle is unproven | the first iOS test run on macOS, and a device and window run with the first screen that emits an effect |
| `core:mvi`'s Store tests (C29) and `core:testing`'s `StoreHarness` tests (C32) run only on the JVM; that `runTest` fails a test on the harness's fail-fast rethrow is seen on the JVM only; they compile for iOS but are not run on this Windows host | the first iOS test run on macOS |
| The C26 gap demo's Store tests run only on the JVM; they compile for iOS but are not run on this Windows host | the first iOS test run on macOS |
| `GapLab`'s case ordering on `Dispatchers.Main.immediate`: C26 shows it on a queued and on an eager (unconfined) test dispatcher, not on the ViewModel's real scope | C27 (the demo screen, run once on desktop) |
| A real schema migration and its test | the first schema version bump (not in this plan) |
| ADR 0010: a snapshot-backed back stack can be read as a `Flow` outside a composition. If it needs one, `AppNavigator` mirrors the stack into an app-internal `StateFlow` | C34 remaining work, step 17: an `AppDemoNavigation` test with no Compose host |
| ADR 0010: the restored back stack gives the first `openItemId` | C34 remaining work, step 17: a case in `SavedBackStackTest` |
| ADR 0010, L11: a removed item leaves the list by itself. Shown only by `DemoListProcessorTest` with a fake source that emits a shorter list; the two sample sources are separate objects, so the running app cannot remove an item. `:feature:demo:impl`'s common tests run on the JVM only | The first real repository (the app shows it), or the first iOS test run on macOS (the common tests on iOS) |
| ADR 0010: the selected pill names the item the detail pane shows, after open, back and a restored stack, and is absent on one pane | C34 remaining work, step 20: a `:composeApp` host test |
| ADR 0010: an entry with `Nothing` as its Effect type passes the MVI checks | C34 remaining work, steps 15 and 16: `:architecture-tests:test` |
| ADR 0010: the debug-tools flag's two source directories compile under Koin `strictSafety`, and Konsist reads the new directory as common code | C34 remaining work, step 25: both flag values compile and `:architecture-tests:test` passes |
| ADR 0010: the guard stops every release packaging path while the flag is on. Android and desktop here; the iOS path needs a Mac | C34 remaining work, step 25 |
| ADR 0010: the debug banner's overlay draws above dialogs and sheets on every platform; a dialog is its own window on desktop | C34 remaining work, step 32, then the owner, by hand |

## No planned commit proves it

| Item | Who settles it |
|---|---|
| `AppTopBar` (C34 step 4) keeps clear of the status bar and side system bars through `WindowInsets.systemBars` (top and both sides), as Material's top bar does, and not of a display cutout; the JVM tests run with no insets, so this, and the bar under an edge-to-edge window on Android and iOS, is unseen. On two panes each pane's bar pads for both side insets, so the inner edges are padded too; the list-detail scene of C34 step 8 decides which pane consumes which side | C34 step 8 for the two-pane split; then the owner, by eye, once the proof list is the start route (C34 step 23) |
| The Arabic preview strings added to `core:designsystem` in C34 step 4 (`preview_title` "عناصر تجريبية", `preview_back` "رجوع") and step 5 (`preview_row_title` "عيّنة العنبر", `preview_row_title_second` "عيّنة البتولا", `preview_row_line` "سطر قصير من نص تجريبي") and step 6 (`preview_card_text`, the card's sample paragraph) are a draft | the owner's review of the Arabic |
| The list row's letter circle (C34 step 5) is a fixed 40dp; at 200% font its `titleMedium` letter (32sp on a 48sp line) is wider than at 100% and its line box is taller than the circle. The tests do not check that the glyph stays inside the circle | the owner, in the 200% preview of `AppListRow` |
| A write that fails after its caller left (C30): it is logged as `ApplicationScopeEvent.LostWriteFailure` and never crashes (owner, 2026-12-02); the user does not see it yet. Follow-up: a lost write failure shows a toast with Retry once the toast library lands; the reporter (`lostWriteReporter`) is the hook (plan, section 0, item 11) | the commit that adds the toast library, with the owner's toast details |
| detekt runs no type-resolution rule on iOS-only source sets (light analysis, ADR 0009); KT-01 and KT-05 are covered there by the architecture tests, the nine type-resolution compose-rules only by review | reviewer |
| detekt's `ForbiddenSuppress` matches a rule's exact name only. Since C13 the KT-02 architecture test requires the one suppression of an allowlisted file to be `@Suppress("<recorded id>")` directly on an `expect object` (seen to fail on `"all"` and on a second name); a future allowlist entry for another kind of declaration needs that test widened | reviewer (KT-02) |
| detekt on `core:data` (C13, read with detekt's debug output switched on for one run in `build-logic` and reverted): `detektMainJvm`, `detektMainAndroid` and `detektTestJvm` each report 3 compiler errors, "expect and corresponding actual are declared in the same module" and "has no corresponding expected declaration", for `appDatabaseBuilder` and `migrationTestHelper`, because common and platform code are analysed as one module. Room's generated constructor actuals are left out as generated code, so the constructor `expect` reports nothing. The compilers accept all of them; type-resolution rules on these declarations may be less accurate | reviewer |
| The `SettingsStore` tests write a new database file under the module's `build` directory on each JVM run (the common test cannot delete files); on iOS the relative path `build` is unproven | reviewer; iOS needs a Mac |
| `checkBuildFile` finds Room and KSP in a module build file by the text "room" (any case) and the word start "ksp", one line at a time, other than in `id("flaremap.room")`; in the root build file only on lines without `apply false`. A split string, a helper defined elsewhere or a catalog alias without either text passes | reviewer (DATA-03) |
| `checkModuleRules` finds Room use by the text `androidx.room` in the module's Kotlin files under `src`, comments included; Room reached only through another module's API is not found, and `:architecture-tests` must not spell that text | reviewer (DATA-03) |
| `checkRoomSchema` checks that the JSON of the current version exists, not its content. Room's `copyRoomSchemas` task runs before the tests and rewrites `core/data/schemas` from the generated export when the two differ (it is `NO-SOURCE` or does nothing otherwise), so the harness always reads the current database's export and a committed JSON that differs shows only as a change in the working copy. The version is read from the `@Database` annotation's text (a non-literal version fails the check) | reviewer (DATA-03) |
| A module could still filter a check task's sources through a task type or accessor that `checkBuildFile` does not list (it forbids `exclude(`, `exclude {`, `SourceTask`, `PatternFilterable` and `setSource`, but not, for example, `include(`, a `filter` on a file collection, or the `excludes` property, which `:androidApp` uses for its packaging) | reviewer (BUILD-04) |
| detekt does not see compiler-plugin output (serialization, Koin), so code that uses it is analysed with unresolved references | reviewer |
| `checkBuildFile` and `checkCatalog` match text and names: an unlisted artifact or spelling passes, and a module that disables `checkBuildFile` itself is caught only by review | reviewer (BUILD-04) |
| `checkBuildFile` reads one line at a time, so a forbidden pattern split across lines passes | reviewer (BUILD-01, BUILD-04, DI-01, KMP-03, KT-02, MOD-03) |
| Dependencies that never enter the catalog (the Compose icon accessor, versionless two-part coordinates) | reviewer (TEST-01, UI-04, SEC-02) |
| Extra or renamed targets in a module; `checkModuleRules` knows only `jvmRuntimeClasspath` and `runtimeClasspath` | reviewer (KMP-03, KMP-04) |
| What can relax `ktlintCheck` unseen: a forbidden pattern outside the build file (a `Suppress` annotation is found by the KT-02 rule) | reviewer (BUILD-04, KT-02) |
| `ktlintCheck` fails when ktlint matches none of its files, but not when it matches only some; ktlint does not report a skipped file | reviewer (BUILD-04) |
| What the architecture tests cannot see, because they read text and declarations and resolve no types: types that are inferred (KT-03, KT-06), types inside lambdas and local variables (KT-03), a `typealias` or base type in between (KMP-02, DATA-02, SEC-01), `object :` expressions (KMP-02), and `koin.get()` as a member call (DI-02) | reviewer |
| The text rules rest on the hand-written split of code from comments and strings (`CodeText`), which has five tests | reviewer |
| Of the scripts, the text rules read only `build.gradle.kts` and `settings.gradle.kts` of the root, `build-logic` and each module; any other `.kts` file is not read | reviewer (KT-02) |
| `.java` files: Konsist reads Kotlin only, so no architecture rule sees them | reviewer |
| The adaptive library canary (C23b, ADR 0004 "Revisit when"): `LibraryListDetailCanaryTest` fails only when the library's list-detail scene starts to move or hold the detail at 1000dp with `paneAnimation` metadata. It does not see a library that animates through a new API, at another width, or only on Android or iOS (it runs on the JVM; it compiles for iOS and is not in the Android host tests, TEST-01). When the adaptive version changes, read the library's release notes for the list-detail scene as well | reviewer, at each upgrade of `material3Adaptive` |
| DI-02 looks for a hand-kept list of names, read from the 4.2.2 sources of `koin-core` (JVM and iOS), `koin-compose-viewmodel` with the `koin-compose` and `koin-core-viewmodel` it brings, and `koin-android` (C11), so a name left out passes, and so does a name of a Koin artifact added later until its names are added. An allowlisted file may use any of them, the definition DSL included | reviewer (DI-02) |
| DI-01 in `checkModuleRules` finds the Koin annotation packages as text in the module's Kotlin files under `src`: a mention in a comment counts, a `typealias` of an annotation declared in another module does not | reviewer (DI-01) |
| BUILD-05 in `checkModuleRules` finds `@Serializable` and `kotlinx.serialization` as text in the module's Kotlin files under `src`: a mention in a comment counts; a `typealias` of the annotation from another module, or serialization reached only through another module's API, does not. Every module is read, `:architecture-tests` included, so a rule there (such as NAV-01 in C28) must not spell either text literally | reviewer (BUILD-05) |
| BUILD-05 in `checkBuildFile` reads one line at a time for the word "serialization" (any case) in a module build file: the word split across strings or lines (`"serial" + "ization"`), a `typealias` or helper defined elsewhere, and a catalog bundle or alias whose name avoids the word all pass. In the root build file only named spellings are found, and a line with `apply false` is skipped | reviewer (BUILD-05) |
| `checkBuildFile` finds a Koin compiler setting by the names `koinCompiler` and `KoinGradleExtension`; `compileSafety` is also locked by `flaremap.koin`, and `strictSafety` by `flaremap.composeApp` (C11) | reviewer (DI-01) |
| Without `strictSafety`, an up-to-date or cached JVM compilation of the `core:common` tests passed with a missing definition (seen in C08); the plugin detects a Koin start only in a target's own source set, not in a common one. It is not set outside `:composeApp`, so those tests keep the gap | reviewer (DI-01) |
| An `impl` file on the MOD-03 allowlist may make any of its declarations public; allowlists name files | reviewer |
| Gradle, not Konsist, decides when the architecture tests rerun: a Kotlin file in a directory named `build` inside `src`, at most three levels below the root, would not be a tracked input | reviewer |
| Koin Compiler Plugin 1.2.3 on Kotlin 2.4.21 on Android at run time beyond the start: C11 compiles and assembles the app with the plugin in several modules, `@KoinViewModel` included. On the owner's phone (Xiaomi, Android 16) the app started and showed the demo screen, so Koin started and resolved the start entry's `@KoinViewModel` with its Processor and `DemoNavigation`; nothing else was resolved there. The plugin warns on every compilation that 2.4.21 is newer than its newest verified version and uses its 2.4.20 adapter; the warning stays until a newer plugin | a device run after a commit that resolves more of the graph on Android |
| Navigation 3 UI 1.2.0 (1.2.2 on Android) with runtime 1.2.2 and Compose 1.12.2, the DI-owned back stack and entry-scoped ViewModels: proven on the JVM by tests (one drives the started app through the detail and back) and by the owner's desktop run. On Android the owner's phone showed the start entry, which has an entry-scoped ViewModel. Opening the detail, going back, and clearing an entry's ViewModel were not observed on Android | the owner, by hand on a device |
| On Android: `androidContext()` supplying the `Context`, `AndroidBuildInfo` resolving at run time (nothing in C11 resolves `BuildInfo`; its registration was read in the bytecode only), its debuggable flag and version name, and system back at the root leaving the app. That `FlaremapApplication` starts Koin follows from the owner's run, because the demo screen needs a started Koin. Since C15 the root resolves a `Context` user at every start (the logging switch needs the settings store, the database and `AndroidAppDirectories`), and since C16 every start resolves `BuildInfo` too, for the crash recorder that the crash hook takes (on the JVM a test reads the platform name through it; on Android only compiled and assembled); none of this was run | a device run after C15; system back by the owner, by hand |
| `DataModule` and `LoggingModule` with the real platform classes: C15 checks the graph at compile time on every target (a missing platform class fails it) and runs the real Room settings store and logging graph on the JVM, but only over test directories; the real desktop location was never opened by a test or a run | a run of the desktop app and a device run after C15; iOS needs a Mac |
| Android's `Context`-free `Room.databaseBuilder(name)` with an absolute path under `AppDirectories.data` (`filesDir/data`, created by `AndroidAppDirectories` when first read), at run time; on the JVM Room created a missing parent directory itself, on Android that is unknown | a device run after C15 |
| A start with logging off, or with an unreadable setting, writes no log line: proven on the JVM with the real logging graph and a fake settings store (C15); with the real store a failed read is a `SQLiteException` turned into `AppError.Storage` (C13 test), but no start was run with a database that fails to open, and nothing ran on Android or iOS | a device run; iOS needs a Mac |
| The directory locations assumed in C15 (ADR 0005): Android `filesDir`, desktop `%LOCALAPPDATA%\Flaremap` on Windows, `~/Library/Application Support/Flaremap` on macOS and `$XDG_DATA_HOME/flaremap` or `~/.local/share/flaremap` elsewhere (only the path function is tested, on Windows), iOS `Library/Application Support` | the owner (choice); runs on each platform |
| The logging switch runs in the root's composition, so a process that never composes `App()` (an Android process started without an activity) keeps the choice unknown: lines stay in the 200-entry buffer and a crash is recorded | the owner; C30 (application scope) |
| The crash hook on Android (C16): `AndroidCrashHook` sets the default uncaught-exception handler in `FlaremapApplication`'s start, records synchronously and hands the crash on to the platform's handler, which should still show the crash and end the process; the next start's record with the real `AndroidBuildInfo` and frames. The same code is proven on the JVM (`DesktopCrashHookTest`); on Android it is compiled and assembled only. Not covered by design (ADR 0008): native crashes, ANRs, system kills, and a crash before `Application.onCreate` (content providers) or while Koin starts | a device run (an uncaught exception thrown on purpose) |
| Desktop crashes in the window (C16, corrected 2026-12-02): an exception in composition or in a window event is caught first by Compose's default `WindowExceptionHandlerFactory`, in every build: it shows an error dialog with the raw message (unmasked, SEC-01), closes the window, and the app exits through `exitApplication`; whether it also reaches `DesktopCrashHook` and is recorded is unverified. An exception on the AWT event thread outside a window's handling reaches the default handler, is recorded, and the thread keeps running. The window-root handler follow-up is withdrawn (owner, 2026-12-03; plan, section 0, item 14; ADR 0010). Asked "Today, without it, a crash inside the desktop window shows Compose's own error dialog with the raw error text (it may contain private details), then closes the app. Phones just close. Which?", the owner answered "Keep Compose's dialog"; SEC-01 names the dialog as its one exception. Not run | the owner, by hand |
| Desktop console output of a crash (C16): with the crash hook set and no handler before it (a plain JVM), the JVM no longer prints "Exception in thread" with the trace to the console, and the app cannot print it itself without writing unmasked messages (SEC-01). Owner decision (ADR 0008, C16): recommended to keep it so | the owner |
| `startAppKoin` installing the crash hook (C16): no test calls it, because it starts the graph over the user's real directories; the tests install the hook on the test application through the same `installCrashHook` | reviewer |
| The theme setting on a device (C22): the stored mode applied at start, the brief flash at cold start only when it differs from the system (accepted by the owner; revisit if noticeable), and an Android activity recreated (rotation, resize) starting in the last mode without a flash (proven on the JVM by composing the root again). Nothing on the demo screens reads the theme (`BasicText`, no background), so Light and Dark look the same until C27's design-system components; `isSystemInDarkTheme()` on each platform is not run | the owner, after C27 |
| `App()` wrapping the root in `FlaremapTheme` (C22): no test can see the theme from outside the root until a screen reads it | reviewer; C27 |
| `core:ui` (C21) on Android and iOS: the screen-state layout and the debounced text field run only in JVM tests; on a device the keyboard's Done action, text kept across an Android activity recreated (rotation) within the debounce, and the loading delay | a device run with the first screen that uses them; iOS needs a Mac |
| The screen states' icons and empty-state shape (C21): since the icon commit the error state shows `ic_warning` and the offline state `ic_offline` above the message (JVM test: the icon for each error, laid out above the message); the retry button is still text only, because `AppButton` takes no icon yet, so `ic_retry` is unused; the empty state is text only until its art is approved. The arrangement (icon above the message, `x4` apart, 24dp, `onSurfaceVariant`) is provisional until the foundation design (step 2) is approved. Right to left needs nothing more for these: none of the three icons mirrors | the commit that gives `AppButton` an icon; the foundation design (step 2); the empty-state art |
| The Arabic default strings of `core:ui` (C21) are unreviewed | the owner |
| The Arabic strings of the gap demo (C27), including its plurals, are unreviewed | the owner |
| Superseded (owner, 2026-12-02: "Lets remove the gap demo now and go with 1 [the proof list becomes the start route]. But add to the project backlog a dev settings screen is required"; the backlog item is plan section 0, item 16): the gap demo is deleted in the step that lands the proof list screen, which becomes the start route; until that step `DemoRoute` (the gap demo) is still the start route in every build, release included. Earlier: release builds were to neither include nor reach the gap demo as a debug-only developer screen | the step that lands the proof list screen |
| The gap demo screen as drawn on desktop and Android: layout, both themes, 200% font and right to left are seen only in previews and JVM UI tests | the owner (run desktop once, plan C27) |
| The icon set on Android (icon commit): the 42 drawables load, paint and keep `ic_coach_filled`'s knocked-out lines on the JVM, and `ic_back` mirrors right to left while `ic_sleep` stays put, but no icon has been seen on a device: Android's own vector renderer, the 0.01-long dots of `ic_info` and `ic_warning`, the `_filled` variants, and the tint and mirroring by eye. The drawables were written by the designer's script from the SVG path strings, not by Vector Asset Studio (`docs/designs/icons/HANDOFF.md`); a script compared every path, fill, fill rule, stroke width, cap and join with its SVG and found no difference | the owner, by eye on a device |
| Navigation transitions on a device (C23): the push and the cross-fade are proven on the JVM only, with test entries; how the expressive spring looks at full width, the predictive back gesture on Android (it uses the pop transition, driven by the gesture) and swipe-back on iOS are not seen. In the list-detail scene (wide windows, the desktop's usual size) the detail pane's motion (ADR 0004, the project's own scene) is proven on the JVM only, at 1000dp with test entries: slide and fade in from the end and back out, mirrored right to left, cross-fade with reduced motion, the list in place. Not seen or not driven: how it looks; the system back event and the predictive back gesture with a detail open (read in the source: back now closes the detail, and a gesture starts the timed exit when it begins and brings the detail back if cancelled); a window resized across 840dp with a detail open; a hinge. Focus (owner, 2026-11-30): keyboard focus moving into a detail that opens is proven on the JVM; that a screen reader's focus follows it (TalkBack, VoiceOver, a desktop reader) is not, and no common test can drive it; where focus goes after the last detail closes is untested with a focusable list (with none, nothing is focused). Resizing: in a JVM test a window changed from 1000dp to 1300dp showed the panes at the new size, back at the old size for one frame, then at the new size, with full and reduced motion alike; not chased, and not seen on a real window | the owner, by eye: desktop (`:desktopApp:run`) and Android; iOS needs a Mac |
| Reduced motion on Android (C23): `ANIMATOR_DURATION_SCALE` of 0 and its `ContentObserver` only compile; that "Remove animations" sets the scale to 0 on the owner's phone, and that a change while the app runs reaches it, are unproven | the owner, on a device |
| Reduced motion on Windows (C23): the real `SystemParametersInfoW(SPI_GETCLIENTAREAANIMATION)` read runs in `jvmTest` on this machine without a failure, but the value it gives was not checked against the setting. That the Windows 11 "Animation effects" switch maps to `SPI_GETCLIENTAREAANIMATION` is not confirmed by Microsoft's documentation. The re-read when a window becomes active and every 3 seconds is tested with a fake reader only | the owner, by hand: switch "Animation effects" with the app open (`:desktopApp:run`) |
| Reduced motion on Linux (C23): never run. The `kdeglobals` parser is tested on text; the file read, the directory watch and the libgio calls are not. GNOME's `org.gnome.desktop.a11y.interface reduced-motion` is assumed to be a boolean or a text that is `reduce` when reduced; with another type it gives no preference and `enable-animations` is then consulted. GSettings is read off the main thread without a main loop | the owner, on a GNOME and a KDE desktop |
| The Linux reduced-motion reads' exception list (KT-08, 2026-12-03): taken from the JDK documentation of the FFM, file and watch calls; never run on Linux, so no failure there has been seen to land in the branch the list expects | the owner, on a GNOME and a KDE desktop |
| The last-resort boundaries (KT-08, owner, 2026-12-03): `orNoPreference` and `orUnwatched` are proven on the JVM with thrown exceptions in tests; no real undocumented failure has reached them, the Store's boundary shows no generic unknown-failure message yet (UI-16, with the toast library), and no screen shows one | the commit that adds the proof screens and the toast library |
| The packaged desktop app on the JetBrains Runtime 25 (C23): `createDistributable` and `createReleaseDistributable` both build, on JBR 25.0.5.1 b635.102, with `--enable-native-access=ALL-UNNAMED` in the launcher's `.cfg` (ADR 0002); neither image nor `:desktopApp:run` was started, no installer (`.msi`, `.dmg`, `.deb`) was built, and the JBR on macOS and Linux was not provisioned | the owner, by hand |
| Hot reload on the JetBrains Runtime 25 (C23): `hotRun` and `hotDev` resolve to JBR 25.0.5.1 b635.102 with native access (printed at configuration time, nothing started; ADR 0002); that `./gradlew :desktopApp:hotRun --auto` starts and reloads a change on it is unproven | the owner, by hand |
| Cold start with reduced motion (C23): the first frames have full motion until the stored setting and the device value arrive; nothing moves before the first navigation, so it is expected to be invisible | the owner, on a device |
| Back stack restore on Android (C24): proven on the JVM only, by composing the root again with a new `AppNavigator` and nothing but the values a `SaveableStateRegistry` saved; the stack comes back before the host reads it, and so does each entry's own saved state. On a device: the activity's `Bundle` written and read across process death and an activity recreated (rotation), the restored detail shown with its state, and the `Bundle`'s size with a deep stack. A saved stack that cannot be read is logged as a typed warning and the app starts at the start route (owner, 2026-11-30; proven on the JVM with three unreadable values); which real values Android could hand back unreadable is unknown (an app update between save and restore does not keep saved state). A saved value of another type than `SavedState` under the root's key would fail with a `ClassCastException` before the fallback; only this code saves under that key. iOS and desktop start cold by design (plan, D3): nothing is restored after a restart | the owner, by hand on a device: open the detail, then rotate, and send the app to the background with "Don't keep activities" on or after the system ends it |
| The C28 Konsist rules have limits (ADR 0009): UI-03 does not see a literal in another parameter than `text` or `contentDescription`, or built in a variable; UI-05 reads `Left` and `Right` after layout types only; UI-06 reads a `when` that names `phase` or `ScreenPhase` in its subject or a branch line; UI-15 reads `height`, `requiredHeight` and `heightIn(max =` only, not in a `Spacer`, so an image, divider or indicator needs its height through a design-system component or `size()`; MVI-01 does not see a ViewModel through a base class or one whose `StateFlow` type is inferred; MVI-05 and MVI-06 find a Reducer class or object, not a `Reducer { ... }` lambda; MVI-14 exempts a composable by the name suffix `Entry`; NAV-02 does not read an anonymous `object : <Feature>Navigation`. detekt's `ViewModelInjection` does not know `koinViewModel`: its `viewModelFactories` option is not set, and setting it would flag the entry wrapper, so it needs an exclude for entry files, which would need an owner decision. The C33 rules (MVI-07, MVI-09, MVI-12) read named Processor classes and objects, `var`s and `*State` constructor types, policy functions with a declared `IntentPolicy` type and `StoreLogic` calls in features only, resolving a policy reference by its simple name in the module; a Processor lambda, a State copy under another type, a key's correctness and "never throws" are not read | reviewer (UI-03, UI-05, UI-06, UI-15, MVI-01, MVI-05, MVI-06, MVI-07, MVI-09, MVI-12, MVI-14, NAV-02) |
| Every route in the round trip (C24): `SavedBackStackTest` fails when the serializers module registers a route its list of every route lacks, or registers anything other than a `NavKey` subclass; a route that is `@Serializable` and a `NavKey` but registered by no feature and listed nowhere is caught only when it is first saved (an exception on Android when the activity saves its state) | reviewer (NAV-01); the Konsist rule of C28 checks each `NavKey` for the annotation, an `api` package and small values, not that a route is registered |
| Escape as back on desktop: C11's desktop run only looked at the start screen and sent no input; opening the detail and going back is proven by a JVM test that clicks | the owner, by hand (`:desktopApp:run`) |
| Desktop `BuildInfo`: a packaged app's launcher sets `jpackage.app-version`, so a packaged build reports its version (ADR 0003). B03's `createDistributable` proves the launcher sets it (`-Djpackage.app-version=1.0.0` in the app image's `.cfg`); that the packaged app reads it at run time is unproven. Debug is read from `flaremap.debug` (before C29): the JVM test proves `DesktopBuildInfo` reads it, and a Gradle init script printed it as `true` on `run`, `hotRun`, `hotDev` and `hotMcpServer` and absent on `runRelease`; that `:desktopApp:run` reports a debug build and a packaged app a release build at run time is unproven | the owner, by hand, running the app image |
| Flaremap launcher icon on Android (B01, light variant: teal lens and star on paper): the round and squircle masks, that the pale plate stays distinct on light and dark home screens, the themed (monochrome) icon on Android 13 and newer, and that the generated robot icon is gone; `assembleDebug` only proves the XML compiles | the owner, by eye on a device |
| Cloud backup off and device-to-device transfer on, Android (C25: `allowBackup="true"`, `data_extraction_rules.xml`, `backup_rules.xml`; owner decision 2026-11-28). On a device: no cloud backup carries the app's data (`bmgr` or the transfer tool shows none), and a device-to-device transfer carries it, the Room database included, on Android 12 and newer and on Android 11. Rules checked against the docs only; the Android 11 `requireFlags` includes mean a transfer on a device that does not set the flag carries nothing, and no device has shown which devices set it. The What is stored line "Stored only on this phone. It is not part of any cloud backup." is true only once this passes (owner, 2026-11-30; design review 16-b7) | the owner, by a device-to-device transfer and a forced cloud backup on a device |
| Flaremap desktop icons on Windows (B03, light variant): the window icon in the title bar and task bar, and the Skia call that decodes `flaremap-512.png` from the classpath (compiled, never run); the icon of the `.exe` in the app image as Explorer shows it. `createDistributable` built the app image with the project's JDK and the `.exe` holds all seven images of the Pillow-written `.ico` (16 to 256, read from the file); no installer (`packageMsi`) was built | the owner, by eye (`:desktopApp:run` and the app image) |
| Flaremap desktop icons on Linux (B03, light variant): the PNG as the `.deb` package icon and the window icon on a Linux desktop | the first Linux package build |
| Names, and other words a user typed, are kept in exception messages: the owner asked for emails, numbers and names to be masked, but no pattern finds a name, so only emails and numbers are; the owner accepted the gap (Q2, 2026-11-28; ADR 0008). Also: a message is cut to 2000 characters before masking. Also missed: numbers written as words, digits outside the Basic Multilingual Plane (surrogate pairs, such as mathematical bold digits), an `@` with a space beside it, values that are neither (a food, a symptom). A message that may carry such text is a review finding, as is any new logging path that writes a message without the masker | reviewer (SEC-01) |
| When Kermit's rolling writer fails to write or roll a file, Kermit itself prints the IO exception (its message) and the file path with `println` and `printStackTrace` (read in the 2.2.0 bytecode); `core:logging` cannot stop it, and the SEC-01 architecture rule does not see library code | reviewer (SEC-01) |
| `LogGate` under concurrent callers: its state is swapped with `MutableStateFlow`'s documented atomic updates, but no test runs callers on several threads; a line logged while the buffer is written may come before older buffered lines (ADR 0008) | reviewer |
| Rolling to a second log file (`app-1.log`) at 256 KiB, and `LogArchive.read()` across rolled files written by Kermit itself; C14 reads files it wrote by hand for the order | reviewer |
| Clearing the log truncates each file; C14 shows on the JVM on Windows that the next line of a live writer starts the file again with no gap. Android and iOS (append-mode semantics) are unproven | a device run after C15; iOS needs a Mac |
| The issue address is at most 6000 characters; whether each platform's way of opening an address (the Settings screen) accepts that length is unknown | the commit that opens the address |
| With real JVM frames (64 per exception), the 6000-character issue address ends inside the first exception's frames, so the causes never reach the issue (C16 test); the full report is only in the preview text | the owner, with the Settings screen |
| A logs directory that cannot be created (a file in its place): on the JVM the sink drops every line and the crash recorder returns a storage failure, without throwing (C14 test). Other failures of the directory (permissions, a full disk) and the same case on Android and iOS are not exercised | reviewer; iOS needs a Mac |
| The `:composeApp` tests (C15) leave a test directory per started app under `composeApp/build` on each JVM run, with an open database and, where logging was on, an open log file; a clean removes them | reviewer |
| The `core:logging` tests leave files under `core/logging/build` on Windows: Kermit's writer thread keeps its file open, so the test cannot delete it; a clean removes them | reviewer |
| Colour pairs that no document names are not in the C18 contrast test, and two of them fail: `secondary` as text on `surfaceContainerHighest` (light, 4.3:1) and `outline` on `surfaceVariant` (dark, 2.9:1). A screen that uses one of them needs its contrast checked and the pair added to the test | reviewer (A11Y-02) |
| detekt's `ignoreAnnotated: Preview` on `UnusedPrivateFunction` matches the annotation's simple name only, so an unused private function annotated with any other annotation called `Preview` passes (C19) | reviewer (UI-07) |
| The window size on Android and iOS: C20 proves on the JVM, in test windows (`LocalWindowInfo` replaced), that `currentAppWindowSize()` gives Compact at 400dp, Medium at 700dp, Expanded at 1000dp and Large at 1300dp, that the list-detail scene shows the list beside its detail at 1000dp and the detail alone at 400dp and 700dp, and that entries read the size the host read. Not exercised: the platform reader of `currentWindowAdaptiveInfoV2` on Android, the window metrics on iOS, a window resized while shown, and the dialog strategy (no entry is a dialog yet). The scene's pane bounds at 1300dp are pinned on the JVM since C23b | a device run (Android); iOS needs a Mac; the owner, by resizing the desktop window |
| detekt's `CompositionLocalAllowlist` matches names only: the seven theme locals of `core:designsystem` are allowed by name in `build-logic/detekt.yml`, so a composition local with one of those names elsewhere passes | reviewer |
| `PreviewParameterProvider` previews render from common code, and a preview with the annotation's Arabic locale shows Arabic strings: C19 compiles the providers, `AppPreview` and two previews in `core:designsystem` (one per variant, and `ComponentsArabicPreview` with the annotation's `ar` locale) on every target and tests the variants on the JVM; no preview was rendered (no IDE run), and the Arabic strings in `values-ar` were never seen in one | the owner, in the IDE preview |
| ADR 0010 and the owner's answer of 2026-12-03 on abandoned saves: that a Room write cancelled when the user leaves is never applied, so "the save will fail" is true. The owner takes it as known; nothing has shown it, and real Room could not be paused deterministically in C30 | a `core:data` test or a run by hand, before the leave dialog (plan, section 0, item 12) is worded |

## Needs a Mac; no planned commit proves it

- Reduced motion on iOS (C23): `UIAccessibilityIsReduceMotionEnabled()` and its change notification only compile;
  Reduce Motion read at start and followed while the app runs.
- The macOS reduced-motion reads' exception list (KT-08, 2026-12-03): taken from the JDK documentation of the FFM
  calls; never run on a Mac, so no failure there has been seen to land in the branch the list expects.
- Reduced motion on macOS desktop (C23): never run. `objc_getClass`, `sel_registerName` and `objc_msgSend` with the
  types of `sharedWorkspace` (an object) and `accessibilityDisplayShouldReduceMotion` (a one-byte `BOOL`), called
  off the main thread, on Apple silicon and Intel; Reduce Motion switched with the app open.
- The back stack round trip and restore tests (`SavedBackStackTest`, C24) on iOS: they are common and compile for
  the iOS simulator, but run only on a Mac. iOS's `SavedState` is its own map-backed class, not a `Bundle`.
- The architecture tests on another system than Windows (their paths are system-neutral by design only).
- Linking the `ComposeApp` framework and running the iOS app.
- `ContentView.swift` calling `MainViewControllerKt.mainViewController()` (renamed in C06).
- `iOSApp.swift` starting Koin once in its `init` through `StartFlaremapKt.startFlaremap()` (C11),
  the Swift name of the function being as written.
- The iOS debug signal (C11): the `FLAREMAP_DEBUG_BUILD` setting (YES in the project's Debug
  configuration, NO in Release, in `project.pbxproj`), its substitution into the `FlaremapDebugBuild`
  key of `Info.plist` with `GENERATE_INFOPLIST_FILE = YES`, and `IosBuildInfo` reading it and the
  version at run time.
- The Gradle path in the Xcode build phase, now `:composeApp:embedAndSignAppleFrameworkForXcode`.
- The iOS app after the rename to Flaremap: Xcode builds `Flaremap.app` (`PRODUCT_NAME`), signs it
  with the bundle id `com.raddware.flaremap.Flaremap$(TEAM_ID)`, and shows the name Flaremap.
- Compose UI tests on the iOS simulator (they compile for iosArm64 on Windows).
- iOS simulator tests, including the migration test and how it finds the schema directory (the iOS
  actual in `core:data` assumes `schemas` relative to the working directory, as on the JVM).
- Kermit (`kermit`, `kermit-io` 2.2.0) and `kotlinx-io-core` 0.9.3 at iOS link and run time (C14 compiles
  `core:logging` and its tests for both iOS targets; nothing is linked), the rolling writer and the crash
  marker under the iOS logs directory.
- The masker on Kotlin/Native: the standard library's character categories for digits of other scripts,
  letter numbers and other numbers, and the email regex (the common tests pass on the JVM only).
- The bundled SQLite natives at iOS link and run time (C13 compiles `core:data` and its tests for both
  iOS targets; nothing is linked).
- Koin at Kotlin/Native link time (the plugin's tracker has open reports about linking).
- The iOS unhandled-exception hook (C16): `IosCrashHook` sets it at start (it compiles for both
  targets and the shared iOS metadata with the approved `ExperimentalNativeApi` only, and an iOS test
  that resolves it by scanning compiles), records synchronously, then calls the hook set before or
  ends the app with `terminateWithUnhandledException`; an uncaught Kotlin exception on iOS leaving the
  masked record and the app ending as before. Log and database locations, Arabic text in the
  bundled Arabic fonts (Alexandria, IBM Plex Sans Arabic) on iOS.
- `IosAppDirectories` at run time (C15): `NSSearchPathForDirectoriesInDomains` giving Application
  Support, the two `posix.mkdir` calls creating it and `data`, and that its contents are backed up
  and restored (iCloud backup, a computer backup and a move to a new iPhone), as the owner chose on
  2026-11-29 (ADR 0005).
- `IosThrowableFrames` (C15): what `Throwable.getStackTrace()` gives in a release build (symbol
  names, line numbers); the iOS test that resolves it by scanning only compiles here.
- The `:composeApp` common tests on iOS: their test directories are the relative path `build/`, as in
  `core:data` and `core:logging`, and the test application's `AppDirectories` replacing
  `IosAppDirectories` at run time (proven on the JVM only).
- Scanned platform classes in the iOS source set at run time (C11 compiles a test that resolves
  `IosBuildInfo`; it cannot run here).
- The iOS reduced-motion and debug-build signals.
- Swipe-back driving the Navigator; right-to-left swipe-back.
- State saving on iOS.
- The Flaremap iOS app icon set (B02, light default): that Xcode accepts `AppIcon.appiconset`, the
  dark and tinted appearances on a device, and whether the newest iOS icon format is wanted (the pack README mentions it).
- The Flaremap desktop icons on macOS (B03, light variant): the `.icns` (eight PNG images, 32 to
  1024, read from the file) in a packaged app, and the Dock icon, which comes only from it.
- The icon set on iOS (icon commit): the drawables load and paint, `ic_coach_filled`'s even-odd fill,
  the dots of `ic_info` and `ic_warning`, and mirroring right to left; `core:designsystem`'s tests only
  compile for iOS here.
- ADR 0010 (2026-12-03): everything it decides, on iOS: the open-item flow, the debug-tools flag in the framework
  build, the release guard for the Release framework, and the banner.

## From research, not re-checked by the author

These came from research reports with quoted sources; the pages were not opened again while
writing the plan.

- Koin Compiler Plugin issue numbers 133, 142, 146, 149 and 152, and their current state.
- detekt release-note wording about Kotlin 2.4.10 and AGP 9.3.1; compose-rules 0.6.8 compatibility row.
- Kermit `RollingFileLogWriter` behaviour (no flush, drops on IO failure). Read in the 2.2.0 bytecode in
  C14: it flushes after each batch from its queue, never closes the current file, and prints the
  exception on a write or roll failure; dropping on failure was not re-checked.
- `sqlite-bundled` native list (no Intel macOS).
- Compose Multiplatform: theme qualifiers follow the system theme; `LocalSystemTheme` deprecation.
  (No longer load-bearing: themed images come from the theme, not from qualifiers.)
- Navigation 3 scene strategies being plural in `NavDisplay`; the bottom-sheet scene being a recipe only.

Checked directly by the author on 2026-11-25: every version in the catalog table (Maven metadata);
targets and required Compose versions of the Navigation 3, adaptive, lifecycle, material3, Room,
SQLite, Kermit and Koin artifacts (Gradle module metadata); AGP 9.5 needing Gradle 9.6.0 and AGP 9.3
needing 9.5.0 (AGP release notes); Kotlin 2.4.21's documented Gradle and AGP ranges.

## Not found

- A public way to force the resource locale in a common preview, other than the annotation's
  locale parameter (tried in C19).
- A multiplatform reduced-motion signal. `:composeApp` reads it per platform; desktop has no source and
  reports full motion.
- Process-death restoration on iOS or desktop in Compose Multiplatform.
