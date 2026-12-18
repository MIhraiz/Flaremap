package com.raddware.flaremap

import com.raddware.flaremap.core.platform.LockAvailability
import com.raddware.flaremap.core.platform.UnlockResult
import com.raddware.flaremap.core.testing.RecordingLogger
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The desktop lock's choice of unlocker and its thread (ADR 0013, "Shape" and "Threading"). */
class DesktopDeviceLockTest {
    @Test
    fun eachSystemGetsItsOwnUnlocker() {
        assertIs<WindowsUnlocker>(desktopUnlocker("Windows 11") { CAPTION })
        assertIs<MacUnlocker>(desktopUnlocker("Mac OS X") { CAPTION })
        assertIs<LinuxUnlocker>(desktopUnlocker("Linux") { CAPTION })
    }

    @Test
    fun anUnknownSystemHasNoLockAndAsksNothing() = runTest {
        val unlocker = desktopUnlocker("FreeBSD") { CAPTION }
        assertNull(unlocker)

        val gate = DesktopLockGate(unlocker, StandardTestDispatcher(testScheduler), RecordingLogger()) { 0L }
        assertEquals(LockAvailability.NotAvailable, gate.availability())
        assertEquals(UnlockResult.NotAvailable, gate.unlock("reason"))
    }

    @Test
    fun theLockThreadIsOneNamedDaemonThread() = runTest {
        val lockThread = DesktopLockThread()

        val first = withContext(lockThread.dispatcher) { Thread.currentThread() }
        val second = withContext(lockThread.dispatcher) { Thread.currentThread() }

        assertEquals(LOCK_THREAD_NAME, first.name)
        assertTrue(first.isDaemon)
        assertTrue(first === second, "a second thread")
    }

    private companion object {
        const val CAPTION = "Flaremap"
    }
}
