# Unverified

What has not been proven, and what proves it. Commit numbers refer to
`docs/plans/2026-11-25-infrastructure.md`. Remove a line when its proof has run; add the result to
the ADR if it changed a decision.

Last updated: 2026-11-25 (C01 to C07 are done; their proven items are removed from this list).

## Proven by a planned commit

| Item | Proof |
|---|---|
| iOS targets compile to libraries on this Windows host with Compose, Navigation 3, Koin, Room and Kermit. Proven in C03 for `core:common` with `kotlinx-coroutines-core` only (both targets, klibs written, no Gradle property needed); C04 adds `kotlinx-coroutines-test` for `core:testing`, C05 Compose for `:composeApp`, same result | each commit that adds the dependency |
| `checkModuleRules` on real feature modules: MOD-01 and MOD-02 were proven in C03 with temporary modules only (C05 repeated MOD-01 for `core` to `:composeApp`, and KMP-04 passes on the real Compose modules); the MOD-02 Koin case has not run | C10 (features, Koin) |
| Each MVI, NAV and UI rule in `standards.md` can be written with Konsist. The first rules of ADR 0009 are written, and each was seen to fail on planted files (C07) | C28, C33 |
| Text-based assertions on literals and on left and right work (`!!` does, C07) | C28 |
| DI-02, MOD-03, DATA-01 to DATA-04, KT-06 (data functions), KMP-02 (Koin definitions) and SEC-01 (`LogEvent`) on real code: C07 had planted files only. Every allowlist but that of TEST-01 is still empty | C08 (DI-02), C10 (MOD-03), C11 (KMP-02), C13 (DATA, KT-06), C14 (SEC-01) |
| Koin Compiler Plugin 1.2.3 works on Kotlin 2.4.21, at compile time and when Koin starts | C08 |
| Navigation 3 runtime 1.2.2 routes with explicit serializer registration | C10 |
| Navigation 3 UI 1.2.0 with runtime 1.2.2 and Compose 1.12.2; DI-owned back stack; entry-scoped ViewModels | C11 |
| Koin binds a `:composeApp` class to a feature interface and the graph check sees it | C11 |
| A common `@ComponentScan` finds annotated classes in the platform source sets of `:composeApp` (not documented by Koin); `androidContext()` supplies the `Context` | C11 (JVM and Android; iOS needs a Mac) |
| Escape as back on desktop | C11 (manual) |
| detekt 2.0.0-alpha.6 runs with the Android multiplatform library plugin; which source sets get type resolution | C12 |
| Room 3.0.3: plugin block name `room3`, KSP per target with the Android multiplatform library plugin | C13 |
| Room builder without an Android `Context`; the name of the query-context setter | C13 |
| The common migration test harness with a per-platform helper passes on the JVM target; the JVM helper (a JUnit rule) works when created by hand | C13 |
| `kermit-io` 2.2.0 works with `kotlinx-io-core` 0.9.3 | C14 |
| Nothing with user text reaches the log, the crash marker or the issue address | C14, C16 (redaction tests) |
| A start with logging switched off, or with an unreadable setting, writes no log lines | C15 |
| An early-crash record is written while the setting is unknown or unreadable, deleted unseen when it is off and offered when it is on | C16 |
| The theme starts as System, a failed read stays System, and a stored or changed value is applied when it arrives | C22 |
| Navigation transitions follow reduced motion | C23 |
| `material3` 1.12.0-alpha03 offers `MaterialExpressiveTheme`, the Expressive shape tokens and motion scheme in common code | C18 |
| `PreviewParameterProvider` previews render from common code; a preview with the annotation's Arabic locale shows Arabic strings | C19 |
| `currentWindowAdaptiveInfoV2` (or its current name) and the width breakpoints; the type of Navigation 3 entry metadata (KT-03); the list-detail scene strategy and its opt-in | C20 |
| Saving and restoring the back stack through saved state | C24 |
| Every proposed contract signature in the plan and ADRs | the commit that adds it |
| Themed images through `AppTheme.images` follow the app theme | the first themed image (not in this plan) |
| The six gap fixes | C26 and C27 (demo), C29 to C31 (final) |
| A real schema migration and its test | the first schema version bump (not in this plan) |

