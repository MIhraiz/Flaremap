package com.raddware.flaremap

import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * The real Windows Runtime calls that show nothing: Hello's availability check, through the activation factory, the
 * statics' vtable, `QueryInterface` for `IAsyncInfo`, the status, `GetResults` and the releases. It proves the
 * interface IDs, the slots and the `GUID` layout on a Windows machine that has Hello's class (this one, Windows 11,
 * on 2026-12-18); elsewhere it has nothing to call and passes.
 * No prompt is ever shown here: the verification and the password prompt are manual (`UNVERIFIED.md`).
 */
class WindowsLockNativesTest {
    @Test
    fun helloCheckAnswersAnAvailabilityOnWindows() {
        if (!System.getProperty("os.name").orEmpty().startsWith("Windows")) return

        val start = WindowsLockNatives().startHelloCheck()
        // A Windows without Hello's class answers Missing, and the flow goes to the password prompt.
        if (start == WindowsStart.Missing) return

        val operation = assertIs<WindowsStart.Started>(start, "the check did not start: $start").operation
        try {
            var status = operation.status()
            var waits = 0
            while (status == WindowsAsyncStatus.STARTED && waits++ < MAX_WAITS) {
                Thread.sleep(WAIT_MILLIS)
                status = operation.status()
            }
            if (status != WindowsAsyncStatus.COMPLETED) fail("the check ended with status $status")
            val answer = assertIs<WindowsAnswer.Value>(operation.result())
            assertTrue(answer.value in HelloAvailability.AVAILABLE..HelloAvailability.DEVICE_BUSY, "$answer")
        } finally {
            operation.close()
        }
    }

    private companion object {
        const val MAX_WAITS = 500
        const val WAIT_MILLIS = 10L
    }
}
