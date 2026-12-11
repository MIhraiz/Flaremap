package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.Immutable

/** The colours of one theme: the Material roles plus the project's severity, sleep and accent colours. */
@Immutable
public data class AppPalette(
    val colors: AppColors,
    val severity: SeverityColors,
    val sleep: SleepColors,
    val accents: IllnessAccents,
)

/**
 * Every token of the design system in one value (ADR 0007). [AppTheme] uses [AppThemeSpec]; an internal overload
 * takes another spec, which keeps a later user-chosen theme or font possible (S173). [typography] is the Default
 * density's type scale and [compactTypography] the Compact one's, and likewise [spacing] and [compactSpacing]
 * (section 6.1).
 */
@Immutable
public data class ThemeSpec(
    val light: AppPalette,
    val dark: AppPalette,
    val typography: AppTypography,
    val compactTypography: AppTypography,
    val shapes: AppShapes,
    val spacing: AppSpacing,
    val compactSpacing: AppSpacing,
)

/** The project's tokens, from `DESIGN_SYSTEM.md` sections 3 to 6. */
public val AppThemeSpec: ThemeSpec = ThemeSpec(
    light = AppPalette(LightColors, LightSeverity, LightSleep, LightAccents),
    dark = AppPalette(DarkColors, DarkSeverity, DarkSleep, DarkAccents),
    typography = DefaultTypography,
    compactTypography = CompactTypography,
    shapes = DefaultShapes,
    spacing = DefaultSpacing,
    compactSpacing = CompactSpacing,
)

/** The theme the user chose in Settings; the default is [System] (`DESIGN_SYSTEM.md` section 2). */
public enum class ThemeMode {
    System,
    Light,
    Dark,
    ;

    /** Whether this mode shows the dark theme when the system is dark or not. */
    public fun isDark(systemIsDark: Boolean): Boolean = when (this) {
        System -> systemIsDark
        Light -> false
        Dark -> true
    }
}
