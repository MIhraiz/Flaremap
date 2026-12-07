# 0005: Koin wiring with the Koin Compiler Plugin

- Status: Accepted for Koin 4.2.2 with annotations through `io.insert-koin.compiler.plugin` 1.2.3 on
  Kotlin 2.4.21. Accepted for platform values by scanning, with no hand-written module (owner, plan D14).
  Proposed for the rest of the wiring. `koin-android` 4.2.2 approved by the owner on 2026-11-25.
  Scanning of platform classes and `strictSafety` proven in C11 as far as this host allows (below).
- Date: 2026-11-25
- Rules: DI-01, DI-02, KT-05, KMP-02, NAV-02, MOD-03.

## Context

Checked on 2026-11-25 (plugin documentation, release notes and issue tracker):

- Verified Kotlin versions for 1.2.3 end at 2.4.20. On another patch version the plugin warns and
  the build continues; that is not proof it works.
- Compile safety is on by default. A feature module leaves hints and the module that starts Koin
  checks the whole graph. A module without the plugin is invisible to the check.
- Open issues that touch this design: a module found only through `@Configuration` can pass the
  check and still not load (133); `@Module(includes = ...)` can fail to link on Kotlin/Native
  (146, 149); the full check can be skipped when the starting module has no definition of its own (142).
- `@KoinViewModel` works in common code and needs `koin-core-viewmodel`, which
  `koin-compose-viewmodel` brings.
- Koin's multiplatform annotations page documents platform definitions through `expect`/`actual`
  classes or an `expect`/`actual` module. It does not document a common `@ComponentScan` finding
  annotated classes that exist only in platform source sets.
- `androidContext()` is in `koin-android`. Version 4.2.2 exists on Maven Central and brings
  `appcompat` 1.7.1, `activity-ktx`, `fragment-ktx` and `lifecycle-viewmodel-ktx` with it.

## Decision

- `flaremap.koin` applies the plugin and adds `koin-core` and `koin-annotations`. It is applied in
  every module that declares a definition (DI-01). `compileSafety` stays on and is never set in a
  module build file.
- Each such module has one `@Module @ComponentScan` class for its own package.
- `:composeApp` lists every module class flat in one `@KoinApplication(modules = [...])` and starts it once
  per platform entry. No `@Configuration` discovery and no `includes`, because of the issues above.
- `:composeApp` declares at least one definition of its own (`AppNavigator`), which also avoids issue 142.
- How a Processor gets its navigation: the Processor constructor takes `<Feature>Navigation`.
  `:composeApp` declares `@Single class App<Feature>Navigation(navigator: Navigator) : <Feature>Navigation`;
  Koin binds a class to its supertypes. The feature module compiles without the binding; the graph
  check runs when `:composeApp` compiles.
- ViewModels: `@KoinViewModel`, constructor injection, route arguments through `@InjectedParam`. The
  entry wrapper calls `koinViewModel()`; it is the only place in a feature that touches Koin (DI-02).
- A test that starts Koin to check a module is an allowed composition root (DI-02): its file is on the
  allowlist, and it stops Koin again.
- The owner wants the graph checked at compile time (2026-11-25). So `compileSafety` is on in every Koin
  module, and `flaremap.composeApp` sets and locks `strictSafety` from C11, because only `:composeApp` starts
  the full graph and an up-to-date or cached compilation could otherwise skip the check. The cost: the
  Kotlin compilations of `:composeApp` rerun on each build.
- Platform values: `AppDirectories` and `BuildInfo` (interfaces in `core:common`) are each
  implemented by an annotated class in every platform source set of `:composeApp`. The `:composeApp` module class
  in common code carries the `@ComponentScan`; there is no hand-written module, no `expect`/`actual`
  (KMP-02) and no exception to DI-01.
- This is the undocumented combination noted above. The commit that first starts Koin in `:composeApp`
  proves it on JVM and Android with `BuildInfo`; iOS cannot be linked here.
- On Android the classes take the `Context` from the graph. The Android entry point sets it with
  `androidContext()` from `koin-android` (approved by the owner, 2026-11-25).
- `Dispatchers.*` appear only in the `core:common` DI file; the application scope is created in `:composeApp` (`AppModule`, from C30; ADR 0003, gap 4).
- A definition provides a non-generic named class or interface, never a typealias of a generic type (DI-03; owner, 2026-12-07). Koin keys a definition by the erased class, so two `Store<...>` typealiases replaced each other and a lookup failed with a ClassCastException. Each Store is its own class that implements `StateStore` from `core:mvi` by delegation to a `Store`, and builds its own scope from the injected dispatchers (KT-05): `ShellStore` and, in the debug tools, `CrashBannerStore`. Each Store is annotated `@Single(binds = [])`, so Koin does not also bind it to `StateStore`, whose erased type every Store shares (`AppKoinTest` shows no definition answers to it). Known, harmless limit: a `@Single class Foo<T>` is not caught, because the checks read function return types and lookups of `Store`. Koin would key it by the erased `Foo`, which collides only if two instantiations were defined; the app has no generic definition class, so nothing is affected.

