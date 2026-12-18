# 0002: Toolchain and version policy

- Status: Accepted for the policy (latest stable; pre-releases only by name; Kotlin 2.4.21 kept; ask
  before a downgrade). Accepted for AGP 9.3.3 (owner, 2026-11-25). The wrapper is not changed by this ADR.
- Date: 2026-11-25
- Rules: PROC-04, PROC-05, BUILD-01, BUILD-02, KMP-03.

## Context

Checked on 2026-11-25 against primary sources:

- Project as generated: Kotlin 2.4.21, AGP 9.1.1, Gradle wrapper 9.5.1, Compose Multiplatform 1.12.2.
- AGP stable releases: 9.1.1, 9.2.1, 9.3.3, 9.4.1, 9.5.2 (Google Maven metadata).
- AGP 9.5 needs Gradle 9.6.0 or newer; AGP 9.3 needs Gradle 9.5.0 (AGP release notes).
- Kotlin 2.4.20 to 2.4.21 is documented for Gradle 7.6.3 to 9.7.0 and AGP 8.5.2 to 9.3.1
  (`kotlinlang.org/docs/gradle-configure-project.html`).
- Latest Gradle is 9.9.2, above Kotlin's documented range.
- detekt 2.0.0-alpha.6 is built against Kotlin 2.4.10 and AGP 9.3.1 (its release notes).
- Kotlin 2.5.0 is still RC, and the Koin Compiler Plugin crashes on it (plugin issue 152).

So "latest stable AGP" (9.5.2) is blocked twice: it needs a wrapper change, and it is outside the
range Kotlin 2.4.21 is tested with.

## Options

1. Stay on AGP 9.1.1. Inside every range; no change; two minors behind.
2. AGP 9.3.3 with the existing wrapper 9.5.1. Newest AGP line inside Kotlin's tested range (9.3.3 is
   a patch above the tested 9.3.1) and the line detekt is built against. No wrapper edit.
3. AGP 9.5.2 with a wrapper of 9.6.x or 9.7.0. Latest stable, but outside Kotlin's tested AGP range,
   and it needs an owner-approved wrapper edit.

## Decision

Option 2, accepted by the owner. Exact fallback order if the first compile fails: 9.3.1, then stay on 9.1.1.
Option 3 is revisited when a stable Kotlin documents AGP 9.5.

Other points:

- Every version in the plan's catalog table is the highest stable version in Maven metadata on this
  date, with three kinds of exception: the pre-releases the owner approved by name; AGP, held at
  9.3.3 while 9.5.2 exists; and the Gradle wrapper, left at 9.5.1 while 9.9.2 exists.
- Nothing may pull a Compose artifact above 1.12.2. Checked in Gradle module metadata: material3
  1.12.0-alpha03 asks for Compose 1.12.0-beta01, lifecycle 2.11.0 for 1.11.0, Navigation 3 UI 1.2.0
  for 1.10.0. All resolve to 1.12.2.
- JVM: bytecode target 11 for app modules (as generated); `:architecture-tests` and the ktlint task
  need 17 or newer and run on the daemon toolchain (21).
- Desktop JDK 25 (owner, 2026-11-30): see the section below.
- If the Koin plugin fails on Kotlin 2.4.21, work stops and the owner is asked. Kotlin is not
  downgraded on anyone else's judgement.

## Approvals on record

PROC-04 asks that every catalog and wrapper change match an approval recorded in an ADR. This
table is that record. A row is added when the owner approves an item from the plan's catalog
table, before the commit that uses it.

