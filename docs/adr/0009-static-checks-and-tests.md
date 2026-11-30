# 0009: Static checks and test strategy

- Status: Accepted for the tools (Konsist 0.18.1; detekt `dev.detekt` 2.0.0-alpha.6 with compose-rules
  0.6.8, trialled first, fallback ktlint 1.8.0 with compose-rules; ktlint-cli 2.0.0-ALPHA-5 through a
  `build-logic` `JavaExec` task, formatting only; module rules in `build-logic`; fakes, no mocks).
  Accepted for where tests run (owner, plan D12). Proposed for the wiring.
- Date: 2026-11-25
- Rules: BUILD-01 to BUILD-05, MOD-01, MOD-02, TEST-01, TEST-02, KT-02, PROC-05.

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
- Konsist tests live in `:architecture-tests`, a JVM module. It is the named TEST-01 exception.
  Rules are grouped in one test class per standards section and each test name starts with the rule ID.
- First rules, written before the MVI gate: MOD-03, KT-01, KT-02, KT-03, KT-05, KT-06, KT-07, KMP-01,
  KMP-02, DI-02, DATA-01 to DATA-04, SEC-01 (including "every `LogEvent` is an enum"), TEST-01; then,
  once screens exist, UI-01, UI-02, UI-03, UI-05, UI-06, UI-07 (a private preview per `*Screen` file
  whose `@PreviewParameter` names a concrete class: a feature-owned subclass of
  `ThemedPreviewParameterProvider`, or for a stateless component the design system's
  `PreviewConfigProvider`; never the abstract base; and whose body calls `AppPreview`), MVI-01, MVI-04, MVI-05, MVI-06,
  MVI-14, NAV-01 to NAV-03. After the gate: MVI-07, MVI-09, and MVI-12 if not compiler-checked.
- TEST-01 check: a test file is in `commonTest`, or in a platform test source set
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
  compose-rules' `CompositionLocalAllowlist` (under `Compose:`) allows the seven internal theme locals of
  `core:designsystem` by name (C18, the window size from C20, ADR 0007), because a theme cannot provide its tokens without
  composition locals and the rule flags every new one. It switches nothing off: any other name still fails
  (seen on a plant), and since the list matches names only, a local with one of those names elsewhere
  passes (`UNVERIFIED.md`). `UnusedPrivateFunction` ignores functions annotated `@Preview` (C19), because UI-07
  makes previews private and only the preview tooling calls them; an unused private function without it
  still fails (seen on a plant). detekt matches the annotation by its simple name, so any annotation called
  `Preview` passes too (`UNVERIFIED.md`).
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
  Those on literals and on left and right are still to be written (C28).

## Design check

- Patterns: none needed. Each check is a task with declared inputs; a shared "rule engine" was
  rejected as more than four small tasks need.
- SOLID: single responsibility (one task per kind of rule, so a failure names the rule); open-closed
  (a new module type adds a plugin, not an exception in a module).
- Clean Architecture: the checks are what makes the dependency rule real (MOD-01). They live outside
  the app graph and ship nothing.
