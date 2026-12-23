# Phase 3: infrastructure plan

- Date: 2026-11-25 (revised after review and after the owner's answers the same day). Status:
  approved by the owner on 2026-11-25; Phase 4 has started. What is still open is listed in
  section 0.
- Decisions are in `docs/adr/0001` to `0009`. Unproven items are in `docs/UNVERIFIED.md`.
- Scope: build logic, core modules, wiring, checks, the Store-gap demo and the proof slice. No P1
  feature, no navigation shell, no network module, no Firebase, no backup.

## 0. Owner answers and what is still open

Answered on 2026-11-25 and recorded in the ADRs:

- All 17 versions asked for are approved (ADR 0002, approvals on record).
- D1 to D5 and D7 to D9 as recommended. D6: a theme setting ships in P1. D11: no font files now.
  D12, D14, D15, D16: decided differently from the recommendation; see section 15. D13: themed
  images come from the theme, like colours.

Also answered on 2026-11-25:

- `io.insert-koin:koin-android` 4.2.2 is approved (ships, Android only). Purpose: `androidContext()`,
  so annotated Android classes can receive the `Context` (D14). It brings `appcompat` 1.7.1,
  `activity-ktx`, `fragment-ktx` and `lifecycle-viewmodel-ktx` into the Android app as transitive
  dependencies. Used from C11.
- Theme at start: no first-frame hold, no timeout, no pre-draw listener. The theme starts as System;
  `:composeApp` collects the stored setting and the theme provider updates everything when it changes. A
  failed read leaves System. Accepted cost: a brief flash at cold start when the saved choice
  differs from the system. To revisit if it is noticeable on a device.
- Unreadable logging setting with an early-crash record: keep the single record, offer nothing, and
  decide at the next launch where the setting is readable (C16).
- Crash coverage is deliberately limited. The handler catches uncaught Kotlin and Java exceptions
  (Kotlin exceptions on iOS). Native crashes, Swift and signal crashes, ANRs, system kills and some
  out-of-memory failures are not caught. The owner accepted this for now. A launch marker and Android
  exit reasons were declined for now; revisit if needed.
- The plan is approved. Phase 4 has started.

Still open:

1. **D10** (report repository name): pending; gates nothing here.
2. Closed: the six Store gaps. Owner decision at the gate, 2026-12-02: the candidate for all six, fail fast in
   debug builds only (ADR 0003, "Gate decision"; MVI-07 to MVI-12). Changed by the owner the same day: no fail fast
   in the app, debug builds included ("never to crash"); fail fast is for tests only (MVI-08).
3. Closed: the owner accepted the Android version moves that `navigation3-runtime` brings (section 3, notes)
   on 2026-11-25: `androidx.lifecycle`, `navigationevent` and `navigationevent-compose`.
4. Closed: where the approved `kotlinx-serialization-core` 1.13.0 is declared. Owner decision,
   2026-11-26: a convention plugin `flaremap.serialization` applies the Kotlin serialization compiler
   plugin and adds the library to `commonMain` as `api`, always together. `flaremap.feature.api` applies
   it from C10; `core:navigation` applies it in C24. `checkModuleRules` fails a module whose sources
   name serialization without it; `checkBuildFile` fails a module build file that contains the word
   "serialization" other than in `id("flaremap.serialization")` (BUILD-05; ADR 0001, 0004, 0009). What
   these text checks miss is listed in `UNVERIFIED.md`.
5. Closed: the owner accepted the move of `atomicfu` from 0.28.0 to 0.32.1 on iOS, which
   `kotlinx-coroutines-core` 1.11.0 requires (2026-11-26).
6. Closed: the serializers module and `flaremap.serialization` on `:composeApp` come in C24, as this
   plan and ADR 0001 say (the C11 brief was wrong).
7. Closed: the owner accepted all transitive artifacts and version moves measured in C11 (section 3,
   notes) on 2026-11-26.
8. Decided (owner, 2026-11-26): option (b). Until then desktop `BuildInfo.isDebug` comes from the
   absence of `jpackage.app-version` (ADR 0003). A small convention plugin for `:desktopApp` sets the
   property on its run task, before the Store uses `failFast` (C29). C23 created it as `flaremap.desktopApp`
   (review, 2026-11-30) for the desktop JDK only (ADR 0001, ADR 0002). Done before C29 (2026-12-02): it sets
   `flaremap.debug=true` on the `run` and hot run tasks only, and `DesktopBuildInfo` is a debug build only when that is
   `true`, so any other launch is a release build (ADR 0003).
   Window (owner, 2026-12-02): `:desktopApp`'s `Main.kt` also sets the initial window, 1280 x 800dp centred, with a
   400 x 600dp minimum (the owner's decision is "1280 x 800, centred"; shrinking to the screen's usable area and capping the minimum to it are a main-session choice, 2026-12-02, for the owner to confirm; `DESIGN_SYSTEM.md` section 10). The sizes and the fitting rule
   are `AppWindowDefaults` in `core:designsystem` (UI-01), tested there; `:desktopApp` has no test setup. The owner
   check is DR13 in `UNVERIFIED.md`.
9. Accepted (owner, 2026-11-26), time-boxed to C27: the demo placeholder screens break A11Y-01 (no
   48dp tap targets before the design system, C19), MVI-14 (`DemoDetailScreen` takes a route value; no
   State before the Store work) and UI-07 (no previews before C19). C27 removes the detail placeholder and
   gives the demo screen State, design-system components and its four previews. Done in C27: `DemoDetailRoute`,
   `openDetail`, `DemoDetailScreen` and the placeholder `DemoProcessor`, `DemoViewModel` and `DemoIntent` are gone;
   the navigation tests use a test route (ADR 0004).
10. Closed (owner, 2026-11-26): the owner ran the desktop app and the Android app on a phone (Xiaomi,
   Android 16); both started and showed the demo screen. The owner accepts this as the C11 run, and accepts
   the D14 spike on Android on that start plus the `AndroidBuildInfo` registration read in the bytecode;
   `BuildInfo` itself has not been resolved on Android (`UNVERIFIED.md`). The placeholders got
   `safeDrawingPadding()` after the first run drew under the status bar.
11. Follow-up (owner, 2026-12-02): a lost write failure shows a toast with Retry once the toast library lands; the
   reporter is the hook (`lostWriteReporter` in `:composeApp`, given to `ApplicationScope` as `onLostFailure`; ADR
   0003, gap 4). Until then it is logged. The owner supplies the toast details later.
   Owner, 2026-12-03 (ADR 0010, "Owner answers"): the lost-write reporter does not feed the debug crash banner, which
   shows only crashes and Store failures. The app is local-only, so these are database writes; for any later remote
   work the owner's caveat applies: a request already sent may still succeed, so its toast cannot be certain. That a
   cancelled Room write is never applied, which the owner takes as known, is unverified (`UNVERIFIED.md`).
12. Follow-up (owner, 2026-12-02): when the user leaves a screen while its ViewModel-scope work is still running,
   show a confirmation dialog ("something is still running and will be cancelled"); that is the preferred flow,
   otherwise an error message, and never a crash. It needs a dialog design. Work that must outlive the screen uses
   `ApplicationScope` (MVI-11). Owner, 2026-12-03: "We should tell the user if he leaves the save will fail so it
   needs a confirmation dialog. and if he choose to leave we show toast of failure but we can't be 100% sure since
   the API request is already out unless if we are talking about a DB write which we know for sure will fail, however
   as I said before it could be done on global scope with retry toast cta." So: the dialog says the save will fail if
   the user leaves; if the user leaves anyway, a failure toast shows (waits for the toast library, item 17). That a
   cancelled Room write is never applied, which the owner takes as known, is unverified (`UNVERIFIED.md`); the
   dialog's and the toast's wording wait for that proof.
13. Closed (owner, 2026-12-02: "record, keep running, banner"): a debug desktop build no longer ends the process after
   recording an uncaught crash; no build does (`DesktopCrashHook`, ADR 0008). Follow-up: a visible error banner in
   debug builds, designed in design brief step 20 (`docs/plans/2026-11-30-design-briefs.md`).
14. Follow-up (2026-12-02), delivered with the debug banner: a window-root `WindowExceptionHandlerFactory` in
   `:desktopApp` that records a crash in the Compose window and keeps the window open. Until then Compose's default
   handler shows an error dialog with the raw message, closes the window and the app exits (`exitApplication`), in
   every build, although `DesktopCrashHook` itself never ends the process. The factory is `@ExperimentalComposeUiApi`;
   the one `@OptIn` it needs at the window root is approved as a KT-02 exception (owner, 2026-12-02). It is built with
   the debug banner, after the results of design brief step 20; that commit adds the exception to KT-02's rule text
   and Check column and allowlists the one window-root file in the KT-02 architecture test.
   Withdrawn and superseded (owner, 2026-12-03: "remove it totally lets just be same as mobile"; ADR 0010): no
   `WindowExceptionHandlerFactory` is written, in `:desktopApp` or anywhere, and KT-02 gets no exception or allowlist
   entry for one. A crash inside the desktop window shows Compose's default error dialog and the app closes, in every
   build. The dialog shows the raw message, which is not masked. Asked "Today, without it, a crash inside the desktop
   window shows Compose's own error dialog with the raw error text (it may contain private details), then closes the
   app. Phones just close. Which?", the owner answered "Keep Compose's dialog"; SEC-01 names that dialog as its one
   exception. Such a crash does not reach the debug banner.
15. Follow-up (2026-12-02): guard against a second open or back in a later frame (double tap); `Once` only covers
   the same event (the proof slice's `Open` and `Back`, C34).
16. Follow-up (owner, 2026-12-02): a dev settings screen is required. It replaces the gap demo as the developer
   screen, is debug-only and is reached through the hidden easter egg; release builds can neither include nor reach
   it. A later plan designs it. The release cut is the debug-tools build flag of ADR 0010 (owner, 2026-12-03: "Build
   flag, code left out"), built first for the crash banner.
17. Follow-up (owner, 2026-12-03): the toast library. In the owner's words: "note that we have toasts designed in
   the design folder if you need to implement their UI and I'll provide more details about our toasts library, we
   will build it as a separate module that will be injected to the root module of the app so every module will have
   access to it. remind me to provide the technical implementation details when we need them". It is a separate
   module injected into the app's root module, so every module can use it; its UI is design step 17
   (`docs/designs/toasts/`). Before it is planned, ask the owner for the technical implementation details. Waiting
   on it: the proof slice's E4 and E5 toasts (`docs/designs/proof-slice/REVIEW-21.md`) and the lost-write Retry
   toast (item 11). To settle with those details: DS 11's toast close button "always on desktop", which conflicts
   with UI-09 (a control may not appear by platform or density).

## 1. Blockers and contradictions found

1. **AGP 9.5.2 cannot be used as is.** It needs Gradle 9.6.0 or newer (wrapper is 9.5.1), and Kotlin
   2.4.21 is documented only up to AGP 9.3.1. Decided: AGP 9.3.3, no wrapper change (ADR 0002, D7).
2. **In-app dark mode and `drawable-dark` cannot both work.** Theme-qualified resources follow the
   system theme, and the only override uses a deprecated internal API. Decided (D13): no theme
   qualifiers; themed images are read from the theme (ADR 0007). `DESIGN_SYSTEM.md` section 8.3 is
   updated to match.
3. **Room's migration test helper needs a second `expect`**; allowed by the owner (D5, ADR 0006).
4. **Koin Compiler Plugin 1.2.3 is unverified on Kotlin 2.4.21** (its list ends at 2.4.20; it warns
   and continues). C08 proves it, including a test that starts Koin. Kotlin 2.5 is not an escape
   route: the plugin's tracker reports a crash on it.
5. `SPEC.md` C1 says "Uses ScreenPhase (Loading, Content, Refreshing)"; the locked decision has
   Loading, Empty, Error, Content. `DESIGN_SYSTEM.md` section 2 says phones first, then desktop;
   `SPEC.md` says all three together. `DESIGN_SYSTEM.md` names specific design and coding tools,
   against PROC-09.
6. The generated manifest has `allowBackup="true"` with no rules, which copies health data to the
   platform's cloud backup (SEC-02, I1). Decided (D8, owner, 2026-11-28): "When users transfer their
   phones they need their data with them so I'll respect that however we need to have this written
   in the privacy policy." No cloud backup; device-to-device transfer stays on. `allowBackup="false"`
   would also disable the transfer on some devices, so C25 keeps it `true` and sets the rules.
   iOS differs (owner, 2026-11-29, "Keep in backup"): Application Support stays in the backup so
   the data moves to a new iPhone, which puts it into the user's iCloud or computer backup
   (Apple-encrypted); iOS cannot separate a device move from those backups (ADR 0005).
7. NAV-03 lets only a Processor navigate, but the navigation shell belongs to no feature. Not in
   this plan; the first P1 feature plan must answer it.

## 2. Module graph

```mermaid
flowchart TD
    AND[":androidApp"] --> APP[":composeApp"]
    DESK[":desktopApp"] --> APP
    IOS["iosApp (Xcode)"] --> APP
    APP --> FI[":feature:x:impl"]
    APP --> FA[":feature:x:api"]
    FI --> FA
    FI --> UI[":core:ui"]
    FI --> DATA[":core:data"]
    FA --> NAV[":core:navigation"]
    UI --> DS[":core:designsystem"]
    UI --> MVI[":core:mvi"]
    DATA --> COM[":core:common"]
    LOG[":core:logging"] --> COM
    TEST[":core:testing"] --> COM
    TEST --> LOG
    TEST --> MVI
    ARCH[":architecture-tests"] -.reads sources.-> APP
```

`:composeApp` and every `impl` may use any `core:*`; only the edges that define the layering are drawn.
Module contents and the convention plugins are in ADR 0001. Package root: `com.raddware.flaremap`, then
the module path (`core.mvi`, `feature.demo.impl`);
`:composeApp` uses the package root itself.

Rules enforced by `checkModuleRules` (MOD-01, MOD-02, DI-01, BUILD-03, BUILD-05):

- `feature:x:impl` depends on `feature:x:api` and `core:*` only.
- `feature:x:api` depends on `core:navigation` only and applies no Compose or Koin plugin.
- `core:*` depends on `core:*` only; only `:composeApp` depends on an `impl`.
- A module with Koin annotations applies `flaremap.koin`; kapt is never applied.
- A module that uses `@Serializable` or `kotlinx.serialization` applies `flaremap.serialization`.

## 3. Version catalog

Every version was checked on 2026-11-25 against Maven metadata (Maven Central, Google Maven). Each
is the highest stable version, with three kinds of exception, all named in the table: pre-releases
the owner approved by name; AGP, held at 9.3.3 while 9.5.2 exists (ADR 0002); and the Gradle wrapper,
left at 9.5.1 while 9.9.2 exists. "In project" means the wizard already added it at that version.
Ships = packaged in the app. Approvals are recorded in ADR 0002 before the commit that uses them.

| Artifact | Version | Purpose | Ships | Status | First used |
|---|---|---|---|---|---|
| Kotlin (Gradle plugin, multiplatform, compose compiler) | 2.4.21 | Language | yes | In project | |
| Gradle wrapper | 9.5.1 | Build | build-time | In project; not changed | |
| Android Gradle plugin | 9.3.3 (from 9.1.1) | Android build | build-time | Approved 2026-11-25 | C02 |
| Compose Multiplatform (plugin, runtime, foundation, ui, resources, tooling) | 1.12.2 | UI | yes | In project | |
| `compose.desktop.currentOs` (`org.jetbrains.compose.desktop:desktop-jvm-*`, brings Skiko) | 1.12.2 | Running Compose UI tests on the JVM target | test only in libraries (already ships in `:desktopApp`) | Approved 2026-11-25 | C05 |
| `org.jetbrains.compose.ui:ui-test` | 1.12.2 | Compose tests | test only | Approved 2026-11-25 | C05 |
| `org.jetbrains.kotlinx:kotlinx-coroutines-swing` | 1.11.0 | Desktop main dispatcher (KMP-04) | yes | In project | |
| `org.jetbrains.kotlinx:kotlinx-coroutines-core` | 1.11.0 | Coroutines, declared directly for the first time | yes | Approved 2026-11-25 | C03 |
| `org.jetbrains.kotlinx:kotlinx-coroutines-test` | 1.11.0 | `runTest` | test only | Approved 2026-11-25 | C04 |
| `io.github.ktlint.core:ktlint-cli` | 2.0.0-ALPHA-5 | Formatting | build-time | Approved | C06 |
| `com.lemonappdev:konsist` | 0.18.1 | Architecture tests | test only | Approved | C07 |
| `kotlin-test`, `kotlin-test-junit` | 2.4.21 | Assertions; runner for `:architecture-tests` | test only | In project | |
| `io.insert-koin:koin-core`, `koin-annotations` | 4.2.2 | DI; brings `koin-core-annotations` 4.2.2 and, from `co.touchlab`, `stately-concurrency`, `stately-concurrent-collections` and `stately-strict` 2.1.0 | yes | Approved, with the artifacts they bring (owner, 2026-11-25) | C08 |
| `io.insert-koin.compiler.plugin` | 1.2.3 | Koin Compiler Plugin | build-time | Approved; unproven on 2.4.21 | C08 |
| `androidx.navigation3:navigation3-runtime` | 1.2.2 | `NavKey`, entries | yes | Approved 2026-11-25 | C09 |
| `org.jetbrains.kotlinx:kotlinx-serialization-core` | 1.13.0 | Route serialization | yes | Approved 2026-11-25 | C10 |
| `org.jetbrains.kotlin.plugin.serialization` | 2.4.21 | `@Serializable` routes | build-time | Approved 2026-11-25 | C10 |
| `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel` | 2.11.0 | ViewModel without Compose | yes | Approved 2026-11-25 | C11 |
| `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose`, `lifecycle-runtime-compose` | 2.11.0 | ViewModel, lifecycle | yes | In project, transitive since the wizard, at 2.11.0 since C11; `lifecycle-runtime-compose` is declared in `core:ui` in C31: owner, 2026-12-02 (declared in `core:ui` for `CollectEffects`) | C31 |
| `io.insert-koin:koin-compose-viewmodel` | 4.2.2 | `koinViewModel`, `@KoinViewModel` support | yes | Approved 2026-11-25 | C11 |
| `io.insert-koin:koin-android` | 4.2.2 | `androidContext()` for annotated Android classes (D14); brings `appcompat` 1.7.1, `activity-ktx`, `fragment-ktx`, `lifecycle-viewmodel-ktx` | yes (Android) | Approved 2026-11-25 | C11 |
| `org.jetbrains.androidx.navigation3:navigation3-ui` | 1.2.0 | `NavDisplay` | yes | Approved 2026-11-25 | C11 |
| `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-navigation3` | 2.11.0 | ViewModel per entry (NAV-05) | yes | Approved 2026-11-25 | C11 |
| `dev.detekt` | 2.0.0-alpha.6 | Static analysis; trial passed (ADR 0009) | build-time | Approved | C12 |
| `io.nlopez.compose.rules:detekt` | 0.6.8 | Compose rules | build-time | Approved | C12 |
| `com.pinterest.ktlint:ktlint-cli`, `io.nlopez.compose.rules:ktlint` | 1.8.0, 0.6.8 | Fallback if detekt fails | build-time | Approved as fallback only | C12 |
| `com.google.devtools.ksp` | 2.3.14 | Room code generation | build-time | Approved 2026-11-25 | C13 |
| `androidx.room3:room3-runtime`, `room3-compiler`, plugin `androidx.room3` | 3.0.3 | Database | yes (compiler and plugin build-time) | Approved | C13 |
| `androidx.room3:room3-testing` | 3.0.3 | Migration tests | test only | Approved 2026-11-25 | C13 |
| `androidx.sqlite:sqlite-bundled` | 2.7.1 | `BundledSQLiteDriver` | yes | Approved 2026-11-25 | C13 |
| `co.touchlab:kermit`, `kermit-io` | 2.2.0 | Logging | yes | Approved | C14 |
| `org.jetbrains.kotlinx:kotlinx-io-core` | 0.9.3 | Reading the log, writing the crash marker | yes | Approved 2026-11-25; `kermit-io` was built on 0.8.0; C14 proved the pair (0.9.3 resolves on every target and the writer writes on the JVM), so the fallback 0.8.2 is not needed | C14 |
| `org.jetbrains.compose.material3:material3` | 1.12.0-alpha03 | Material 3 Expressive | yes | Approved | (in project) |
| `org.jetbrains.compose.material3.adaptive:adaptive` | 1.3.0 | Window size class | yes | Approved 2026-11-25 | C20 |
| `org.jetbrains.compose.material3.adaptive:adaptive-navigation3` | 1.3.0 | List-detail scenes | no: test only since C23b (owner, 2026-11-30), when the project's own list-detail scene replaced the library's; kept in `commonTest` of `core:designsystem` for the canary `LibraryListDetailCanaryTest` (ADR 0004) | Approved 2026-11-25 | C20 to C23b |
| `org.jetbrains.compose.material3.adaptive:adaptive-layout` | 1.3.0 | The list-detail scaffold under the project's own scene (ADR 0004) | yes | Approved 2026-11-30; in the app since C20 through `adaptive-navigation3` (ADR 0002) | C23b |
| `org.jetbrains.androidx.savedstate:savedstate-compose` | 1.4.0 | Saving the back stack (D3) | yes | Approved 2026-11-25; declared in C24 (owner, 2026-11-30), which moved no resolved version | C24 |
| `androidx.activity:activity-compose` | 1.13.0 | Android entry | yes | In project | |
| `org.gradle.toolchains.foojay-resolver-convention` | 1.0.0 | JDK toolchain | build-time | In project | |

Notes:

- `build-logic` compiles against the Gradle plugins above at the same versions; no extra approval.
- Transitive, shipped, not declared: `kotlinx-datetime` (0.7.x, from `material3` and `kermit-io`),
  `androidx.graphics:graphics-shapes` 1.1.0 (from `material3`), `navigationevent` (`window-core` is declared by `core:designsystem` from C20).
- Room, measured in C13 and accepted by the owner on 2026-11-26. Shipped (all targets): `room3-common` 3.0.3,
  `androidx.sqlite:sqlite` and `sqlite-async` 2.7.1, `androidx.annotation:annotation` 1.9.1 and
  `androidx.collection:collection` 1.5.0; on Android also `sqlite-framework` 2.7.1, `annotation-experimental` 1.5.0
  and `org.jspecify:jspecify` 1.0.0; on iOS also `sqlite-framework` 2.7.1. Test only (from `room3-testing`):
  `room3-migration` 3.0.3, `kotlinx-serialization-json` and `kotlinx-serialization-core` 1.8.1; on the JVM `junit`
  4.13.2 and `hamcrest-core` 1.3; on iOS `okio` 3.17.0 and `kotlinx-serialization-json-okio` 1.8.1.
- detekt, measured in C12, build-time only, accepted by the owner on 2026-11-26: the plugin brings
  `io.github.detekt.sarif4k:sarif4k` 0.6.0; the `detekt` configuration resolves about 25 `dev.detekt`
  2.0.0-alpha.6 modules (`detekt-cli`, `detekt-core`, the rule sets, reports and the Kotlin analysis API),
  `kotlin-compiler`, `kotlin-reflect`, `kotlin-stdlib`, `kotlin-script-runtime` and `kotlin-build-tools-api`
  2.4.10, `kotlinx-coroutines-core` 1.8.0 to 1.9.0 and 1.10.2-intellij-1, `kotlinx-serialization-core` and
  `kotlinx-serialization-json` 1.11.0, `poko-annotations` 0.23.1, `snakeyaml-engine` 2.10, `caffeine` 2.9.3 and
  `org.jetbrains:annotations` 23.0.0; `detektPlugins` adds `io.nlopez.compose.rules:common-detekt` 0.6.8. They
  run in an isolated class loader of the detekt task and never reach the app.
- `navigation3-runtime` 1.2.2, measured in C09 with a temporary dependency from `:composeApp`: on JVM and
  iOS it adds only itself to the app. On Android it also moves the `androidx.lifecycle` artifacts from
  2.9.4 to 2.10.0 and, in `:androidApp`, `navigationevent` and `navigationevent-compose` from 1.0.0 to
  1.1.1. Compose stays at 1.12.2. The lifecycle move is measured with `navigation3-runtime` alone; the
  approved lifecycle 2.11.0 artifacts are expected to overtake it (from metadata, unproven until C11).
  The owner accepted these moves on 2026-11-25 (section 0).
  The moves reach the app in C11.
- The demo feature, measured in C10 with a temporary dependency from `:composeApp` (removed again), gives
  `kotlinx-serialization-core` 1.13.0 on JVM, Android and both iOS targets, by conflict resolution over
  the 1.7.3 that Compose and `navigation3-runtime` bring; nothing forces it. New in the app besides the
  above: `koin-core`, `koin-annotations`, `koin-core-annotations` 4.2.2 and the three `stately` 2.1.0
  artifacts (all approved with Koin). Version moves besides the accepted ones: `kotlinx-coroutines` from
  1.9.0 to the approved 1.11.0 on Android and iOS, and on iOS `atomicfu` from 0.28.0 to 0.32.1 (brought
  by `kotlinx-coroutines-core` 1.11.0). The owner accepted the `atomicfu` move on 2026-11-26 (section 0, item 5).
- Measured in C11 (the first commit where the app depends on the demo, Koin, Navigation 3 UI and the
  ViewModel artifacts), against the C10 head: on Android, androidx `navigation3-ui` resolves to 1.2.2
  (raised from 1.2.0 by the `navigation3-runtime` 1.2.2 constraint), the androidx lifecycle
  artifacts end at 2.11.0 (from 2.9.4) and `navigationevent` and `navigationevent-compose` at 1.1.1;
  `kotlinx-coroutines` 1.11.0 and `kotlinx-serialization-core` 1.13.0 everywhere; Compose stays at
  1.12.2. Not named by any approval so far: on JVM and iOS the JetBrains lifecycle artifacts move
  from 2.9.6 to 2.11.0 and JetBrains `savedstate` and `savedstate-compose` from 1.3.6 to 1.4.0 (the
  version approved for C24), on all three platforms. New artifacts besides the approved ones:
  `koin-compose` and `koin-core-viewmodel` 4.2.2 (from `koin-compose-viewmodel`), the JetBrains
  `lifecycle-viewmodel-compose` and `lifecycle-viewmodel-savedstate` 2.11.0, androidx
  `lifecycle-viewmodel-navigation3` 2.11.0 (which the JetBrains one redirects to), and on Android
  `fragment` 1.8.9, `lifecycle-livedata` and `lifecycle-livedata-core-ktx` 2.11.0, the JetBrains
  `navigationevent-compose` 1.1.0, and with `appcompat` 1.7.1: `appcompat-resources` 1.7.1,
  `cursoradapter`, `customview`, `drawerlayout`, `loader` and `viewpager` 1.0.0, `emoji2-views-helper`
  1.4.0, `resourceinspection-annotation` 1.0.1, `vectordrawable` and `vectordrawable-animated` 1.1.0.
  For the owner (section 0, item 7).
- Measured in C14 (`core:logging` with `kermit`, `kermit-io` 2.2.0 and `kotlinx-io-core` 0.9.3): `kermit-io`
  asks for `kotlinx-io-core` 0.8.0 and gets 0.9.3 on JVM, Android and iosArm64. New in the app: `kermit-core`
  2.2.0 and `kotlinx-io-bytestring` 0.9.3 (from `kotlinx-io-core`; approved by the owner on 2026-11-28). Already
  listed or approved: `kotlinx-datetime` 0.7.0 and the three `stately` 2.1.0 artifacts. `kotlinx-coroutines`
  stays 1.11.0 and iOS `atomicfu` 0.32.1; nothing from androidx comes with it on Android.
- Measured in C20 (`./gradlew :composeApp:dependencies` for `jvmRuntimeClasspath`, `androidRuntimeClasspath` and
  `iosArm64CompileKlibraries`, before and after; accepted by the owner on 2026-11-30, "Accept all"). (A) What
  `core:designsystem` brings once the app depends on it (it reached `main` with C22): `material3` 1.12.0-alpha03,
  `material-ripple` 1.12.0-beta01, `graphics-shapes` 1.1.0 and, on the JVM, `ui-backhandler` 1.12.2; `kotlinx-datetime`
  moves from 0.7.0 to 0.7.1 (JVM, iOS); on Android the androidx `material3` moves from 1.3.1 to 1.5.0-alpha22 and
  `material-ripple` from 1.7.0 to 1.12.0-beta01, and `material-icons-core` leaves the app. (B) What `adaptive` and
  `adaptive-navigation3` 1.3.0 add on top: themselves, `adaptive-layout` and `adaptive-navigation` 1.3.0 (on Android
  both the JetBrains and the androidx copies), `window-core` 1.5.0 (JetBrains everywhere, androidx on JVM and iOS),
  and on Android `annotation-experimental` 1.5.0 to 1.5.1. `core:designsystem` then declares two of them itself, which
  it uses directly: `navigation3-ui` 1.2.0 as `api` (its scene strategies are in the module's public API) and
  `org.jetbrains.androidx.window:window-core` 1.5.0 (new catalog entry) as `implementation`; the same three reports
  showed no change from that.
- Removed in C01 as unused: `appcompat`, `core-ktx`, `espresso-core`, `androidx.test.ext:junit`,
  `junit`. `androidx.test:runner` goes in C05 with the device-test setup. `minSdk` becomes 30.
- Not added: Turbine, `kermit-test`, `koin-compose-navigation3`, Ktor, DataStore,
  multiplatform-settings, `kotlinx-datetime` as a direct dependency, font files, any icon or
  mocking library.

## 4. Core contracts

Signatures are proposals to compile, not compiled code. All library modules use explicit API mode.

### `core:common` (C03, DI file in C08)

```kotlin
public interface AppDispatchers {
    public val main: CoroutineDispatcher
    public val default: CoroutineDispatcher
    public val io: CoroutineDispatcher
}
public interface AppDirectories { public val data: String; public val logs: String }
public interface BuildInfo { public val isDebug: Boolean; public val appVersion: String; public val platform: String }

public sealed interface Outcome<out T> {
    public data class Success<out T>(val value: T) : Outcome<T>
    public data class Failure(val error: AppError) : Outcome<Nothing>
}
public sealed interface AppError {
    public data object NotFound : AppError
    public data object Invalid : AppError
    public data object Storage : AppError
    public data object NotAvailable : AppError
    public data object Unexpected : AppError
}
```

`kotlin.time.Clock` is provided by the DI file (KT-05, KT-07): `Clock.System` as a `@Single` in `CommonModule`,
added in C14 with its first user. `NotAvailable` is the common answer
for a missing platform capability (ARCH-02). The application scope, the fix for gap 4, is
`ApplicationScope`, added in C30 (ADR 0003). If `StartFollower.follow()` moves to it, it must stay on the main
thread, or `causeChanges` must become atomic (S1189).

### `core:mvi`

Before the gate (C17): `ScreenPhase`, `ScreenError`, `Reducer`. After the gate (C29): `Output`,
`Processor`, `Store`, `StoreConfig`, `StoreFailure`, `StoreLogic`, `IntentPolicy`, `StoreViewModel`. See ADR 0003.

### `core:navigation` (C09; snapshot in C24)

`Navigator` with one back stack. See ADR 0004.

### `core:designsystem` (C18 to C20)

`ThemeSpec`, `ThemeMode`, `AppTheme`, tokens, `AppMotion`, `App*` components, `AppIcons`, the
preview providers and `AppPreview`, then `AppWindowSize`,
`AppPaneRole`, `rememberAppSceneStrategies`. See ADR 0007. First components: `AppText`, `AppButton`,
`AppIcon`, `AppScaffold`, `AppTextField`, `AppProgressIndicator`, `AppSwitch` (the demo needs it).
Others arrive with the screen that needs them.

### `core:ui` (C21; effect collector in C31)

```kotlin
@Composable
public fun ScreenStateLayout(
    phase: ScreenPhase,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    loading: @Composable () -> Unit = { DefaultLoading() },
    empty: @Composable () -> Unit = { DefaultEmpty() },
    error: @Composable (ScreenError) -> Unit = { DefaultError(it, onRetry) },
    content: @Composable (isRefreshing: Boolean) -> Unit,
)

@Stable
public class InputSync { public val isSettled: Boolean }
@Composable public fun rememberInputSync(): InputSync

@Composable
public fun DebouncedTextField(
    value: String,                      // the text held in State
    onValueChange: (String) -> Unit,    // called after TextInputDebounce
    sync: InputSync,
    label: String,
    modifier: Modifier = Modifier,
    onSubmit: (() -> Unit)? = null,     // keyboard action; ignored while not settled
)
```

- The `when` over `ScreenPhase` has no `else` (UI-06). The loading slot appears after
  `LoadingIndicatorDelay` (proposed 300 ms), so a fast load shows nothing.
- `DebouncedTextField` keeps its own text, fills it from `value` once, and copies it to State with
  `snapshotFlow`, `collectLatest` and `delay(TextInputDebounce)` (proposed 300 ms). No preview
  `debounce` operator. A submit button is enabled only when `sync.isSettled` and State is valid (UI-12).
- Default slot strings are resources in this module, English and Arabic (UI-03).
- As built in C21 (ADR 0003): the three slots are one `ScreenStateSlots` value, and `onSubmit` moved to
  `rememberInputSync(onSubmit)`, because detekt fails six or more parameters.

### `core:logging` (C14)

Typed events, no free text from callers; exception messages kept with emails and numbers masked (owner,
2026-11-28). See ADR 0008, which lists the contract as built. C14 holds all of the module's logic: `AppLogger`
behind the three-state `LogControl` gate (unknown with a 200-entry buffer, unreadable, on, off), `LogArchive`,
`CrashReport` and its redacted text, the synchronous crash marker written and read with `kotlinx-io`,
`CrashRecorder.record(throwable)` (writes only while the state is unknown, unreadable or on), `CrashReports`
(`pending()`, `dismiss()`, D16), the masker, `ThrowableFrames` (stack frames per platform, implemented in
`:composeApp` from C15) and `CrashIssueLink` (the issue address; repository in the constructor, not in Koin
until D10, tests only). `LoggingModule` provides the definitions; `:composeApp` lists it from C15.

### `core:data` (C13)

`AppDatabase` (internal), `SettingsStore` and `SettingKey`. See ADR 0006.

The KT-02 allowlist entry for Room's database constructor file records the exact suppression ID it needs, and
the KT-02 architecture test checks the annotation's arguments against it, not only the count, because detekt's
`ForbiddenSuppress` matches exact names only (C12, ADR 0009).

### `core:testing` (C04, grows with each core module)

`TestAppDispatchers(scheduler)` in C04; `RecordingLogger` in C14; the Store test helper in C32.
Feature fakes (`Fake<Feature>Navigation`) stay in the feature's `commonTest`.

## 5. Koin wiring

See ADR 0005. In short:

1. Each module with definitions: one `@Module @ComponentScan` class.
2. `:composeApp`: one `@KoinApplication(modules = [...])` listing them flat, started from each platform entry.
3. A Processor asks for `<Feature>Navigation` in its constructor. `:composeApp` declares
   `App<Feature>Navigation(navigator)`, which Koin binds to the interface. The graph is checked when
   `:composeApp` compiles. C11 proves this across modules.
4. ViewModels use `@KoinViewModel`; route arguments use `@InjectedParam`; only the entry wrapper
   calls `koinViewModel()`.
5. Platform values (`AppDirectories`, `BuildInfo`) are annotated classes in the platform source sets
   of `:composeApp`, found by scanning. No hand-written module and no DI-01 exception (D14). C11 proves
   that a common `@ComponentScan` finds them, with `BuildInfo` as the first case.

## 6. Navigation 3

See ADR 0004. Multiplatform availability was verified today: all four artifacts publish Android,
desktop JVM, iosArm64 and iosSimulatorArm64, and Navigation 3 is stable.

| Topic | Android | Desktop | iOS |
|---|---|---|---|
| `NavDisplay`, scenes, entry-scoped ViewModels | Compiles and runs here | Compiles and runs here | Compiles as a library at best; runs only on a Mac |
| Back | System back through `NavDisplay` | Window close; Escape unverified | Swipe-back, unverified |
| Back stack after process death | Depends on D3 | None (cold start) | None found in the documentation |
| Route serialization | Explicit registration | Explicit registration | Explicit registration (required) |

- One back stack. `SPEC.md` gives P1 three top-level destinations, so P1 will need a stack per
  destination, but only once the shell exists. That is added by the first P1 feature plan, not here.
- Adaptive scenes (C20): `:composeApp` passes `rememberAppSceneStrategies()` (list-detail and dialog) to
  `NavDisplay`; an entry declares `AppPaneRole.list()` or `.detail()` as metadata. The proof slice
  uses list and detail, so adaptive layout is exercised from the first screens (SPEC J2, UI-09).
- Transitions: C11 turns `NavDisplay` transitions off explicitly, because `AppMotion` does not exist
  yet and the library default would animate regardless of reduced motion. C23 wires them to
  `AppMotion`, with a test that reduced motion gives a cross-fade and full motion gives the
  spatial transition (A11Y-06). Done in C23 (owner, 2026-11-30): a full-width push with full motion, a
  cross-fade with reduced, both ways; ADR 0004.

## 7. Theme scaffolding

See ADR 0007.

- Colours, type, shape and spacing from `DESIGN_SYSTEM.md` sections 3 to 6; severity, sleep and
  accent colours through composition locals; `severityBand` unit-tested for 0 to 10; a contrast test
  over the token pairs (A11Y-02).
- One `ThemeSpec` value holds every token (colours, typography, shapes, spacing). `AppTheme` takes
  it as a parameter with the project's spec as default. Nothing else is abstracted. It keeps a
  later user-chosen theme or font possible without building it now.
- Theme mode: System, Light or Dark from the stored setting, default System. The theme starts as
  System. `:composeApp` collects the stored setting and the theme provider updates everything when it
  changes. A failed read leaves System. There is no first-frame hold, no timeout and no pre-draw
  listener. Accepted cost: a brief flash at cold start when the saved choice differs from the
  system; revisit if it is noticeable on a device.
- Motion: `AppMotion` is part of C18, before the progress indicator (C19). Navigation has no
  transitions from C11 until C23 connects them to `AppMotion`. `:composeApp` reads reduced motion per platform and passes it to `AppTheme`.
  C23 (owner, 2026-11-30): reduced is the Motion setting (System, Reduced, Full; default System) with the device's
  value under System; the desktop reads it through the JDK's foreign function API, so the desktop target and app
  run on JDK 25 (ADR 0002, ADR 0007).
- Right-to-left: start and end only (UI-05); layout direction comes from the locale; directional
  icons mirror in code; strings have `values-ar` from the first string
  (superseded by ADR 0012, 2026-12-10: texts are Kotlin strings objects per language, and the layout direction
  comes from the app language).
- Previews: parameter providers give light, dark, 200% font and right-to-left for a screen's primary
  state and light and dark for its other states (ADR 0007, D15).
- Fonts: the default font family through the one typography definition in the spec (D11). No font
  files. Since 2026-11-30 the fonts are bundled and the theme applies them (D11 revised). The type scale (sizes, weights, line heights) is the one in `DESIGN_SYSTEM.md` section 4.
- Drawables: SVG to vector XML into `composeResources/drawable`, checked by `checkDrawables`.
- Dark override: `AppTheme(darkTheme = ...)` is the only switch. Colour schemes are the project's own
  light and dark definitions. Themed images follow the same switch: `AppTheme.images` is the light
  or dark image set, so a multi-colour drawable always matches the app's theme, not the system's
  (D13). The image set class arrives with the first themed image; none exists in this plan.

## 8. Tests and the Store harness

See ADR 0009 and ADR 0003.

- Common tests in `commonTest`, run on JVM (`jvmTest`) and iOS, not on Android. A test that needs
  one platform lives in that platform's test source set (D12). Fakes only;
  `runTest` with `TestAppDispatchers` from C04 onward (TEST-02).
- Compose UI tests run on the JVM target; C05 proves that with one test of the root, before any
  component is written.
- `core:designsystem`: 48dp minimum target per interactive component (A11Y-01), semantics per custom
  component (A11Y-03), `AppMotion` with reduced motion on and off (A11Y-06), each component at 200%
  font scale and in right-to-left (A11Y-05, UI-05).
- `core:ui`: one test per phase of `ScreenStateLayout` (MVI-03), the same at 200% font scale and
  right-to-left, "submit disabled until typed text reaches State" and "failed save keeps input" (UI-12).
- `core:logging` (C14): the masker; redaction tests through the real Kermit writer, the crash marker, the
  report text and the issue address; one test per row of the state table; the crash record of D16 (written
  while unknown or unreadable, none when off, deleted unseen when off, kept when unreadable, offered when on).
  `:composeApp` (C16): the platform crash hooks end to end, with the same redaction checks (ADR 0008).
- `:composeApp`: the theme starts as System; a failed read stays System; a stored or changed value is
  applied when it arrives.
- `:composeApp`: Navigator called from a non-main test dispatcher (NAV-04); Koin resolves a feature's
  navigation interface; route round trip with every route registered (C24); a desktop smoke test
  that uses the main dispatcher (KMP-04).
- Harness tests (after the gate, in `core:mvi` `commonTest`, against the real Store), named as in
  the standards: "processor throws", "processor throws, next intent reduces", "reducer throws",
  "effect without collector is delivered once, not replayed", "cancel mid-save, write completes",
  "repeated observe intent, one subscription", "dispatch after cancel does nothing", plus "starts
  from a non-default state" (MVI-13).
- Every Reducer gets a table test (MVI-06); every Processor a test using its fake navigation.

## 9. Static checks

See ADR 0009. `flaremap.checks` is applied by every convention plugin, and directly by `:androidApp`,
`:desktopApp` and the root project (C05), and by `:architecture-tests` (C07) through `flaremap.architectureTests`,
which also sets the test inputs so no module build file needs `exclude` (BUILD-04); no module is without it.

| Task | Rules | Added |
|---|---|---|
| `checkModuleRules` | MOD-01, MOD-02, DI-01, BUILD-03, BUILD-05, KMP-04 (JVM target of a Compose module has the swing dispatcher), DATA-03 (Room use or the KSP or Room plugin without `flaremap.room`); reads the module sources for DI-01, BUILD-05 and DATA-03 | C03; DI-01 in C08; BUILD-05 in C10; DATA-03 in C13 |
| `checkBuildFile` | BUILD-01, BUILD-04 (no check configuration or disabling in a module), BUILD-05 (no serialization plugin or library declared by hand), DATA-03 (no Room or KSP declared by hand), DI-01 (no Koin compiler setting in a build file), KMP-03, KT-02 | C03; DI-01 in C08; BUILD-05 in C10; DATA-03 in C13 |
| `checkCatalog` | TEST-01 (no mocking artifact), UI-04 (no icon artifact), SEC-02 (no network or reporting artifact) | C03 |
| `ktlintCheck`, `ktlintFormat` | formatting | C06 |
| Konsist tests | see ADR 0009 | C07, C28, C33 |
| detekt (`detektAll`) | detekt and compose-rules; settings in `build-logic/detekt.yml` (ADR 0009) | C12 |
| `checkRoomSchema` | DATA-03 (schema directory exists, JSON for the current version of each `@Database` present, export not turned off); registered by `flaremap.room` and run by `check`, not before compilation, because KSP exports a new version's JSON | C13 |
| `checkDrawables` | UI-04 (literal values, naming) | C19 |

## 10. iOS on a Windows machine

Can be proven here:

- Common code compiles for the JVM and Android targets.
- Possibly: `compileKotlinIosSimulatorArm64` and `compileKotlinIosArm64` produce libraries. Kotlin's
  host table allows Apple targets on Windows "only without cinterop dependencies". Whether this
  project's dependencies pass is tested in C03 and the result is written to `UNVERIFIED.md`.

Cannot be proven here, each listed in `UNVERIFIED.md` as "needs a Mac":

- Linking the `ComposeApp` framework, the Xcode build phase after the rename, running the app.
- iOS tests, including the migration test on the simulator.
- Koin on Kotlin/Native at link time, the crash hook, file locations, fonts, swipe-back.

Rule for the work: iOS source sets are written and kept compiling as far as the host allows; no
commit claims iOS behaviour.

## 11. Migration from the wizard project

Each step leaves `:androidApp:assembleDebug` and `:desktopApp:compileKotlin` passing.

1. C01: `minSdk` 30, unused catalog entries removed.
2. C02: AGP change (D7).
3. C03, C04: `build-logic`, `core:common` and `core:testing` are added beside the wizard modules.
4. C05: `:shared` becomes `:composeApp` (settings, the two shells, the Gradle path in the Xcode build
   phase, README). In the same commit the generated sample is removed, because the checks that
   follow would fail on it: `App`, `Greeting`, `Platform` and its `expect`/`actual` (KMP-02), the
   sample drawable, the four generated tests (one common, three in platform source sets, TEST-01),
   and the Material import (UI-02). `:composeApp` gets `flaremap.composeApp`; the shells get `flaremap.checks`. The root
   composable becomes an empty surface built from foundation only, with one Compose UI test.
5. C06 onward: nothing generated is left; every module is added under the checks.

## 12. Risk spikes

Each spike is the first kept commit of the thing it proves, not throwaway code (PROC-06). All of
them are done by C13, before the logging, design-system and UI modules.

| Risk | Commit | Pass means | If it fails |
|---|---|---|---|
| AGP 9.3.3 with Kotlin 2.4.21 | C02 | Android and desktop build | Try 9.3.1, then keep 9.1.1; record in ADR 0002 |
| Convention plugins with the Android KMP plugin; iOS compile on Windows; AGP warning without host tests | C03 | `core:common` builds for JVM and Android; iOS result recorded | Stop; escalate |
| Compose UI tests on the JVM target | C05 | One test of the root passes | Stop; escalate (test strategy changes) |
| ktlint 2.0.0-ALPHA-5 | C06 | Check passes on real code | Ask the owner (1.8.0 is approved as fallback) |
| Koin plugin on Kotlin 2.4.21 | C08 | Definitions compile on all local targets and a JVM test starts Koin and resolves one | **Stop and ask the owner. No downgrade.** |
| Navigation 3 with a DI-owned stack on Compose 1.12.2; Koin binding across modules | C10, C11 | A Processor in `feature:demo:impl` navigates through an interface implemented in `:composeApp`; desktop and Android run it | Stop; escalate |
| A common `@ComponentScan` finding annotated classes in platform source sets (D14) | C11 | `BuildInfo` resolves on JVM and Android | Stop; the `expect class` module fallback needs a KMP-02 exception and the owner's approval |
| detekt alpha on this setup | C12 | Runs on modules with composables, with compose-rules | Do not commit it; wire the approved ktlint fallback; record in ADR 0009 |
| Room 3 on all targets, common migration test harness | C13 | KSP runs per target; the harness test passes on JVM | Stop; escalate with the error |

C13 proves the migration test harness (create version 1 from the exported schema and reopen it with its
rows). It does not prove a migration, because version 1 has nothing to migrate from, and it does not
validate, because the helper validates only when it migrates. Opening with the current database and
validating come with the first version bump and its first real migration test.

## 13. The Store-gap demo

`feature:demo` exists from C10 as two placeholder routes whose only behaviour is "open detail" and
"back", driven by a Processor written against the sketch contract. C27 removes the detail
placeholder and `openDetail` (a placeholder cannot pass the screen rules added in C28);
`DemoNavigation` keeps `back`, with no caller from C27 until C34 (main-session choice, 2026-12-01): the demo's
"Leave" calls `GapLab.leave()` instead. C26 and C27 turn it into the demo,
shown in the desktop app (`:desktopApp:run`) and on Android.

- One screen, a switch between "sketch" and "candidate", a "fail fast" switch, and one button per gap:
  1. Processor throws: the sketch Store's scope dies. The demo gives it an exception handler that
     shows "Store stopped: <exception type>" instead of closing the app, and every later button
     does nothing. Candidate shows a failure and keeps working.
  2. Reducer throws, then another intent: sketch stops updating. Candidate with "fail fast" off
     keeps the old state, reports the failure and still counts; with "fail fast" on it stops with a
     visible failure, which is what a debug build would do (ADR 0003).
  3. Save reads the form: sketch cannot (it saves the snapshot carried in the intent, shown stale);
     candidate reads current State.
  4. Save then leave: a "leave" button cancels the Store; the screen shows whether the fake
     repository finished the write. The candidate's longer-lived scope exists only inside the demo.
  5. Same intent twice, and two conflicting intents: sketch shows two subscriptions and the wrong
     final value; candidate shows one and the right order.
  6. Must-see output sent as an Effect: an "undo" offer is emitted while the collector is stopped,
     then the Store is recreated. The sketch delivers it late or never, and with two collectors
     only one gets it. Candidate holds the offer in State and clears it with an acknowledging
     Intent; a harmless Effect (a tick) is still delivered once.
     Decided in C26 (2026-12-01; accepted with the gate, 2026-12-02): the demo runs this sequence as written, recreating the
     Store from its last State (MVI-13). The sketch reports "never arrived, tick 0"; the candidate
     reports the offer held until acknowledged and tick 0, because the tick still in the old Store's
     channel is lost with it, which is right for an Effect that is safe to lose (MVI-10). The tick
     delivered once and not replayed is its own test. The hand-off's "tick 1" was the designer's own
     wording; the screen's candidate line reads tick 0.
     What the demo shows and what only tests show: the lab's case 6 button shows "never arrived" (sketch)
     and "held until acknowledged" (candidate); `GapLab.sendTick()` sends a harmless tick while the
     collector runs, so the screen can show a tick delivered once. "Late", "with two collectors only
     one gets it" are shown only in `SketchStoreTest`, and "delivered once, not replayed" only in
     `CandidateStoreTest`, unless C27 adds them to the screen.
- The same cases exist as passing tests in `feature:demo:impl` `commonTest`: sketch tests assert the
  faulty behaviour, candidate tests assert the fixed one. No test is left failing.
- The screen has the four previews (UI-07).
- The owner then decides MVI-07 to MVI-12 per gap (ADR 0003 lists the options). Decided at the gate,
  2026-12-02: the candidate for all six gaps ("yes use the candidate"), and fail fast in debug builds only
  (`BuildInfo.isDebug`), never in release ("go with your recommendations"). The main-session choices left for
  the owner to confirm (the case 6 sequence above; `failureOutput` as a `Processor` default member and no
  `startIntents` on the candidate Store, ADR 0003; the C27 screen as built, section 14) are accepted with the
  gate, not confirmed separately. ADR 0003, "Gate decision". Fail fast was changed by the owner the same day:
  none in the app, debug builds included (MVI-08).

**Depends on that decision:** C29 (`Output`, `Processor`, `Store`, `StoreViewModel`), C30
(application scope and writes that must finish), C31 (effect collector), C32 (Store test helper),
C33 (Konsist checks for MVI-07, MVI-09, MVI-12), C34 (proof slice).

**How undecided parts stay out:** before the gate, `Output`, `Processor`, `Store`, any
application scope and any effect collector exist only inside `feature:demo:impl`, which nothing
depends on except `:composeApp`. `core:*` holds only `ScreenPhase`, `ScreenError` and `Reducer` from the
MVI contract.

## 14. Commit sequence

Roles: SE = senior engineer, E = engineer. A reviewer checks every commit against `standards.md`
before it is made. All commits are on `main`, Conventional Commits, one logical change each.

Every commit also runs `:desktopApp:compileKotlin`, `ktlintCheck` for the modules it touches (from
C06) and `:architecture-tests:test` (from C07). "Needs" lists what is still outstanding for the commit after the owner's answers of 2026-11-25; a
commit does not start without it.

| # | Commit | Narrowest verification | Role | Needs |
|---|---|---|---|---|
| C01 | `chore(build): set minSdk 30 and drop unused catalog entries` | `:androidApp:assembleDebug` | E | none |
| C02 | `build(agp): move to 9.3.3` | `:androidApp:assembleDebug`, `:shared:jvmTest` | SE | none |
| C03 | `build(build-logic): add convention plugins and core:common` | `:core:common:jvmTest`, `checkModuleRules`, `checkBuildFile`, `checkCatalog`, its Android and iOS compile tasks | SE | none |
| C04 | `feat(testing): add core:testing with test dispatchers` | `:core:testing:jvmTest` | E | none |
| C05 | `refactor(composeApp): rename shared to composeApp and remove the generated sample` | `:composeApp:jvmTest`, `:androidApp:assembleDebug` | SE | none |
| C06 | `build(checks): add ktlint task` | `:core:common:ktlintCheck`, `:composeApp:ktlintCheck` | SE | none |
| C07 | `test(arch): add Konsist module and first rules` | `:architecture-tests:test` | SE | none |
| C08 | `build(koin): add Koin convention plugin and core:common definitions` | `:core:common:jvmTest` (starts Koin, resolves a definition), its Android and iOS compile tasks | SE | none |
| C09 | `feat(navigation): add navigator contract` | `:core:navigation:jvmTest` | SE | none |
| C10 | `feat(demo): add feature plugins and placeholder demo feature` | `:feature:demo:impl:jvmTest` (Processor navigates through `FakeDemoNavigation`) | SE | none |
| C11 | `feat(composeApp): add Koin application, navigator and navigation host (transitions off)` | `:composeApp:jvmTest` (also resolves the scanned `BuildInfo`), `:androidApp:assembleDebug`, run desktop and Android once; the `strictSafety` proofs below | SE | none |
| C12 | `build(checks): add detekt with compose rules` | detekt tasks on `:composeApp` and `:feature:demo:impl` | SE | none |
| C13 | `feat(data): add core:data with Room and the migration test harness` | `:core:data:jvmTest`, `:core:data:checkRoomSchema`, `:core:data:compileCommonMainKotlinMetadata` (a call that exists on every platform but not in common code passes the target compilations), its Android and iOS compile tasks | SE | none |
| C14 | `feat(logging): add core:logging with typed events and redaction tests` | `:core:logging:jvmTest`, `:core:logging:compileCommonMainKotlinMetadata`, its Android and iOS compile tasks (main and test); `:core:common:jvmTest` and `:core:testing:jvmTest` (`Clock` and `RecordingLogger`) | SE | none |
| C15 | `feat(composeApp): wire storage and logging with platform values` | `:composeApp:jvmTest` (an opted-out start and a failed setting read both write nothing), `:androidApp:assembleDebug` | SE | none |
| C16 | `feat(composeApp): add crash handler and early-crash record` | `:composeApp:jvmTest` | SE | none |
| C17 | `feat(mvi): add screen phase, screen error and reducer` | `:core:mvi:jvmTest` | SE | none |
| C18 | `feat(designsystem): add theme spec, tokens, theme and motion` | `:core:designsystem:jvmTest` | SE | none |
| C19 | `feat(designsystem): add first components, icons and preview providers` | `:core:designsystem:jvmTest`, `:core:designsystem:checkDrawables` | SE | none |
| C20 | `feat(designsystem): add window size and pane roles` | `:core:designsystem:jvmTest`, `:composeApp:jvmTest` | SE | none |
| C21 | `feat(ui): add screen state layout and debounced text field` | `:core:ui:jvmTest` | SE | none |
| C22 | `feat(composeApp): apply the theme setting` | `:composeApp:jvmTest`, run desktop and Android once | SE | none |
| C23 | `feat(composeApp): apply reduced motion and navigation transitions at the root` | `:composeApp:jvmTest` (transition test for reduced motion on and off), run desktop once | SE | none |
| C23b | `feat(designsystem): animate the detail pane in the list-detail scene` (owner, 2026-11-30: "Both ways, custom"; ADR 0004, "Detail pane motion"): the project's own list-detail scene in `core:designsystem`; the detail slides and fades in from the end and back out, cross-fades with reduced motion, and takes focus when it opens; `adaptive-layout` 1.3.0 declared in the catalog (ADR 0002) | `:core:designsystem:jvmTest`, `:composeApp:jvmTest`, Android and iOS compiles of both, `:architecture-tests:test` | SE | none |
| C24 | `feat(composeApp): save and restore the back stack` | `:composeApp:jvmTest`, `:core:navigation:jvmTest` | SE | none |
| C25 | `fix(android): turn off cloud backup and keep device transfer` | `:androidApp:assembleDebug` | E | none |
| C26 | `feat(demo): add sketch and candidate stores for the six gaps` | `:feature:demo:impl:jvmTest` | SE | none |
| C27 | `feat(demo): add the gap demo screen and previews, remove the detail placeholder` | `:feature:demo:impl:jvmTest`, run desktop once | SE | none |
| C28 | `test(arch): add MVI, navigation and UI rules` | `:architecture-tests:test` | E | none |
| | **Gate: owner watches the demo and decides MVI-07 to MVI-12**. Done, 2026-12-02: the candidate for all six gaps, fail fast in debug builds only (ADR 0003); changed by the owner the same day: no fail fast in the app (MVI-08) | | | |
| C29 | `feat(mvi): add output, processor, store and store view model` | `:core:mvi:jvmTest` | SE | gate |
| C30 | `feat(common): add application scope for writes that must finish` | `:core:common:jvmTest`, `:core:data:jvmTest` | SE | gate (gap 4) |
| C31 | `feat(ui): add effect collector` | `:core:ui:jvmTest` | E | gate (gap 6) |
| C32 | `feat(testing): add store test helper` | `:core:testing:jvmTest` | E | gate |
| C33 | `test(arch): add processor and store rules` | `:architecture-tests:test` | E | gate |
| C34 | `feat(proof): turn the demo into the two-screen proof slice` | `:feature:demo:impl:jvmTest`, `:feature:demodetail:impl:jvmTest`, `:composeApp:jvmTest`, `:androidApp:assembleDebug` | SE | gate |
| C35 | `docs: update unverified list and architecture documents` | none (docs) | E | owner-approved edits |

- C11 applies `flaremap.koin` in `flaremap.composeApp`, which also sets and locks `strictSafety` (ADR 0005). It proves
  that adding and removing an annotated class in a module that does not start Koin is picked up
  incrementally, and that a missing definition fails the `:composeApp` compilation on an up-to-date and on
  a cached build. Done: results and cost in ADR 0005. On Android the owner ran the app once
  on a phone; it started and showed the demo screen (§0 item 10). And the demo screens are foundation-only placeholders
  without the 48dp target of A11Y-01 until C27 replaces them with design-system components.
- C19 lands without real icons (owner, 2026-11-29): the components, the preview providers and `AppPreview`, an
  empty `AppIcons` and `checkDrawables`, plant-tested on temporary drawables that were removed. The owner makes the
  icons from the brief `docs/designs/briefs/2026-11-29-icons.md`; they land in a later commit with their export in
  `docs/designs/icons/` and a mirroring test on the real directional icons. Until then `AppIcon` mirroring is
  tested with a painter drawn in the test. The progress indicator is "Expressive + pulse" (owner, 2026-11-29;
  `DESIGN_SYSTEM.md` section 7).
- C14 builds all of `core:logging`'s logic, including the crash record and `CrashRecorder` (owner, 2026-11-28).
  C15 lists `LoggingModule` in `:composeApp`, adds the `ThrowableFrames` platform classes (JVM and Android from
  `Throwable.stackTrace`; iOS from `getStackTrace()`, with `-opt-in=kotlin.experimental.ExperimentalNativeApi` set
  for the iOS compilations of `flaremap.composeApp` only, approved by the owner on 2026-11-28, KT-02) and drives
  `LogControl` from the stored setting. C16 adds only the platform crash hooks, which call `CrashRecorder`, and
  their end-to-end tests in `:composeApp`.
- C24 applies `flaremap.serialization` to `core:navigation` for `NavigationSnapshot`. The `:composeApp`
  code that composes the routes into one serializers module imports `kotlinx.serialization`, so BUILD-05
  fails `:composeApp` until it applies `flaremap.serialization` as well; `flaremap.composeApp` applies it
  in C24 (ADR 0001).
- C27 builds the screen on C26's `GapLab` (`feature:demo:impl`, package `gap`), which reports typed data in
  `GapReport` that the screen maps to its strings (UI-03):
  - "Leave" (case 4) calls `GapLab.leave()`, which cancels the Store and opens a fresh one in place, so the screen
    can show whether the write finished. Calling `DemoNavigation.back` instead would close the screen before it shows
    the result.
  - The ViewModel gives the lab its scope (the ViewModel scope) and an `ApplicationScope` that outlives it (a
    `SupervisorJob` scope; the fake write repository must outlive the Store for case 4).
  - When either switch changes, the ViewModel calls `close()` on the lab and builds a new one with the new
    `GapSetup`.
  - Nothing reports that a case is running, which the design hand-off's progress indicator needs; C27 adds it or
    drops the indicator.
  - Case 6's candidate line reads tick 0 (section 13). `GapLab.sendTick()` is there if the screen shows a delivered
    tick; C27 decides whether it gets a control.
  - As built in C27, accepted with the gate, 2026-12-02 (design: brief 18 hand-off, read from the
    design pack):
    - Running signal: no progress indicator; a case still under way reads "Running" in its status line (the line is a
      polite live region), and case 4 reads "Writing · press Leave" and "Still writing after leaving". Only case 4
      outlasts `LoadingIndicatorDelay`. Lines come from observed facts (a save or value write still pending, the write
      cancelled, finished or running), so no line shows a result before it is reached.
    - The counter is the number of presses of the case's button since the Store was last opened fresh; the frames'
      counters follow no single rule.
    - Case 6 has two more tonal buttons, "Send tick" (`GapLab.sendTick()`) and "Acknowledge" (enabled only while the
      offer is held); the design has none, and without "Acknowledge" the candidate's offer could not be cleared.
    - Deviations from the design, because `DESIGN_SYSTEM.md` and `core:designsystem` win: no top bar with `ic_back`
      (there is no top-bar or icon-button component; the title is a `titleLarge` heading); the switch rows are
      `AppSwitch`, 48dp and growing, not 56dp; no 560dp centred column on desktop (no token for it; the column uses
      the screen margin); the "Off runs the sketch" line sits under the Candidate switch in `onSurfaceVariant`.
    - "Try again" on the screen-state error slot rebuilds the lab with the same switches (the demo has no error
      phase; the slot is never empty, MVI-03).
    - The switches stay enabled when the Store stopped: switching is how a stopped Store is replaced.
    - Approved by the owner, 2026-12-02 (UI-13): the step-18 gap demo layout with the deviations above ("it is
      okay for now"). After review the case buttons are `OnCardAppButton` (`surface` on the card's
      `surfaceContainer`, `DESIGN_SYSTEM.md` section 3.2), the gaps inside a card are 8dp as in the frames, and
      only cases 4 and 6 have a second button row.
- Superseded (owner, 2026-12-02: "Lets remove the gap demo now and go with 1 [the proof list becomes the start route]. But add to the project backlog a dev settings screen is required"; the backlog item is plan section 0, item 16): the gap demo, its `sketch` and `candidate` packages, tests, previews and Koin bindings are
  deleted in the step that lands the proof list screen, which then becomes the start route. Earlier:
  The gap demo stays (owner, 2026-12-02: "the dev setting screen should stay in the debug mode and will be accessible
  via hidden easter egg we will do later on"). It becomes a developer screen in debug builds only, reached through a
  hidden entry that a later plan designs; until then `DemoRoute` stays the start route. Release builds must neither
  include it nor be able to reach it; this is enforced when the entry is built (`BuildInfo.isDebug` exists, ADR
  0003), and is in `docs/UNVERIFIED.md` until then. This supersedes the deletions below for `feature:demo` and for
  the `sketch` and `candidate` packages the screen runs on; whether the screen keeps them or is rebuilt on the decided
  contract after the gate is for the owner to confirm.
- C34, non-UI part (2026-12-02; the screens wait for design brief step 20, owner, UI-13): `feature:demodetail` (`api`:
  `DemoDetailRoute(itemId)`, `DemoDetailNavigation`; `impl`: State, Intent, Partial, Reducer, Processor, policy,
  `DemoDetailViewModel` with the route's id as an injected parameter, a sample source, its Koin module and its entry
  as the detail pane); in `feature:demo` the list (`DemoListRoute`, `DemoListViewModel`, effect `ItemGone`, a sample
  source, its entry as the list pane, collecting effects) and `DemoNavigation.openDetail` again, implemented in
  `AppDemoNavigation`; `AppDemoDetailNavigation`; both registered for saving and in the Koin application. Both
  sample sources hold the same three ids, because an `impl` may not depend on another. A load that fails while content is shown keeps it
  (MVI-02) and emits the safe-to-lose effect `LoadFailed` (both screens; the detail's entry collects its effects too).
  Tests on `StoreHarness` with the recording fakes; each of 13 plants failed a test. The entries show nothing until the screens land; then
  `DemoListRoute` becomes the start route and the gap demo is deleted (owner, 2026-12-02), as a separate step.
- Superseded by the non-UI split above, whose screens wait on design brief step 20 (UI-13). Earlier:
  C34 adds `feature:demodetail` with a complete screen (State, Reducer, Processor, previews),
  restores `openDetail`, navigates from the Processor through `DemoNavigation` (whose `back` has no caller from C27
  until then), keeps `FakeDemoNavigation` (unused by tests from C27 until then) and has the four previews per screen.
  It no longer deletes the `sketch` and `candidate` packages: the gap demo, which stays as a debug-only developer
  screen, runs on them (owner, 2026-12-02, above).
  If the owner chooses to rebuild the gap demo on the decided contract (open, above), its lab collection moves into
  the screen, with case 6 driving a lifecycle owner; `CandidateStoreTest` also uses the demo's `collectEffects`.
- Still in force (owner, 2026-12-02): `feature:demodetail` is deleted in the commit that adds the first P1 feature
  pair.
- Superseded for `feature:demo` (owner, 2026-12-02: "Lets remove the gap demo now and go with 1 [the proof list becomes the start route]. But add to the project backlog a dev settings screen is required"): the gap demo goes in the
  step that lands the proof list screen, and the developer screen becomes the dev settings screen (section 0, item
  16). Superseded earlier text: "`feature:demo` stays as the developer screen (owner, 2026-12-02)".
- C34, remaining work (2026-12-03): the build order after the design reviews (`docs/designs/proof-slice/REVIEW.md`
  section 8 and `REVIEW-21.md` section 8) and ADR 0010, which decides the mechanisms. Each line is one commit with
  its narrowest check (PROC-05, PROC-06); what a step cannot prove goes to `UNVERIFIED.md` in that commit. The final
  strings of `REVIEW-21.md` section 2 are used from the start. Phone and tablet sizes (Default density) first.

  Contracts, before any screen:
  1. `build`: `flaremap.feature.api` declares `kotlinx-coroutines-core` as `api` (ADR 0001; owner, 2026-12-03:
     "Allow it"). Check: `:feature:demo:api:checkModuleRules`, `:feature:demo:api:compileKotlinJvm`.
  2. `core:mvi`: `ScreenError.Specific` (ADR 0010, decision 2). Check: `:core:mvi:jvmTest`.
  3. `core:ui`: public `ErrorState` with its action, and the helper that builds an error slot for a feature's
     failure type, with a test per branch. Check: `:core:ui:jvmTest`.

  Design system, Default density, each with tests and previews (`REVIEW.md` section 7). Check for 4 to 7:
  `:core:designsystem:jvmTest`.
  4. `AppTopBar` and `AppIconButton` (c1, c2; the desktop tooltip waits for step 36).
  5. `AppListRow` with the selected pill and the leading letter circle (c3, c4).
  6. `AppCard`, at most 720dp wide at the start of its pane (c5, n3).
  7. `AppUpdatingPill` (c7).
  7a. The focus-ring and colour test helpers copied into `TopBarTest` (step 4), `ListRowTest` (step 5), `CardTest`
      (step 6) and `UpdatingPillTest` (step 7)
      (`CHANNEL_TOLERANCE`, `isNear`, `ringIsDrawn`, and `fromStart` and `fromEnd`) move to `ComponentTestSupport.kt`,
      shared with `FoundationComponentsTest`, in their own small commit. The shared `isNear` takes a tolerance
      parameter: antialiased edges such as the ring need about 0.06, while flat fills need 0.01, because neighbouring
      tokens differ by about 0.024 (`ListRowTest`). Check: `:core:designsystem:jvmTest`.
  8. The list-detail scene (c9): placeholder slot, list pane width, margins and gap from tokens, and the read that
     tells a list it sits beside a detail (ADR 0010, decision 1). Check: `:core:designsystem:jvmTest`,
     `:composeApp:jvmTest`. The scene supplies the margin around each pane; a pane's own content (the top bar,
     rows, card) keeps 16dp inside the pane edge (owner, 2026-12-03, "Follow the frames"; `REVIEW.md` d10). The
     scene also decides who consumes the side system-bar insets on two panes: today each pane's `AppTopBar` pads
     for both sides (`UNVERIFIED.md`).
  9. Escape closes the open detail through the scene's back event (L6); the order with the banner and the record is
     finished in step 34. Check: `:core:designsystem:jvmTest`, `:composeApp:jvmTest`.
  10. The one-pane push per `DESIGN_SYSTEM.md` section 7 (b9), checked against the C23 push. Check:
      `:composeApp:jvmTest`.

  Logic, on `StoreHarness`. Check, unless a step names more: the feature's own `:feature:demo:impl:jvmTest` or
  `:feature:demodetail:impl:jvmTest`.
  11. Sample data: `DemoItem.line`, the five ids in both sources, one item without text (L1). Check: both features'
      tests.
  12. The list's source as a stream, collected by `Load` and `Retry` under `Latest`; a fake source that emits a
      shorter list proves a removed item leaves the list (L11; ADR 0010).
  13. The list's specific failure: `DemoListFailure`, a Reducer test per kind (L7).
  14. The detail's specific failures: `DemoDetailFailure`, Empty as "found, no text", `Removed` for a missing item,
      a Reducer test per kind (L2, L7).
  15. The list's notices as State: `DemoListNotice { ItemGone, RefreshFailed }`, `DismissNotice`, cleared only by
      `DismissNotice` and `Retry`; the Effect type and the entry's `CollectEffects` go (L8). Check: the list's
      tests and `:architecture-tests:test` (an entry with no Effect type).
  16. The detail's notice as State: `DemoDetailNotice { RefreshFailed }`, the same way (L8). Check: the detail's
      tests and `:architecture-tests:test`. Nothing draws a notice until the toast library exists.
  17. The open item: `DemoNavigation.openItemId`, `AppDemoNavigation` deriving it from the back stack,
      `ObserveOpenItem`, `openItemId` in State; with the test that has no Compose host and the restored-stack case
      in `SavedBackStackTest` (L4). Check: `:feature:demo:impl:jvmTest`, `:composeApp:jvmTest`.
  18. The Konsist check for `*Navigation` members (NAV-02): only functions or `Flow`s of ids or primitives. Check:
      `:architecture-tests:test`.
  19. Opening an item while a detail is open replaces it (L5). Check: `:composeApp:jvmTest`.

  Screens:
  20. `DemoListScreen` with its previews and its entry (L9, L3), and the host test at two panes that the pill names
      the item the pane shows: open, back, a restored stack, and no pill on one pane. Check:
      `:feature:demo:impl:jvmTest`, `:composeApp:jvmTest`.
  21. `DemoDetailScreen` with its previews and its entry (L9). Check: `:feature:demodetail:impl:jvmTest`.
  22. The Konsist check for the error slot (UI-16), which reads the two screens of steps 20 and 21. Check:
      `:architecture-tests:test`.
  23. The start route becomes `DemoListRoute` and the gap demo is deleted (L10). Check: `:composeApp:jvmTest`,
      `:architecture-tests:test`, `:androidApp:assembleDebug`.

  Banner (ADR 0010, decision 3):
  24. `core:logging`: the public seam that builds a masked `CrashReport` from a `Throwable` whatever the logging
      setting; `MarkerCrashStore` uses it; redaction tests. Check: `:core:logging:jvmTest`.
  25. `build`: the debug-tools flag in `flaremap.composeApp`, its two source directories and the guard on release
      packaging. This step fixes the flag's name and default and the guarded tasks, and writes them into ADR 0010.
      Check: `:composeApp:jvmTest` with each flag value, `:architecture-tests:test`, and a release packaging task of
      `:androidApp` and of `:desktopApp` failing with the flag on.
  26. The sink and the feed: the always-present sink, its do-nothing form in the empty directory, the bounded
      in-memory feed in the debug-tools directory; `DesktopCrashHook` and the Store failure reporter tell it, and
      nothing else (owner, 2026-12-03: no lost-write source, no window handler); the redaction test over both
      sources (B1, B3). This step decides how the sink never throws: specific catches only, or the sink
      as one of KT-08's named last-resort boundaries (owner, 2026-12-03; ADR 0010). Check: `:composeApp:jvmTest`, `:architecture-tests:test`.
  27. `AppBanner` (c8). Check for 27 to 30: `:core:designsystem:jvmTest`.
  28. `AppBottomSheet`, with its close button at every density (c11, n4).
  29. `AppDialog` (c11), with the crash record's dialog 480dp wide at both densities (b7).
  30. The monospace code block that scrolls both ways (c12; the desktop scroll bar waits for step 39).
  31. The banner's logic: State, intents, Reducer, Processor observing the feed, its Store as a Koin single (B2).
      Check: `:composeApp:jvmTest`.
  Rework onto Material 3 (UI-17; owner, 2026-12-04, proof slice `REVIEW.md` d27), after steps 28 to 30 and before
  step 32, one component per commit. Each keeps its tests and lists, for the owner, any value the Material 3
  version cannot meet. `FocusRing` and the progress indicator's reduced-motion pulse stay as they are. Check for
  31a to 31g: `:core:designsystem:jvmTest`, and the tests of any module whose screens use the component.
  31a. `AppTopBar` on Material's `TopAppBar`.
  31b. `AppIconButton` on Material's `IconButton`.
  31c. `AppListRow` on Material's `ListItem`.
  31d. The letter circle on Material's `Surface`.
  31e. `AppCard` on Material's `Card`.
  31f. `AppUpdatingPill` on Material's `Surface`.
  31g. `AppBanner` on Material's `Surface`.
  32. The overlay at the window root: the banner, the record as a sheet or a dialog, the spoken labels and the live
      region (B4, B5). Check: `:composeApp:jvmTest`; above dialogs and sheets by hand.
  33. Copy: every record of this run, newest first, masked, with the local "Copied" state (B3, B6). Check:
      `:composeApp:jvmTest`. Split (main session, 2026-12-05): the copied text (`crashCopyText`, ADR 0010)
      lands first; the button, the "Copied" state and the clipboard call come after step 32.
  34. The Escape order: the open record, the focused banner, the open detail (L6). Check: `:composeApp:jvmTest`.

  Desktop sizes (design step 21; `REVIEW-21.md` section 3):
  35. The density profile (c13). Check: `:core:designsystem:jvmTest`.
  36. Compact values: the top bar and the icon button with its tooltip. Check for 36 to 39:
      `:core:designsystem:jvmTest`.
  37. Compact values: the list row with hover, the letter circle, the card and the updating pill.
  38. Compact values: the scene's list pane, margins and gap.
  39. Compact values: the banner, the sheet, the 480 record dialog and the code block with the desktop scroll bar.
  40. The two screens' Compact previews. Check: both features' tests.

  Waits for the toast library (section 0, item 17): E4 and E5 on screen.

  Last, one commit: `DESIGN_SYSTEM.md` additions not yet recorded (`REVIEW.md` a1 to a4, a6 to a8), this plan's C34
  row and `UNVERIFIED.md`.
- The wrapper is not edited in this plan. Any future wrapper edit needs the owner's approval in a prompt.

## 15. Decisions

| # | Decision | Outcome |
|---|---|---|
| D1 | Key-value storage | Decided: a `setting` table in Room behind `SettingsStore`. Reads are asynchronous; two values are needed at start. The logging switch: normal log lines wait in memory until it is known (ADR 0008). The theme: it starts as System and is applied when read (ADR 0007) |
| D2 | Process-death strategy for screen State | Decided: nothing generic. Routes restore, State reloads from the database, text fields restore themselves and re-sync to State. Drafts in the database per feature when its plan asks |
| D3 | Back stack save and restore | Decided: saved through saved state at the `:composeApp` root and restored into the Navigator on start (C24). iOS and desktop start cold |
| D4 | Screens with submission-ordered intents | Decided: per feature plan; default `Latest` for observe intents and `Ordered` per entity for writes |
| D5 | `expect fun migrationTestHelper()` in `core:data` tests | Decided: allowed (ADR 0006, KMP-02) |
| D6 | In-app theme setting | Decided: yes in P1. System, Light, Dark; default System. The setting screen belongs to Settings; the foundation reads the value and applies it when it arrives (C22) |
| D7 | AGP | Decided: 9.3.3 |
| D8 | `allowBackup` | Decided (owner, 2026-11-28): no cloud backup, device-to-device transfer on, because users moving to a new phone need their data and the privacy policy says so. `allowBackup="true"`, `dataExtractionRules` (Android 12 and newer: cloud-backup excludes every domain, device-transfer includes every domain) and `fullBackupContent` (Android 11: includes require `deviceToDeviceTransfer`) (C25). iOS: kept in backup (owner, 2026-11-29, "Keep in backup"; ADR 0005), because iOS cannot separate a move to a new iPhone from iCloud and computer backups |
| D9 | `@OptIn` at a use site | Decided: allowed inside `core:designsystem` and tests |
| D10 | GitHub repository for crash reports | Agreed in principle; the name is pending. Gates nothing in this plan |
| D11 | Fonts | Decided: no font files now. One typography definition in `core:designsystem` uses the default font family; real fonts are plugged in there later. Revised by the owner on 2026-11-30: the fonts are bundled (`docs/plans/2026-11-30-foundation-alignment.md`, ADR 0002 and 0007) |
| D12 | Where tests run | Decided: common tests run on JVM and iOS, and never as Android tests. Tests of one platform's own code (Android, iOS, desktop) live in their own test source sets. Android host tests are on, because AGP warned about their absence (C03, never suppressed), but in their own source-set tree, so they hold Android-specific tests only |
| D13 | Light and dark variants of multi-colour drawables | Decided: themed images work like colours. `core:designsystem` has an immutable image set (one drawable field per themed image) with a light and a dark instance, provided by the theme. A composable reads `AppTheme.images.<name>` and gets the variant of the app's active theme. Files are named `_light` and `_dark`; no drawable qualifiers. Single-colour icons stay tinted. A field is added only when its image exists |
| D14 | Platform values in Koin | Decided: Koin scanning, no hand-written module. Annotated classes in the platform source sets of `:composeApp`, found by a common `@ComponentScan`. That combination is not documented by Koin, so C11 proves it on JVM and Android. If it fails, the documented `expect class` module is the fallback; it needs a KMP-02 exception and goes back to the owner first |
| D15 | Previews | Decided: the parameter-provider pattern, one copy in `core:designsystem` (ADR 0007). C19 adds one preview with the annotation's Arabic locale (`ComponentsArabicPreview`); no preview can be rendered here, so whether it shows the Arabic strings is an owner check in `UNVERIFIED.md` |
| D16 | A crash before the logging setting has loaded | Decided: it writes a redacted local record regardless. At the next launch, once the setting is known to be off, the record is deleted without a prompt; it is offered for reporting only if the setting is on. Residual: an opted-out user's crash record stays on the device until the next launch. Crashlytics is never active before consent, so never on a first run |

## 16. Edits in other documents

Applied on 2026-11-25 with the owner's answers:

- `ARCHITECTURE_REFERENCES.md`: `core:common` added; "app module" defined as `:composeApp`; `core:network`
  marked deferred; key-value storage, state restoration and the open decisions updated.
- `standards.md`: KMP-02 (migration test helper, scanned platform classes), KT-02 (`@OptIn`), TEST-01
  (where tests run), UI-07 (preview pattern), PROC-07 and UI-13 (hosted design drafts).
- `DESIGN_SYSTEM.md`: tool names replaced by neutral wording; section 2 target order; the theme
  setting; section 8.3 rewritten for themed images (D13); design briefs and motion (section 7).
- `SPEC.md`: C1 and H4 notes; open items.

Still to do:

- `ARCHITECTURE_REFERENCES.md`: replace the Store sketch after the gate (C35).
- `standards.md`: tool coverage statuses after C06 to C12 (C35).
- `DESIGN_SYSTEM.md` section 4.1 said to bundle the fonts and D11 postponed it; closed on 2026-11-30,
  when the fonts were bundled.
- `README.md` and the Xcode build phase: in C05.

## 17. Design check

- Patterns: Mediator (`:composeApp` as the single map of features), Facade (design system, logger),
  Strategy as function types (Reducer, intent policy), Memento (saved back stack). Rejected: plugin
  chains for the Store, a generic repository base, a rule engine for checks.
- SOLID: dependency inversion carries the design (feature interfaces implemented in `:composeApp`,
  platform values behind interfaces); single responsibility is enforced by module boundaries rather
  than convention.
- Clean Architecture: boundaries are Gradle modules checked by the build. No domain module and no
  use-case layer now; each is added by a feature plan that shows the need.