| Artifact | Version | Approved | Ships |
|---|---|---|---|
| Kotlin | 2.4.21 | Owner, kept as generated | yes |
| `org.jetbrains.compose.material3:material3` | 1.12.0-alpha03 (pre-release, by name) | Owner | yes |
| `io.insert-koin:koin-core`, `koin-annotations` | 4.2.2 | Owner | yes |
| `io.insert-koin.compiler.plugin` | 1.2.3 | Owner | build-time |
| `androidx.room3` runtime, compiler, Gradle plugin | 3.0.3 | Owner | yes; compiler and plugin build-time |
| `co.touchlab:kermit`, `kermit-io` | 2.2.0 | Owner | yes |
| `com.lemonappdev:konsist` | 0.18.1 | Owner | test only |
| `dev.detekt` | 2.0.0-alpha.6 (pre-release, by name) | Owner, after a trial | build-time |
| `io.nlopez.compose.rules:detekt` | 0.6.8 | Owner | build-time |
| `io.github.ktlint.core:ktlint-cli` | 2.0.0-ALPHA-5 (pre-release, by name) | Owner | build-time |
| `com.pinterest.ktlint:ktlint-cli` with compose-rules | 1.8.0 | Owner, only if the detekt trial fails | build-time |
| Android Gradle plugin | 9.3.3 | Owner, 2026-11-25 | build-time |
| `kotlinx-coroutines-core` | 1.11.0 | Owner, 2026-11-25 | yes |
| `kotlinx-coroutines-test` | 1.11.0 | Owner, 2026-11-25 | test only |
| Compose `ui-test`; `compose.desktop.currentOs` as a test runtime | 1.12.2 | Owner, 2026-11-25 | test only |
| `androidx.navigation3:navigation3-runtime` | 1.2.2 | Owner, 2026-11-25 | yes |
| `org.jetbrains.androidx.navigation3:navigation3-ui` | 1.2.0 | Owner, 2026-11-25 | yes |
| `lifecycle-viewmodel`, `lifecycle-viewmodel-navigation3` | 2.11.0 | Owner, 2026-11-25 | yes |
| `lifecycle-runtime-compose` | 2.11.0 | Owner, 2026-12-02 (declared in `core:ui` for `CollectEffects`). In the project transitive since the wizard, at 2.11.0 since C11; declared in `core:ui` in C31 | yes |
| `kotlinx-serialization-core`; Kotlin serialization plugin | 1.13.0; 2.4.21 | Owner, 2026-11-25 | yes; plugin build-time |
| `koin-compose-viewmodel` | 4.2.2 | Owner, 2026-11-25 | yes |
| KSP | 2.3.14 | Owner, 2026-11-25 | build-time |
| `androidx.sqlite:sqlite-bundled` | 2.7.1 | Owner, 2026-11-25 | yes |
| `androidx.room3:room3-testing` | 3.0.3 | Owner, 2026-11-25 | test only |
| `kotlinx-io-core` | 0.9.3 | Owner, 2026-11-25 | yes |
| `kotlinx-datetime` | 0.8.0 | Owner, 2026-12-05 ("Add kotlinx-datetime"; the latest stable release, which builds with Kotlin 2.4.21), declared in `:composeApp`; used first for the debug crash record's time (ADR 0010), and by the P1 features too (`DECISIONS-TO-REVIEW.md` S12) | yes |
| `adaptive`, `adaptive-navigation3` | 1.3.0 | Owner, 2026-11-25 | `adaptive` yes; `adaptive-navigation3` test only since 2026-11-30 (below) |
| `adaptive-layout` | 1.3.0 | Owner, 2026-11-30 | yes |
| `savedstate-compose` | 1.4.0 | Owner, 2026-11-25; declared in the catalog and `:composeApp` in C24 (owner, 2026-11-30) | yes |
| Desktop JDK, a Gradle toolchain (`desktop-jdk` in the catalog, vendor JetBrains), resolved by the existing foojay resolver: JBR 25.0.5.1 b635.102 | 25 (LTS) | Owner, 2026-11-30 | yes, desktop only: the packaged runtime image |

Approved by the owner on 2026-11-25: `io.insert-koin:koin-android` 4.2.2 (ships on Android; ADR 0005).

Decided by the owner on 2026-11-30 (C23b, ADR 0004 "Detail pane motion"): `core:designsystem` declares
`org.jetbrains.compose.material3.adaptive:adaptive-layout` under the `material3Adaptive` version (1.3.0), because the
project's own list-detail scene uses its scaffold directly, and no longer declares `adaptive-navigation3`, which
nothing imports. `adaptive-layout` was already in the app, accepted below. Measured before and after
(`:composeApp:dependencies` for `jvmRuntimeClasspath` and `androidRuntimeClasspath`, `:desktopApp:dependencies` for
`runtimeClasspath`): `adaptive-navigation3` and `adaptive-navigation` 1.3.0 leave (with their `-desktop` artifacts on
the JVM; with their `-android` artifacts, under both the JetBrains and the androidx group, on Android); nothing else
is added, removed or moved to another version.

