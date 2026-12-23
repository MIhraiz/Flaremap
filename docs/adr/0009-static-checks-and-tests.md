# 0009: Static checks and test strategy

- Status: Accepted for the tools (Konsist 0.18.1; detekt `dev.detekt` 2.0.0-alpha.6 with compose-rules
  0.6.8, trialled first, fallback ktlint 1.8.0 with compose-rules; ktlint-cli 2.0.0-ALPHA-5 through a
  `build-logic` `JavaExec` task, formatting only; module rules in `build-logic`; fakes, no mocks).
  Accepted for where tests run (owner, plan D12). Proposed for the wiring.
- Date: 2026-11-25
- Rules: BUILD-01 to BUILD-05, MOD-01, MOD-02, TEST-01, TEST-02, KT-02, KT-08, PROC-05.

## Context

Checked on 2026-11-25:

- Konsist 0.18.1 embeds the Kotlin 2.4.21 compiler and is a JVM library.
- detekt 2.0.0-alpha.6 is built against Kotlin 2.4.10 and AGP 9.3.1 and declares configuration-cache
  support. Type resolution is documented for JVM and Android tasks only; nothing was found about
  the Android multiplatform library plugin. compose-rules 0.6.8 lists detekt 2.0.0-alpha.6.
- ktlint-cli 2.0.0-ALPHA-5: coordinates `io.github.ktlint.core:ktlint-cli`, main class
  `io.github.ktlint.core.Main`, JVM 17, embeds a Kotlin 2.5 release candidate. It runs in its own
  process and never touches the app classpath.
- Common Compose UI tests cannot run as Android host tests (Compose Multiplatform test page).
- The Android migration test helper needs a device (ADR 0006).

## Decision

Static checks, all registered by `flaremap.checks` except `checkRoomSchema`, which `flaremap.room` registers
(C13), and never configured in a module build file:

| Check | Task | Notes |
|---|---|---|
| Formatting | `ktlintCheck`, `ktlintFormat` | `JavaExec` on a resolvable configuration; inputs are the module's Kotlin files |
| Module rules (MOD-01, MOD-02, DI-01, BUILD-03, BUILD-05, KMP-04) | `checkModuleRules` | Compares declared project dependencies and applied plugins with the module's path, checks that the JVM target of a Compose module has the swing dispatcher, and reads the module's Kotlin files under `src` for Koin annotations, which need `flaremap.koin` (DI-01), and for `@Serializable` or `kotlinx.serialization`, which need `flaremap.serialization` (BUILD-05; owner, 2026-11-26); the Koin and serialization compiler plugins applied without their convention plugin fail as well; inputs are plain strings and files, so it is configuration-cache safe |
| Build files (BUILD-01, BUILD-04, BUILD-05, DI-01, KMP-03, KT-02, MOD-03) | `checkBuildFile` | Text check for version literals, `allprojects`, `subprojects`, `afterEvaluate`, `dependsOn(`, `freeCompilerArgs`, Koin compiler settings, in a module build file any mention of "serialization" (any case, comments included) other than `id("flaremap.serialization")`, and in the root build file the serialization plugin or library except on an `apply false` line (the message names the module), and any configuration or disabling of a check |
| Catalog (TEST-01, UI-04, SEC-02) | `checkCatalog` | Fails on a mocking, icon, network or reporting artifact in the version catalog; the list of allowed network and reporting modules starts empty |
| Room schema (DATA-03) | `checkRoomSchema` | Registered by `flaremap.room`, run by `check`: the schema directory exists, the current version's JSON of each `@Database` is present, and no database turns the export off. `checkBuildFile` and `checkModuleRules` keep Room and KSP inside `flaremap.room` (C13) |
| Drawables (UI-04) | `checkDrawables` | Every module, before compilation (C19): each file under `src/<source set>/composeResources/drawable*` is vector XML (`<vector>` root) in a directory named exactly `drawable`, named `ic_<name>` or as a themed pair `<name>_light` and `<name>_dark` with both present (an `ic_` name is never a pair, so `ic_x_light` needs no twin), parsed as XML with namespaces, with no attribute value starting with `@` or `?` (single or double quotes, on any line) and no `android:autoMirrored` or `android:tint`. Seen to fail on each, planted |
| detekt | per its plugin | Added only if the trial passes on a KMP module with composables, on all source sets it supports |

- ktlint is configured only in the root `.editorconfig`; `checkBuildFile` fails on one below it. Owner
  decisions, 2026-11-25: `intellij_idea` code style, `max_line_length = 120`, and function names may
  be PascalCase only when annotated with `@Composable`. No rule is disabled, so the iOS entry function
  is `mainViewController`.
- `ktlint_standard_no-unused-imports = enabled` (2026-12-05): ktlint 2.0 ships `no-unused-imports` opt-in, so it
  never ran before this line. Enabling a rule is not configuring a check away. On enabling it, every module's
  `ktlintCheck` and the root's (its scripts and build-logic) passed with nothing to remove. Planted an unused import in
  `:composeApp` and in build-logic: both `ktlintCheck` tasks failed, then reverted. detekt's `UnusedImport` is off in
  its 2.0.0-alpha.6 defaults and `build-logic/detekt.yml` leaves it so; ktlint is the check. The pre-commit hook
  does not run ktlint, so Gradle catches an unused import, not the hook.
- Konsist tests live in `:architecture-tests`, a JVM module. It is the named TEST-01 exception.
  Rules are grouped in one test class per standards section and each test name starts with the rule ID.
- First rules, written before the MVI gate: MOD-03, KT-01, KT-02, KT-03, KT-05, KT-06, KT-07, KMP-01,
  KMP-02, DI-02, DATA-01 to DATA-04, SEC-01 (including "every `LogEvent` is an enum"), TEST-01; then,
  once screens exist, UI-01, UI-02, UI-03, UI-05, UI-06, UI-07 (a private preview per `*Screen` file
  whose `@PreviewParameter` names a concrete class: a feature-owned subclass of
  `ThemedPreviewParameterProvider`, or for a stateless component the design system's
  `PreviewConfigProvider`; never the abstract base; and whose body calls `AppPreview`), MVI-01, MVI-04, MVI-05, MVI-06,
  MVI-14, NAV-01 to NAV-03. After the gate: MVI-07, MVI-09 and MVI-12 (C33, below).
- TEST-01 check: a test file is in `commonTest`, or in `commonDebugToolsTest` (the debug tools' own common tests,
  which join `commonTest` while the debug-tools flag is on; owner, 2026-12-04, ADR 0010), or in a platform test source set
  (`androidHostTest`, `androidDeviceTest`, `ios*Test`, `jvmTest`), or is a named exception. A test
  in a platform source set tests that platform's own code; review checks that. `jvmTest` also holds
  the JVM actual of the migration test helper (ADR 0006). `:architecture-tests` is a named exception.
