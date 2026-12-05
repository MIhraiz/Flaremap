package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.platform.LockAvailability
import com.raddware.flaremap.core.platform.UnlockResult
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeDeviceLockTest {
    @Test
    fun anAvailableLockAnswersTheGivenResultAndRecordsTheReason() = runTest {
        val lock = FakeDeviceLock()
        lock.nextUnlock = UnlockResult.Cancelled

        val result = lock.unlock("Unlock Flaremap")

        assertEquals(LockAvailability.Available, lock.availability())
        assertEquals(UnlockResult.Cancelled, result)
        assertEquals(listOf("Unlock Flaremap"), lock.reasons)
    }

    @Test
    fun withoutACredentialUnlockAnswersNoCredential() = runTest {
        val lock = FakeDeviceLock(LockAvailability.NoCredential)

        assertEquals(UnlockResult.NoCredential, lock.unlock("Unlock Flaremap"))
    }

    @Test
    fun withoutALockUnlockAnswersNotAvailableAndShowsNoPrompt() = runTest {
        val lock = FakeDeviceLock(LockAvailability.NotAvailable)

        val result = lock.unlock("Unlock Flaremap")

        assertEquals(UnlockResult.NotAvailable, result)
        assertEquals(emptyList(), lock.reasons)
    }
}
