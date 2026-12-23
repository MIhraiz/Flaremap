package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.onboarding.StartPoint
import com.raddware.flaremap.core.data.opening.DataState
import com.raddware.flaremap.core.data.opening.StorageCause
import com.raddware.flaremap.core.platform.MaskingCoverage
import com.raddware.flaremap.core.testing.FakeDataOpening
import com.raddware.flaremap.core.testing.FakeScreenMasking
import com.raddware.flaremap.core.testing.FakeSettingsStore
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds

/** The stored masking setting drives the platform's masking from the start and on each change (S769). */
class MaskingSwitchTest {
    private val opening = FakeDataOpening()

    /** The literal the settings feature writes; `LockTimeoutTest` there holds the same one (S775). */
    @Test
    fun theStoredTextOfMaskingIsOn() {
        assertEquals("on", MASK_SCREENS_ON)
    }

    @Test
    fun theStoredSettingMasksAndEachChangeFollows() = runTest {
        val settings = FakeSettingsStore(mapOf(SettingKey.MaskScreens to "on"))
        val masking = FakeScreenMasking(MaskingCoverage.AppSwitcher)
        val following = launch { MaskingSwitch(settings, opening, masking).follow() }
        advanceUntilIdle()
        assertEquals(true, masking.isMasked)

        settings.put(SettingKey.MaskScreens, "off")
        advanceUntilIdle()
        assertEquals(false, masking.isMasked)

        settings.put(SettingKey.MaskScreens, "on")
        advanceUntilIdle()
        assertEquals(true, masking.isMasked)
        following.cancel()
    }

    /** Not set, or any text but "on", is not masked. */
    @Test
    fun nothingStoredOrAnyOtherTextIsNotMasked() = runTest {
        for (text in listOf(null, "ON", "true", "")) {
            val masking = FakeScreenMasking()
            val settings = FakeSettingsStore(if (text == null) emptyMap() else mapOf(SettingKey.MaskScreens to text))
            val following = launch { MaskingSwitch(settings, opening, masking).follow() }
            masking.setMasked(true)
            advanceUntilIdle()

            assertEquals(false, masking.isMasked, "Stored: $text")
            following.cancel()
        }
    }

    /** A failed read changes nothing: what was applied stays. */
    @Test
    fun aFailedReadChangesNothing() = runTest {
        val settings = FakeSettingsStore().apply { readFailure = AppError.Storage }
        val masking = FakeScreenMasking()
        masking.setMasked(true)

        val following = launch { MaskingSwitch(settings, opening, masking).follow() }
        runCurrent()
        following.cancel()

        assertEquals(true, masking.isMasked)
    }

    /** ADR 0015: nothing is read or applied until the data is open, also when only a later attempt opens it. */
    @Test
    fun nothingIsAppliedUntilTheDataIsOpen() = runTest {
        val late = FakeDataOpening(DataState.Refused(StorageCause.Damaged, detail = null))
        val masking = FakeScreenMasking().apply { setMasked(true) }
        val following = launch { MaskingSwitch(FakeSettingsStore(), late, masking).follow() }
        advanceTimeBy(SETTING_READ_PAUSE * 2)
        runCurrent()
        assertEquals(true, masking.isMasked)

        late.arrive(DataState.Opened(StartPoint.App))
        runCurrent()
        following.cancel()

        assertEquals(false, masking.isMasked)
    }

    /** S795, S797: after a failed read the setting is read again after the pause, so masking turned on still masks. */
    @Test
    fun aFailedReadIsReadAgainAndALaterChangeStillApplies() = runTest {
        val settings = FakeSettingsStore().apply { readFailure = AppError.Storage }
        val masking = FakeScreenMasking(MaskingCoverage.AppSwitcher)
        val following = launch { MaskingSwitch(settings, opening, masking).follow() }
        runCurrent()

        settings.readFailure = null
        settings.put(SettingKey.MaskScreens, "on")
        advanceTimeBy(SETTING_READ_PAUSE - 1.milliseconds)
        runCurrent()
        assertEquals(false, masking.isMasked, "not before the pause")

        advanceTimeBy(1.milliseconds)
        runCurrent()
        assertEquals(true, masking.isMasked)

        settings.put(SettingKey.MaskScreens, "off")
        runCurrent()
        assertEquals(false, masking.isMasked)
        following.cancel()
    }
}
