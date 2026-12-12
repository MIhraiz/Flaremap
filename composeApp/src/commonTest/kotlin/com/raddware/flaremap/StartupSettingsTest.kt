package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.designsystem.ThemeMode
import com.raddware.flaremap.core.localization.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.transformWhile
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The first frame waits for the stored language, theme and motion (owner, 2026-12-12), with no time limit. */
class StartupSettingsTest {
    private val store = KeyedSettingsStore()
    private val language = LanguageSetting(store, FakeDeviceLanguage("en"))
    private val theme = ThemeSetting(store)
    private val motion = MotionSetting(store, FakeSystemReducedMotion())

    private fun TestScope.startup(): StartupSettings = StartupSettings(language, theme, motion, backgroundScope)

    @Test
    fun itIsReadyOnlyOnceAllThreeHaveBeenRead() = runTest {
        val startup = startup()
        startup.start()
        runCurrent()
        assertFalse(startup.isReady.value, "Nothing read")

        store.arrive(SettingKey.Language, Outcome.Success(LANGUAGE_ARABIC))
        runCurrent()
        assertFalse(startup.isReady.value, "The language only")

        store.arrive(SettingKey.ThemeMode, Outcome.Success(THEME_DARK))
        runCurrent()
        assertFalse(startup.isReady.value, "The language and the theme")

        store.arrive(SettingKey.MotionMode, Outcome.Success(MOTION_REDUCED))
        runCurrent()
        assertTrue(startup.isReady.value, "All three")
        assertEquals(AppLanguage.Arabic, language.language.value)
        assertEquals(ThemeMode.Dark, theme.lastMode)
        assertEquals(MotionMode.Reduced, motion.lastMode)
    }

    @Test
    fun failedReadsCountAsReadAndLeaveSystem() = runTest {
        val startup = startup()
        startup.start()
        listOf(SettingKey.Language, SettingKey.ThemeMode, SettingKey.MotionMode).forEach { key ->
            store.arrive(key, Outcome.Failure(AppError.Storage))
        }
        runCurrent()

        assertTrue(startup.isReady.value)
        assertEquals(AppLanguage.English, language.language.value, "System, the device's language")
        assertEquals(ThemeMode.System, theme.lastMode)
        assertEquals(MotionMode.System, motion.lastMode)
    }

    /** The owner's choice (2026-12-12): no time limit, so a read that never answers holds the logo. */
    @Test
    fun aReadThatNeverAnswersHoldsTheFirstFrame() = runTest {
        val startup = startup()
        startup.start()
        store.arrive(SettingKey.Language, Outcome.Success(LANGUAGE_ARABIC))
        store.arrive(SettingKey.ThemeMode, Outcome.Success(THEME_DARK))
        advanceUntilIdle()

        assertFalse(startup.isReady.value)
    }

    @Test
    fun aFailureThatEscapesAReadStillEndsTheHold() = runTest {
        val broken = object : SettingsStore {
            override fun observe(key: SettingKey): Flow<Outcome<String?>> =
                if (key == SettingKey.ThemeMode) flow { error("A programming error") } else store.observe(key)

            override suspend fun put(key: SettingKey, value: String?): Outcome<Unit> = Outcome.Success(Unit)
        }
        val startup = StartupSettings(language, ThemeSetting(broken), motion, backgroundScope)

        assertFailsWith<IllegalStateException> { startup.follow() }
        assertTrue(startup.isReady.value)
    }

    @Test
    fun theLanguageFollowsTheStoredChoiceWithNoScreen() = runTest {
        val startup = startup()
        backgroundScope.launch { startup.follow() }
        store.arrive(SettingKey.Language, Outcome.Success(LANGUAGE_SYSTEM))
        runCurrent()
        assertEquals(AppLanguage.English, language.language.value)

        store.arrive(SettingKey.Language, Outcome.Success(LANGUAGE_ARABIC))
        runCurrent()

        assertEquals(AppLanguage.Arabic, language.language.value)
    }
}

/**
 * A store whose reads arrive when the test sends them, one stream per key. Each [observe] replays the key's last read
 * and ends after a failure, as the real store does.
 */
private class KeyedSettingsStore : SettingsStore {
    private val reads = SettingKey.entries.associateWith { MutableSharedFlow<Outcome<String?>>(replay = 1) }

    fun arrive(key: SettingKey, read: Outcome<String?>) {
        check(reads.getValue(key).tryEmit(read))
    }

    override fun observe(key: SettingKey): Flow<Outcome<String?>> = reads.getValue(key).transformWhile { read ->
        emit(read)
        read is Outcome.Success
    }

    override suspend fun put(key: SettingKey, value: String?): Outcome<Unit> = Outcome.Success(Unit)
}