## Proven in C11

- Scanning (D14): the common `@ComponentScan` on `AppModule` in `:composeApp` finds the class of
  each platform source set. JVM: a `jvmTest` starts the application and resolves `BuildInfo` as
  `DesktopBuildInfo`. Android: compiled and assembled; the generated module of the Android
  compilation registers `AndroidBuildInfo`, bound to `BuildInfo`, with its `Context` taken from the
  graph (read in the bytecode). On the owner's phone the app started and showed the demo screen; nothing
  resolves `BuildInfo` yet, so `AndroidBuildInfo` has not been resolved at run time. iOS: main and
  test compilations pass for both targets; nothing ran. The scan registers only `:composeApp`'s own
  classes, not those of the listed modules.
- The flat `@KoinApplication(modules = [AppModule, CommonModule, DemoModule])` starts from one
  internal function, `startAppKoin`. Common code wraps it in one `startFlaremap()`, called by
  desktop `main` before the first window and by the SwiftUI app's `init` (not run). Only Android has a platform file, `startFlaremap(context)` in
  `AndroidStart.kt`, because it needs `androidContext()`; it is called from a new `FlaremapApplication`
  (an `Application`, so a recreated activity does not start Koin twice). The plugin's `startKoin<T>()` must be compiled where the plugin is
  applied, so the shells cannot call it themselves.
- Cross-module binding: `AppDemoNavigation` (`:composeApp`) is bound to `DemoNavigation` and
  `AppNavigator` to `Navigator`; a common test resolves both as single instances, and the desktop
  app shows the demo entry, whose `@KoinViewModel` needs the Processor and so `DemoNavigation`.
- The root composable reads the `Navigator` from the started Koin (`KoinPlatform`), so `App.kt` is a
  composition root on the DI-02 allowlist; tests that start the graph use an isolated
  `koinApplication<FlaremapKoinApplication>()` where they can.
- `strictSafety`, set and locked by `flaremap.composeApp` (owner decision), with a planted
  `@Factory` class in `feature:demo:impl` that needs a type nobody defines:
  0. Baseline: on a build with no change, `feature:demo:impl` compilations are UP-TO-DATE and the
     `:composeApp` ones run again; setting `strictSafety` in a module build file fails configuration
     ("cannot be changed any further").
  1. Added, then removed, with no clean and nothing changed in `:composeApp`: the `feature:demo:impl`
     compilations ran incrementally ("Using Kotlin/JVM incremental compilation"), the JVM, Android and
     iOS simulator compilations of `:composeApp` failed with `KOIN-D001 Missing dependency`, and after
     the removal they passed. Shown with and without the build cache.
  2. With the plant in place and both build directories deleted, the `feature:demo:impl`
     compilations came FROM-CACHE and the three `:composeApp` compilations ran and failed the same
     way. In a green build the `:composeApp` compilations never show UP-TO-DATE or FROM-CACHE.
  3. Cost: every Kotlin compilation of `:composeApp` reruns on every build, main and test, each
     target. With a warm daemon and no change: iosArm64 3.7 s, iosSimulatorArm64 3.6 s, their test
     compilations 3.5 s and 3.4 s, Android 3.1 s, JVM 2.7 s, JVM test 2.3 s, common metadata 1.8 s
     (about 24 s of task time, 9 s wall clock). `:androidApp:assembleDebug` and
     `:desktopApp:compileKotlin` therefore recompile `:composeApp` each time. The configuration cache
     is still reused. Other modules stay incremental.
- `IosBuildInfo` reads `isDebug` from the `FlaremapDebugBuild` key of `Info.plist`, as it reads
  `CFBundleShortVersionString`; Xcode fills the key from the `FLAREMAP_DEBUG_BUILD` build setting,
  YES in the Debug configuration and NO in Release. Only YES is debug; a missing key or any other
  value is not (an iOS test of the parsing compiles here). No experimental API, no opt-in (KT-02),
  no Koin property, so the graph stays fully checked at compile time.
- DI-02 names now include those of `koin-compose-viewmodel`, the `koin-compose` and
  `koin-core-viewmodel` it brings, and `koin-android`, read from their 4.2.2 sources, and `stopKoin`
  from `koin-core`, which was missing. Before they were added, the `androidContext` import and a
  test's `stopKoin` passed unseen. Checked mechanically: an import of each of the 95 public top-level
  names found in those four sources jars was planted, and every one but
  `MissingAndroidContextException` (an error type, not a lookup) is reported. The name list is
  still read from sources by hand, so a later Koin artifact needs the same check.