- KT-02 check: `@OptIn` is accepted only in `core:designsystem` sources and in test source sets.
- KMP-02 check: besides the `expect` allowlist, a class in a platform source set that implements a
  common interface is annotated for Koin scanning and lives in `:composeApp`.
- Allowlists are Kotlin constants in `:architecture-tests`, each entry with the ADR that justifies it.

Tests:

- Owner decision (plan, D12): common tests live in `commonTest` and run as `jvmTest`, and on the iOS
  simulator on a Mac, never as Android tests. Tests of one platform's own code (Android, iOS, desktop) live in their
  own test source sets.
- Android host tests are on, because AGP warns when `commonTest` exists without them.
  `flaremap.kmp.library` puts them in their own source-set tree (`hostTest`), so `androidHostTest` does
  not include `commonTest` but still sees the module's main code, internal included. The name must
  not be null: AGP 9.3.3 reads null as `test`, against its own KDoc. Compose UI tests and
  bundled-SQLite tests are common tests, so they never run there.
- Coroutine tests use `runTest` and `TestAppDispatchers` from `core:testing`, one shared scheduler.
- Compose tests use `runComposeUiTest`; its experimental opt-in is set for test compilations in
  `flaremap.kmp.compose`, which also adds the desktop runtime (`compose.desktop.currentOs`) to the JVM
  test classpath. One test proves this before any component is written.
- No Turbine: flows are collected in `backgroundScope` into a list.
- Verification is the narrowest task: `:<module>:jvmTest`, `:<module>:ktlintCheck`,
  `:architecture-tests:test`, never a root `build`.

## detekt trial (C12, 2026-11-26)

Result: the trial passes on Kotlin 2.4.21, AGP 9.3.3 and Gradle 9.5.1, and detekt is kept (owner, 2026-11-26).

- `flaremap.checks` applies detekt's own Gradle plugin `dev.detekt` 2.0.0-alpha.6 and adds
  `io.nlopez.compose.rules:detekt` 0.6.8 to `detektPlugins`. `detektAll` in each module runs every JVM and
  Android compilation with type resolution (`detektMainJvm`, `detektTestJvm`, `detektMainAndroid`, ...;
  these include `commonMain` and `commonTest`) and, without type resolution, each source set that no such
  compilation reaches (the iOS ones). `check` depends on it; compilation does not.
- Seen on planted files: compose-rules load and fire (`MutableParams`, `ModifierWithoutDefault`);
  `UnsafeCallOnNullableType` fires in `commonMain`; in `iosMain` a `!!` is not reported (no type
  resolution) while `EmptyCatchBlock` is.
- Limits: compiler plugins do not run in detekt's analysis (`serializer()` of a `@Serializable` route is
  unresolved; the task still passes, with a "compiler errors" warning); common and JVM code are analysed as
  one module, so the generated Compose resource `expect`/`actual` pairs did not match. Generated code under
  the build directory is therefore left out of the analysis (it stays on the classpath). Project `expect`
  declarations will probably meet the same error.
- Bypass guards: the extension's config is only `build-logic/detekt.yml` (a root `config/detekt/detekt.yml` is
  not read), the baseline convention is removed and `ignoreFailures` is locked; `checkBuildFile` fails on any
  mention of detekt in a module build file, in the root build file other than on an `apply false` line, on a
  `detekt-baseline*.xml` in the module directory (KT-02), on the Gradle properties `detekt.android.disabled`,
  `detekt.multiplatform.disabled` and `detekt-dry-run`, whether set with `-P` or in `gradle.properties`, and on
  `SourceTask`, `PatternFilterable`, `setSource`, `exclude(`, `exclude {`, `buildDir` or
  `buildDirectory` in a build file, through which a module could empty, filter or move the files a check reads
  (BUILD-04). The test inputs of `:architecture-tests`, which need an exclude filter, are set by
  `flaremap.architectureTests`. Each was seen to fail on a plant.
  `detektAll` depends on the checks.
- Settings (owner, 2026-11-26): `build-logic/detekt.yml`, the only detekt settings file, applied by
  `flaremap.checks` on top of detekt's defaults (`buildUponDefaultConfig`), both locked. It switches nothing off:
  `FunctionNaming` ignores `@Composable` functions (the ktlint decision); `GlobalCoroutineUsage` and
  `ForbiddenSuppress` are on, the latter for the rules the standards name, matched by their exact text only
  (`all`, a rule-set name or a `detekt:` prefix passes it; any `@Suppress` outside the KT-02 allowlist fails the
  KT-02 architecture test); `EmptyCatchBlock` has no name allowance; `InjectDispatcher` excludes exactly the
  files of `ALLOWED_DISPATCHERS`. A KT-05 architecture test compares the two lists, so a change to one fails
  until the other follows; it was seen to fail on a planted extra entry.
  compose-rules' `CompositionLocalAllowlist` (under `Compose:`) allows twenty locals by name, nineteen of `core:designsystem`
  and one of `:composeApp`:
  the nine theme locals (C18, the window size from C20, the density from C34 step 35, `LocalAppImages` from B04, ADR 0007), because a
  theme cannot provide its tokens without composition locals and the rule flags every new one; and
  `LocalListBesideDetail` (C34 step 8, ADR 0010 decision 1), private to the list-detail scene and read through `isListBesideDetail()`, because a navigation entry's
  content takes no parameters, so the scene can tell its list that it sits beside a detail only through a local.
  `LocalShellBottomInset` (P1 S3, decision S100), the space the shell's floating pill takes at the bottom, read through
  `AppTheme.shellBottomInset`, because the screens under `NavDisplay` take no parameters from the shell, so the inset can reach them only through a local.
  `LocalShellStartInset` (P1 S4, decision S120), the space the shell's rail takes at the start, read through
  `AppTheme.shellStartInset`, for the same reason: the screens under `NavDisplay` take no parameters from the shell, so the inset can reach them only through a local.
  `LocalInSupportingPane` (P1 DS2, decision S105), internal to the supporting-pane scene and read only by
  `AppModalForm`, which then names the pane for screen readers with its title (`paneTitle`); the pane cannot name
  itself, because the title is the form's and an entry's content takes no parameters, so the scene can tell the form
  it sits in the pane only through a local.
  `LocalAppLanguage` (localization L3, ADR 0012 section 1.5), the language `AppTheme` provides, through which each
  module reads its strings; it is public, because every module with text reads it.
  `LocalAppStrings` (localization L6b, ADR 0012 section 1.5, decision S301), internal to `:composeApp`, the app's
  texts in the language shown, which `LocalAppProvider` provides together with the theme; the app's own code reads it,
  so a language change reaches every shown text without passing the strings down. Removing it from the list fails
  detekt on its declaration (seen on a plant).
  `LocalAppBackInterception` (P1 people row 2, decision S593; ADR 0004, amendment of 2026-12-14), internal to
  `core:designsystem`: the host's back interception with the content key of the entry it is read in, which
  `AppBackInterceptionHost` provides around the host and again per entry through its entry decorator, the form scenes
  read, and `AppBackInterceptor` registers under. A local, because an entry's content takes no parameters from the
  host.
  `LocalAppToastLayer` (ADR 0011, layer amendment as accepted, decision S656), internal to `core:designsystem`: the
  window's toast layer (the open sheets and dialogs, and the stack and place the window's toast host publishes) with
  how many sheets and dialogs deep it is read; `AppToastLayer` provides it at the app's root and each sheet's and
  dialog's content one level deeper; the toast host and the two modal containers read it. A local, because the
  containers sit in screens that know nothing of the toasts.
  `LocalInMenu` (ADR 0004, amendment of 2026-12-17: the menu role), internal to `core:designsystem`: set by the menu's
  container (`ModalMenuContainer`) and read only by `AppModalMenu`, which then draws no title row and names the menu
  for screen readers, as `LocalInSupportingPane` does for `AppModalForm`. A local for the same reason: an entry's
  content takes no parameters, so the container can tell the content it sits in a menu only through a local.
  `LocalAppMenuAnchors` (the same amendment, S711), internal to `core:designsystem`: the window's register of menu
  anchors, provided by `AppWindowSizeProvider`, written by `Modifier.appMenuAnchor` and read by the menu scene. A
  local, because the control that marks itself and the menu that opens under it are in different entries, which
  share nothing but the window.
  `LocalAppPointerPresses` (P1 DS4j, S1180), internal to `core:designsystem`: whether a press is held in the window,
  provided by `AppPointerPressRoot` at the app's root (`StartupGate`) and by the sheet and dialog containers for their
  own windows, and read by the duration input, whose open fields wait for the release before they close. A local,
  because a navigation entry's content takes no parameters, so the press watched at the window's root can reach an
  input inside a screen only through a local.
  It switches nothing off: any other name still fails
  (seen on a plant), and since the list matches names only, a local with one of those names elsewhere
  passes (`UNVERIFIED.md`). `UnusedPrivateFunction` ignores functions annotated `@Preview` (C19), because UI-07
  makes previews private and only the preview tooling calls them; an unused private function without it
  still fails (seen on a plant). detekt matches the annotation by its simple name, so any annotation called
  `Preview` passes too (`UNVERIFIED.md`).
