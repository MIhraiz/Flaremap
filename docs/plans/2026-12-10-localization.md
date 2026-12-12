# Plan: moving every text to Kotlin strings (ADR 0012)

- Status: approved by the owner, 2026-12-10 (migrate first); open questions answered (section 8).
- Source: ADR 0012, accepted by the owner on 2026-12-10 with all ten answers. The owner also chose, the same day, to
  migrate **before the feature screens are built** (it replaces the Q7 answer of 2026-12-07).
- Rules: L10N-01 to L10N-06, UI-03, UI-07, MOD-01 to MOD-03, KMP-01, KMP-02, KT-02, ARCH-04, DATA-03, PROC-02 to
  PROC-06, PROC-08.
- This plan decides nothing the ADR or the owner did not. Section 8 holds the owner's answers to what they left open.

## 1. Where things stand (main at `22b12bf`)

Lanes in flight land first: `lane/data` (D8b) and `lane/design-system` (DS3a to DS3c). The scaffold lane is idle. No
feature screen exists: each of the 16 P1 feature `impl` modules holds only its entries and its Koin module.

Inventory, counted from the English files; each step re-takes its own module's count when it starts.

| Module | Strings | Plurals | Kotlin files that read them (code, tests) | Notes |
|---|---|---|---|---|
| `composeApp` | 16 | 2 | 4, 8 | Crash overlay 10 and 2 plurals; shell 6 (exit hint, three navigation labels, two quick-log labels) |
| `core:designsystem` | 28 | 0 | 20, 0 | 27 preview samples, 1 spoken name (`sheet_drag_handle`); Arabic lacks `preview_banner_line` |
| `core:toast` | 5 | 0 | 2, 3 | 3 are in `spoken.xml`; `Toast.message` and `ToastAction.label` are public `StringResource` |
| `core:ui` | 5 | 0 | 1, 2 | Default screen-state texts |
| `feature:demo:impl` | 7 | 0 | 2, 1 | Plus sample items in `DemoItemSource` and `DemoListPreviewProvider` |
| `feature:demodetail:impl` | 6 | 0 | 1, 1 | Plus sample items in `DemoDetailSource` and `DemoDetailPreviewProvider` |
| Total in resources | 67 | 2 | 30, 15 | |
| `core:data` built-in data | 77 texts | 6 of them units | | English only, in Kotlin raw strings. Templates: 5 names, 21 metric names (28 entries), 3 units. Starter food tags: 40 names. Trackers: 5 keys with no name yet and 3 units (4 entries) |
| Hardcoded | 1 | | | The desktop window title in `desktopApp/.../Main.kt` |
| Toast senders outside `core:toast` | | | 1, 3 | `ShellMessages.kt` and three tests in `:composeApp` |
| Stays | 1 | | | Android `app_name` |

Found since the ADR was written, and covered by its rule L10N-06 ("built-in data shows text only through keys"):
the starter food tags (`BuiltInStarterTags`, 40 English names, copied into the database once) and the trackers
(`BuiltInTrackers`, keys only, whose names "go into the string tables"). Q1 in section 8 is the owner's answer on
the one behaviour the ADR does not cover for the tags.

## 2. What the plan fixes that the ADR left to it

Each is a technical choice, logged for review (S135 to S138).

1. **`AppTheme` sets the layout direction** (S135): it takes the language and provides the language, the direction
   and the fonts together, so no caller can set one without the others. `LocalAppProvider` and `AppPreview` both go
   through it. A test or preview that wants right-to-left asks for Arabic; none sets the direction beside the theme.
