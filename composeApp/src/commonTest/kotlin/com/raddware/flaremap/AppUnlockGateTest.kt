package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.platform.LockAvailability
import com.raddware.flaremap.core.platform.UnlockResult
import com.raddware.flaremap.core.testing.FakeDeviceLock
import com.raddware.flaremap.core.testing.FakeSettingsStore
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The one rule for the unlock before an export, and later a delete (S874). */
class AppUnlockGateTest {
    private val settings = FakeSettingsStore()
    private val lock = FakeDeviceLock()
    private val gate = AppUnlockGate(settings, lock)

    @Test
    fun withTheLockOffNoPromptShows() = runTest {
        lock.nextUnlock = UnlockResult.Cancelled
        assertEquals(UnlockResult.Unlocked, gate.ask("Export"))

        for (text in listOf("off", "ON", "")) {
            settings.put(SettingKey.LockOn, text)
            assertEquals(UnlockResult.Unlocked, gate.ask("Export"), text)
        }

        assertEquals(emptyList(), lock.reasons)
    }

    /** Each question asks again, with the caller's reason, and its answer is the prompt's. */
    @Test
    fun withTheLockOnEachQuestionIsThePromptsAnswer() = runTest {
        settings.put(SettingKey.LockOn, "on")

        for (answer in listOf(UnlockResult.Unlocked, UnlockResult.Cancelled)) {
            lock.nextUnlock = answer
            assertEquals(answer, gate.ask("Export"))
        }
        assertEquals(listOf("Export", "Export"), lock.reasons)

        lock.availability = LockAvailability.NoCredential
        assertEquals(UnlockResult.NoCredential, gate.ask("Export"))
        lock.availability = LockAvailability.NotAvailable
        assertEquals(UnlockResult.NotAvailable, gate.ask("Export"))
    }

    /** A setting that cannot be read is neither on nor off, so nobody is let through and nobody is asked. */
    @Test
    fun aSettingThatCannotBeReadIsNoAnswer() = runTest {
        settings.put(SettingKey.LockOn, "on")
        settings.readFailure = AppError.Storage

        assertEquals(null, gate.ask("Export"))
        assertEquals(emptyList(), lock.reasons)
    }

    /** ADR 0015, decision 7: the setting is off and cannot be read here, and neither matters. */
    @Test
    fun theDeviceIsAskedWheneverItHasALockWhateverTheSettingSays() = runTest {
        settings.put(SettingKey.LockOn, "off")
        settings.readFailure = AppError.Storage

        val shown = listOf(UnlockResult.Unlocked, UnlockResult.Cancelled)
        for (answer in shown + UnlockResult.NoCredential + UnlockResult.NotAvailable) {
            lock.nextUnlock = answer
            assertEquals(answer, gate.askDevice("Copy"))
        }
        assertEquals(List(4) { "Copy" }, lock.reasons)
    }

    /** S1079: there is nothing to ask, and the owner's rule asks only where there is a screen lock. */
    @Test
    fun aDeviceWithNoLockTheAppCanUseLetsTheActionGoOnUnasked() = runTest {
        lock.nextUnlock = UnlockResult.Cancelled
        for (none in listOf(LockAvailability.NoCredential, LockAvailability.NotAvailable)) {
            lock.availability = none
            assertEquals(UnlockResult.Unlocked, gate.askDevice("Copy"), none.toString())
        }
        assertEquals(emptyList(), lock.reasons)
    }
}