Required by the owner on 2026-11-30: `adaptive-navigation3` stays in the catalog as a test-only dependency of
`core:designsystem` (`commonTest`), for the canary test that reports when the library's own list-detail scene can
animate the detail pane (ADR 0004, "Revisit when"). It does not ship: it and `adaptive-navigation` are absent from
`jvmRuntimeClasspath` and `androidRuntimeClasspath` of `:composeApp`, `runtimeClasspath` of `:desktopApp`,
`debugRuntimeClasspath` and `releaseRuntimeClasspath` of `:androidApp` and `jvmRuntimeClasspath` of
`core:designsystem`, and present on that module's JVM and iOS test classpaths only.

Accepted by the owner on 2026-11-30 ("Accept all"), measured in C20 (plan, section 3 notes): the artifacts
and version moves that `material3` (through `core:designsystem`) and `adaptive`, `adaptive-navigation3` 1.3.0
bring into the app, among them `adaptive-layout` and `adaptive-navigation` 1.3.0, `material-ripple` 1.12.0-beta01,
`ui-backhandler` 1.12.2, `window-core` 1.5.0, `kotlinx-datetime` 0.7.1, androidx `material3` 1.5.0-alpha22 and
`annotation-experimental` 1.5.1 on Android, and the removal of `material-icons-core` from the Android app.
`window-core` 1.5.0 is declared in the catalog because `core:designsystem` uses it directly; declaring it moved
nothing.

Approved by the owner on 2026-12-11 for direct use: `androidx.graphics:graphics-shapes` 1.1.0, the shapes library
Material's own shapes are made with. `core:designsystem` uses it directly for the upright pill of the identity shapes
(`RoundedPolygon.pill`; DS3f, S144). It ships, and it was already present through `material3` at 1.1.0; declaring it
in the catalog moved nothing (the dependency trees of `:composeApp`, `:androidApp`, `:desktopApp` and
`core:designsystem` are unchanged).

### Bundled fonts (owner, 2026-11-30)

The owner asked for the fonts to be bundled, taken only from github.com/google/fonts or the
foundry's own release, in the weights the design uses (ADR 0007).

| Family | File in `composeResources/font` | Source (pinned commit) | Version | Licence | Size (bytes) |
|---|---|---|---|---|---|
| Atkinson Hyperlegible Next 400, 500, 600 | `atkinson_hyperlegible_next_regular.ttf`, `_medium.ttf`, `_semibold.ttf` | github.com/googlefonts/atkinson-hyperlegible-next, `fonts/ttf/`, commit `7925f50f649b3813257faf2f4c0b381011f434f1` (the commit google/fonts names as its source) | 2.001 | OFL 1.1 | 65,068; 67,080; 66,680 |
| Bricolage Grotesque 700 | `bricolage_grotesque_bold.ttf` | github.com/ateliertriay/bricolage, `fonts/ttf/BricolageGrotesque-Bold.ttf`, commit `84745e5b96261ae5f8c6c856e262fe78d1d6efdd` (the commit google/fonts names) | 1.001 | OFL 1.1 | 116,260 |
| Alexandria 700 | `alexandria_variable.ttf` (variable, `wght` 100 to 900; the foundry ships no static files) | github.com/google/fonts, `ofl/alexandria/Alexandria[wght].ttf`, commit `3be84ecb1cb6f259e6766badc72d86fcb28f5232` | 5.100 | OFL 1.1 | 332,488 |
| IBM Plex Sans Arabic 400, 500, 600 | `ibm_plex_sans_arabic_regular.ttf`, `_medium.ttf`, `_semibold.ttf` | github.com/google/fonts, `ofl/ibmplexsansarabic/`, commit `3be84ecb1cb6f259e6766badc72d86fcb28f5232` | 1.101 | OFL 1.1, Reserved Font Name "Plex" (the files are unmodified) | 235,924; 242,100; 244,616 |

Together 1,370,216 bytes. Each licence was read on 2026-11-30: the SIL Open Font License 1.1 with
its standard text. The four licence files ship next to the fonts in
`composeResources/files/font-licences/`, and each font's own name table also carries its copyright
and licence (OFL condition 2). No file was converted, subset or renamed inside; only the file names
changed, to resource-name form. They are resources, not libraries, so PROC-04's catalog does not
change.

