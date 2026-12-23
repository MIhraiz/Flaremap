package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.data.onboarding.StartPoint
import com.raddware.flaremap.core.data.opening.DataState
import com.raddware.flaremap.core.data.opening.StorageCause
import com.raddware.flaremap.core.designsystem.ThemeMode
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.testing.FakeDataOpening
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.transformWhile
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The first frame waits for the stored language, theme, motion and display size (owner, 2026-12-12); no limit. */
internal val STARTUP_KEYS = setOf(
    SettingKey.Language,
    SettingKey.ThemeMode,
    SettingKey.MotionMode,
    SettingKey.DisplaySize,
)

class StartupSettingsTest {
    private val store = KeyedSettingsStore()
    private val opening = FakeDataOpening()
    private val language = LanguageSetting(store, opening, FakeDeviceLanguage("en"))
    private val theme = ThemeSetting(store, opening)
    private val motion = MotionSetting(store, opening, FakeSystemReducedMotion())
    private val displaySize = DisplaySizeSetting(store, opening, buildInfoOf("Desktop"))

    private fun TestScope.startup(): StartupSettings =
        StartupSettings(opening, language, theme, motion, displaySize, backgroundScope)

    @Test
    fun itIsReadyOnlyOnceAllFourHaveBeenRead() = runTest {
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
        assertFalse(startup.isReady.value, "Not the display size")

        store.arrive(SettingKey.DisplaySize, Outcome.Success(DISPLAY_SIZE_DEFAULT))
        runCurrent()
        assertTrue(startup.isReady.value, "All four")
        assertEquals(AppLanguage.Arabic, language.language.value)
        assertEquals(ThemeMode.Dark, theme.lastMode)
        assertEquals(MotionMode.Reduced, motion.lastMode)
        assertEquals(DisplaySizeMode.Default, displaySize.lastMode)
    }

    /** Holding back any one of the three holds the first frame, so no single wait can be dropped. */
    @Test
    fun eachSettingHoldsTheFirstFrameUntilItIsRead() = runTest {
        val reads = mapOf(
            SettingKey.Language to Outcome.Success(LANGUAGE_ARABIC),
            SettingKey.ThemeMode to Outcome.Success(THEME_DARK),
            SettingKey.MotionMode to Outcome.Success(MOTION_REDUCED),
            SettingKey.DisplaySize to Outcome.Success(DISPLAY_SIZE_COMPACT),
        )
        reads.keys.forEach { held ->
            val store = KeyedSettingsStore()
            val startup = StartupSettings(
                opening,
                LanguageSetting(store, opening, FakeDeviceLanguage("en")),
                ThemeSetting(store, opening),
                MotionSetting(store, opening, FakeSystemReducedMotion()),
                DisplaySizeSetting(store, opening, buildInfoOf("Desktop")),
                backgroundScope,
            )
            startup.start()
            (reads - held).forEach { (key, read) -> store.arrive(key, read) }
            runCurrent()
            assertFalse(startup.isReady.value, "$held held back")

            store.arrive(held, reads.getValue(held))
            runCurrent()
            assertTrue(startup.isReady.value, "$held read")
        }
    }

    /** ADR 0015: the first attempt to open the data is made with the start, and nothing is read before it worked. */
    @Test
    fun nothingIsReadUntilTheDataIsOpen() = runTest {
        val late = FakeDataOpening(DataState.NotTried, DataState.Refused(StorageCause.Damaged, detail = null))
        val device = FakeDeviceLanguage("en")
        val language = LanguageSetting(store, late, device)
        val startup = StartupSettings(
            late,
            language,
            ThemeSetting(store, late),
            MotionSetting(store, late, FakeSystemReducedMotion()),
            DisplaySizeSetting(store, late, buildInfoOf("Desktop")),
            backgroundScope,
        )
        STARTUP_KEYS.forEach { store.arrive(it, Outcome.Success(null)) }
        startup.start()
        runCurrent()

        assertEquals(1, late.attempts)
        assertEquals(emptyList(), store.observed)
        assertFalse(startup.isReady.value)
        // The start error is in the device's language, also when that changes under it (S303).
        device.current = "ar"
        startup.onRootShown()
        runCurrent()
        assertEquals(AppLanguage.Arabic, language.language.value)

        late.arrive(DataState.Opened(StartPoint.App))
        runCurrent()

        assertEquals(STARTUP_KEYS, store.observed.toSet())
        assertTrue(startup.isReady.value)
    }

