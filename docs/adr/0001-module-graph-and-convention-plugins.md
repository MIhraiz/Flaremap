# 0001: Module graph and convention plugins

- Status: Accepted for the owner decisions (feature `api`/`impl`, `core:*`, `build-logic`, strict
  dependencies, no `core:network` yet). Proposed for the module list, names and plugin set.
- Date: 2026-11-25
- Rules: ARCH-01, MOD-01 to MOD-03, KMP-03, BUILD-01, BUILD-04, BUILD-05, NAV-02, SEC-02, TEST-01.

## Context

The wizard produced `:shared` (all code, iOS framework), `:androidApp` and `:desktopApp`. The
standards require feature `api`/`impl` modules, `core:*` modules, one module that implements every
`<Feature>Navigation`, and configuration only in convention plugins.

## Options

1. Keep `:shared` and split by package. Cheapest, but MOD-01 cannot be enforced by the build.
2. One module per layer (`ui`, `data`). Rejected by `ARCHITECTURE_REFERENCES.md` ("Do not copy").
3. Feature `api`/`impl` plus `core:*`, with a multiplatform `:composeApp` as the composition root and thin
   platform shells.

## Decision

Option 3.

| Module | Holds | May depend on |
|---|---|---|
| `:core:common` | `AppDispatchers`, `AppDirectories`, `BuildInfo`, `Outcome`; `ApplicationScope` from C30 (ADR 0003, gap 4) | nothing |
| `:core:mvi` | `ScreenPhase`, `ScreenError`, `Reducer`; from C29 `Output`, `Processor`, `IntentPolicy`, `StoreConfig`, `StoreLogic`, `Store`, `StoreViewModel` (ADR 0003) | nothing |
| `:core:navigation` | `Navigator`, re-exported `NavKey`; `NavigationSnapshot` when restore is added (then it applies `flaremap.serialization`, C24) | nothing |
| `:core:logging` | `AppLogger`, `LogArchive`, `CrashReport`; Kermit inside | `core:common` |
| `:core:data` | Room database (internal), repositories and shared models (public) | `core:common`; `core:logging` from the first repository that logs |
| `:core:designsystem` | Theme, tokens, motion wrapper, `App*` components, icons, fonts, preview harness, adaptive wrappers | nothing |
| `:core:ui` | `ScreenStateLayout`, `DebouncedTextField`; `CollectEffects` after the gate | `core:designsystem`, `core:mvi` |
| `:core:toast` | `Toast`, `Toaster`, `ToastCenter`, `ToastModule`, `ToastHost`, `PlainToastTimeout`; the queue and timing are internal (ADR 0011) | `core:designsystem` |
| `:core:testing` | Test dispatchers, Store test helper, fakes for `core:*` | `core:common`, `core:mvi`, `core:logging`; `core:data` from P1 D1, for its repository fakes |
| `:feature:<x>:api` | Routes, `<Feature>Navigation`, contract types | `core:navigation`; `kotlinx-coroutines-core` for `Flow` of live read-only values in the navigation interface (owner, 2026-12-03: "Allow it"; ADR 0010) |
| `:feature:<x>:impl` | Screen, ViewModel, Processor, Reducer, entry | own `api`, `core:*` |
| `:composeApp` | Koin application, `AppNavigator`, `App<Feature>Navigation`, `NavDisplay` host, iOS framework | everything above |
| `:androidApp`, `:desktopApp`, `iosApp` | Platform entry point only | `:composeApp` |
| `:architecture-tests` | Konsist tests (JVM) | none (reads sources) |

- `:shared` is renamed to `:composeApp` (owner, 2026-11-25; this ADR first proposed `:app`). The iOS
  framework is named `ComposeApp` (owner, 2026-11-25), so Swift imports `ComposeApp`, and the Gradle path in the Xcode
  build phase changes.
- The project is renamed from Rifq to Flaremap, its final name (owner, 2026-11-26): package root
  `com.raddware.flaremap`, plugin ids `flaremap.*`, the Android applicationId, the desktop packageName, the
  iOS bundle id and PRODUCT_NAME. The iOS framework stays `ComposeApp`.
- `core:common` is new relative to `ARCHITECTURE_REFERENCES.md`: dispatchers, the application scope
  and the sealed result are needed by `core:data` and `core:logging`, which must not depend on each
  other for them.
- `core:data` is one module (database plus repositories). It is split only when a second consumer of
  the raw database appears; that needs a new ADR.
- No `core:network`, no Firebase module, no backup module (SEC-02; nothing in the foundation fetches).
- `Fake<Feature>Navigation` lives in the feature's `impl` `commonTest`; there is no `fake` module.

