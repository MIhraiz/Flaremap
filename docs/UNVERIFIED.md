# Unverified

What has not been proven, and what proves it. Commit numbers refer to
`docs/plans/2026-11-25-infrastructure.md`. Remove a line when its proof has run; add the result to
the ADR if it changed a decision.

Last updated: 2026-11-25 (planning only; nothing below has been compiled).

## Proven by a planned commit

| Item | Proof |
|---|---|
| AGP 9.3.3 builds with Kotlin 2.4.21 and Gradle 9.5.1 | C02 |
| Convention plugins can apply the Kotlin and Android multiplatform library plugins together | C03 |
| `checkModuleRules`, `checkBuildFile` and `checkCatalog` work with the configuration cache | C03 |
| iOS targets compile to libraries on this Windows host with this project's dependencies | C03 (result recorded here either way) |
| Whether AGP warns about `commonTest` without Android host tests | C03 |
| Compose UI tests run on the JVM target with the v2 `runComposeUiTest` and the desktop runtime | C05 |
| ktlint-cli 2.0.0-ALPHA-5 formats this project's Kotlin 2.4.21 code; its task works with the configuration cache | C06 |
| Konsist 0.18.1 reads the multiplatform source sets; each rule in `standards.md` can be written | C07, C28, C33 |
| Text-based Konsist assertions (`!!`, literals, left and right) work | C07, C28 |
| Koin Compiler Plugin 1.2.3 works on Kotlin 2.4.21, at compile time and when Koin starts | C08 |
| Navigation 3 runtime 1.2.2 routes with explicit serializer registration | C10 |
| Navigation 3 UI 1.2.0 with runtime 1.2.2 and Compose 1.12.2; DI-owned back stack; entry-scoped ViewModels | C11 |
| Koin binds an `:app` class to a feature interface and the graph check sees it | C11 |
| A common `@ComponentScan` finds annotated classes in the platform source sets of `:app` (not documented by Koin); `androidContext()` supplies the `Context` | C11 (JVM and Android; iOS needs a Mac) |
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

## Needs a Mac; no planned commit proves it

- Linking the `Shared` framework and running the iOS app.
- The Gradle path in the Xcode build phase after `:shared` becomes `:app`.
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
- A multiplatform reduced-motion signal. `:app` reads it per platform; desktop has no source and
  reports full motion.
- Process-death restoration on iOS or desktop in Compose Multiplatform.
