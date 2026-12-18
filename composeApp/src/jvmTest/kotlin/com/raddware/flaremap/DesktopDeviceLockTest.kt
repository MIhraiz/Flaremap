package com.raddware.flaremap

import com.raddware.flaremap.core.platform.LockAvailability
import com.raddware.flaremap.core.platform.UnlockResult
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Until the desktop-lock ADR's work lands, the desktop cannot lock (S770; ARCH-02). */
class DesktopDeviceLockTest {
    @Test
    fun theLockIsNotAvailableAndAsksNothing() = runTest {
        val lock = DesktopDeviceLock()

        assertEquals(LockAvailability.NotAvailable, lock.availability())
        assertEquals(UnlockResult.NotAvailable, lock.unlock("reason"))
    }
}