- C28 (2026-12-02): `Compose: ModifierMissing: checkModifiersForVisibility: public_and_internal`, so that the
  `internal` composables of a feature need a modifier as well (UI-08); it tightens the default and was seen to fail
  on a planted internal composable (below, "MVI, navigation and UI rules").
- Seen on planted files with the settings: a PascalCase `@Composable` passes `FunctionNaming`; `ForbiddenSuppress`,
  `EmptyCatchBlock` (exception named `ignored`), `GlobalCoroutineUsage` and `InjectDispatcher` outside a DI
  file each fail. `detektAll` passes on the real code in every module.
- Build-time artifacts that detekt brings, accepted by the owner (2026-11-26): see the plan, section 3 notes.

### Why iOS-only code gets no type resolution

Proven on 2026-11-26 from the plugin's and detekt's 2.0.0-alpha.6 sources and from a planted `!!` in
`composeApp/src/iosMain`:

- Tasks: for each Kotlin source set the base plugin registers `detekt<SourceSet>SourceSet` with the source set's
  files and nothing else (`DetektBasePlugin.registerSourceSetTasks`). Type-resolved tasks are registered only
  for targets of platform type `jvm` and `androidJvm` (`DetektKmpJvmCompilations`), with the compilation's
  classpath and JVM compiler options. Native and common metadata compilations get none. For iOS this leaves
  `detektIosMainSourceSet`, `detektIosArm64MainSourceSet`, `detektIosSimulatorArm64MainSourceSet`,
  `detektAppleMainSourceSet`, `detektNativeMainSourceSet` and their test counterparts.
- Mode: the task passes `--classpath ... --analysis-mode full` only when its classpath is not empty, and
  `--analysis-mode light` otherwise (`ClasspathArgument`). The planted run of `detektIosMainSourceSet` had no
  `--classpath`, no `--jvm-target` and `--analysis-mode light`; the JVM task on demo code had `full`.
- Rules: in light mode detekt drops every rule that implements `RequiresAnalysisApi` ("The core will only run
  your Rule if it is running in FullAnalysis mode", `RequiresAnalysisApi.kt`; the check is in
  `RuleDescriptor.getRules`) and logs "requires type resolution but it was run without it". The planted run
  logged 52 active rules, among them `UnsafeCallOnNullableType` and `InjectDispatcher`, and the compose-rules
  `ConditionHoist`, `InvalidReadOnlyComposable`, `MissingNonRestartableComposable`, `MissingReadOnlyComposable`,
  `ModifierShouldBeForwardedToEveryBranch`, `StaleRememberUpdatedStateInRemember`, `UnnecessaryComposable`,
  `UnnecessaryLaunchedEffect` and `VarsWithoutStateBacking`.
- No supported fix in the approved tools: the plugin offers no native or metadata task with type resolution,
  and detekt's standalone analysis takes a JVM classpath. iOS sources cannot be added to a JVM compilation
  (they call `platform.*` APIs). Common code is covered, because every module has a JVM target whose
  compilation includes `commonMain`.
- Rules of the standards that detekt does not enforce on iOS-only code, and what does: KT-01 (`!!`) by the
  KT-01 architecture test, which reads every source set; KT-05 (dispatchers) by the KT-05 architecture test.
  Rules without type resolution (`ForbiddenSuppress`, `EmptyCatchBlock`, `GlobalCoroutineUsage`,
  `MagicNumber`, `FunctionNaming` and the other compose-rules of MVI-14 and UI-08) do run there. The nine
  compose-rules above are left to review on iOS-only composables.

## Options rejected

- The ktlint or detekt Gradle plugins from third parties: not approved.
- Konsist inside each module: needs a JVM test source set per module.
- Common tests as Android host tests: fails for Compose and database modules, and repeats `jvmTest`.

## Consequences

- Until the detekt trial passes, the Konsist or reviewer gate named in each rule stands.
- If the trial fails, the result goes into this ADR and ktlint 1.8.0 with compose-rules is wired
  instead; that fallback needs one more JVM tool configuration.
- `standards.md` TEST-01 carries the D12 wording.
- The AGP warning about `commonTest` without host tests is never silenced (KT-02).
- A common test is compiled and run for JVM and iOS only, so it does not cover Android's own runtime.
- Text-based assertions are proven (C07): they match the source text with comments and string contents
  blanked out, and each was seen to fail on a planted violation. Konsist supplies the files and declarations.
  Those on literals and on left and right are written (C28, below).

