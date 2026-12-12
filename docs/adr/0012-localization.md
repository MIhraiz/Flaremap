# 0012: Localization: strings as Kotlin classes, chosen by the app's provider

- Status: Accepted by the owner on 2026-12-10. The direction is the owner's (below), and the owner answered all ten
  questions on 2026-12-07 ("Owner answers"); on 2026-12-10 the owner moved the migration before the feature
  screens (Q7). The steps are in `docs/plans/2026-12-10-localization.md`.
- Date: 2026-12-07
- Rules: UI-03, UI-05, UI-07, UI-14, UI-16, MOD-01, MOD-02, MOD-03, KMP-01, KMP-02, KT-02, MVI-10, ARCH-04, SEC-01,
  PROC-01, PROC-03, PROC-08. Adds L10N-01 to L10N-06.
- Amends: ADR 0001 (new module `core:localization`), ADR 0003 and ADR 0010 (default texts and the
  crash screen's words are no longer resources), ADR 0007 (`core:designsystem` gets its first project dependency;
  `AppTheme` takes the language; the `Rtl` preview shows Arabic), ADR 0009 (the UI-03 assertion and new ones),
  ADR 0011 (`Toast.message` and `ToastAction.label` change type). Documents to reword in the same step: `standards.md`
  (UI-03, the checks of UI-14 and UI-16, tool coverage), `SPEC.md` J4 ("String resources"), `DESIGN_SYSTEM.md`
  section 13 ("strings too, with an Arabic `values-ar` set"). All were reworded with the acceptance.

## Context

Owner, 2026-12-07: "We always use localization even for the previous ones, However we won't use the xml resources for
loicalization we will build our own kotlin interfaces/classes each module will have its own sub localization object
that exists in the main app localization class. If this needs more discussion I'm happy to do so. But every
localization should be built correctly not hardcoded".

Owner, 2026-12-07, clarifying the model (relayed by the coordinating session): "we will build it the same way we have
MaterialTheme colors, where the LocalAppProvider decides the language and the strings and the strings will be in a
class or object same as LightColors or DarkColors exist in the M3 theme."

Today (main at `178997f`): strings are Compose Multiplatform resources in six modules, read with `stringResource`
and, in tests, `getString`. `Toast.message` and `ToastAction.label` are public `StringResource` (ADR 0011).
`AppTheme` picks the Arabic fonts from `Locale.current.language`. The `Rtl` preview shows English text, because no
public way to force the resource locale was found (ADR 0007). The Arabic file of `core:designsystem` already lacks one
key the English file has, and nothing reported it. The illness templates (`BuiltInTemplates.kt`, on `lane/data`, not
yet on main) carry English names only.

Constraints the design must meet:

- Only `:composeApp` sees every module (MOD-01), so only it can hold the root class.
- A feature `impl` must read its strings without depending on the app, and its own previews and tests run without the
  app and still need Arabic (UI-07, `DESIGN_SYSTEM.md` section 12).
- `core:data` is not a Compose module, so string types must be plain Kotlin.
- Nothing may crash (owner, 2026-12-02), so a composition local has a real default, never an error.
- No text in State, and none in logs (ADR 0010, SEC-01).

## Decision

### 1. Contracts

1. **New module `core:localization`** (`flaremap.kmp.library`, no Compose, no project dependency; owner, Q1):

   ```kotlin
   public enum class AppLanguage { English, Arabic }      // carries its tag ("en", "ar") and its direction

   // One required value per language: a new language breaks every call until its text exists.
   public fun <T> AppLanguage.pick(english: T, arabic: T): T

   // Text chosen now, read later (toasts, notifications). Implemented by an object, an enum entry or a data
   // class, never a lambda, so two equal messages are equal.
   public interface LocalizedText { public fun resolve(language: AppLanguage): String }

   public interface LanguageSource { public val language: StateFlow<AppLanguage> }   // text outside composition
   ```

   It also holds the plural helpers and the isolate helper of section 3. The `StateFlow` needs
   `kotlinx-coroutines-core`, already in the catalog.
