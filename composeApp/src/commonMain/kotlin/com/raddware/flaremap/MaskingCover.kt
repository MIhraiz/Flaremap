package com.raddware.flaremap

import androidx.compose.ui.graphics.Color
import com.raddware.flaremap.core.designsystem.AppThemeSpec
import com.raddware.flaremap.core.designsystem.ThemeMode

/**
 * The colour of the cover that hides the app in the iOS app switcher: the background of the theme the app shows, so
 * the user's chosen mode wins over the system's (S8, S14 in `docs/DECISIONS-TO-REVIEW.md`).
 */
internal fun maskingCoverColor(mode: ThemeMode, systemIsDark: Boolean): Color {
    val palette = if (mode.isDark(systemIsDark)) AppThemeSpec.dark else AppThemeSpec.light
    return palette.colors.background
}