    /** As the theme reads again when composed again: a failed read is followed again once the root is shown. */
    @Test
    fun aFailedLanguageReadIsFollowedAgainWhenTheRootIsShown() = runTest {
        val startup = startup()
        startup.start()
        store.arrive(SettingKey.Language, Outcome.Failure(AppError.Storage))
        runCurrent()
        assertEquals(AppLanguage.English, language.language.value)

        store.arrive(SettingKey.Language, Outcome.Success(LANGUAGE_ARABIC))
        runCurrent()
        assertEquals(AppLanguage.English, language.language.value, "Not followed after the failure")

        startup.onRootShown()
        runCurrent()
        assertEquals(AppLanguage.Arabic, language.language.value, "Followed again")

        startup.onRootShown()
        store.arrive(SettingKey.Language, Outcome.Success(LANGUAGE_ENGLISH))
        runCurrent()
        assertEquals(AppLanguage.English, language.language.value, "Still followed, by one follower")
    }

    @Test
    fun stoppingEndsTheFollowing() = runTest {
        val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        val startup = StartupSettings(opening, language, theme, motion, displaySize, scope)
        startup.start()
        store.arrive(SettingKey.Language, Outcome.Success(LANGUAGE_SYSTEM))
        runCurrent()

        startup.stop()
        store.arrive(SettingKey.Language, Outcome.Success(LANGUAGE_ARABIC))
        runCurrent()

        assertEquals(AppLanguage.English, language.language.value)
        assertFalse(scope.isActive)
    }

    @Test
    fun failedReadsCountAsReadAndLeaveSystem() = runTest {
        val startup = startup()
        startup.start()
        SettingKey.entries.filter { it in STARTUP_KEYS }.forEach { key ->
            store.arrive(key, Outcome.Failure(AppError.Storage))
        }
        runCurrent()

        assertTrue(startup.isReady.value)
        assertEquals(AppLanguage.English, language.language.value, "System, the device's language")
        assertEquals(ThemeMode.System, theme.lastMode)
        assertEquals(MotionMode.System, motion.lastMode)
        assertEquals(DisplaySizeMode.Automatic, displaySize.lastMode)
    }

    /** The owner's choice (2026-12-12): no time limit, so a read that never answers holds the logo. */
    @Test
    fun aReadThatNeverAnswersHoldsTheFirstFrame() = runTest {
        val startup = startup()
        startup.start()
        store.arrive(SettingKey.Language, Outcome.Success(LANGUAGE_ARABIC))
        store.arrive(SettingKey.ThemeMode, Outcome.Success(THEME_DARK))
        runCurrent()

        assertFalse(startup.isReady.value)
    }

    @Test
    fun aFailureThatEscapesAReadStillEndsTheHold() = runTest {
        val broken = object : SettingsStore {
            override fun observe(key: SettingKey): Flow<Outcome<String?>> =
                if (key == SettingKey.ThemeMode) flow { error("A programming error") } else store.observe(key)

            override suspend fun put(key: SettingKey, value: String?): Outcome<Unit> = Outcome.Success(Unit)
        }
        val brokenTheme = ThemeSetting(broken, opening)
        val startup = StartupSettings(opening, language, brokenTheme, motion, displaySize, backgroundScope)
        backgroundScope.launch { language.follow() }
        store.arrive(SettingKey.Language, Outcome.Success(LANGUAGE_ARABIC))
        store.arrive(SettingKey.MotionMode, Outcome.Success(MOTION_FULL))

        assertFailsWith<IllegalStateException> { startup.awaitFirstReads() }
        assertTrue(startup.isReady.value)
    }

    @Test
    fun theLanguageFollowsTheStoredChoiceWithNoScreen() = runTest {
        val startup = startup()
        startup.start()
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
internal class KeyedSettingsStore : SettingsStore {
    private val reads = SettingKey.entries.associateWith { MutableSharedFlow<Outcome<String?>>(replay = 1) }

    /** Each key read, in order. */
    val observed = mutableListOf<SettingKey>()

    fun arrive(key: SettingKey, read: Outcome<String?>) {
        check(reads.getValue(key).tryEmit(read))
    }

    override fun observe(key: SettingKey): Flow<Outcome<String?>> {
        observed += key
        return reads.getValue(key).transformWhile { read ->
            emit(read)
            read is Outcome.Success
        }
    }

    override suspend fun put(key: SettingKey, value: String?): Outcome<Unit> = Outcome.Success(Unit)
}
