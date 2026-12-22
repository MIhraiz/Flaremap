package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/**
 * How a metric input (yes/no chips, duration chips, Bristol input, severity input; DS4) looks and
 * behaves apart from its value, in one value so each signature stays short (BUILD-04).
 */
@Immutable
public data class AppMetricInputOptions(
    /**
     * Not enabled, an input ignores taps and keys and screen readers read it as disabled. Chips, steppers and the
     * text field show Material's disabled colours; the shapes and buttons that carry meaning in their colour fade to
     * the disabled opacity in their own colours (S1020).
     */
    val enabled: Boolean = true,
    /**
     * Where the input sits, which gives the unselected container of its chips and buttons (`AppChipPlacement`,
     * `DESIGN_SYSTEM.md` section 3.2). A sheet by default, because the check-in and the metric editor are sheets
     * (illness profiles design, section 3; S1024).
     */
    val placement: AppChipPlacement = AppChipPlacement.Sheet,
)

/**
 * The colour of the surface a metric input sits on itself (the screen, a card or a sheet), which a severity shape's
 * fill is judged against for its edge (`DESIGN_SYSTEM.md` section 3.4; S1031).
 */
@Composable
@ReadOnlyComposable
internal fun AppChipPlacement.metricSurface(): Color = when (this) {
    AppChipPlacement.Screen -> AppTheme.colors.surface
    AppChipPlacement.Card -> AppTheme.colors.surfaceContainer
    AppChipPlacement.Sheet -> AppTheme.colors.surfaceContainerLow
}

/** The colour of the container a metric input's chips and buttons are drawn against (S1024). */
@Composable
@ReadOnlyComposable
internal fun AppChipPlacement.metricContainer(): Color = when (this) {
    AppChipPlacement.Screen -> AppTheme.colors.surfaceContainer
    AppChipPlacement.Card -> AppTheme.colors.surface
    AppChipPlacement.Sheet -> AppTheme.colors.surfaceContainerHigh
}
