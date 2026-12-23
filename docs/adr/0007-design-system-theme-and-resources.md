# 0007: Design system: theme, dark mode, fonts and drawables

- Status: Accepted for project components only in features, no Material import outside
  `core:designsystem`, components added when a screen needs one, Material 3 Expressive on
  `material3` 1.12.0-alpha03, vector drawables only. Accepted on 2026-11-25: a System, Light, Dark theme
  setting in P1, default System (D6); bundled fonts through one typography definition (D11, revised
  by the owner on 2026-11-30: it was "no font files now"); the parameter-provider preview pattern (D15); `@OptIn` at use sites (D9).
  Themed images provided by the theme, no drawable qualifiers (D13). Accepted on 2026-11-25: the theme starts as System and is updated when the stored setting arrives, with no first-frame hold; replaced on 2026-12-12 by the owner: the first frame waits for the stored settings, with the logo (see "Amendment: the first frame waits for the stored settings"). Proposed for the rest.
- Date: 2026-11-25
- Rules: UI-01 to UI-08, A11Y-01, A11Y-02, A11Y-05, A11Y-06, KMP-02, KT-02.

## Context

Checked on 2026-11-25 (Compose Multiplatform resources documentation and changelog):

- Resource qualifiers `-light` and `-dark` follow the **system** theme. The only documented way to
  override them in-app uses `expect`/`actual` and, outside Android, `LocalSystemTheme`, which is
  internal, deprecated in 1.12 and announced for removal.
- Vector XML is supported on every target without Android resource references. Raw SVG is not
  supported on Android.
- `material3` 1.12.0-alpha03 maps to Jetpack Material 3 1.5.0-alpha22 and needs Compose 1.12.0-beta01,
  below the project's 1.12.2. Expressive APIs need an opt-in.

`DESIGN_SYSTEM.md` section 8.3 asks for `drawable-light` and `drawable-dark` for multi-colour art.
The owner has decided that P1 has an in-app theme setting. With those qualifiers, a user who picks
Dark on a light system would see light illustrations on a dark screen.

## Decision

- Themed images (owner decision D13) work like colours:

  ```kotlin
  @Immutable
  public class AppImages(/* one DrawableResource per themed image, added when the image exists */)

  internal val LightImages: AppImages
  internal val DarkImages: AppImages

  public object AppTheme {
      public val images: AppImages @Composable get      // reads LocalAppImages
  }
  ```

  The theme provides `LocalAppImages` next to the colour scheme, so `AppTheme.images.<name>` is the
  variant of the app's active theme. Files are `<name>_light.xml` and `<name>_dark.xml` in
  `composeResources/drawable`; no `-light` or `-dark` resource qualifiers anywhere (the Android launch screen in
  `:androidApp` uses `-night`, which the system chooses before the app runs; see the 2026-12-12 amendment). Single-colour
  icons stay tinted and are not in the set. The class is added with the first themed image.
