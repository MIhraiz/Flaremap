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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The stored motion setting (SPEC H4): its texts, the value with the device's, and the theme following it. */
class MotionSettingTest {
    private val opening = FakeDataOpening()

    @Test
    fun eachStoredTextIsItsMode() = runTest {
        val cases = mapOf(
            null to MotionMode.System,
            MOTION_SYSTEM to MotionMode.System,
            MOTION_REDUCED to MotionMode.Reduced,
            MOTION_FULL to MotionMode.Full,
            "Reduced" to MotionMode.System,
            "" to MotionMode.System,
        )

        cases.forEach { (text, mode) ->
            val store = MotionReadsStore(Outcome.Success(text))
            assertEquals(
                listOf(mode),
                MotionSetting(store, opening, FakeSystemReducedMotion()).modes().toList(),
                "Stored: $text",
            )
            assertEquals(listOf(SettingKey.MotionMode), store.observed)
        }
    }

    @Test
    fun aFailedReadGivesNoModeAndAChangeGivesTheNewOne() = runTest {
        val store = MotionReadsStore(
            Outcome.Success(MOTION_REDUCED),
            Outcome.Success(MOTION_FULL),
            Outcome.Failure(AppError.Storage),
        )

        assertEquals(
            listOf(MotionMode.Reduced, MotionMode.Full),
            MotionSetting(store, opening, FakeSystemReducedMotion()).modes().toList(),
        )
    }

    @Test
    fun motionIsReducedWhenChosenOrWhenSystemAndTheDeviceAsks() {
        assertFalse(MotionMode.System.isReduced(deviceAsksForReducedMotion = false))
        assertTrue(MotionMode.System.isReduced(deviceAsksForReducedMotion = true))
        assertTrue(MotionMode.Reduced.isReduced(deviceAsksForReducedMotion = false))
        assertTrue(MotionMode.Reduced.isReduced(deviceAsksForReducedMotion = true))
        assertFalse(MotionMode.Full.isReduced(deviceAsksForReducedMotion = false))
        assertFalse(MotionMode.Full.isReduced(deviceAsksForReducedMotion = true))
    }

    @Test
    fun theThemeFollowsTheDeviceInSystemModeAndTheStoredModeOverridesIt() = runComposeUiTest {
        val store = LiveMotionStore()
        val device = FakeSystemReducedMotion(asksForReducedMotion = true)
        var reduced = false
        setContent {
            FlaremapTheme(
                appearanceOf(ThemeSetting(store, opening), MotionSetting(store, opening, device)),
                language = AppLanguage.English,
                systemIsDark = false,
            ) {
                val isReduced = AppTheme.motion.isReduced
                SideEffect { reduced = isReduced }
            }
        }

        waitForIdle()
        assertTrue(reduced, "System before the read, and the device asks for reduced motion")

        store.arrive(Outcome.Success(MOTION_FULL))
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { !reduced }

        store.arrive(Outcome.Success(MOTION_SYSTEM))
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { reduced }

        device.set(asksForReducedMotion = false)
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { !reduced }

        store.arrive(Outcome.Success(MOTION_REDUCED))
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { reduced }
    }

    @Test
    fun aFailedReadKeepsTheModeAndStillFollowsTheDevice() = runComposeUiTest {
        val store = LiveMotionStore()
        val device = FakeSystemReducedMotion(asksForReducedMotion = false)
        var reduced = true
        setContent {
            FlaremapTheme(
                appearanceOf(ThemeSetting(store, opening), MotionSetting(store, opening, device)),
                language = AppLanguage.English,
                systemIsDark = false,
            ) {
                val isReduced = AppTheme.motion.isReduced
                SideEffect { reduced = isReduced }
            }
        }

        store.arrive(Outcome.Failure(AppError.Storage))
        waitForIdle()
        assertFalse(reduced, "System, and the device asks for nothing")

        device.set(asksForReducedMotion = true)
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { reduced }
    }

    @Test
    fun aRecreatedRootStartsWithTheMotionAlreadyInUse() = runComposeUiTest {
        val store = LiveMotionStore().apply { arrive(Outcome.Success(MOTION_REDUCED)) }
        val setting = MotionSetting(store, opening, FakeSystemReducedMotion())
        val theme = ThemeSetting(store, opening)
        var generation by mutableIntStateOf(0)
        val firstFrames = mutableMapOf<Int, Boolean>()
        var reduced = false
        setContent {
            key(generation) {
                val shown = generation
                FlaremapTheme(appearanceOf(theme, setting), language = AppLanguage.English, systemIsDark = false) {
                    val isReduced = AppTheme.motion.isReduced
                    SideEffect {
                        firstFrames.getOrPut(shown) { isReduced }
                        reduced = isReduced
                    }
                }
            }
        }
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { reduced }
        assertEquals(false, firstFrames[0], "Cold start: System, on a device that asks for nothing")

        generation = 1
        waitForIdle()

        assertEquals(true, firstFrames[1], "The recreated root's first frame has the reduced motion already in use")
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
    }
}

/** Each [observe] gives [reads], in order, then completes, as the store does after a failure. */
private class MotionReadsStore(private vararg val reads: Outcome<String?>) : SettingsStore {
    val observed = mutableListOf<SettingKey>()

    override fun observe(key: SettingKey): Flow<Outcome<String?>> {
        observed += key
        return flowOf(*reads)
    }

    override suspend fun put(key: SettingKey, value: String?): Outcome<Unit> = Outcome.Success(Unit)
}

/**
 * A store whose motion value arrives when the test emits it; each [observe] of it replays the last read and ends after
 * a failure, as the real store does. Every other setting is not set.
 */
private class LiveMotionStore : SettingsStore {
    private val reads = MutableSharedFlow<Outcome<String?>>(replay = 1)

    fun arrive(read: Outcome<String?>) {
        check(reads.tryEmit(read))
    }

    override fun observe(key: SettingKey): Flow<Outcome<String?>> = if (key == SettingKey.MotionMode) {
        reads.transformWhile { read ->
            emit(read)
            read is Outcome.Success
        }
    } else {
        flowOf(Outcome.Success(null))
    }

    override suspend fun put(key: SettingKey, value: String?): Outcome<Unit> = Outcome.Success(Unit)
}