## No planned commit proves it

| Item | Who settles it |
|---|---|
| `checkBuildFile` and `checkCatalog` match text and names: an unlisted artifact or spelling passes, and a module that disables `checkBuildFile` itself is caught only by review | reviewer (BUILD-04) |
| `checkBuildFile` reads one line at a time, so a forbidden pattern split across lines passes | reviewer (BUILD-01, BUILD-04, KMP-03, KT-02, MOD-03) |
| Dependencies that never enter the catalog (the Compose icon accessor, versionless two-part coordinates) | reviewer (TEST-01, UI-04, SEC-02) |
| Extra or renamed targets in a module; `checkModuleRules` knows only `jvmRuntimeClasspath` and `runtimeClasspath` | reviewer (KMP-03, KMP-04) |
| What can relax `ktlintCheck` unseen: a forbidden pattern outside the build file (a `Suppress` annotation is found by the KT-02 rule) | reviewer (BUILD-04, KT-02) |
| `ktlintCheck` fails when ktlint matches none of its files, but not when it matches only some; ktlint does not report a skipped file | reviewer (BUILD-04) |
| What the architecture tests cannot see, because they read text and declarations and resolve no types: types that are inferred (KT-03, KT-06), types inside lambdas and local variables (KT-03), a `typealias` or base type in between (KMP-02, DATA-02, SEC-01), `object :` expressions (KMP-02), and `koin.get()` as a member call (DI-02) | reviewer |
| The text rules rest on the hand-written split of code from comments and strings (`CodeText`), which has five tests | reviewer |
| Of the scripts, the text rules read only `build.gradle.kts` and `settings.gradle.kts` of the root, `build-logic` and each module; any other `.kts` file is not read | reviewer (KT-02) |
| `.java` files: Konsist reads Kotlin only, so no architecture rule sees them | reviewer |
| The Koin names that DI-02 looks for were written before the artifacts arrived; complete them when they do | C08, C11 (reviewer) |
| An `impl` file on the MOD-03 allowlist may make any of its declarations public; allowlists name files | reviewer |
| Gradle, not Konsist, decides when the architecture tests rerun: a Kotlin file in a directory named `build` inside `src`, at most three levels below the root, would not be a tracked input | reviewer |

## Needs a Mac; no planned commit proves it

- The architecture tests on another system than Windows (their paths are system-neutral by design only).
- Linking the `ComposeApp` framework and running the iOS app.
- `ContentView.swift` calling `MainViewControllerKt.mainViewController()` (renamed in C06).
- The Gradle path in the Xcode build phase, now `:composeApp:embedAndSignAppleFrameworkForXcode`.
- Compose UI tests on the iOS simulator (they compile for iosArm64 on Windows).
- iOS simulator tests, including the migration test and how it finds the schema directory.
- KSP for iOS targets, if C13 shows it cannot run on Windows.
- Koin at Kotlin/Native link time (the plugin's tracker has open reports about linking).
- The iOS unhandled-exception hook, log and database locations, Arabic glyphs in the default font.
- Scanned platform classes in the iOS source set.
- The iOS reduced-motion and debug-build signals.
- Swipe-back driving the Navigator; right-to-left swipe-back.
- State saving on iOS.

## From research, not re-checked by the author

These came from research reports with quoted sources; the pages were not opened again while
writing the plan.

- Koin Compiler Plugin issue numbers 133, 142, 146, 149 and 152, and their current state.
- detekt release-note wording about Kotlin 2.4.10 and AGP 9.3.1; compose-rules 0.6.8 compatibility row.
- Kermit `RollingFileLogWriter` behaviour (no flush, drops on IO failure).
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