- Colour schemes are the project's own Kotlin light and dark definitions.
- Theme entry point:

  ```kotlin
  @Composable
  public fun AppTheme(
      darkTheme: Boolean = isSystemInDarkTheme(),
      reducedMotion: Boolean = false,
      density: AppDensity = AppDensity.Default,
      language: AppLanguage = LocalAppLanguage.current,
      content: @Composable () -> Unit,
  )
  ```

  Amended (localization L3, owner, 2026-12-12; S173): the language made a sixth parameter, one more than detekt's
  `LongParameterList` allows, so `spec` moved to an internal overload, `AppTheme(spec, choice, content)`, which only
  a test uses. A user-chosen theme or font would make it public again through an options type.

  `ThemeSpec` is one immutable value holding every token. As built in C18 it holds project types
  only: `light` and `dark` are each an `AppPalette` (`AppColors` with all 48 Material roles, the
  fixed ones included; `SeverityColors`; `SleepColors`; `IllnessAccents`, the seven `AccentColors`),
  plus `AppTypography`, `AppShapes` (the section 5.1 corners, `full` included) and `AppSpacing`. The
  project's spec, `AppThemeSpec`, is its default instance. That is the whole of the abstraction: it
  keeps user-chosen themes or fonts possible later without building anything for them now.
  `material3` is an `implementation` dependency of this module, so no other module sees a Material
  type; the theme converts the project types to Material's internally (UI-02).

  `ThemeMode` is `System`, `Light` or `Dark`. `:composeApp` reads it from the stored setting and resolves
  `darkTheme`. The read is asynchronous, so the theme starts as `System`; `:composeApp` collects the
  stored setting and the theme provider updates everything when the value arrives or changes. A
  read that fails leaves `System`. There is no first-frame hold, no timeout and no pre-draw
  listener (owner, 2026-11-25). Accepted cost: a brief flash at cold start when the saved choice
  differs from the system; revisit if it is noticeable on a device. Replaced on 2026-12-12: the first
  frame waits for the stored settings (see "Amendment: the first frame waits for the stored settings").

  It installs `MaterialExpressiveTheme` with the light or dark scheme, typography, shapes and the
  `AppMotion` motion scheme, and provides six internal composition locals (as built in C18):
  `LocalAppPalette`, `LocalAppTypography`, `LocalAppShapes`, `LocalSpacing`, `LocalIsDarkTheme` and
  `LocalReducedMotion`. A seventh, `LocalAppWindowSize` (C20, owner 2026-11-30), is provided not by the
  theme but by `AppWindowSizeProvider`, which the `:composeApp` root wraps around the navigation host
  with the size it reads once through `currentAppWindowSize()` (UI-09); without it the size is Compact.
  An eighth, `LocalAppDensity` (C34 step 35; `DESIGN_SYSTEM.md` section 6.1), is provided by the theme from its
  `density` parameter, Default or Compact, which the root chooses; it picks the type scale (`ThemeSpec.typography`
  or `compactTypography`), the spacing (`ThemeSpec.spacing` or `compactSpacing`; from C34 step 38 the same steps with
  the Compact values of the role-named tokens: card padding, target, screen margin, card gap, list pane width, pane
  gap, `paneInset`, `textGap`, `contentTopGap` and `blockGap`, owner S16) and Material's minimum touch target, and only components read it, never
  layout.
  A ninth, `LocalAppImages` (brand B04), is provided by the theme from `darkTheme`: the light or the dark `AppImages`
  of the themed images above. Code reads it through `AppTheme.images` and, for the logo, through `AppLogo`.
  Code reads them only through the `AppTheme` object (`colors`, `severity`, `sleep`, `accents`,
  `typography`, `shapes`, `spacing`, `isDarkTheme`, `motion`, and from C20 `windowSize`, `screenMargin`
  and `cardGap`, the last two from `AppSpacing.screenMargin` and `cardGap`, each a `ByWindowSize` of
  section 6). detekt allows exactly these names (ADR 0009). Dynamic colour is never used.
- Tokens are the tables in `DESIGN_SYSTEM.md` sections 3 to 6, copied once; raw `Color`, `dp` and
  `sp` literals exist only in this module (UI-01).
- Motion: every animation goes through `AppMotion`, which reads `LocalReducedMotion` and replaces
  morphs and spatial springs with a cross-fade (A11Y-06). As built in C18: `AppMotion.Full` and
  `AppMotion.Reduced` give `spatial(speed)` and `effects(speed)` specs, `MotionSpeed` being `Fast`,
  `Default` or `Slow`. Full motion uses Material's expressive springs for spatial movement and the
  standard scheme for colour and opacity; reduced motion makes spatial specs `snap()` and keeps the
  standard colour and opacity specs. The same rule is the motion scheme Material components get.
  Transitions for navigation come with C23. It ships with the tokens, before the
  progress indicator, and has a test for both settings. The navigation host has its transitions
  switched off until `AppMotion` exists and is then wired to it, with its own test (plan, C11 and C23).
  `:composeApp` reads the platform's reduced-motion setting and passes it to `AppTheme`.