- The spike end to end: a `jvmTest` starts the app as desktop `main` does (real graph, Swing main
  dispatcher), clicks "Open detail" and "Back", and sees the detail and the start entry in turn; it
  fails when `AppDemoNavigation.openDetail` does nothing.
- Values that no document specified, assumed here for the owner to confirm (PROC-01): `platform` is
  "Android", "Desktop" or "iOS"; `appVersion` is the Android version name, the `jpackage.app-version`
  property on desktop and `CFBundleShortVersionString` on iOS, and an empty string where there is
  none; desktop `isDebug` follows ADR 0003 as changed before C29 (`flaremap.debug` set by the run tasks).

## Done in C15

- The application lists `DataModule` and `LoggingModule`. `AppDirectories` and `ThrowableFrames` each have a scanned
  class in every platform source set (`Android*`, `Desktop*`, `Ios*`). Removing the `@Single` of the desktop
  directories class failed the JVM compilation, and that of the Android frames class the Android compilation, with
  `KOIN-D001 Missing dependency`. A `jvmTest` and an iOS test (compiled only) resolve the scanned classes. The Android
  directories class takes the `Context` through `androidContext()`, like `AndroidBuildInfo`.
- Tests that start the application's graph use annotations only (DI-01; owner, 2026-11-29: "No, annotations
  only"). `TestFlaremapKoinApplication` in `:composeApp` `commonTest` lists the application's modules and then
  `TestDirectoriesModule`, whose `@Single` gives a new test `AppDirectories` per start. Loaded last, it replaces the
  scanned platform class (Koin's default override); compile safety and `strictSafety` accept the second definition.
  Each test checks that the replacement took before anything reads a directory, so no test opens the user's real app
  directory. An architecture test (DI-01) keeps the test application's list equal to the application's plus the test
  module. Planted: listing the test module first failed the four started-app tests and the architecture test; an
  extra module in the test list failed the architecture test.
- Directory locations, assumed for the owner to confirm (PROC-01): Android `filesDir/data` and `filesDir/logs`;
  desktop `%LOCALAPPDATA%\Flaremap` on Windows (local, not roaming, so a roaming profile does not copy health data),
  `~/Library/Application Support/Flaremap` on macOS, `$XDG_DATA_HOME/flaremap` or `~/.local/share/flaremap`
  elsewhere, each with `data` and `logs` below it; iOS `Library/Application Support/data` and `logs`. `data` is
  created when first read (best effort; a failure shows as the database failing to open, `AppError.Storage`), `logs`
  only by the logger. On the JVM, Room also created a missing parent of the database file. If iOS names no
  Application Support directory, its usual place under the home directory is used, so building the graph never
  throws; a directory that cannot be made shows as the database failing to open.
- Backup (owner, 2026-11-29): iOS keeps Application Support in the backup, "Keep in backup", so the data moves to a
  new iPhone; it goes into the user's iCloud or computer backup, which Apple encrypts. Android turns platform backup
  off (D8, C25). The platforms differ because Android can block cloud backup, while iOS cannot keep data in a
  device-to-device move and out of iCloud and computer backups at once.

## Options rejected

- The KSP processor: deprecated, and decided against.
- A hand-written module per platform entry: rejected by the owner in favour of scanning.
- Runtime `verify()` tests: compile safety covers the same ground; a test is added only if the
  plugin reports a graph as not verifiable.

## Consequences

- The first commit that applies the plugin is the Kotlin 2.4.21 proof. A failure stops the work and
  goes to the owner; there is no fallback in this plan.
- The cross-module binding is proven only when `:composeApp` first starts Koin with a feature. Until then
  it is in `docs/UNVERIFIED.md`.
- Native linking cannot run on Windows, so the Kotlin/Native issues stay unverified until a Mac build.
- If scanning does not find platform classes, the documented fallback is an `expect class` module.
  That needs a KMP-02 exception and is taken back to the owner before any code.
- Adding a module means adding one line to the application's module list; forgetting it fails the
  graph check.

## Design check

- Patterns: Factory and Singleton come from the container; Abstract Factory for platform values is
  the per-platform implementation of `AppDirectories`. Service Locator is rejected outside
  composition roots (DI-02).
- SOLID: dependency inversion across modules (interface in `api`, implementation in `:composeApp`);
  constructor injection keeps every class buildable with fakes.
- Clean Architecture: the container is a detail of `:composeApp` and of entry wrappers. No domain type is
  introduced for DI.