Convention plugins in `build-logic` (binary plugins, catalog read through `VersionCatalogsExtension`):

| Plugin id | Applies | Used by |
|---|---|---|
| `flaremap.checks` | `checkModuleRules`, `checkBuildFile`, `checkCatalog`, ktlint tasks, `checkDrawables` (passes where a module has no drawable); detekt after its trial; from C34 step 25, on the Android application, the debug-tools guard on its release APK and bundle tasks (ADR 0010) | every module, including the two shells and `:architecture-tests`, and the root project |
| `flaremap.kmp.library` | Kotlin Multiplatform, Android KMP library, targets (android, iosArm64, iosSimulatorArm64, jvm), explicit API, JVM 11, test dependencies, `flaremap.checks` | `core:common`, `core:mvi`, `core:navigation`, `core:logging`, `core:data`, `core:testing` |
| `flaremap.kmp.compose` | `flaremap.kmp.library`, Compose plugins, runtime, foundation, ui, resources, preview tooling, the desktop main dispatcher (KMP-04), Compose UI test setup | `core:designsystem`, `core:ui` |
| `flaremap.composeApp` | `flaremap.kmp.compose`, the static iOS framework `ComposeApp` (KMP-03); from C11 `flaremap.koin` with `strictSafety` set and locked (ADR 0005); from C23 the desktop target alone built and tested on the desktop JDK (the JetBrains Runtime 25, bytecode 25, `jvmTest` with native access; ADR 0002); from C34 step 25 (owner, 2026-12-03, "Build flag, code left out"; ADR 0010, which holds the details): the debug-tools flag `flaremap.debugTools`, on unless set, which adds `src/commonDebugTools/kotlin` or `src/commonNoDebugTools/kotlin` to `commonMain`, a plain detekt run over the one left out, and the guard on the iOS Release frameworks | `:composeApp` |
| `flaremap.koin` | Koin Compiler Plugin, `koin-core`, `koin-annotations`, compile safety on | modules with definitions |
| `flaremap.room` | KSP, Room plugin, schema directory, compiler per target, runtime and bundled SQLite, `room3-testing` for tests, and `checkRoomSchema`, run by `check` rather than before compilation, because KSP exports a new version's schema (C13) | `core:data` |
| `flaremap.serialization` | Kotlin serialization compiler plugin and `kotlinx-serialization-core` as `api` in `commonMain`, always together (owner, 2026-11-26; BUILD-05) | every module that uses serialization: each `api` through `flaremap.feature.api`; `core:navigation` from C24; `:composeApp` through `flaremap.composeApp` from C24 |
| `flaremap.feature.api` | `flaremap.kmp.library`, `flaremap.serialization`, `core:navigation` as `api`; in place (owner, 2026-12-03: "Allow it"; ADR 0010): `kotlinx-coroutines-core` as `api`, the approved version 1.11.0 (ADR 0002; before, 1.9.0 came in transitively through navigation3), so a `<Feature>Navigation` can expose a `Flow` of ids | every `api` |
| `flaremap.architectureTests` | Kotlin JVM, `flaremap.checks`, Konsist and `kotlin-test-junit` for tests, and the files the tests read as inputs of `test` (so no module build file needs `exclude`, BUILD-04) | `:architecture-tests` |
| `flaremap.feature.impl` | `flaremap.kmp.compose`, `flaremap.koin`, own `api`, `lifecycle-viewmodel` and `koin-compose-viewmodel` (from C11); other `core:*` project dependencies are declared by the module | every `impl` |
| `flaremap.desktopApp` | Kotlin JVM, the Compose plugins, `flaremap.checks`, and the desktop JDK (from C23: the JetBrains Runtime 25 as the Kotlin toolchain, Compose's `javaHome` for run and packaging, the launcher of the Hot Reload run tasks, and `--enable-native-access=ALL-UNNAMED` for each; ADR 0002). From before C29 it sets `flaremap.debug=true` on the `run` and hot run tasks only, which desktop `BuildInfo.isDebug` reads (ADR 0003). The JDK is defined once, in `DesktopJdk`, which `flaremap.composeApp` uses too (plan, section 0 item 8); from C34 step 25 the debug-tools guard on every packaging task (ADR 0010) | `:desktopApp` |

`:androidApp` keeps a plain build file and applies `flaremap.checks`; from C23 `:desktopApp` applies
`flaremap.desktopApp`, which applies it, and its build file holds only its dependencies and its application (main
class, distributions);
`:architecture-tests` applies `flaremap.architectureTests`, which applies it. The root project applies it too; every module's compilation runs the check of
the root build file, because the root compiles nothing.

## Consequences

- MOD-01 is checked by `flaremap.checks` from declared project dependencies; a forbidden edge fails the
  build before compilation.
- More modules mean more configuration time; the configuration cache (BUILD-02) covers it.
- `ARCHITECTURE_REFERENCES.md` needs `core:common` added to its module list and "app module" defined
  as `:composeApp`.
- The Xcode build phase edit cannot be run here; it is listed in `docs/UNVERIFIED.md`.

## Amendment: `core:localization` (ADR 0012, owner, 2026-12-10)

One module joins the table of the decision:

| Module | Holds | May depend on |
|---|---|---|
| `:core:localization` | `AppLanguage`, `pick`, `LocalizedText`, `LanguageSource`, the plural and isolate helpers; plain Kotlin, no Compose | nothing in the project (`kotlinx-coroutines-core` for `StateFlow`) |

`core:designsystem` (until now "nothing"), `core:data`, `core:ui`, `core:toast`, every feature `impl` and `:composeApp`
may depend on it; a feature `api` does not. Each module with text also holds exactly one `<Module>Strings` interface, its
English and Arabic objects and a selector (in a feature, in `impl`), and `:composeApp` holds `AppStrings`, which has
exactly one property per module.

## Design check

- Patterns: none needed for the graph itself. Facade is the Kotlin `internal` modifier plus explicit
  API mode (MOD-03); Abstract Factory was rejected because DI already assembles modules.
- SOLID: dependency inversion is the pressure point (features must not see each other); `api`
  interfaces implemented in `:composeApp` answer it. Interface segregation: one navigation interface per feature.
- Clean Architecture: boundaries are Gradle modules. No separate domain module: `core:data` exposes
  repository contracts and models, and a use case is added per feature only where its plan justifies it.

## Amendment: `core:model` (owner, 2026-12-13)

Owner, 2026-12-13: "NiA: add core:model". The people and illnesses features need one mapping from a stored accent and
identity shape to the design system's `AppIdentity`. That mapping belongs in `core:ui`, but `Accent` and
`IdentityShape` were in `core:data`, and `core:ui` → `core:data` is not an edge of this ADR (a review rejected it).
Now in Android (NIA in `ARCHITECTURE_REFERENCES.md`) solves the same problem with `core/model`: a plain Kotlin library
with no project dependencies that holds the model classes used throughout the app; its data layer depends on it, and
its `core:ui` depends on `core:model` and `core:designsystem` (`api`), never on `core:data`.

One module joins the table of the decision:

| Module | Holds | May depend on |
|---|---|---|
| `:core:model` | Plain model types that both the data layer and the UI layer use; no Compose, no storage, no DI | nothing in the project, and no library beyond the standard library |

- Plugin and targets: `flaremap.kmp.library`, like the other pure KMP core modules (`core:common`, `core:mvi`,
  `core:localization`): android, iosArm64, iosSimulatorArm64 and jvm, explicit API. No Compose, Koin, Room or
  serialization plugin.
- Edges: `core:data` → `core:model` (`api`, because its models carry the types); `core:ui` → `core:model` (`api`, for
  the same reason); a feature `impl` and `:composeApp` may use it under their existing rules. A feature `api` stays at
  `core:navigation` only; letting contract types use a model needs its own decision.
- Row changes: the `core:data` row gains `core:model`, keeping `core:common`, `core:logging` from the first repository
  that logs, and `core:localization` (ADR 0012). The `core:ui` row gains `core:model`, keeping `core:designsystem`,
  `core:mvi` and `core:localization` (ADR 0012); it never depends on `core:data`. `flaremap.kmp.library` is used by
  `core:model` too.
- What moves now: `Accent` and `IdentityShape` only, into package `com.raddware.flaremap.core.model`. Their stored keys
  stay in `core:data` as internal mappings, because the text in the database is a storage detail. Any other type moves
  only when a second layer needs it, in the commit that needs it.
- Enforcement: `checkModuleRules` fails when `core:model` declares any project dependency and when `core:ui` declares
  `core:data`; the architecture tests fail when a file of `core:model` imports another project package or Compose, and
  when a file of `core:ui` imports from `core:data` (which would catch a transitive leak the declared edges miss).

Design check:

- Patterns: none needed; the module is a shared kernel of value types. The mapping in `core:ui` is a plain extension
  function per type (Kotlin idiom over an Adapter class).
- SOLID: dependency inversion: data and UI both point at the model instead of UI pointing at data; single
  responsibility: the model knows neither its storage key nor its colours.
- Clean Architecture: `core:model` is the innermost ring here, with no outward edge; it follows NIA's `core/model`
  (plain library, no project dependencies, used by data and UI), not a separate domain module (still none, as above).

Consequence: `ARCHITECTURE_REFERENCES.md` lists the core modules and needs `model` added.