- Components are `App*` composables (`AppText`, `AppButton`, `AppIcon`, `AppScaffold`,
  `AppTextField`, `AppProgressIndicator`, `AppSwitch` first). Each takes `modifier`, enforces the 48dp
  target, and is tested at 200% font scale and in right-to-left (A11Y-05, UI-05). Added in C27, for the owner to
  confirm: `OnCardAppButton(text, onClick, modifier, enabled, leadingIcon)`, the tonal button on `surface` for a
  control on a card (`DESIGN_SYSTEM.md` sections 3.2 and 11); a separate function, because a sixth parameter on
  `AppButton` would fail detekt's `LongParameterList` (BUILD-04). Both share one private implementation; a test reads
  each one's fill.
  Added with the person editor (P1 people row 2; S589, S593): `PrimaryAppButton` and `DestructiveAppButton`, the filled
  buttons on Material's `Button` in `primary` and `error`; `AppIdentityShapeOption`, the shape picker's tile; and the
  back interception (`AppBackInterceptionHost`, `AppBackInterceptor`; ADR 0004, amendment of 2026-12-14), through
  which a screen or form asks before a back pops its entry.
- Icons: `AppIcons` exposes drawable resources; the generated resource class stays internal.
  `AppIcon` mirrors directional icons from the layout direction in code, not through `autoMirrored`.
- Fonts (owner, 2026-11-30, revising D11): the spec's typography holds sizes, weights, line heights, zero
  letter spacing and tabular figures, with the default family, so it needs no composition. `AppTheme` loads
  the bundled families with `org.jetbrains.compose.resources.Font` (a composable) and gives the roles
  their family: display to `titleLarge` in the display family, the rest in the text family. In the
  Arabic locale (`Locale.current.language == "ar"`) it uses the Arabic families, line heights about 20%
  taller and nothing under 12sp (`DESIGN_SYSTEM.md` 4.2). Latin: Bricolage Grotesque 700 and Atkinson
  Hyperlegible Next 400, 500, 600; Arabic: Alexandria 700 (variable; the weight selects the instance)
  and IBM Plex Sans Arabic 400, 500, 600. Sources, versions, licences and sizes are in ADR 0002.
- Adaptive wrappers live here (ADR 0004).
- Previews (D15), one copy in this module, using `androidx.compose.ui.tooling.preview`:

  ```kotlin
  public enum class PreviewConfig { Light, Dark, FontScale200, Rtl, Compact }

  public data class ThemedPreviewParameter<T>(val value: T, val config: PreviewConfig)

  public abstract class ThemedPreviewParameterProvider<T> :
      PreviewParameterProvider<ThemedPreviewParameter<T>> {
      public abstract fun parameters(language: AppLanguage): Set<T>   // S190
      final override val values: Sequence<ThemedPreviewParameter<T>>
  }

  public class PreviewConfigProvider : PreviewParameterProvider<PreviewConfig>   // one-state components

  @Composable
  public fun AppPreview(config: PreviewConfig, content: @Composable () -> Unit)
  ```

  - A subclass declares only `parameters(language)`; `values` is final, so no preview can leave a variant out.
    The primary state is built in Arabic for `Rtl` and in English for the other configs, every other state in
    English (S190, ADR 0012).
  - To avoid a full product: the first element of `parameters` (the primary state) is paired with
    all five configs, every other element with `Light` and `Dark`. A screen with n states gets
    5 + 2 (n - 1) previews (`Compact` added in C34 step 40).
  - `AppPreview` applies `AppTheme` for the config, a `Surface` so the dark variant has a dark
    background, font scale 2 for `FontScale200`, right-to-left layout for `Rtl`, and the Compact density
    (`DESIGN_SYSTEM.md` section 6.1), in the light theme, for `Compact`.
  - Preview values are the screen's State data classes. No ViewModel is built in a preview.
  - `Rtl` sets the layout direction. Real Arabic strings through the annotation's locale parameter
    are tried when the pattern is first built; unproven.
- Experimental Material APIs are opted into with `@OptIn` at the use site inside this module only
  (allowed by the owner, D9).
- Pipeline for a drawable: SVG that meets section 8.2, converted with Android Studio's Vector Asset
  Studio or an equivalent converter (as `DESIGN_SYSTEM.md` section 8.4 allows; the first icon set,
  2026-11-30, was converted by the designer's script and checked by a comparison of every path, fill,
  fill rule, stroke width, cap and join against its SVG, which found no difference), saved as `core/designsystem/src/commonMain/composeResources/drawable/ic_<name>.xml`, added
  to `AppIcons`. `flaremap.checks` fails on a drawable that contains `@` or `?` references or does not
  match the naming rule (UI-04).

