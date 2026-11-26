# 0005: Koin wiring with the Koin Compiler Plugin

- Status: Accepted for Koin 4.2.2 with annotations through `io.insert-koin.compiler.plugin` 1.2.3 on
  Kotlin 2.4.21. Accepted for platform values by scanning, with no hand-written module (owner, plan D14).
  Proposed for the rest of the wiring. `koin-android` 4.2.2 approved by the owner on 2026-11-25.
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
- `Dispatchers.*` appear only in the `core:common` DI file; the application scope is created in `:composeApp` after the gate (ADR 0003, gap 4).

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
