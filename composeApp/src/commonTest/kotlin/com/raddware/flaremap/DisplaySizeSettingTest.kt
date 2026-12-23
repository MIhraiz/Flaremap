package com.raddware.flaremap

import androidx.compose.runtime.SideEffect
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.designsystem.AppDensity
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.testing.FakeDataOpening
import com.raddware.flaremap.core.testing.FakeSettingsStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

private const val TIMEOUT_MILLIS = 5_000L

/** The stored display size (SPEC, desktop density review b1): its texts, the platform's Automatic and the theme. */
class DisplaySizeSettingTest {
    private val opening = FakeDataOpening()

    @Test
    fun eachStoredTextIsItsMode() = runTest {
        val cases = mapOf(
            null to DisplaySizeMode.Automatic,
            DISPLAY_SIZE_AUTOMATIC to DisplaySizeMode.Automatic,
            DISPLAY_SIZE_COMPACT to DisplaySizeMode.Compact,
            DISPLAY_SIZE_DEFAULT to DisplaySizeMode.Default,
            "Compact" to DisplaySizeMode.Automatic,
            "" to DisplaySizeMode.Automatic,
        )

        cases.forEach { (text, mode) ->
            val store = FakeSettingsStore(listOfNotNull(text?.let { SettingKey.DisplaySize to it }).toMap())
            val setting = DisplaySizeSetting(store, opening, buildInfoOf("Desktop"))
            assertEquals(mode, setting.modes().first(), "Stored: $text")
        }
    }

    @Test
    fun automaticIsCompactOnTheDesktopAndDefaultOnThePhones() {
        assertEquals(AppDensity.Compact, DisplaySizeMode.Automatic.density(isDesktop = true))
        assertEquals(AppDensity.Default, DisplaySizeMode.Automatic.density(isDesktop = false))
        assertEquals(AppDensity.Compact, DisplaySizeMode.Compact.density(isDesktop = false))
        assertEquals(AppDensity.Default, DisplaySizeMode.Default.density(isDesktop = true))
    }

    @Test
    fun onlyTheDesktopPlatformTextIsTheDesktop() {
        val store = FakeSettingsStore()

        assertEquals(AppDensity.Compact, DisplaySizeSetting(store, opening, buildInfoOf(DESKTOP_PLATFORM)).lastDensity)
        assertEquals(AppDensity.Default, DisplaySizeSetting(store, opening, buildInfoOf("Android")).lastDensity)
        assertEquals(AppDensity.Default, DisplaySizeSetting(store, opening, buildInfoOf("iOS")).lastDensity)
    }

    @Test
    fun aFailedReadGivesNoModeAndKeepsTheLastOne() = runTest {
        val store = FakeSettingsStore()
        store.readFailure = AppError.Storage
        val setting = DisplaySizeSetting(store, opening, buildInfoOf("Desktop"))

        assertEquals(emptyList(), setting.modes().toList())
        assertEquals(DisplaySizeMode.Automatic, setting.lastMode)
    }

    @Test
    fun theThemeFollowsTheChoiceLive() = runComposeUiTest {
        val store = FakeSettingsStore()
        var target: Dp = Dp.Unspecified
        setContent {
            FlaremapTheme(
                appearanceOf(
                    ThemeSetting(store, opening),
                    fullMotionSetting(),
                    DisplaySizeSetting(store, opening, buildInfoOf("Android")),
                ),
                language = AppLanguage.English,
                systemIsDark = false,
            ) {
                val size = AppTheme.spacing.minTouchTarget
                SideEffect { target = size }
            }
        }

        waitForIdle()
        val standard = target

        assertEquals(Outcome.Success(Unit), store.put(SettingKey.DisplaySize, DISPLAY_SIZE_COMPACT))
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { target < standard }

        store.put(SettingKey.DisplaySize, DISPLAY_SIZE_DEFAULT)
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { target == standard }
    }
}
