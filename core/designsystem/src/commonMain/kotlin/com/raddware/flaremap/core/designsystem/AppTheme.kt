package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp

internal val LocalAppPalette = staticCompositionLocalOf { AppThemeSpec.light }
internal val LocalAppTypography = staticCompositionLocalOf { AppThemeSpec.typography }
internal val LocalAppShapes = staticCompositionLocalOf { AppThemeSpec.shapes }
internal val LocalSpacing = staticCompositionLocalOf { AppThemeSpec.spacing }
internal val LocalIsDarkTheme = staticCompositionLocalOf { false }
internal val LocalReducedMotion = staticCompositionLocalOf { false }

/** Compact until the root provides the window's size through [AppWindowSizeProvider]. */
internal val LocalAppWindowSize = staticCompositionLocalOf { AppWindowSize.Compact }

/**
 * The app's theme (ADR 0007). [darkTheme] is the only light or dark switch; `:composeApp` resolves it from
 * the stored [ThemeMode]. [reducedMotion] is the platform's setting or flare mode. Dynamic colour is never
 * used.
 */
@Composable
public fun AppTheme(
    spec: ThemeSpec = AppThemeSpec,
    darkTheme: Boolean = isSystemInDarkTheme(),
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) spec.dark else spec.light
    val colorScheme = remember(palette.colors) { palette.colors.toColorScheme() }
    val typography = remember(spec.typography) { spec.typography.toMaterial() }
    val shapes = remember(spec.shapes) { spec.shapes.toMaterial() }
    CompositionLocalProvider(
        LocalAppPalette provides palette,
        LocalAppTypography provides spec.typography,
        LocalAppShapes provides spec.shapes,
        LocalSpacing provides spec.spacing,
        LocalIsDarkTheme provides darkTheme,
        LocalReducedMotion provides reducedMotion,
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

    public val motion: AppMotion
        @Composable @ReadOnlyComposable
        get() = AppMotion.of(LocalReducedMotion.current)

    /** The window's size class, read once by the root (UI-09). */
    public val windowSize: AppWindowSize
        @Composable @ReadOnlyComposable
        get() = LocalAppWindowSize.current

    /** The margin between the window edge and the content for this window size (section 6). */
    public val screenMargin: Dp
        @Composable @ReadOnlyComposable
        get() = LocalSpacing.current.screenMargin.of(LocalAppWindowSize.current)

    /** The gap between cards for this window size (section 6). */
    public val cardGap: Dp
        @Composable @ReadOnlyComposable
        get() = LocalSpacing.current.cardGap.of(LocalAppWindowSize.current)
}