2. **One sub-object per module** (owner's wording; L10N-02): a module has exactly one `<Module>Strings` interface,
   one English and one Arabic object, one selector, and one property in `AppStrings`. An interface may group its
   members into parts, each a nested interface that both language objects implement and that is not named
   `*Strings`, so the check counts only module interfaces. `:composeApp`'s `ShellStrings` has a `crash` part,
   `ShellStrings.Crash`, for the debug crash overlay. `core:data`'s is `DataStrings` (S136), with `templates`, `tags`,
   `trackers` and `units` parts (four since L9, S201), read as `strings.data`; the ADR's first sketch called it `TemplateStrings`, written before
   the tags and trackers were found.
3. **Preview states per language** (S137; ADR section 6). The base provider's `parameters` becomes a function of the
   language: the primary state is built in English for Light, Dark, FontScale200 and Compact and in Arabic for `Rtl`;
   every other state stays English, Light and Dark. A subclass whose states hold no text ignores the argument.
4. **A demo source follows the language** (S138) by combining its items with `LanguageSource.language`, so the proof
   list changes language with the app. The demo is the only source that holds app-written text as data.
5. **Text with a count that a design-system component shows is passed in by its caller as a `String`,** as the
   components do today. The design system's own strings are its preview samples and its spoken names only.
6. **Public strings files in a feature `impl` are listed by path** in `ALLOWED_PUBLIC_IN_IMPL` (MOD-03), as every
   other public `impl` file is: the step that adds a feature's `<Feature>Strings.kt` (interface and selector) adds
   its path with `adr = "0012"`. No name-pattern rule is added.

Design check (PROC-03):

- Patterns: Template Method kept for the preview provider (the base still decides which config gets which state);
  Strategy by language as in the ADR; Composite for a module's parts. Rejected: `LocalizedText` inside State for the
  preview samples, which would put app text in State against ADR 0010.
- SOLID: single responsibility under pressure in `AppTheme` (it now also sets direction). Accepted, because the
  three values are one decision and splitting them is what let them disagree; interface segregation is kept inside a
  module by parts, so the crash overlay reads only its own part.
- Clean Architecture: no new boundary beyond `core:localization`. `core:data` resolves its own built-in names, so no
  feature repeats the key-to-text mapping; the feature only passes the language.

## 3. Steps

Roles: SE = senior engineer, E = engineer. Every commit passes `:desktopApp:compileKotlin`, `ktlintCheck` for the
modules it touches and `:architecture-tests:test` (P1 plan, section 7), plus the narrowest check named below. Tests
come first. A reviewer checks each commit against `standards.md`. Everything iOS is compile-only and goes to
`UNVERIFIED.md`.

"The list" below was the one list of modules not yet moved that the L10N checks and hooks read; L10 deleted it
(2026-12-12). A step that moved a module removed it from the list in its own commit, and a step that adds a strings interface adds its property to
`AppStrings.kt` in its own commit (from L6a on).

| # | Commit | Modules and shared files | Done when | Narrowest checks | Role, lane |
|---|---|---|---|---|---|
| L1 | `feat(localization): add core:localization` | New `core/localization`; `settings.gradle.kts`; `docs/standards.md` (Sources) | `AppLanguage` (tag, direction and its own name in its own script, "English" and "العربية", section 8, Q2), `pick`, `LocalizedText`, `LanguageSource`, the English and Arabic plural helpers and the isolate helper exist with no Compose and no project dependency. Tests: the Arabic table (0, 1, 2, 3, 10, 11, 99, 100, 101, 102, 103, 111, 1000), the English pair, a negative count, the isolate characters, `pick`. The Arabic rule is checked against the Unicode CLDR plural chart, and the page opened is recorded in `standards.md` Sources. The helpers pass detekt's `LongParameterList` with no suppression | `:core:localization:jvmTest`, `checkModuleRules`, `detektAll` for the module | SE, integrator |
| L2 | `test(architecture): add the L10N checks and hooks` | `architecture-tests/**`; `build-logic` (`ChecksPlugin` and a task for `values*` files); `scripts/check-staged.sh`; `docs/standards.md` (the **H** entries and tool coverage); `docs/adr/0009` (planted violations seen) | L10N-01 (K, M), L10N-02 (K, all but the index), L10N-03 (K, both assertions) and L10N-05 (K, both) exist, each seen to fail on the planted violations of ADR 0012's table and then reverted. The hook checks of section 5 exist, each with a planted file (a literal as a text argument is left to review, as ADR 0012's table gives L10N-03 an **H** check for Arabic only; owner, 2026-12-11). All read the list (`composeApp`, `core:designsystem`, `core:toast`, `core:ui`, the two demo features), the hook from the architecture tests as it does for KT-02. The widened L10N-03 check covers every function and class of `core:designsystem` and `core:ui` that has a `String` parameter of a listed text name (S162), so an animation's `label = "..."` (a Compose function, not one of those) still passes | `:architecture-tests:test`; the new `flaremap.checks` task and `scripts/check-staged.sh` run on planted files | SE, integrator |
| L3 | `feat(designsystem): take the language in the theme and the previews` | `core:designsystem` (with `ComponentTestSupport.Themed()` and the 26 test files that call it); `composeApp/.../ThemeSetting.kt` (the `AppTheme` call) and `AppShellTest.kt` (it sets the direction beside the theme) | `core:designsystem` depends on `core:localization` and exposes it. `LocalAppLanguage` exists with default English. `AppTheme(language = ...)` provides language, direction and fonts and no longer reads `Locale.current`. `AppPreview`'s `Rtl` config provides Arabic. `Themed()` and `AppShellTest` ask for a language instead of providing a direction outside the theme, and every right-to-left test still passes. Until L6b, `ThemeSetting.kt` passes the device language (an unknown one is English), so nothing changes for the user. Tests: Arabic gives right-to-left and the Arabic families; English on an Arabic device stays left-to-right; `Rtl` preview provides Arabic | `:core:designsystem:jvmTest`, `:core:ui:jvmTest`, `:composeApp:jvmTest` | SE, design-system lane (the two `:composeApp` files are handed to it for this commit) |
| L4 | `refactor(ui): move core:ui's texts to UiStrings` | `core:ui`; the list | The first module of the kind, which sets the pattern for all others: `UiStrings`, `EnglishUiStrings`, `ArabicUiStrings`, the selector and the internal accessor. `values` and `values-ar` are deleted. `WesternDigits.kt` writes its Arabic digits as `\u` escapes, because the L10N-03 Arabic-script check binds once `core:ui` leaves the list (owner, 2026-12-11). Tests read `EnglishUiStrings`; one test renders the Arabic texts. `core:ui` leaves the list | `:core:ui:jvmTest` | SE, integrator |
| L5 | `refactor(designsystem): move the design system's texts and preview samples` | `core:designsystem` (20 files with previews); the two demo preview providers (signature only); the list | The 27 samples and the spoken name are one strings pair, the Arabic `preview_banner_line` gap is closed, the base preview provider builds its states per language (section 2, item 3), and the demo providers compile against it unchanged in content. `Res` keeps drawables and fonts only | `:core:designsystem:jvmTest`, `:feature:demo:impl:jvmTest`, `:feature:demodetail:impl:jvmTest` | E, design-system lane |
| L6a | `refactor(app): add AppStrings and move the shell and crash texts` | `composeApp`; `desktopApp/.../Main.kt`; `architecture-tests` (the index assertion) | `AppStrings` with `EnglishAppStrings` and `ArabicAppStrings`, one property for every module's strings interface on main at that moment. `ShellStrings` in `commonMain` holds 5 of the 6 shell texts, the app name and its `crash` part, `ShellStrings.Crash` (10 texts and 2 plurals through the helpers). The window title reads the app name. The L10N-02 index assertion is added and seen to fail on a planted interface that `AppStrings` lacks. `shell_exit_hint` stays a resource until L7 | `:composeApp:jvmTest` (it runs the debug-tools tests), `:architecture-tests:test` | SE, integrator |
| L6b | `feat(app): choose the language in the app` | `composeApp`; `core/data/.../SettingKey.kt` (one entry) | `SettingKey.Language`; a language setting read like `ThemeSetting` (System, English, Arabic; a stored value it does not know is System); a device-language reader behind a common interface with its platform classes (KMP-02), so `LanguageSource`, a Koin single, resolves System by itself and text outside composition agrees with the screens; `LocalAppProvider` at each window's root replaces L3's interim call. Tests: a change of the stored value changes text and direction of a shown screen with no restart; System on a device in another language is English; the first frame uses System | `:composeApp:jvmTest`, `:core:data:jvmTest` | SE, integrator |
| L6c | `feat(app): hold the first frame until the settings are read` (L6c-1, common and desktop); `feat(android): hold the splash until the settings are read` (L6c-2); `feat(ios): add the launch screen` (L6c-3, on a Mac) | L6c-1: `composeApp` (`StartupSettings`, `StartupGate`, the root, the start, tests), `core:designsystem` (`AppLogoDefaults.LaunchSize`), `architecture-tests` (DI-02 list), ADR 0007, `DESIGN_SYSTEM.md`, the brand plan. L6c-2: `androidApp` (`res`, manifest, `MainActivity`). L6c-3: `iosApp` | Owner, 2026-12-12: the first frame waits until the stored language, theme and motion are read, with the logo (`AppLogo`, B04) meanwhile, never a blank screen; no time limit ("It should wait until the load happens"); a failed read counts as read and leaves System. Following the language starts at application start, so text outside composition follows the stored choice. Android holds its launch screen with a pre-draw listener, no new dependency; iOS shows the in-app logo screen until the launch screen is built on a Mac | L6c-1: `:composeApp:jvmTest`, `:architecture-tests:test`. L6c-2: `:androidApp:assembleDebug`, then the owner on a device. L6c-3: Xcode and a simulator | SE |
| L7 | `refactor(toast): resolve toast text at draw time` | `core:toast`; `composeApp` (`ShellMessages.kt`, three tests, `AppStrings.kt`); the list | `Toast.message` and `ToastAction.label` are `LocalizedText`; the host resolves with `LocalAppLanguage`; the repeat rule passes its tests on value equality; the 5 toast texts are `ToastStrings`; the exit hint is a `LocalizedText` from `ShellStrings`. A toast on screen changes language when the language does (test). `Toaster` is unchanged. Both modules leave the list | `:core:toast:jvmTest`, `:composeApp:jvmTest` | SE, integrator |
| L8 | `refactor(demo): move the proof slice's texts and sample data` | `feature:demo:impl`, `feature:demodetail:impl`; `AppStrings.kt`; `ALLOWED_PUBLIC_IN_IMPL`; the list | Both modules have their strings pair (7 and 6 texts, plus the sample items). The two sources follow `LanguageSource` (section 2, item 4). The preview providers give the Arabic preview Arabic items. Both leave the list | `:feature:demo:impl:jvmTest`, `:feature:demodetail:impl:jvmTest`, `:architecture-tests:test` | E, integrator |
| L9 | `refactor(data): key the built-in data and add DataStrings` | `core:data` (with `food_tag` and its schema JSON); its fakes in `core:testing` (five fakes, three tests); `AppStrings.kt` if L6a is on main; `docs/templates-draft.md` | The three built-in files carry keys only (metrics and units get keys); the parsers map each key to an enum and refuse an unknown one (ARCH-04). `DataStrings` gives template, metric, starter tag and tracker names and the plural units, each language with a `when` and no `else`. Creating an illness from a template copies the names in the language passed in (ADR 0012, Q5). Starter tags follow the app language until renamed (section 8, Q1): a starter row keeps no typed name until someone renames it (a null custom name or a renamed marker, the data lane's choice), its name is resolved from `DataStrings` by its starter key in the language asked for, and a rename stores the typed name, which then stays in every language. The `food_tag` table changes in place with its schema JSON regenerated in the same commit (DATA-03, before the first release). Tests: an unrenamed tag reads in English and in Arabic; a renamed one keeps its typed name in both; the unique-name rule holds in each language between starter names and typed names; removing a starter tag still does not bring it back. `templates-draft.md` shows both languages | `:core:data:jvmTest`, `:core:testing:jvmTest`, `checkRoomSchema` | SE, data lane |
| L10 | `build(checks): close the localization migration` | `architecture-tests/**`, `build-logic`, `scripts/check-staged.sh`, `docs/UNVERIFIED.md` | The list is deleted from the checks and the hook, and no `composeResources/values*` folder is left. The unverified rows of this plan are updated | `:architecture-tests:test`, `scripts/check-staged.sh` on a planted file, `checkModuleRules` | SE, integrator |

One commit per row; L6a may split into "shell" and "crash overlay" if the reviewer asks, and L9 into one commit per
built-in file.

## 4. Order, and what can be worked side by side

```mermaid
flowchart LR
    L1["L1 core:localization"] --> L3["L3 theme and previews"]
    L2["L2 checks and hooks"] --> L4
    L3 --> L4["L4 core:ui, the pattern"]
    L4 --> L5["L5 design system texts"]
    L4 --> L9["L9 built-in data"]
    L5 --> L6a["L6a AppStrings, shell, crash"]
    L6a --> L6b["L6b language setting"]
    L6b --> L7["L7 toasts"]
    L6b --> L8["L8 demo"]
    L6b --> L6c["L6c first frame waits for the settings"]
    L7 --> L10["L10 close"]
    L8 --> L10
    L9 --> L10
```

**Landing is serial.** Two files are shared by most steps: the list (L4, L5, L7, L8, L10) and, from L6a,
`AppStrings.kt` (L7, L8, L9). No second list is added for the index check. A step may be written in its own worktree
while another is in review, but the integrator lands one step at a time, and each step rebases first and carries its
own list edit and its own `AppStrings` line in its commit.

| Written side by side | What keeps them apart while they are written |
|---|---|
| L1 and L2 | L1 writes `core/localization` and `settings.gradle.kts`; L2 writes `architecture-tests`, `build-logic` and the hook. Both edit `docs/standards.md` in different sections (Sources; the H entries). L2's assertions match names in source text, so they need no code from L1 |
| L5 and L9 | `core:designsystem` and the demo providers against `core:data` and `core:testing`. Only L5 edits the list |
| L9 with L6a and L6b | L9 stays out of `SettingKey.kt`, which is L6b's only `core:data` edit. Whichever of L9 and L6a lands second adds the `data` property to `AppStrings` |
| L7 and L8 | `core:toast`, `ShellMessages.kt` and its tests against the two demo modules. Both edit the list and `AppStrings.kt`, one line each: the second to land rebases over the first |

Shared files and their one writer, as in the P1 plan's section 5: `settings.gradle.kts`, `build-logic/**`,
`architecture-tests/**` and the documents belong to the integrator; `core:designsystem/**` to the design-system lane
(it writes L3 and L5); `SettingKey.kt` and the rest of `core:data` to the data lane (it writes L9, and hands
`SettingKey.kt` to L6b for one entry).

**DS3e and DS3f do not wait.** They touch only `core:designsystem`, as L3 and L5 do, so they cannot be written
beside those two steps; they can be written beside L1 and L2. They are built now, with their preview samples as
resources like the components before them, and land before L3 starts. L5 then moves their few samples with the other
27. Waiting would idle the design-system lane through L1 and L2 for a saving of a handful of sample strings. One
condition: a text with a number that either component shows (the onboarding progress, for example) is a `String`
parameter from the caller, so the component's signature does not change in L5.

**Feature screens start once L7 and L9 are both on main** (this plan's gate; the owner's words are "before the
feature screens are built"). By then the pattern (L4), `AppStrings` and the language (L6), the toast contract (L7)
and the built-in names (L9) are there, so a feature writes its `<Feature>Strings` pair once. L8 and L10 can trail
the first features: L8 touches only the demo, and L10's list is empty of feature modules. Each feature lane adds its
strings pair, its `AppStrings` property and its `ALLOWED_PUBLIC_IN_IMPL` path in its own commit.

## 5. The hook checks (written in L2; Q3 of this plan, answered yes)

Text checks in `scripts/check-staged.sh`. Until L10 they read the list from the architecture tests, as the hook
already reads the KT-02 and KT-08 allowlists; since L10 they apply to every module and read no list.

| Rule | Hook check | Fit |
|---|---|---|
| L10N-01 | A staged path under `src/*/composeResources/values*/` | Exact: a path test, like the baseline-file check |
| L10N-01 | In Kotlin, an import of `stringResource`, `pluralStringResource`, `getString`, `getPluralString`, `StringResource` or `PluralStringResource` from `org.jetbrains.compose.resources`, a wildcard import of that package, and `Res.string` or `Res.plurals` in the code view | Exact; matched by import, so `MemorySegment.getString` passes |
| L10N-03 | A character of the Arabic Unicode blocks in a Kotlin file that is not `Arabic*Strings.kt`, not `AppLanguage.kt` (the languages' own names) and not in a test source set | Exact, but it must read the raw text: the hook's code view blanks string contents |

Not hook checks: a string literal as a text argument (left to review, as ADR 0012's table gives L10N-03 an **H** check for Arabic only; owner, 2026-12-11), a member with a body in a `*Strings` interface (fragile from text; Konsist has it), `else` over
`AppLanguage`, the `AppStrings` index, and L10N-04 to L10N-06, which need the `when` parser, the type hierarchy, the
compiler or a test.

## 6. Unverified by this plan

Rows added to `docs/UNVERIFIED.md` with this plan's documents; each step returns its own as text.

- Material's built-in texts and pickers in the device language (owner's follow-up, ADR 0012).
- A layout direction that differs from the device's inside Material's dialogs, sheets and popups.
- A device language change reaching a running app on iOS and desktop.
- Every Arabic text is a draft: the 67 moved texts keep their existing drafts, and L9 adds Arabic drafts for 77
  built-in texts, some of them medical terms. The owner reviews the built-in lists in QA already (P1 plan, Q8).
- The tracker names and units are new wording nobody has reviewed in either language.
- iOS: every step compiles only where a Mac runs it.

## 7. Files changed with this plan

One documents commit: `docs/adr/0012-localization.md` (accepted), `docs/standards.md`, `docs/SPEC.md` (J4, C4),
`docs/DESIGN_SYSTEM.md` (4.2, 13), ADRs 0001, 0003, 0007, 0009, 0010 and 0011 (one amendment section each),
`docs/DECISIONS-TO-REVIEW.md` (S130 to S138), `docs/UNVERIFIED.md`, `docs/plans/2026-12-05-p1-features.md` (the
strings rows of section 5 and the gate in section 6), four older documents that prescribed string resources
(`docs/plans/2026-12-05-p3-features.md`, `docs/plans/2026-11-25-infrastructure.md`, the proof-slice and sleep design
reviews), and this file.

## 8. Owner answers (2026-12-10)

Each was asked with options and a recommendation (PROC-01).

**Q1. The 40 starter food tags: in which language?** Owner: "Follow the app language". A built-in tag shows in the
current app language until someone renames it; after that the typed name stays. (The recommendation was to copy
them once in the language of the moment.) Each row already keeps its starter key, so the name of an unrenamed row is
resolved from `DataStrings` by key. L9 covers it, with the row's marker and its tests. This differs from illness
names taken from a template, which stay as created (ADR 0012, Q5).

**Q2. Where the Language choice sits, and how the languages are named.** Owner: option (a), adjusted. Its row sits
in Settings, in Appearance, under the theme. Tapping it opens a bottom sheet with a radio selection: "System
default", "English", "العربية", each language in its own script whatever the app language is. The sheet uses the
design system's radio rows (DS3c) and bottom sheet, and is built with the Settings feature's first step from a draft
shown first (UI-13). A language's own name is not a translation, so the two names are constants of `AppLanguage` in
`core:localization` (added in L1), and L10N-03 has one named exception for that file, in its Konsist check and its
hook, with a planted Arabic word in another file still failing (L2). "System default" is an ordinary text in both
languages.

**Q3. Whether the hook checks are written in L2 instead of L10.** Yes, in L2, reading the list.