## Applied in C22

- `:composeApp` depends on `core:designsystem`. `ThemeSetting` (scanned, a single) maps `SettingKey.ThemeMode` to a
  `ThemeMode` and remembers the last mode it gave, in a private `MutableStateFlow` (thread-safe). `FlaremapTheme`
  collects it, starting from that last mode, and passes `mode.isDark(isSystemInDarkTheme())` to `AppTheme` as
  `darkTheme`; `App()` wraps the navigation host in it. No first-frame hold, as decided then (replaced on 2026-12-12,
  see "Amendment: the first frame waits for the stored settings"). The single outlives an Android activity, so a
  recreated root (rotation, resize) starts in the mode already shown: the flash the owner accepted then happened at
  cold start only, before the first read.
- Tests (`ThemeSettingTest`, `:composeApp` common tests, run on the JVM; the live fake ends after a failure, as the
  real store does): each stored text and its mode; the theme is System before the read, then follows a stored light
  and dark; a failed read at start stays System; a failed read after a mode keeps that mode; a root composed again
  after a stored dark mode is dark on its first frame. Planted, each reverted: light and dark swapped failed four
  tests; a failure mapped to System failed two and to Dark two; starting as Light failed the start test; ignoring the
  mode when the system is dark failed it too; starting a recreated root from System, and not remembering the last
  mode, each failed the recreation test. That `App()` uses `FlaremapTheme` has no test: nothing below the root reads
  the theme yet.
- Assumptions for the owner (PROC-01):
  - The stored texts are `system`, `light` and `dark`, written by the Settings screen when it is built; not set, or
    any other text (`Dark` included), is System (ARCH-04).
  - A failed read keeps the mode shown, and the store's flow then ends: the theme follows no change until the setting
    is read again, when the root is composed again (an Android activity recreated, or the next start), as the logging
    switch does after a failed read.
  - The stored-text constants, the theme's (`THEME_*`) and the logging switch's (`LOGGING_*`), live in `:composeApp`
    for now. When the Settings feature is built they move beside `SettingKey` in `core:data`, because a feature
    `impl` cannot depend on `:composeApp` (MOD-01); the mapping to `ThemeMode` stays in `:composeApp`.
  - The demo screens use `BasicText` and paint no background, so the theme has no visible effect until
    design-system components replace them (C27): a run of the app shows no difference between Light and Dark yet.

## Applied in C23

- Owner, 2026-11-30: reduced motion comes from an app setting, Motion = System, Reduced or Full, default System
  (SPEC H4, `DESIGN_SYSTEM.md` section 7). It is reduced when the setting is Reduced, or System and the device asks
  for reduced motion. Flare mode is not built; `MotionMode.isReduced` is where it joins as one more reason.