2. **Each module owns its strings**, in its own source, as exactly one sub-object made of three declarations:
   - `<Module>Strings`: an interface. A plain text is a `val`, a text with a count or an argument is a function.
     No member has a default body, so a language that leaves one out does not compile.
   - `English<Module>Strings` and `Arabic<Module>Strings`: one `internal object` per language, in its own file.
     This is the pair that mirrors `LightColors` and `DarkColors`.
   - One selector, `<module>Strings(language: AppLanguage): <Module>Strings`, built on `pick`.
   The interface may group its members into parts, each a nested interface that both language objects implement.
   A part is not named `*Strings` (the crash part is `ShellStrings.Crash`), so only module interfaces carry the name.
   In a feature they live in `impl`; `api` holds none (MOD-02). The interface and the selector are public, because the
   app module needs them (MOD-03; each such file is on the allowlist by its path, like every other public `impl`
   file); the language objects stay internal.
3. **The root class `AppStrings` lives in `:composeApp`**: exactly one property per module's sub-object
   (`strings.checkin`, `strings.toast`, `strings.data`, ...). `EnglishAppStrings` and `ArabicAppStrings` are its
   two instances, each built from the modules' selectors. Its constructor has no defaults, so a module left out does
   not compile, and a Konsist check (L10N-02) fails when a `*Strings` interface is not one of its properties.
