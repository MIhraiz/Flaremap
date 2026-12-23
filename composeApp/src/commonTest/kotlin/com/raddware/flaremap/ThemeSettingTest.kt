package com.raddware.flaremap

import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.ThemeMode
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.testing.FakeDataOpening
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.flow.transformWhile
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The stored theme setting (D6): its texts, a failed read, and the theme following it from start. */
class ThemeSettingTest {
    private val opening = FakeDataOpening()

    /** A device language the app has no text for is English (ADR 0012). */
    @Test
    fun theDeviceLanguageIsArabicOrEnglish() {
        assertEquals(AppLanguage.Arabic, appLanguageOf("ar"))
        assertEquals(AppLanguage.English, appLanguageOf("en"))
        assertEquals(AppLanguage.English, appLanguageOf("fr"))
        assertEquals(AppLanguage.English, appLanguageOf(""))
    }

    @Test
    fun eachStoredTextIsItsMode() = runTest {
        val cases = mapOf(
            null to ThemeMode.System,
            THEME_SYSTEM to ThemeMode.System,
            THEME_LIGHT to ThemeMode.Light,
            THEME_DARK to ThemeMode.Dark,
            "Dark" to ThemeMode.System,
            "" to ThemeMode.System,
        )

        cases.forEach { (text, mode) ->
            val store = ReadsSettingsStore(Outcome.Success(text))
            assertEquals(listOf(mode), ThemeSetting(store, opening).modes().toList(), "Stored: $text")
            assertEquals(listOf(SettingKey.ThemeMode), store.observed)
        }
    }

    @Test
    fun aFailedReadGivesNoModeAndAChangeGivesTheNewOne() = runTest {
        val store = ReadsSettingsStore(
            Outcome.Success(THEME_LIGHT),
            Outcome.Success(THEME_DARK),
            Outcome.Failure(AppError.Storage),
        )

        assertEquals(listOf(ThemeMode.Light, ThemeMode.Dark), ThemeSetting(store, opening).modes().toList())
    }

    @Test
    fun theThemeIsSystemUntilTheStoredModeArrivesThenFollowsIt() = runComposeUiTest {
        val store = LiveSettingsStore()
        var dark = false
        setContent {
            FlaremapTheme(
                appearanceOf(ThemeSetting(store, opening), fullMotionSetting()),
                language = AppLanguage.English,
                systemIsDark = true,
            ) {
                val isDark = AppTheme.isDarkTheme
                SideEffect { dark = isDark }
            }
        }

        waitForIdle()
        assertTrue(dark, "System, which is dark here, before the read")

        store.arrive(Outcome.Success(THEME_LIGHT))
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { !dark }

        store.arrive(Outcome.Success(THEME_DARK))
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { dark }
    }

    @Test
    fun aFailedReadAtStartStaysSystem() = runComposeUiTest {
        val store = LiveSettingsStore()
        var dark = true
        setContent {
            FlaremapTheme(
                appearanceOf(ThemeSetting(store, opening), fullMotionSetting()),
                language = AppLanguage.English,
                systemIsDark = false,
            ) {
                val isDark = AppTheme.isDarkTheme
                SideEffect { dark = isDark }
            }
        }

        store.arrive(Outcome.Failure(AppError.Storage))
        waitForIdle()

        assertEquals(false, dark, "System, which is light here")
    }

    @Test
    fun aFailedReadAfterAModeKeepsThatMode() = runComposeUiTest {
        val store = LiveSettingsStore()
        var dark = false
        setContent {
            FlaremapTheme(
                appearanceOf(ThemeSetting(store, opening), fullMotionSetting()),
                language = AppLanguage.English,
                systemIsDark = false,
            ) {
                val isDark = AppTheme.isDarkTheme
                SideEffect { dark = isDark }
            }
        }

        store.arrive(Outcome.Success(THEME_DARK))
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { dark }
        store.arrive(Outcome.Failure(AppError.Storage))
        waitForIdle()

        assertTrue(dark, "The stored dark mode, not System")
    }

    @Test
    fun aRecreatedRootStartsInTheModeAlreadyShown() = runComposeUiTest {
        val setting = ThemeSetting(LiveSettingsStore().apply { arrive(Outcome.Success(THEME_DARK)) }, opening)
        var generation by mutableIntStateOf(0)
        val firstFrames = mutableMapOf<Int, Boolean>()
        var dark = false
        setContent {
            key(generation) {
                val shown = generation
                val appearance = appearanceOf(setting, fullMotionSetting())
                FlaremapTheme(appearance, language = AppLanguage.English, systemIsDark = false) {
                    val isDark = AppTheme.isDarkTheme
                    SideEffect {
                        firstFrames.getOrPut(shown) { isDark }
                        dark = isDark
                    }
                }
            }
        }
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { dark }
        assertEquals(false, firstFrames[0], "Cold start: System, which is light here")

        generation = 1
        waitForIdle()

        assertEquals(true, firstFrames[1], "The recreated root's first frame is the dark mode already shown")
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
    }
}

/** Each [observe] gives [reads], in order, then completes, as the store does after a failure. */
private class ReadsSettingsStore(private vararg val reads: Outcome<String?>) : SettingsStore {
    val observed = mutableListOf<SettingKey>()

    override fun observe(key: SettingKey): Flow<Outcome<String?>> {
        observed += key
        return flowOf(*reads)
    }

    override suspend fun put(key: SettingKey, value: String?): Outcome<Unit> = Outcome.Success(Unit)
}

/**
 * A store whose value arrives when the test emits it, as a real read arrives after the first frame. Each [observe]
 * replays the last read and ends after a failure, as the real store does.
 */
private class LiveSettingsStore : SettingsStore {
    private val reads = MutableSharedFlow<Outcome<String?>>(replay = 1)

    fun arrive(read: Outcome<String?>) {
        check(reads.tryEmit(read))
    }

    override fun observe(key: SettingKey): Flow<Outcome<String?>> = reads.transformWhile { read ->
        emit(read)
        read is Outcome.Success
    }

    override suspend fun put(key: SettingKey, value: String?): Outcome<Unit> = Outcome.Success(Unit)
}
