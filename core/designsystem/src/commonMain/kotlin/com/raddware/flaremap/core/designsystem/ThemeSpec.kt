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
 * Every token of the design system in one value (ADR 0007). [AppTheme] takes it as a parameter with
 * [AppThemeSpec] as default, which keeps a later user-chosen theme or font possible.
 */
@Immutable
public data class ThemeSpec(
    val light: AppPalette,
    val dark: AppPalette,
    val typography: AppTypography,
    val shapes: AppShapes,
    val spacing: AppSpacing,
)

/** The project's tokens, from `DESIGN_SYSTEM.md` sections 3 to 6. */
public val AppThemeSpec: ThemeSpec = ThemeSpec(
    light = AppPalette(LightColors, LightSeverity, LightSleep, LightAccents),
    dark = AppPalette(DarkColors, DarkSeverity, DarkSleep, DarkAccents),
    typography = DefaultTypography,
    shapes = DefaultShapes,
    spacing = DefaultSpacing,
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