## MVI, navigation and UI rules (C28, 2026-12-02)

Written in `MviRulesTest`, `NavigationRulesTest` and `UiRulesTest`; `WhenBlock.kt` reads the branches of a `when`.
Each was planted in a feature or core module, seen to fail with a message naming the plant, and reverted. They pass
on the real code. MVI-07, MVI-09 and MVI-12 were added after the gate (C33, below).

| Rule | What is read | Planted and seen to fail |
|---|---|---|
| MVI-01 | Each top-level `*State` in a `feature/*/impl` module is a `data class` with no `var` and no mutable type, whose constructor has `phase: ScreenPhase = ScreenPhase.Loading`; each class in an `impl` module that extends `ViewModel` exposes exactly one non-private `StateFlow` property, and one that extends `StoreViewModel`, which exposes its Store's `state`, declares none of its own (C34 step 23, when the gap demo's `ViewModel` went) | a State with a `var`, a `MutableList`, a phase starting as `Empty`; a State that is not a data class; a ViewModel with two `StateFlow`s and one with none; a `StoreViewModel` with a `StateFlow` of its own (C34 step 23); a State with a `var` in an `api` module, which is not read |
| MVI-04 | Each top-level `*Intent`, `*Partial` and `*Effect` is `sealed`; no `var` or mutable type in them, in a `*State`, or in a file whose package has a `model` segment | an `interface` Intent, a `data class` Effect with a `var`, a `var` in a `model` package |
| MVI-05 | A class or object that extends `Reducer` or is called `*Reducer` has no `suspend`, and its file mentions no `kotlinx.coroutines`, `*Repository`, `Clock` or dispatcher | a Reducer class with `suspend` and `Clock.System`; an `object` Reducer with `suspend` |
| MVI-06 | Each such class or object has a class `<Name>Test` in a test source set of its module | the same Reducers, with no test |
| MVI-14 | A composable called `*Screen` in a feature has exactly `state: *State`, `onIntent: (X) -> Unit`, `modifier: Modifier`; no composable of a feature takes a type called `*ViewModel`, `*Store`, `*Processor`, `*Navigator` or `*Navigation`, except one whose name ends in `Entry` (the entry wrapper, as `PeopleListEntry` in `PeopleEntries.kt`), which is exempt and is the only place the ViewModel is obtained (DI-02) | `PlantScreen(viewModel, modifier)`, and a composable taking a Store, a `Navigator` and a `DemoNavigation`; a `PlantEntry(viewModel)` passes and a `PlantBelow(viewModel)` fails |
| NAV-01 | Each class or object that is a `NavKey`, directly or through a parent class or interface (a `sealed interface` that extends `NavKey` counts), outside tests (their keys are not saved, which closes the `UNVERIFIED.md` item on test keys): has the saving annotation, is in a package with an `api` segment, and takes only `String`, number, `Boolean`, `Char` or `*Id` constructor parameters | a route with a `List<String>`, in an `impl` package; a route without the annotation, under a `sealed interface` parent that extends `NavKey` |
| NAV-02 | Each `feature/<f>/api` module declares exactly one interface called `<F>Navigation`; no `*Navigation` interface is declared elsewhere; a class that implements one is in `:composeApp`, or is a test class called `Fake<Interface>`, at most one per interface outside `:composeApp` | a second interface in `feature/demo/api`; one in `impl`; an implementer in `impl` main; a second fake and a differently named one in a test |
| NAV-02 (members, C34 step 18) | The members of each production `*Navigation` interface: a function returns nothing (no declared type or `Unit`), is not `suspend`, and takes only ids and small values; a property is a `val` whose declared type is `Flow<T>` or `Flow<T?>` of an id or a small value, where `Flow` is `kotlinx.coroutines.flow.Flow` by its qualified name, an unaliased import, or an alias of that import; no nested class, object or interface | in `DemoNavigation`, a function returning `Int`, a `suspend` function, a `List<String>` parameter, a `var` `Flow`, a `StateFlow` property, a `Flow<List<String>>`, a nested class; in `DemoDetailNavigation`, `StateFlow` imported as `Flow`, a project interface imported as `Flow`, and a same-package `typealias Flow`. Seen to pass: an alias of the `Flow` import and the qualified name |
| NAV-03 | The word `Navigator` is in no file of a `feature/*` module, tests included | an import and a parameter |
| UI-01 | In every Kotlin file of the app outside `core:designsystem`, tests included (`ScreenStateLayoutTest` states its sizes as design-system tokens): `.dp`, `.sp`, `Color(`, `Color.<name>`, `Rounded`, `Cut` and `Absolute` corner shapes, `CircleShape`, `RectangleShape`, `GenericShape` | `16.dp`, `Color(0xFF...)`, `Color.Blue`, `RoundedCornerShape(8)`; `4.dp` in a `commonTest` file of `core:ui` |
| UI-02 | `compose.material.` or `compose.material3.` in any file of the app outside `core:designsystem` | an import of `compose.material3.Text` |
| UI-03 | In production code: a string literal as the first argument of `*Text(`, as `text =` in a call of a capitalised function, or as `contentDescription =` | `Text("...")`, `AppText(text = "...")`, `AppText(modifier = Modifier.padding(1), text = "...")`, `contentDescription = "..."`; `state.copy(text = "")` passes |
| UI-05 | `Arrangement.Absolute` and `Alignment.Absolute`, and `Arrangement`, `TextAlign`, `Alignment` or `Absolute...` followed by `.Left`, `.Right` or `.TopLeft` and the like, `TopLeft` and the like on their own, `absolutePadding`, `absoluteOffset`, `absoluteSpacedBy`, `absoluteAligned`, `AbsoluteAlignment` and the absolute shapes, and `left =` or `right =` in `padding(`, `PaddingValues(`, `Rect(`, `WindowInsets(` or `Insets(` | `TextAlign.Left`, `Alignment.CenterLeft`, `absolutePadding`, `padding(left = 1)`, `AbsoluteAlignment.TopLeft`, `Arrangement.Absolute.Left`, `Arrangement.Absolute.spacedBy(1)`; `Direction.Left` and `isRight` pass |
| UI-06 | A `when` whose subject, or a branch condition, names `phase` or `ScreenPhase` has no `else` branch of its own (an `else` of a nested `when` or lambda does not count) | `when (state.phase)` with `else`, and a `when` without subject with `else` |
| UI-07 | Each feature file called `*Screen.kt` has at least one `@Preview`; each is private, calls `AppPreview(`, and has a `@PreviewParameter` that names `PreviewConfigProvider` or a non-abstract class of its module that extends `ThemedPreviewParameterProvider` | a file with no preview; a public preview; one with the abstract base, one with an abstract subclass, and one with no parameter; one that does not call `AppPreview` |
| UI-16 (C34 step 22) | In production code of `feature/*` modules: each interface, class or object whose own parents name `ScreenError.Specific` (also fully qualified, through an alias of `ScreenError`, or as `Specific` with its import) is a kind; each kind has a `specificErrorSlot<Kind>` call in its module (also through an alias of the helper); each `*Screen.kt` in a kind's package that calls `ScreenStateLayout(` has a `specificErrorSlot<K>` call for a kind `K` of that package (ADR 0010, decision 2) | the list's slot replaced by a plain lambda; the list's slot naming the detail's kind; a new kind with no slot, declared plainly, fully qualified, and through an imported `Specific`; the list's kind declared through an alias of `ScreenError` with its slot naming another type. An aliased helper (`specificErrorSlot as slotOf`) passes |
| UI-15 (partial) | In production code outside `core:designsystem`: `.height(`, `.requiredHeight(` (except with an `IntrinsicSize`), and `.heightIn(` with a `max =`. `size` is not read: standards.md allows fixed sizes for icons, images, avatars, dividers and indicators. `Spacer(Modifier.height(...))` is not read, because a Spacer holds no content. An image, divider or indicator that needs a fixed height gets it through a design-system component or `size()`, so a raw `.height(` on it fails by design | `Box(Modifier.height(x))` and `heightIn(max = x)`; `.size(1)`, `heightIn(min = x)`, `height(IntrinsicSize.Min)` and `Spacer(Modifier.height(x))` pass |
| ADR 0007 (system theme) | In production code of every module: a call of `isSystemInDarkTheme`, of an import alias of it, a `::` reference to either, or any use of `LocalSystemTheme`. Exactly two reads are allowed, each as the default of a `Boolean` parameter: `darkTheme` in `AppTheme.kt` and `systemIsDark` in `composeApp`'s `ThemeSetting.kt`. So the app's own theme choice, not the system's, decides light or dark for colours and images | a second call in `AppLogo`, an alias and a call, a `::` reference; `SystemThemeTest` holds the matcher's plants |