4. **`LocalAppProvider`** (the owner's name; a composable at the root of each window in `:composeApp`) reads the
   language from `LanguageSource` and provides `AppStrings` and the theme; the theme, given the language, provides the
   language, the layout direction and the fonts together.
5. **How a module reads its sub-object** (owner, Q1: modules pick by language): `core:designsystem`
   owns `LocalAppLanguage` (default `AppLanguage.English`) and depends on `core:localization`. A module reads its
   strings through one internal composable accessor that passes `LocalAppLanguage.current` to its own selector.
   The root class and a module's accessor both go through the same selector, so there is one place per
   module where a language becomes text.
   App-module code reads `LocalAppStrings`. Nothing is wired per feature, so nothing can be forgotten.
   - The debug crash overlay's texts are a part of `:composeApp`'s own sub-object (`ShellStrings`, part `ShellStrings.Crash`) and
     live in `commonMain`, not in `commonDebugTools`, so
     `AppStrings` is the same class in every build and the index check has no exception. Its texts keep shipping
     in release builds, as S12 already records.
   - Consequence to be clear about: features do not read the root object. The root is the complete index, the entry
     for text outside composition, and what the app's own code reads.

### 2. Language

Owner, Q2: an in-app setting, switching without a restart.

- `AppLanguage` comes from a stored setting with three values, System (default), English and Arabic, kept with
  `SettingsStore` under a new `SettingKey` entry like the theme (`ThemeSetting`, ADR 0006; the key is an enum entry
  with a stored name and the value is text, so the schema does not change).
- System resolves from the device language; a language the app does not have falls back to English. The device
  language is read through a platform interface (KMP-02) inside `LanguageSource`, so text outside composition and
  the screens always agree; the plan adds it in L6b, because the demo source is its first user outside composition.
- `LanguageSource` is implemented in `:composeApp` and is a Koin single. It starts as System and updates when the
  stored value arrives, with no first-frame hold, as the theme does (ADR 0007). Replaced on 2026-12-12: the first
  frame waits for the stored language, theme and motion, with the logo meanwhile (ADR 0007, "Amendment: the first
  frame waits for the stored settings").
- A change of the setting replaces the provided language; every screen recomposes in the new language at once, with
  no restart. State holds no text, so nothing stale survives. Text already resolved outside composition (a posted
  notification) keeps its language until it is rebuilt.
- `AppTheme` takes the language as a parameter, sets `LocalLayoutDirection` from it and no longer reads
  `Locale.current`, so fonts, line heights, direction and text always agree.
- Known cost, accepted by the owner for now ("we should find a way later for the pickers"): when the app language
  differs from the device's, Material's own built-in texts (its pickers' labels, month names and spoken names) are
  expected to stay in the device language, and the override Compose documents was rejected in ADR 0007. Recorded
  under "Follow-ups".

### 3. Text forms

- **Arguments** are typed parameters of an interface function (`fun deleted(name: String): String`), written with
  Kotlin string templates in each language. No `%1$s`, and no caller joins translated pieces.
- **Plurals**: a count text is `fun crashes(count: Int): String`. With no resource engine, each language owns its
  rule in `core:localization`:
  - English: one, other.
  - Arabic: zero (0), one (1), two (2), few (count mod 100 in 3..10), many (count mod 100 in 11..99), other
    (the rest: 100, 101, 102, 200). A fraction is "other".
  - The Arabic helper takes all six forms as required values and the English helper both of its two, so a missing
    form does not compile. Its exact shape must pass detekt's `LongParameterList` with no suppression (KT-02).
  - A table test covers 0, 1, 2, 3, 10, 11, 99, 100, 101, 102, 103, 111 and 1000 for Arabic.
- **Numbers** in a text are written by Kotlin (`Int.toString()`), which gives Western digits in every language, as
  `DESIGN_SYSTEM.md` 4.2 requires. `withWesternDigits()` stays for anything a platform formatter wrote.
- **Right-to-left**: direction comes from the language (section 2); layouts keep start and end (UI-05). A value the
  app did not write that is placed inside a sentence (a person, illness or medicine name, a time, a unit) is wrapped
  in bidirectional isolates by one helper in `core:localization`, called inside the language object, never by the
  caller (`DESIGN_SYSTEM.md` 4.2).
- **Dates** (owner, Q6): month and weekday names come from a strings sub-object, so they follow the app language;
  the first day of the week and the 12 or 24 hour clock come from the device; digits are Western. The formatter
  itself is not designed here.

### 4. Text outside composition

Owner, Q10: text becomes words at draw time; the sender passes a `LocalizedText` and the host resolves it.

- **Toasts**: `Toast.message` and `ToastAction.label` become `LocalizedText`. A feature declares its messages as an
  enum or data classes that resolve through its own selector. The host resolves at draw time with the current
  language, so a toast on screen follows a language change, and the queue's repeat rule (same kind, message and
  place) keeps working through value equality. The `Toaster` interface does not change.
- **Screen errors**: `core:ui` maps `ScreenError` to text inside composition from its own `UiStrings`.
- **State, Intent, Partial and Effect** still carry no app text (ADR 0010); a timed plain message is a
  `LocalizedText`, never a `String`.
- **Notifications (B10) and exported files**: built from `LanguageSource.language.value` and the module's selector
  at the moment they are created. Whether pending reminders are rebuilt on a language change belongs to the
  reminders plan.
- **Logs and the copied crash report** stay English and unlocalized (SEC-01; owner, ADR 0010).

### 5. Data-driven text

Owner, Q4: Kotlin strings in `core:data`, keys only in the file. Owner, Q5: names stay as created.

- A built-in template's file carries keys, not names: the template `key` it has today, plus a new `key` per metric
  and per unit. `core:data` maps each key to an enum at the parser (ARCH-04; an unknown key is a parse failure the
  existing template test catches).
- `core:data` owns `DataStrings` (first sketched here as `TemplateStrings`; renamed when the starter tags and the
  trackers were found, S136), whose `templates` part has `fun template(key)` and `fun metric(key)`. The units, shared
  with the trackers, are a `units` part of their own (L9, S201, S202): `fun amount(key, count: Int)` gives the whole
  counted text ("3 puffs"), as units such as "puffs" need plural forms, and `fun name(key)` the unit for several,
  which a metric made from a template keeps. Each language implements them with a `when` over the enum with no
  `else`, so a template text without a translation does not compile.
- The template list shows names in the current language. When the user creates an illness from a template, the names
  are copied in the language of that moment and become the user's own data, editable like any other (S25); they do
  not change with a later language switch.
- Text the user typed is never translated. Template packs from outside the app (J1, P2) cannot use Kotlin objects and
  need their own decision then.

### 6. Previews and tests

- `AppPreview` provides the language: `Rtl` becomes Arabic text, Arabic fonts and right-to-left together; the other
  configs are English. This closes ADR 0007's open item on Arabic strings in previews. `PreviewConfig` keeps its five
  values. The design system's sample texts (27 when the plan was written) move to its own strings pair like any other text.
- A test reads the expected text from the module's own `English<Module>Strings` (same module, so `internal` is
  visible) and never depends on the machine's language, because the default is English and not the device. An Arabic
  test provides `AppLanguage.Arabic` through the same local. No resource loading is left in tests.
- Owner, Q3: preview samples, the crash overlay and the demo's sample data all get English and Arabic. The demo's
  sample items ("Amber sample" and the like, in the two demo sources and the two preview providers) move into
  the demo modules' strings pairs. Two details are left to the migration plan, with their design check: how a
  demo source follows a language change (it is not composable, so it reads `LanguageSource`), and how a preview
  provider gives the Arabic preview Arabic sample states (the base provider of ADR 0007 builds its states once,
  for every config).

### 7. What stays on Compose resources or the platform

- `composeResources/drawable`, `font` and `files` (font licences), with `Res.drawable`, `Res.font` and themed images
  (ADR 0007, UI-04).
- `androidApp/src/main/res/values/strings.xml` (`app_name`) and the iOS bundle name: the platform reads them before
  any Kotlin runs. "Flaremap" stays in Latin script in both languages (owner, Q8), so neither needs an Arabic
  variant; the desktop window title reads the same name from the app's strings.

## Enforcement

The rules, a new `L10N` section of `standards.md` (owner, Q9). UI-03 is reworded to point at them and keeps its
formatter clause.

| ID | Rule | Check |
|---|---|---|
| L10N-01 | All user-visible text, spoken names included, comes from a module's `*Strings` object. No string or plural XML exists under any `composeResources/values*` folder, and no code uses `Res.string`, `Res.plurals`, `stringResource`, `pluralStringResource`, `getString`, `getPluralString` or the `StringResource` types. The one exception is each language's own name in its own script, a constant of `AppLanguage` in `core:localization` (`AppLanguage.kt`; owner, 2026-12-10). | M: `flaremap.checks` fails on any file under `src/*/composeResources/values*/`; K: an import of those names from `org.jetbrains.compose.resources`, and `Res.string` or `Res.plurals` in source text; H: a staged path under `composeResources/values*/`, and the same import or `Res.` text in staged Kotlin. |
| L10N-02 | A module with text has exactly one sub-object: one `<Module>Strings` interface whose members have no default body (it may group them into nested parts, which are not named `*Strings`), exactly one `English*` and one `Arabic*` object, and a selector built on `pick`; language is never chosen with an `else` branch. `AppStrings` has exactly one property per module. | C: an unimplemented member, a missing `pick` value or a missing `AppStrings` argument; K: no default bodies, the two implementations, no `else` in a `when` over `AppLanguage`, every `*Strings` interface is a property type of `AppStrings`. |
| L10N-03 | No hardcoded user-facing text: outside the `English*Strings` and `Arabic*Strings` files and tests, production code passes no string literal with a letter as a text or spoken-name argument, and holds no Arabic-script character; the one exception is `AppLanguage.kt` in `core:localization`, which holds each language's own name in its own script (owner, 2026-12-10). | K: the UI-03 assertion, widened (below); K and H: an Arabic-script character outside `Arabic*Strings` files, `AppLanguage.kt` and tests; R for the rest. |
| L10N-04 | A text with a count or a value is one interface function with typed parameters; plural forms go through the language's helper with every form given; values the app did not write are isolated inside the language object; callers never join translated pieces. | C: required forms; T: the plural table test and an isolate test in `core:localization`; R: no `+` or template around a strings call. |
| L10N-05 | Text chosen outside composition is a `LocalizedText` resolved where it is shown; its implementers are objects, enum entries or data classes; State, Intent, Partial and Effect types hold no `String` taken from a strings object, except data shown as content (sample items, names copied into the user's records). | K: implementers of `LocalizedText`; K: no `*Strings` type or selector call in a class, interface or object named `*State`, `*Intent`, `*Partial`, `*Effect` or `*Reducer` (nested ones and direct subtypes included, wherever declared); R. |
| L10N-06 | Built-in data shows text only through keys that map to an enum; every key has a text in every language. | C: `when` over the key enums with no `else`; T: every key in the template file parses. |

How each check is proven, in ADR 0009's form (written as a planted violation that is seen to fail):

| Rule | Assertion | Planted violation | Cannot see |
|---|---|---|---|
| L10N-01 (M) | No file under `src/*/composeResources/values*/` in any module | A `values/spoken.xml` and a `values-ar/strings.xml` | Android `res/` (allowed, section 7) |
| L10N-01 (K, H) | No import of a listed name from `org.jetbrains.compose.resources` and no `Res.string` or `Res.plurals`, tests included. Matched by import, not by bare name, so another `getString` (the desktop motion reader's `MemorySegment.getString`) passes | `stringResource(Res.string.x)`; a `StringResource` parameter | A wildcard import of the package is refused outright; an alias of a listed name is refused, as KT-08 does |
| L10N-02 (K) | `*Strings` interface members have no body or default; two implementations by name | A `val title: String get() = "x"` in an interface; a module with no `Arabic*` object | Two members with the same text; an Arabic value left in English |
| L10N-02 (K) | One `*Strings` interface per module; a part is nested in it and not named `*Strings` (`ShellStrings.Crash`) | A second top-level `*Strings` interface in `core:ui` | A part declared in another file under another name |
| L10N-02 (K) | No `else` branch in a `when` over `AppLanguage` | A selector written `when (language) { AppLanguage.English -> a; else -> b }` | A language chosen with `if`, or through a map; `pick` is the only allowed form, by review |
| L10N-02 (K, plan step L6a) | Every `*Strings` interface is the type of exactly one `AppStrings` property | A new `PlantedStrings` interface with no property; two properties of one type | An interface declared outside the scanned source sets |
| L10N-03 (K) | Today's UI-03 assertion (first argument of `*Text(`, `text =`, `contentDescription =`), widened to a literal with a letter as a named text argument of every function and class of `core:designsystem` and `core:ui` that has a `String` parameter of a listed text name (`title`, `label`, `message`, `closeLabel` and the like, one list kept with the assertion; S162) | `AppTopBar(title = "Settings")`; `EmptyState(message = "Nothing")` | A literal passed through a variable, a constant or a model field; a component parameter not on the list |
| L10N-03 (K, H) | No character in the Arabic Unicode blocks outside `Arabic*Strings.kt`, `AppLanguage.kt` (each language's own name, owner, 2026-12-10) and tests. The hook reads the raw text for this one, because its other checks blank string contents | An Arabic word in a screen file | Hardcoded English, which is why the K check above and review stay |
| L10N-05 (K) | Each `LocalizedText` implementer is an object, enum entry or data class | An anonymous object; a plain class | Whether `resolve` reads the right text |
| L10N-05 (K) | No `*Strings` type and no strings selector call in a class, interface or object named `*State`, `*Intent`, `*Partial`, `*Effect` or `*Reducer` (nested ones and direct subtypes included, wherever declared) (S165) | A `DemoListReducer` that calls `demoStrings(language).title`; a `*State` field typed `DemoStrings` | Text put in State by a Processor (reviewer); sample items and copied names are allowed there |

A general "no hardcoded English" check is not possible from source text; L10N-03 is partial by nature and the
reviewer stays its gate. A missing translation, by contrast, is a compile error in every case: a missing member
(interface), a missing language for a module (`pick`), a missing module (`AppStrings`), a missing plural form
(helper), a missing data key (`when`). During the migration the K, M and H checks carry a list of modules not yet
moved; the list only shrinks and is deleted in the last step (PROC-08).

## Migration

Inventory as first counted, main at `178997f`, from the English files. The plan re-took it at `79fe652` (67 strings,
2 plurals and 77 built-in data texts) and is written from that count.

| Module | Strings | Plurals | Kotlin files (code, tests) | Notes |
|---|---|---|---|---|
| `composeApp` | 8 | 2 | 1, 4 | 9 belong to the debug crash overlay, 1 is the exit hint (`shell_exit_hint`, not read on main) |
| `core:designsystem` | 23 | 0 | 13, 0 | 22 are preview samples, 1 is the sheet handle's spoken name; Arabic lacks `preview_banner_line` |
| `core:toast` | 5 | 0 | 2, 3 | 3 are in `spoken.xml`; the public `StringResource` types change (ADR 0011) |
| `core:ui` | 5 | 0 | 1, 2 | Default screen-state texts |
| `feature:demo:impl` | 7 | 0 | 2, 1 | |
| `feature:demodetail:impl` | 6 | 0 | 1, 1 | |
| Total | 54 | 2 | 20, 11 | Arabic has 53 and 2 |
| `core:data` templates (`lane/data` and `lane/analysis`, same file) | 29 texts | 3 of them units | 1, 1 | 5 template names, 21 metric names (28 entries), 3 units; English only; every list is still a draft |
| Hardcoded today | 1 | | | The desktop window title `"Flaremap"` in `desktopApp/.../Main.kt`; moves to the app's strings, Latin in both languages (owner, Q8) |
| Demo sample data | 17 lines | | 4, 0 | English titles and lines in `DemoItemSource`, `DemoDetailSource` and the two preview providers; they get English and Arabic (owner, Q3) |
| Stays | 1 | | | Android `app_name` |

Owner, Q7 as changed on 2026-12-10: the migration runs before the feature screens are built, after the lanes in
flight that day land. The plan's steps (L1 to L10) replace the outline below where they differ. Steps, one writer
at a time on the shared contracts. The plan splits each step into one commit per module or contract, each with its
narrowest check (PROC-05, PROC-06):

1. **Foundation.** `core:localization` with its tests; `LocalAppLanguage`, the language parameter of `AppTheme` and
   the Arabic `Rtl` preview in `core:designsystem`; the L10N checks with a list of modules not yet moved (deleted in step 6); the document
   rewording. Then `core:ui` (5 strings) as the first module of the kind, which sets the pattern. Until step 3
   the app root passes the device language (`Locale.current`, as `AppTheme` reads it today) to `AppTheme`, so
   nothing changes for the user between steps.
2. **`core:designsystem`** (23) and **`core:toast`** (5, with the `LocalizedText` contract of section 4). `lane/toast`
   builds toasts outside `core:toast` (`ShellMessages.kt` and three tests in `:composeApp`); they are on main by
   then and move in this step.
3. **`:composeApp`** (8 and 2): `AppStrings`, `LocalAppProvider`, `LanguageSource` and the setting's storage. The
   setting's screen row is added to Settings in this step if that screen is on main by then, otherwise with it.
4. **Features.** `feature:demo:impl` and `feature:demodetail:impl` (13, plus their sample data), and every feature
   the merged lanes brought, one commit per feature.
5. **Templates** in `core:data` (on main by then): keys in the file, `DataStrings`, the parser.
6. **Close** (L10, 2026-12-12). Delete the not-yet-moved list and every `values*` folder; confirm no module still generates a string
   accessor.

Found on 2026-12-10, after the ADR was written: `core:data` also ships starter food tags (40 names) and trackers
(keys only). L10N-06 covers them as built-in data; the plan keys them with the templates under one `DataStrings`
interface (one sub-object per module).

Owner answers to the plan's questions, 2026-12-10:

- Starter food tags: "Follow the app language". A built-in tag shows in the current app language until someone
  renames it; after that the typed name stays. An unrenamed row's name is resolved from `DataStrings` by its starter
  key. Illness names from a template still stay as created (Q5).
- The language setting: a row in Settings, in Appearance, under the theme, opening a bottom sheet with a radio
  selection of "System default", "English" and "العربية", each language in its own script. The two names are
  constants of `AppLanguage` in `core:localization`, the one file L10N-03's Arabic-script check exempts.
- The hook checks are written with the first checks (plan step L2).

## Options rejected

- **One strings class in a core module holding every module's text** (the literal copy of Material's one
  `ColorScheme`): every feature's copy would be public to all, every lane would edit one module, and a core module
  would know each feature. Offered to the owner in Q1 and not chosen.
- **The root provides one composition local per module**: one line per module to forget, a silent English fallback
  when forgotten, and a feature's own previews cannot get Arabic without the app. Offered in Q1 and not chosen.
- **A registry keyed by type in the root local**: a missing entry shows at run time, not at compile time.
- **Strings interfaces in feature `api` modules**: other features would see text they never need (MOD-02).
- **Format strings with positional placeholders**: untyped, and a wrong argument count shows only at run time.
- **Template names as per-language maps inside the JSON**: a missing language is found by a test at best. It stays
  the likely answer for outside packs (J1).
- **A localization library**: not needed, and PROC-04 would need its own approval.
- **The device language only, with no setting** (Q2): desktop has no per-app language, so Arabic on an English
  computer would be impossible.
- **Template names that follow the language until edited** (Q5), and **the device formatter for whole dates** (Q6):
  not chosen by the owner.
- **An Arabic app name** (Q8): not chosen.
- **The sender resolves a plain `String` when it sends** (Q10): a toast already showing would keep its language,
  and every Processor would need the language. Not chosen.
- **The rules folded into the `UI` section** (Q9): not chosen.

## Consequences

- A missing translation, language, module, plural form or data key is a compile error; the Arabic gap that exists
  today could not have been committed.
- Previews show real Arabic; tests no longer depend on resources or the machine's language.
- Changing a text recompiles its module instead of regenerating resources. There are no translator files: a
  translator reads and edits Kotlin objects, or a list exported from them later.
- `core:designsystem` depends on `core:localization`, its first project dependency (ADR 0007's design check said it
  depends on nothing). The module is plain Kotlin with no Compose.
- Every feature adds four small declarations (interface, two objects, selector) and one property in `AppStrings`.
- No dependency is added or changed.

## Follow-ups

- **Material pickers in the device language** (owner, Q2: "we should find a way later for the pickers"). With
  an app language that differs from the device's, Material's date range picker (`DESIGN_SYSTEM.md` section 11) and
  its other pickers are expected to show the device's month names, labels and spoken names. UI-17 forbids
  replacing them, and ADR 0007 rejected Compose's documented override. To solve later: first confirm the behaviour
  in `material3` 1.12.0-alpha03 on each platform, then bring the options to the owner. Until then it is a known
  gap, listed in `docs/UNVERIFIED.md` with the first step.
- **Pending reminders after a language change** (B10): decided in the reminders plan.
- **Template packs from outside the app** (J1, P2): need their own decision on translations.

## Unverified

Added to `docs/UNVERIFIED.md` with the acceptance:

- Material 3's built-in texts and spoken names, and platform date and number formatters, are expected to follow the
  device language, not the app's. Not checked in the library's source (see "Follow-ups").
- A layout direction provided by the app that differs from the device's, inside Material's dialogs, sheets and
  popups on Android, iOS and desktop.
- Whether a device language change reaches a running app on iOS and desktop without a restart.
- Arabic font fallback and everything iOS (already listed).
- The precision of the widened L10N-03 assertion, until its planted violations are seen to fail.
- The Arabic texts themselves are drafts until the owner or a reader reviews them (already listed for the crash
  screen and the exit hint).
- The built-in data inventory (templates, starter tags, trackers) was re-counted on main at `22b12bf` by the plan;
  the Arabic texts for it do not exist yet.

## Small decisions taken, for review

Logged in `docs/DECISIONS-TO-REVIEW.md` as S130 to S134; the plan's own technical choices are S135 to S138.

- The language starts as System and switches when the stored value arrives, with no first-frame hold (as the theme).
  Replaced on 2026-12-12: the first frame waits for the stored settings (ADR 0007, "Amendment: the first frame waits
  for the stored settings").
- A device language the app does not have shows English.
- The `Rtl` preview becomes the Arabic preview; no sixth preview config is added.
- Negative counts use their absolute value for the plural form; a fraction uses "other".
- A toast on screen follows a language change; a posted notification does not until it is rebuilt.

## Design check

- Patterns: Strategy through a composition local, as the theme's colours (one interface, one object per language);
  Composite for the root (`AppStrings` holds the modules' objects); a value object for deferred text
  (`LocalizedText`). Rejected: a service locator keyed by type, and resource ids as the deferred text.
- SOLID: dependency inversion (a module depends on its own interface and on `AppLanguage`, never on the app);
  interface segregation (one small interface per module, not one for the app); open-closed (a new language adds one
  enum value, and the compiler lists every place that must answer).
- Clean Architecture: `AppLanguage` and `LocalizedText` are worth a tiny boundary module, because data, toasts and
  the design system all need them without Compose. No use case or domain type beyond that; plural rules are pure
  functions with a table test.

## Owner answers, 2026-12-07

Relayed by the coordinating session. Each question was asked with options and a recommendation (PROC-01).

| Q | Question | Answer |
|---|---|---|
| Q1 | How a module reads its strings without depending on the app | Modules pick by language; `AppStrings` in the app is the index (the recommended option) |
| Q2 | Who chooses the language | An in-app setting, System, English or Arabic, default System, switching without a restart. "we should find a way later for the pickers" |
| Q3 | How far "always" reaches for text no release user sees | All three: preview samples, the crash overlay and the demo sample data get English and Arabic (the recommendation left the demo data out) |
| Q4 | Where built-in template translations live | Kotlin strings in `core:data`; the template file keeps only keys |
| Q5 | An illness made from a template, after a language change | Names stay as created |
| Q6 | Dates when the app language differs from the device's | Month and weekday names from our strings; first day of the week and the 12 or 24 hour clock from the device; Western digits |
| Q7 | When the migration runs | 2026-12-07: after the current lanes merge, as one dedicated sequence. Changed by the owner on 2026-12-10: before the feature screens are built; the lanes in flight that day land first |
| Q8 | The app's name | "Flaremap" stays in Latin script |
| Q9 | Rule ids | A new `L10N` section, L10N-01 to L10N-06, with UI-03 pointing to it |
| Q10 | When text chosen outside a screen becomes words | At draw time: the sender passes a `LocalizedText` and the host resolves it, which amends ADR 0011 |