## Desktop JDK 25 (owner, 2026-11-30; C23)

The desktop reads the system's reduced-motion setting through `java.lang.foreign`, final since JDK 22, without a
library (owner choice; ADR 0007, C23). JDK 21, the daemon's, has it only as a preview.

- Scope: `flaremap.composeApp` sets the desktop (`jvm`) target of `:composeApp` alone to bytecode 25 and compiles each
  of its compilations and runs `jvmTest` on a JDK 25 toolchain, with `--enable-native-access=ALL-UNNAMED`.
  `:desktopApp` uses the same toolchain (`jvmToolchain`), runs and packages on it (`javaHome`) and passes the same
  flag (`jvmArgs`); the JDK version comes from the catalog (BUILD-01). The Android target stays on 11 (class files
  checked: major version 55) and the iOS targets are unchanged; every other module keeps target 11 and the daemon's
  JDK. The class stays in `:composeApp`'s desktop source set, as KMP-02 requires; no rule changed.
- Vendor (owner, 2026-11-30): the JetBrains Runtime. Both toolchain specs pin `JvmVendorSpec.JETBRAINS`; the
  foojay resolver provisioned `jbrsdk_jcef-25-JetBrains-25.0.5.1-windows-x64-b635.102` (JBRSDK 25.0.5.1+1, build
  b635.102, the JCEF variant the resolver offers). It ships `jmods`, unlike the first try with an unpinned vendor
  (Temurin 25.0.5.1, none, JEP 493), which broke Compose's ProGuard step of the release build ("can't find
  superclass java.lang.Object"). With the JBR no ProGuard setting or added tool is needed. (Amended 2026-12-19:
  `desktopApp/proguard-rules.pro` now adds project rules to Compose's defaults, a keep for ProGuard 7.8.0's
  optimizer (S840) and the macOS lock's upcall target (ADR 0013).)
- Measured on Windows (`createDistributable`, the debug image; the release image after it): the runtime image was
  Zulu 21.0.11, 75 MB, on `main`; Temurin 25.0.5.1, 77 MB, unpinned; and is JBR 25.0.5.1 b635.102, 87 MB, now, with
  the same modules (`java.base java.datatransfer java.xml java.prefs java.desktop java.logging jdk.crypto.ec`; JCEF is
  not in the image). The whole debug app image went from 132 MB to 143 MB. `createReleaseDistributable` passes (no
  ProGuard warning; runtime 87 MB, app 38 MB). Both launchers' `.cfg` have `--enable-native-access=ALL-UNNAMED`.
  Neither image was started.
- One definition (review, 2026-11-30): `DesktopJdk` in `build-logic` holds the vendor, the catalog version and the
  native-access flag; `flaremap.composeApp` and `flaremap.desktopApp` both use it (ADR 0001).
- Hot reload (`:desktopApp:hotRun`, `hotDev`): Compose Hot Reload, bundled with the Compose Gradle plugin, sets its
  tasks' launcher only as a convention (read in `hot-reload-gradle-plugin` 1.2.0), to a JetBrains Runtime it
  provisions itself; that one would not run the desktop target's bytecode 25. `flaremap.desktopApp` sets the launcher
  of these tasks to the desktop JDK and adds the native-access flag. Seen without starting anything, by printing the
  tasks' launchers at configuration time: `hotRun`, `hotDev` and `run` all resolve to JetBrains 25.0.5.1+1-b635.102
  with `--enable-native-access=ALL-UNNAMED`. That hot reload's class redefinition works on this JBR is unverified.
- A JDK 25 toolchain is downloaded on the first build of a machine that has none.

## Consequences

- AGP stays one or two minors behind "latest" until Kotlin catches up; recorded here so it is not
  mistaken for an oversight.
- Kotlin may print an "AGP newer than tested" warning for 9.3.3. It is not silenced (KT-02).
- No wrapper edit is needed for this plan.

## Design check

- Patterns: none needed; this is version selection.
- SOLID: not applicable to a version choice; single responsibility is kept by having one catalog
  as the only place versions appear (BUILD-01).
- Clean Architecture: no boundary involved. Build-time tools never reach the app classpath.