- `SettingKey.MotionMode` (`motion_mode`) in `core:data`, stored texts `system`, `reduced`, `full` (`MOTION_*`, in
  `:composeApp` beside the theme's for now); not set or any other text is System (ARCH-04). `MotionSetting`
  (scanned, a single) reads it as `ThemeSetting` reads the theme and remembers the last mode and the last device
  value, so a recreated root starts with the motion in use.
- The device value is `SystemReducedMotion` in `:composeApp` common code, one scanned class per platform source set
  (KMP-02), each a live flow without repeats: Android `Settings.Global.ANIMATOR_DURATION_SCALE == 0` through a
  `ContentObserver`; iOS `UIAccessibilityIsReduceMotionEnabled()` and its change notification (no opt-in needed;
  compiled for both iOS targets); desktop through the JDK's foreign function API (ADR 0002): Windows
  `SystemParametersInfoW(SPI_GETCLIENTAREAANIMATION)`, macOS
  `NSWorkspace.sharedWorkspace.accessibilityDisplayShouldReduceMotion` through `objc_msgSend`, Linux KDE's
  `kdeglobals` `[KDE] AnimationDurationFactor == 0` or GNOME's settings through libgio
  (`org.gnome.desktop.a11y.interface reduced-motion` where the key exists, else `org.gnome.desktop.interface
  enable-animations`; the schema, the key and the value's type are checked first, because GLib ends the process
  otherwise). The desktop reads again every 3 seconds, when an app window becomes active, and on Linux when
  `kdeglobals` changes (a watch on its directory). A failed read is no preference, logged once as an event named
  after the exception's type (`DesktopMotionEvent.Unreadable*`), never the exception itself, whose message can hold
  a path under the home directory (SEC-01); no native call is made before the value is collected, and the reads run
  on the io dispatcher.
- `FlaremapTheme` takes the `MotionSetting` and passes `motionMode.isReduced(device)` to `AppTheme` as
  `reducedMotion`. The mode and the device value are collected apart, so a failed read of the setting keeps its mode
  and still follows the device. At cold start the first frames have full motion until the values arrive; nothing
  moves before the first navigation, so this is not expected to be visible.
- Tests: `MotionSettingTest` (each stored text; a failed read; the effective value for each mode and device value;
  the theme following the device in System and the stored mode overriding it; a failed read still following the
  device; a recreated root starting reduced) and `DesktopSystemReducedMotionTest` (reads at once, every interval and
  on each reread, giving only changes, in virtual time; a read failing with an unexpected exception ending with no
  preference, reported; the `kdeglobals` parser; the reader for each system name;
  the real read on the machine running the test, with no failure logged). Planted, each reverted: ignoring the device
  failed two theme tests; `full` read as System failed three; not remembering the last mode failed the recreation
  test; repeats not removed failed the timing test; a wrong Windows library name failed the real-read test, and
  gave no preference, not a crash; rethrowing after an unexpected failure failed the fallback test.

## Applied in C34 step 28: modal surfaces are Material's

- Owner, 2026-12-04: modal sheets and dialogs are Material 3's own components, customised through their
  parameters, not drawn by the project ("No don't build it yourself just use the ones M3 provide with the
  customizations needed"). The same day the owner made this the rule for every component: "note that all
  components should be the m3 components we build nothing ourselves we only customize them" (UI-17).
- `AppBottomSheet` wraps `ModalBottomSheet`; `AppDialog` (step 29) wraps Material's dialog; `AppMenu`, and the
  container of an entry marked `AppModalRole.menu()`, wrap `DropdownMenu` (ADR 0004, amendment of 2026-12-17). Each is its own layer
  above the window's content, so the banner and toasts sit under an open sheet's or dialog's scrim (proof slice
  `REVIEW.md` d21). For toasts the owner changed this on 2026-12-13 (S537): they draw above the scrim, by the
  modal's own layer (ADR 0011, the layer amendment); the banner stays under it. A drawn-in-window sheet with its
  own host was proposed and set aside by this decision.
- Where Material cannot meet a design value, the gap is recorded in `UNVERIFIED.md` or taken to the owner; no
  replacement is written. For the sheet the owner answered both (2026-12-04, proof slice `REVIEW.md` d25, d26):
  with reduced motion it jumps into place (its show motion is the theme's spatial spec, which reduced motion
  snaps) while its scrim fades, accepted; the drag handle is our 36 x 4 Material `Surface` in Material's handle
  slot, placed as the frame draws it.
- The components built before this rule hand-build parts Material provides; they move onto Material 3 in C34
  steps 31a to 31g (owner, 2026-12-04, d27).

## Options rejected

- The documented environment override: needs `expect`/`actual`, an internal opt-in and a deprecated API.
- Theme qualifiers on drawables: they follow the system, so they are wrong whenever the app theme
  differs from it.
- An icon library: forbidden by UI-04.

## Consequences

- `DESIGN_SYSTEM.md` section 8.3 now describes themed images instead of qualifiers.
- A themed image costs one field in the image set and two files; forgetting the dark file is a
  compile error, because both instances must name every field.
- The Rtl preview shows layout direction with default-language strings; a public way to force the
  resource locale in a preview was not found.
- Unverified: Arabic glyph fallback on iOS and desktop, severity shape paths outside Android (needed with the first severity component).
- The fonts are bundled (2026-11-30), so the D11 deviation from `DESIGN_SYSTEM.md` section 4.1 is
  closed. Until a font file has loaded, a platform may draw the first frame in its default font.
  Rendering on Android and iOS is unverified (`UNVERIFIED.md`).
- Common mistakes the pattern invites, to watch in review: passing the abstract provider class to
  `@PreviewParameter`; a provider whose type does not match the parameter, which fails only when the
  preview renders; two equal states in `parameters`, which collapse into one because it is a `Set`.

## Amendment: the language comes from the app (ADR 0012, owner, 2026-12-10)

- `core:designsystem` depends on `core:localization`, its first project dependency; the design check's "depends on
  nothing in the project" now reads "on `core:localization` only".
- It owns `LocalAppLanguage` (default English, never an error). `AppTheme` takes the language as a parameter and
  provides the language, the layout direction and the font families together (S135); it no longer reads
  `Locale.current`. A test or preview that wants right-to-left asks for Arabic and sets no direction beside the theme.
- `AppPreview`'s `Rtl` config provides Arabic, so that preview shows Arabic text, Arabic fonts and right-to-left at
  once. This closes "Real Arabic strings ... unproven" and the consequence that the `Rtl` preview shows
  default-language strings. `PreviewConfig` keeps its five values.
- The preview samples and the spoken names are a strings pair in this module, not resources, and the base preview
  provider builds its states per language so the Arabic preview gets Arabic samples (plan
  `docs/plans/2026-12-10-localization.md`, section 2). `composeResources` keeps drawables, fonts and files, and the
  generated `Res` class stays internal.

## Amendment: the first frame waits for the stored settings (owner, 2026-12-12)

The owner replaced the accepted cold-start flash. Asked whether the first frame should wait for the stored settings,
the owner answered: "Go with 1 but the splash shouldn'tbe blank it should be the logo". On how long it may wait: "It
should wait until the load happens we can use flows for that instead of fixed time". Localization plan step L6c;
L6c-1 is the common part and desktop, L6c-2 Android and L6c-3 iOS.

- `StartupSettings` in `:composeApp` starts at application start (`startFlaremap`, every platform), on its own
  supervised scope on the injected default dispatcher (KT-05). It follows the stored language from then on, so text
  outside composition follows the stored choice, and reads the stored theme and motion once. `isReady` turns true
  when all three have given their first read, and stays true for the process.
- A failed read counts as read and leaves that setting on `System`, so a failing store never holds the logo. There is
  no time limit: a read that never answers, rather than one that fails, holds the logo. An error other than a
  storage error ends the hold and is not caught: each platform's default handling records it (owner, 2026-12-12:
  "Keep platform default"; KT-08). Android records it and closes. Desktop records it; a debug build also shows the
  crash banner, and a release build keeps running with no banner.