Limits, none allowlisted (no existing code broke a rule, so there are no allowlist entries):

- The 2dp grid itself is not read: a raw `.dp` outside the design system is what fails, and the token values are
  reviewed.
- UI-01 reads tests too, so a test that needs a raw size would have to state it with a token or be reported.
- UI-03 does not see a literal in another parameter (`label =`) or one built in a variable; `text =` is read only in
  calls of capitalised functions, so a lowercase call (`copy`) and a data class constructor that is called in
  lowercase pass, and one of an unrelated class with a `text` parameter fails.
- UI-05 reads `Left` and `Right` after `Arrangement`, `TextAlign`, `Alignment` and `Absolute...` only, so another
  layout API with those names passes.
- UI-06 reads a `when` whose subject, or a branch condition on its line, names `phase` or `ScreenPhase`; a
  subject-less `when` whose conditions do not name them, or a phase reached through a variable of another name, passes.
- UI-07 requires every `@Preview` in a `*Screen.kt` file to be valid, which is stricter than "a private preview".
- UI-16 reads the type argument of `specificErrorSlot<K>` by text and scopes a screen by its package, so a screen in
  another package than its kinds, a screen file not named `*Screen.kt`, or a `when` that words a kind generically
  passes; the feature's `when` without `else` and review cover those. A screen that takes its slot from a helper in
  another file fails rule 2, which keeps the slot inside the Screen as ADR 0010 requires. A kind's subtypes are not
  read on their own, only the type that names `ScreenError.Specific` as a parent.
- UI-15 reads `height`, `requiredHeight` and `heightIn(max =` outside the design system; a height that is passed to a
  design-system component as a parameter, or set by a positional `heightIn` second argument, is not read.
- MVI-01 finds a ViewModel as a class with a parent called `ViewModel` or `StoreViewModel`, so a ViewModel through
  another base class, and a property whose `StateFlow` type is inferred (no declared type) or a ViewModel that is
  `internal` and exposes it without a type, are not counted; `MutableStateFlow` private fields are fine by design.
- MVI-05 and MVI-06 find a Reducer that is a class or an object. A `Reducer { ... }` lambda passes, and review catches
  it. MVI-14's entry-wrapper exemption is by the name suffix `Entry`.
- NAV-01 follows `NavKey` through parents by simple name in the project's own types, interfaces included.
- NAV-02 finds named classes and objects; an anonymous `object : DemoNavigation` is not read. Its member check does not
  read an extension receiver (`fun String.open()`), or a default body whose return type is inferred (`fun x() = 1`);
  it rejects a `Flow` reached through a star import or a `typealias` of it, which review can allow.

## Processor and policy rules (C33, 2026-12-02)

Added to `MviRulesTest`. Each was planted in `feature:demo:impl`, seen to fail with a message naming the plant, and
reverted; they passed on the gap demo's `CandidateGapProcessor`, `SketchGapProcessor` and `gapPolicy`, deleted in C34
step 23, and pass on the proof slice's Processors and policies.

| Rule | What is read | Planted and seen to fail |
|---|---|---|
| MVI-07 | Each class or object of the app with a parent called `Processor` or a name ending in `Processor` has a class `<Name>Test` in a test source set of its module, and its code mentions no `MutableStateFlow` | a Processor class and a `*Processor` object without tests; a `MutableStateFlow` field in a Processor whose name has a test |
| MVI-09 | The same classes and objects have no `var`, and no primary-constructor parameter whose type names a `*State` type | a `var` field; a `GapState` and a `StateFlow<GapState>` constructor parameter |
| MVI-12 | In feature code, each function declared to return `IntentPolicy` has, as its first `when`, one with a subject and no `else`; each `StoreLogic` call, with or without type arguments (nested ones included), gets its policy (named `policy =`, or the third argument) as a function reference whose name is such a checked function of the same module. `CallArguments.kt` finds the calls and splits their arguments outside brackets and type arguments (`CallArgumentsTest`) | an `else` branch, a constant `IntentPolicy.Concurrent`, a `when` without a subject; a lambda as the third and as the named argument, and no policy; a `val p` lambda referenced as `::p`; a function with an inferred return type referenced; a lambda in a `StoreLogic<ListState<Int>, ...>(` call. `StoreLogic(..., ::gapPolicy)` passes, positional and named. In `CallArgumentsTest`, splitting without type arguments, an arrow's `>` closing one, and a call with type arguments not found each failed a test |

The `StoreLogic` check passed on an empty set until C34. Since C34 it reads real code: the proof slice's
`DemoListViewModel` and `DemoDetailViewModel` pass, and a lambda planted as `DemoListViewModel`'s policy failed it.

Limits, none allowlisted:

- A Processor is found as a class or object; a `Processor { ... }` lambda or an anonymous object is not read, as for
  Reducers. A test called `<Name>Test` counts whatever it tests.
- MVI-07's "never throws" is not read: the harness tests show the Store survives a throw, and review reads the catch
  blocks.
- MVI-09 reads a `var` and a `*State` constructor type only: a copy of State held under another type, or kept in a
  local across emissions, is not seen; review reads that `state()` is called where the value is needed.
- MVI-12 reads policy functions with a declared `IntentPolicy` return type and `StoreLogic(` calls in features. An
  exhaustive `when` over a non-sealed subject (an `Int`) needs an `else`, so it fails by design; only the first
  `when` of a function is read; whether a key is right (`Ordered` per entity) is for tests and review. A `Store(`
  built directly in a feature is not read; features use `StoreViewModel` with a `StoreLogic`. The reference is resolved
  by its simple name (after the last `::`) among the checked functions of the module, so a different function with the
  same name elsewhere in the module, or an overload, is taken for it. A `<` counts as type arguments only right after
  a name and before a name, `*` or `(`, so a comparison written without spaces (`a<b`) is read as type arguments.

detekt rules of the standards, each seen to fire on a planted compose file in `feature:demo:impl`
(`:feature:demo:impl:detektMainJvm`), then removed: `MagicNumber` (on `0xFF112233` and `1234567` in a function),
`ModifierMissing`, `MutableStateParam`, `ComposableParamOrder`, `MultipleEmitters` (two
`Box` calls), `ModifierNotUsedAtRoot`, `ViewModelForwarding` and `ViewModelInjection`. `ViewModelInjection` fires on
`viewModel<T>()` in a body; it did not fire on `viewModel()` as a default parameter or on `koinViewModel()`, which
DI-02's architecture test covers for Koin lookups.

`ModifierMissing` reads only public composables by default, and a feature's composables are `internal` (MOD-03), so
`build-logic/detekt.yml` sets `checkModifiersForVisibility: public_and_internal` under `Compose: ModifierMissing`
(2026-12-02). That tightens the rule and switches nothing off. Planted: an internal composable that emits a `Box`
without a modifier was silent before the setting and fails with it; the real code passes in every module.

`ViewModelInjection` has an option `viewModelFactories` (default `hiltViewModel`, `viewModel`, and similar). Adding
`koinViewModel` to it makes the rule fire on a `koinViewModel<T>()` in a body, as planted, but it also fires on
`DemoListEntry` in `DemoEntries.kt`, the entry wrapper that is meant to obtain the ViewModel. The only ways to keep the
real code passing are an `excludes` entry for entry files or a suppression, and `ViewModelInjection` is in
`ForbiddenSuppress`'s list; so the option is not set (it would need an owner decision on an exclude such as
`**/*Entries.kt`), and Koin lookups outside entry wrappers stay with DI-02.

## Specific exceptions only (KT-08, owner, 2026-12-03)

The owner: "never catch generic exception we catch specific exceptions so we can handle each one as appropriate as
possible so we don't pass unexpected throws with no proper handling". KT-08 forbids a `catch` of a generic type and
the catch-alls that hide one: `runCatching`, `recoverCatching`, `mapCatching`, an unfiltered Flow `catch`, a
`CoroutineExceptionHandler`, and a `retry` or `retryWhen` whose predicate does not test specific types. A Flow `catch`
is a specific catch when its first statement rethrows everything but one type, or when its whole body is one
`when (failure)` whose conditions are positive `is` tests of specific types and whose last branch is
`else -> throw failure`; `RoomSettingsStore.observe` was rewritten into the first shape (same behaviour). Catching
inside `flow { }` instead was not used, because it would also catch exceptions thrown downstream.

Last-resort boundary (owner, 2026-12-03): a truly unknown error is caught only at a few named top-level boundaries.
There, after every specific type, a last-resort branch logs the error and shows the generic unknown-failure message
(UI-16), or on a non-UI path falls back safely. It never crashes and never swallows silently. Everywhere else catches
specific types only.

Checks:

- detekt: `TooGenericExceptionCaught` keeps detekt's default eight names (`ArrayIndexOutOfBoundsException`, `Error`,
  `Exception`, `IllegalMonitorStateException`, `IndexOutOfBoundsException`, `NullPointerException`,
  `RuntimeException`, `Throwable`), so the check is stricter than the owner's four, not looser. They are the same list
  as `GENERIC_EXCEPTIONS` in `:architecture-tests`, and a KT-08 test fails when the two differ. `excludes: []` reads
  tests, and `allowedExceptionNameRegex: '$^'` lets no name (`_`, `ignored`, `expected`) through.
  `TooGenericExceptionThrown` stays on (it was on by default). Both are in `ForbiddenSuppress`. detekt reads `catch`
  clauses only, so no file is excluded from it.
- Konsist (`ExceptionRulesTest`, scanner in `CatchAlls.kt`): outside `ALLOWED_CATCH_ALL` it finds a generic `catch`
  clause or typealias; a `Result` builder; a Flow `catch` that does not filter, or whose handler is not a trailing
  lambda (`catch(::handler)`, `catch(handler)`, `catch(action = { })`); a `CoroutineExceptionHandler` (built, or an
  `object` implementing it); a `retry` or `retryWhen` without a predicate that tests specific types. Import aliases are
  resolved through `namesIn`, the helper behind `SourceFile.namesOf`. Each allowlisted file must hold exactly its
  recorded number, so a new catch-all in a boundary file or a stale entry fails too. Self-tests cover each form,
  `!is` and other non-`is` conditions in a filtered `when`, and aliases.

The boundaries, as the code is today:

- `core/mvi/.../Store.kt`, 3: the Processor's Flow `catch`, the `failureOutput` call and the Reducer call (ADR 0003).
- `composeApp/.../DesktopSystemReducedMotion.kt`, 2: `orNoPreference` (log, then no preference) and the file watch's
  `orUnwatched` (log, then the watch ends and the regular reads go on).
- `composeApp/src/commonDebugTools/.../CrashFeed.kt`, 1: building the debug crash banner's report (rethrow a
  `CancellationException`, otherwise drop the record and log without the cause; owner, 2026-12-04, ADR 0010).
- `core/mvi/src/commonTest/.../StoreTest.kt`, 1: the test handler that collects what fail fast throws, so tests can
  assert on it.

The desktop's reduced-motion reads catch the types the JDK documents for the calls in `DesktopMotionReaders.kt`, each
logged by its own event and ending as no preference; `readOr` (one read) lists them, and `orNoPreference` lists them
again before its last-resort branch, which reports through its own `onUnknown`, logs `UnreadableUnknown` and gives
no preference. `MotionWarnings` logs each event once, so a documented failure and a later unknown one are both logged. A test runs every type
through both, and the last-resort branch, cancellation and errors of the virtual machine through `orNoPreference`.

