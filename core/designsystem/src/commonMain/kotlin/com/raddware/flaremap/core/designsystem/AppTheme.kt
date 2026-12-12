package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.raddware.flaremap.core.localization.AppLanguage

/**
 * The app's language (ADR 0012), provided by [AppTheme] with the layout direction and fonts that go with it. A module
 * reads its strings through it; English until a theme provides one.
 */
public val LocalAppLanguage: ProvidableCompositionLocal<AppLanguage> = staticCompositionLocalOf { AppLanguage.English }

internal val LocalAppPalette = staticCompositionLocalOf { AppThemeSpec.light }
internal val LocalAppTypography = staticCompositionLocalOf { AppThemeSpec.typography }
internal val LocalAppShapes = staticCompositionLocalOf { AppThemeSpec.shapes }
internal val LocalSpacing = staticCompositionLocalOf { AppThemeSpec.spacing }
internal val LocalIsDarkTheme = staticCompositionLocalOf { false }
internal val LocalReducedMotion = staticCompositionLocalOf { false }
internal val LocalAppDensity = staticCompositionLocalOf { AppDensity.Default }
internal val LocalAppImages = staticCompositionLocalOf { LightImages }

/** No space until the shell provides the pill's through [AppShellInsetProvider]. */
internal val LocalShellBottomInset = staticCompositionLocalOf { 0.dp }

/** No space until the shell provides the rail's through [AppShellInsetProvider]. */
internal val LocalShellStartInset = staticCompositionLocalOf { 0.dp }

/** Compact until the root provides the window's size through [AppWindowSizeProvider]. */
internal val LocalAppWindowSize = staticCompositionLocalOf { AppWindowSize.Compact }

/**
 * The app's theme (ADR 0007). [darkTheme] is the only light or dark switch; `:composeApp` resolves it from
 * the stored [ThemeMode]. [reducedMotion] is the platform's setting or flare mode. Dynamic colour is never
 * used. [language] sets the language, the layout direction and the fonts together, so they cannot disagree (ADR 0012,
 * S135): right to left and the Arabic families and line heights for Arabic (section 4), whatever the device's own
 * language or direction. Left out, it keeps the language already provided, English at the root (S170). [density]
 * picks the type scale, the spacing and the smallest touch target (section 6.1). The tokens are [AppThemeSpec];
 * another spec goes through the internal overload (S173).
 */
@Composable
public fun AppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    reducedMotion: Boolean = false,
    density: AppDensity = AppDensity.Default,
    language: AppLanguage = LocalAppLanguage.current,
    content: @Composable () -> Unit,
) {
    AppTheme(AppThemeSpec, ThemeChoice(darkTheme, reducedMotion, density, language), content)
}

/** What [AppTheme] was asked for, beside the tokens. */
internal class ThemeChoice(
    val darkTheme: Boolean,
    val reducedMotion: Boolean = false,
    val density: AppDensity = AppDensity.Default,
    val language: AppLanguage = AppLanguage.English,
)

/**
 * [AppTheme] with the tokens of [spec] instead of [AppThemeSpec] (S173): internal, because only a test gives another
 * spec today; a user-chosen theme or font would make it public again, through an options type.
 */