- A failed language read ends the language's following, as the store's flow ends after a failure. The root calls
  `StartupSettings.onRootShown()` after each of its compositions: it reads the device's language again and starts
  following again if it had ended, as the theme reads its setting again when it is composed again. One coroutine
  follows the language for the process: it follows until a failed read ends the following, then waits for the next
  showing of the root (a conflated channel keeps one that came during the following), so there is never a second
  follower and no showing is lost between two followings.
- Until `isReady`, the root shows `StartupGate`'s logo screen: `AppLogo` at `AppLogoDefaults.LaunchSize` (96dp, about
  the platforms' launch icons; owner, 2026-12-12), centred on `surface`, in the system's light or dark (the stored
  theme is not known yet) and in the language shown, which the root collects, so a language read during the hold
  reaches the logo's spoken name and direction. After it, `FlaremapTheme` starts in the theme and motion read
  at start-up and the language is the stored one, so the first screen's first frame is in the stored choices. A
  recreated Android activity finds `isReady` already true and shows no logo.
- Following the theme and the motion while shown, and their behaviour after a failed read, are unchanged: the theme
  collects them as before, starting from the values read at start-up.
- Android holds its own launch screen with a pre-draw listener and no new dependency (L6c-2, owner):
  `holdFirstFrameUntilSettingsRead` in `:composeApp`'s Android source set cancels each frame of the activity's
  content until `StartupSettings.isContentComposed`, then removes itself. That signal turns true from a
  `SideEffect` in `StartupGate`'s ready branch, after the root has composed the app's screens, not at `isReady`,
  which comes before the root recomposes; so the frame the hold lets through is the app's, and the system keeps its
  launch screen up until then. The in-app logo screen is composed behind the held frames but is meant never to be
  drawn on Android; the JVM tests prove the signal's order, not the drawing. The activity's theme in the manifest, `Theme.Flaremap.Starting`, draws the
  launch screen: from API 31 the system splash with `windowSplashScreenBackground` (the theme's `surface`, `#F8F5EE`
  or `#14130F`) and `windowSplashScreenAnimatedIcon` (the mark, `launch_mark`, the launcher icon's foreground in the
  light or the dark logo's colours); on API 30 a `windowBackground` layer-list of the same colour with the mark
  centred at the size API 31 gives it. `MainActivity` sets `Theme.Flaremap` before its window is made, whose
  background is the same colour. The launch screen follows the system's light or dark through `-night` resources in
  `:androidApp`, the one place qualifiers are used: the system draws it before the app runs, so it cannot know the
  in-app theme. The iOS launch screen waits for a Mac (L6c-3, brand plan question 4). Until then iOS shows the
  system launch screen, then the in-app logo screen.

Design check (PROC-03):

- Patterns: a gate (`StartupGate`, a guard that shows a placeholder until a condition holds) over a readiness signal
  (`isReady`, an observable latch that turns true once). A combined flow of the three settings that the root would
  collect was rejected: the root would hold the settings' values and decide readiness itself, every reader of the
  language outside composition would need the same combination, and the theme would no longer start from the values
  it already keeps for a recreated root. The latch says one thing, "the first reads are done", and each setting keeps
  its own state.
- A separate scope rather than `ApplicationScope`: `ApplicationScope` (`core:common`, public) exists for writes that
  must finish (MVI-11) and exposes only `finish`, which awaits its work; following a setting never finishes, and
  giving `ApplicationScope` a `launch` would change a public contract for one caller. The start-up scope lives in
  `AppModule` beside it, built from the injected dispatchers, and is cancelled by `stop()` (tests call it before
  `stopKoin`; Koin's annotations have no close callback).
- SOLID: single responsibility (each setting reads and maps its own key; `StartupSettings` only orders the first
  reads; the gate only chooses what to draw); dependency inversion (the settings depend on `SettingsStore` and
  `DeviceLanguage`, both interfaces with fakes in tests); open-closed (a fourth setting joins as one more wait).
- Clean Architecture: everything stays in the app module, the composition root; `core:designsystem` gains only a size
  token, and no feature module sees the start-up order. The language writer is single: the stored choice and the
  device's language reach `LanguageSetting.follow()` as one ordered stream, so a device read on the main thread and a
  stored change on another thread cannot overwrite each other.

## Amendment, 2026-12-23: an `expect` for the calendar's locale (proposed)

- Status: **Proposed, not accepted.** For the owner; the code that needs it is not merged before that.
- Rules: KMP-02, UI-02, UI-03, UI-17. Answers part of ADR 0012's follow-up "Material pickers in the device language".

Material's `DatePickerState` takes the locale that gives the calendar its weekday letters, its digits and, on Android
and desktop, its first day of the week. The type, `CalendarLocale`, is an `expect class` with no common constructor:
`java.util.Locale` on Android and desktop, `NSLocale` on iOS. `core:designsystem` would declare one function,
`internal expect fun calendarLocale(languageTag: String): CalendarLocale`, with one line for each platform.

- An interface implemented in `:composeApp`, KMP-02's usual way, cannot work: its method would return a Material type,
  which no module but `core:designsystem` may see (UI-02), and the previews and tests of the design system run without
  the app's Koin graph.
- Keeping the device's locale leaves the gap: English weekday letters under Arabic month names, or the reverse.
- The clock is not helped: Material's `TimePicker` takes no locale.

## Design check

- Patterns: Facade (`App*` components over Material); Strategy by composition local for tokens.
  A component per Material component up front was rejected: components are added on demand.
- SOLID: open-closed (features restyle through tokens, not by editing components); interface
  segregation (small parameter lists, slots instead of flags).
- Clean Architecture: the design system depends on nothing in the project. Features never see
  Material, so a Material alpha change stays inside one module.