- `IllegalArgumentException` (`NumberFormatException` included): a library not found by `SymbolLookup.libraryLookup`,
  a missing symbol (`find` gives an empty `Optional`, turned into this by `requireNotNull`, so
  `NoSuchElementException` cannot occur), a layout that `Linker.downcallHandle` or an `Arena` allocation rejects.
- `IllegalCallerException`: a restricted method (`libraryLookup`, `downcallHandle`, `reinterpret`) with native access
  denied.
- `UnsupportedOperationException`: `Linker.nativeLinker` on a platform without one.
- `WrongMethodTypeException`, `ClassCastException`: `MethodHandle.invokeWithArguments` with arguments or a result that do
  not fit the handle.
- `IOException`: `Files.readString` of `kdeglobals` (`MalformedInputException` included).
- `SecurityException`: a file read refused.
- `IllegalStateException`: an arena or segment used after it is closed. `CancellationException` is one too, so every
  catch passes it on first.
- `WrongThreadException`: a confined arena or segment used from another thread.

`MemorySegment.get` and `getString` outside the segment throw `IndexOutOfBoundsException`. It is one of detekt's
default names, so `readOr` does not catch it (2026-12-03, review of KT-08); it reaches `orNoPreference`'s last-resort
branch. `InvalidPathException` is not a read failure: `kdeGlobalsFile` builds the path with `Paths.get` when
`DesktopSystemReducedMotion` is constructed, and that construction is unguarded.

The file watch (`orUnwatched`) catches what `newWatchService`, `register` and `take` are documented to throw:
`IOException`, `UnsupportedOperationException`, `IllegalArgumentException` (`register`, an unsupported event kind),
`IllegalStateException` (`ClosedWatchServiceException`) and `SecurityException`, then any other `Exception` as a last
resort; a test runs each, the last resort, and cancellation and errors, which it passes on. No read uses
`ProcessBuilder`: GNOME's settings are read through GIO by the foreign function API, KDE's from the file. The one call
that is unspecific is `MethodHandle.invokeWithArguments`, declared `throws Throwable`: it rethrows whatever its target
throws, and the targets are native downcalls, which throw no Java exception beyond the argument checks above.

`ApplicationScope`'s lost-failure path is an `invokeOnCompletion` handler and its one `catch` is
`CancellationException`; the crash hooks are uncaught-exception handlers with no `catch`; the logging sink catches
`IOException` only. None needs an entry.

Fixed: `SavedBackStackTest.isBackStack` used `runCatching`; it now catches `SerializationException` and
`IllegalArgumentException`, as `restoreBackStack` does. Also fixed: three over-long lines in `Allowlists.kt` that made
`:architecture-tests:detektTest` fail on main since C34.

Planted, each failing and then reverted: `catch (_: Exception)` in production (detekt and Konsist);
`catch (expected: Exception)` in a test (detekt); a `runCatching` and an unfiltered Flow `catch` (Konsist); a stale
allowlist entry, a wrong count and a missing entry (Konsist); the `SavedBackStackTest` fix reverted (Konsist);
`throw Exception(...)` (detekt); a name dropped from detekt's list (Konsist); a `CoroutineExceptionHandler` and an
unspecific `retry` outside the allowlist (Konsist). For the reduced-motion reads: a type dropped from `orNoPreference`
(it then reaches the last-resort branch, which reports through its own `onUnknown`) or from `readOr`, the cancellation
branch removed, the last-resort branch removed (the tests fail); `catch` of `IndexOutOfBoundsException` put back in
`readOr` (detekt).

## Amendment: `AppDatabase` and `TooManyFunctions` (owner, 2026-12-09)

The data area reached detekt's limit of 11 functions per class on `AppDatabase`, which holds one abstract getter per
DAO. The owner decided: "Exempt that one class". `build-logic/detekt.yml` excludes the file of `AppDatabase` from
`TooManyFunctions` with a configuration `excludes` entry (not a `@Suppress`). `AppDatabase` is a registry Room
requires, so it grows with the features; every other class and interface keeps the limit. A planted twelfth function
on another class still fails (D7).

## Amendment: simple `when` branches and `CyclomaticComplexMethod` (integrator, 2026-12-12, pending owner review)

L10N-06 makes each language object answer every key of a built-in list (40 starter tags, 21 metrics) with one `when`
over the key enum and no `else`, so a key without a text does not compile. detekt counted each branch, and the
starter-tag `when` scored 41 against the limit of 14. The integrator chose detekt's own option over a suppression or
a path exclusion, for the owner to confirm (S200): `build-logic/detekt.yml` sets `ignoreSimpleWhenEntries: true` for `CyclomaticComplexMethod`, so a
branch that is a single expression does not count. It applies to every module, as the rule does. Branches with a
block, loops and conditions still count. Seen in L9: `:core:data:detektAll` failed with four findings on
`EnglishDataStrings` and `ArabicDataStrings` before the setting and passed after it, and a planted method of fifteen
`if` statements still failed with it set.

## Amendment: the localization rules (ADR 0012, owner, 2026-12-10)

L10N-01 to L10N-06 join the rules. Their assertions, the planted violation each must be seen to fail on and what each
cannot see are in ADR 0012's enforcement table; the steps that write them are in
`docs/plans/2026-12-10-localization.md` (L2, L6a and L10), and the planted violations seen are recorded here when
those steps land. The UI-03 assertion in the table above is widened by L10N-03 to every function and class of `core:designsystem` and `core:ui`
with a listed `String` parameter (S162). A general check for hardcoded English is not possible from source text, so the reviewer stays the gate
for L10N-03. The hook checks that fit `scripts/check-staged.sh` are listed in the plan's section 5 and are written
in L2.

Written in L2 (2026-12-11), in `LocalizationRulesTest` (helpers in `Localization.kt`, with `LocalizationTest`), the
`checkStringResources` task of `flaremap.checks` and `scripts/check-staged.sh`. While modules were still moving, a list
of modules not yet moved (`NOT_YET_LOCALIZED` in `Allowlists.kt`) excused L10N-01 (K, M, H) and the Arabic-script check
of L10N-03 (K, H). L10 (2026-12-12) deleted the list, its assertion and its readers in the task and the hook, so every
check binds in every module with no exception. L10N-02, L10N-05 and the widened literal check never used the list.
Each was planted, seen to fail with a message naming the plant, and reverted:

| Rule | What is read | Planted and seen to fail | Planted and seen to pass |
|---|---|---|---|
| L10N-01 (M) | Files under `src/*/composeResources/values*/` of every module | `values/spoken.xml` and `values-ar/strings.xml` in `core:common` (`:core:common:checkStringResources`) | `:core:ui:checkStringResources` (no such file) |
| L10N-01 (K, H) | `org.jetbrains.compose.resources.` followed by a listed name or `*`, anywhere in the code view (imports, aliased or not, and qualified calls), and `Res.string` or `Res.plurals`, tests included | in `core:common`: the imports of `StringResource`, `stringResource` and `getString as plantGet`, `stringResource(Res.string.x)`; in its `commonTest`: a wildcard import and `Res.plurals` | `segment.getString(0)` on a `MemorySegment` |
| L10N-02 (K) | Top-level `*Strings` interfaces of production code: no `=` or `{` in a member of the interface or of a nested part; exactly one object `English<Name>` and one `Arabic<Name>` implementing it in its module, and no other implementer; at most one per module, none in a `feature/*/api`, no nested interface named `*Strings` | in `core:common`: `val title: String get() = "x"`, a part's `fun count(n: Int = 1)`, no `ArabicCommonStrings`; in `core:ui`: a second top-level interface, a part `ErrorStrings`, a `class FakeUiStrings`; an interface in `feature:checkin:api` | |
| L10N-02 (K) | A `when` with an `else` whose subject or a condition names `AppLanguage` (or an alias), in every app file | `when (language) { AppLanguage.English -> ...; else -> ... }` | |
| L10N-03 (K) | A named argument from a fixed list (`text`, `title`, `label`, `message`, `line`, `helper`, `tooltip`, `closeLabel`, `contentDescription`, `errorMessage`, `spokenKind`, `name`, `copy`, `copied`, `failed`) whose value is a literal with a letter of its own, in a call of a `core:designsystem` or `core:ui` function or class that has a `String` parameter of that name | `AppTopBar(title = "Settings")`, `EmptyState(message = "Nothing")` in `feature:demo:impl` | `AnimatedContent(label = "detail pane")`, `AppTopBar(title = "")`, `AppTopBar(title = "$count")` |
| L10N-03 (K, H) | The raw text, one finding per line, for the Arabic Unicode blocks, outside `Arabic*Strings.kt`, `core/localization/src/**/AppLanguage.kt`, test source sets | an Arabic word in `PlantScreen.kt` of `feature:checkin:impl`; an `AppLanguage.kt` in `core:common` | the same word in `ArabicCheckInStrings.kt`, in a `commonTest` file, and (hook only) in `core/localization/.../AppLanguage.kt` |
| L10N-05 (K) | Classes that extend `LocalizedText` directly or through an interface or class that does: data, enum, abstract or sealed only; an anonymous `object :` of one | `class Direct : LocalizedText`; `class PlainMessage : PlantMessage` where `PlantMessage : LocalizedText`; `object : LocalizedText { ... }` | a data class, an enum class, a `companion object : LocalizedText` |
| L10N-05 (K) | In production code, the text of every class, interface or object named `*State`, `*Intent`, `*Partial`, `*Effect` or `*Reducer`, nested ones and direct subtypes included, wherever declared: a type named `*Strings` or a call of a `*Strings(` selector | `val strings: DemoStrings` in `DemoListState` and `demoStrings(AppLanguage.English).title` in `DemoListIntent.Open`, both in `DemoListContract.kt`; `demoStrings(language).title` in an `object PlantListReducer` | `core:ui`'s `EmptyState.kt`, a composable function |

The hook was run on the same planted files by path, and in staged mode on a staged `values/spoken.xml` and the
Arabic screen file. The fourth hook check of the plan's section 5, a literal as a text argument, was not written: ADR
0012's enforcement table gives L10N-03 an **H** check for Arabic-script characters only, and the question is with
the owner. Still unseen: a literal passed positionally or through a variable, and Arabic written as `\u0600`
escapes, which is allowed. The Arabic digits in `core:ui`'s `WesternDigits.kt` passed only because `core:ui` was
listed; step L4 wrote them as escapes.

The L10N-02 index assertion (localization plan L6a, 2026-12-12) reads the primary constructor of `AppStrings` in
`composeApp`: every top-level `*Strings` interface is the type of exactly one property, and every property's type is
one of them. Seen to fail on a `PlantedStrings` interface (with its two language objects) in `core:mvi` that
`AppStrings` lacks, on a second `ShellStrings` property, and on `AppStrings` renamed (no index found). Each
parameter must also be a `val` with no default, so a module left out does not compile: seen to fail on a
`shell` parameter written without `val` and on a `ui` property given a default (`= uiStrings(AppLanguage.English)`),
each planted alone and restored. It cannot see
a strings interface outside the scanned source sets.

## Amendment: `core:model` edges (ADR 0001 `core:model` amendment, 2026-12-13)

MOD-01 gains two `checkModuleRules` branches and two Konsist tests in `ModuleRulesTest`. Each was planted, seen to fail
with a message naming the plant, and reverted:

| Rule | What is read | Planted and seen to fail | What it cannot see |
|---|---|---|---|
| MOD-01 (M) | The project dependencies `:core:model` declares in any configuration: none is allowed | `implementation(project(":core:common"))` in `core/model/build.gradle.kts` (`MOD-01: :core:model must not depend on :core:common`) | Libraries: a library dependency passes; the Konsist test below catches an imported library use in code |
| MOD-01 (M) | The project dependencies `:core:ui` declares in any configuration: any `core:*` but `:core:data` | `implementation(project(":core:data"))` in `core/ui/build.gradle.kts` (`MOD-01: :core:ui must not depend on :core:data`) | `core:data` reached through another module's `api`; the Konsist test below catches its use in code |
| MOD-01 (K) | Every Kotlin file of `core/model`, tests included: each import starts with `kotlin.` or `com.raddware.flaremap.core.model.`, and every qualified name under `com.raddware.flaremap` (any spacing, comments and strings blanked) is in `core.model` | A file importing `kotlinx.coroutines.flow.Flow` and naming `com.raddware.flaremap.core.common.Outcome` (two failures) | A library type named by its full name without an import (`kotlinx.coroutines.flow.Flow<Int>`), types used without being named (inferred from a call), class names in strings or reflection, generated sources under `build`, and anything in build scripts or resources |
| MOD-01 (K) | Every Kotlin file of `core/ui`, tests included: no qualified name under `com.raddware.flaremap.core.data` (imports, star imports and qualified uses, any spacing) | A property typed `com . raddware.flaremap.core.data.people.Person` | Types of `core:data` used without being named (inferred from a call or through a type alias declared elsewhere), class names in strings or reflection, and generated sources under `build` |

## Design check

- Patterns: none needed. Each check is a task with declared inputs; a shared "rule engine" was
  rejected as more than four small tasks need.
- SOLID: single responsibility (one task per kind of rule, so a failure names the rule); open-closed
  (a new module type adds a plugin, not an exception in a module).
- Clean Architecture: the checks are what makes the dependency rule real (MOD-01). They live outside
  the app graph and ship nothing.
