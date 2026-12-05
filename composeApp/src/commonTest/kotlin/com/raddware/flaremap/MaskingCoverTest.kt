package com.raddware.flaremap

import com.raddware.flaremap.core.designsystem.AppThemeSpec
import com.raddware.flaremap.core.designsystem.ThemeMode
import kotlin.test.Test
import kotlin.test.assertEquals

/** The iOS app-switcher cover is the background colour of the theme the app shows (S8, S14). */
class MaskingCoverTest {
    private val light = AppThemeSpec.light.colors.background
    private val dark = AppThemeSpec.dark.colors.background

    @Test
    fun theSystemModeFollowsTheSystem() {
        assertEquals(light, maskingCoverColor(ThemeMode.System, systemIsDark = false))
        assertEquals(dark, maskingCoverColor(ThemeMode.System, systemIsDark = true))
    }

    @Test
    fun aChosenModeWinsOverTheSystem() {
        assertEquals(light, maskingCoverColor(ThemeMode.Light, systemIsDark = true))
        assertEquals(dark, maskingCoverColor(ThemeMode.Dark, systemIsDark = false))
    }
}
