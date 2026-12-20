package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.Immutable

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