@Composable
internal fun AppTheme(spec: ThemeSpec, choice: ThemeChoice, content: @Composable () -> Unit) {
    val darkTheme = choice.darkTheme
    val reducedMotion = choice.reducedMotion
    val density = choice.density
    val language = choice.language
    val palette = if (darkTheme) spec.dark else spec.light
    val colorScheme = remember(palette.colors) { palette.colors.toColorScheme() }
    val arabic = language == AppLanguage.Arabic
    val families = if (arabic) arabicFontFamilies() else latinFontFamilies()
    val sizes = if (density == AppDensity.Compact) spec.compactTypography else spec.typography
    val appTypography = remember(sizes, families, arabic) { sizes.withFonts(families, arabic) }
    val typography = remember(appTypography) { appTypography.toMaterial() }
    val shapes = remember(spec.shapes) { spec.shapes.toMaterial() }
    CompositionLocalProvider(
        LocalAppPalette provides palette,
        LocalAppTypography provides appTypography,
        LocalAppShapes provides spec.shapes,
        LocalSpacing provides if (density == AppDensity.Compact) spec.compactSpacing else spec.spacing,
        LocalIsDarkTheme provides darkTheme,
        LocalReducedMotion provides reducedMotion,
        LocalAppDensity provides density,
        LocalAppImages provides if (darkTheme) DarkImages else LightImages,
        LocalAppLanguage provides language,
        LocalLayoutDirection provides if (language.isRightToLeft) LayoutDirection.Rtl else LayoutDirection.Ltr,
        // Material's own minimum, so its components and ours pad to the same target.
        LocalMinimumInteractiveComponentSize provides density.minimumTarget,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = AppMotion.of(reducedMotion).scheme,
            shapes = shapes,
            typography = typography,
            content = content,
        )
    }
}

/** The tokens of the active theme. Components read these, never raw values (UI-01). */
public object AppTheme {
    public val colors: AppColors
        @Composable @ReadOnlyComposable
        get() = LocalAppPalette.current.colors

    public val severity: SeverityColors
        @Composable @ReadOnlyComposable
        get() = LocalAppPalette.current.severity

    public val sleep: SleepColors
        @Composable @ReadOnlyComposable
        get() = LocalAppPalette.current.sleep

    public val accents: IllnessAccents
        @Composable @ReadOnlyComposable
        get() = LocalAppPalette.current.accents

    public val typography: AppTypography
        @Composable @ReadOnlyComposable
        get() = LocalAppTypography.current

    public val shapes: AppShapes
        @Composable @ReadOnlyComposable
        get() = LocalAppShapes.current

    public val spacing: AppSpacing
        @Composable @ReadOnlyComposable
        get() = LocalSpacing.current

    public val isDarkTheme: Boolean
        @Composable @ReadOnlyComposable
        get() = LocalIsDarkTheme.current

    /** The images of the active theme, the light or the dark version (ADR 0007). */
    public val images: AppImages
        @Composable @ReadOnlyComposable
        get() = LocalAppImages.current

    public val motion: AppMotion
        @Composable @ReadOnlyComposable
        get() = AppMotion.of(LocalReducedMotion.current)

    /** The size profile the root chose (section 6.1). For components only: features never read it (UI-09). */
    internal val density: AppDensity
        @Composable @ReadOnlyComposable
        get() = LocalAppDensity.current

    /** The window's size class, read once by the root (UI-09). */
    public val windowSize: AppWindowSize
        @Composable @ReadOnlyComposable
        get() = LocalAppWindowSize.current

    /**
     * The space at the bottom that the shell's floating pill takes, which a screen's scrolling content adds to its
     * bottom `contentPadding` so the last item is never covered (`DESIGN_SYSTEM.md` section 9.1).
     */
    public val shellBottomInset: Dp
        @Composable @ReadOnlyComposable
        get() = LocalShellBottomInset.current

    /**
     * The space at the start that the shell's rail takes on a wider window, which a screen's content adds to its
     * start padding so it begins beside the rail, not under it (S120).
     */
    public val shellStartInset: Dp
        @Composable @ReadOnlyComposable
        get() = LocalShellStartInset.current

    /** The margin between the window edge and the content for this window size (section 6). */
    public val screenMargin: Dp
        @Composable @ReadOnlyComposable
        get() = LocalSpacing.current.screenMargin.of(LocalAppWindowSize.current)

    /** The gap between cards for this window size (section 6). */
    public val cardGap: Dp
        @Composable @ReadOnlyComposable
        get() = LocalSpacing.current.cardGap.of(LocalAppWindowSize.current)
}
