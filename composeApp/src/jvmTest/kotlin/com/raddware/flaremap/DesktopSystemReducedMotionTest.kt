package com.raddware.flaremap

import com.raddware.flaremap.core.testing.RecordingLogger
import com.raddware.flaremap.core.testing.TestAppDispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import java.io.IOException
import java.lang.invoke.WrongMethodTypeException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.milliseconds

/** The desktop's reduced-motion reads: their timing, the KDE file, each system's reader and the real read here. */
class DesktopSystemReducedMotionTest {
    @Test
    fun theSettingIsReadAtOnceThenEveryIntervalAndOnEachRereadGivingOnlyChanges() = runTest {
        var device = false
        var reads = 0
        val rereads = MutableSharedFlow<Unit>()
        val values = mutableListOf<Boolean>()
        val following = launch {
            reducedMotionReads(read = {
                reads++
                device
            }, rereads = rereads, interval = REREAD_INTERVAL)
                .toList(values)
        }

        testScheduler.runCurrent()
        assertEquals(1, reads, "Read at once")
        assertEquals(listOf(false), values)

        device = true
        testScheduler.advanceTimeBy(REREAD_INTERVAL - INSTANT)
        assertEquals(1, reads, "Not read again before the interval")
        testScheduler.advanceTimeBy(INSTANT * 2)
        assertEquals(2, reads, "Read again after the interval")
        assertEquals(listOf(false, true), values)

        device = false
        rereads.emit(Unit)
        testScheduler.runCurrent()
        assertEquals(3, reads, "Read again on a reread, without waiting for the interval")
        assertEquals(listOf(false, true, false), values)

        rereads.emit(Unit)
        testScheduler.runCurrent()
        assertEquals(4, reads)
        assertEquals(listOf(false, true, false), values, "An unchanged value is not given again")
        following.cancel()
    }

    @Test
    fun aReadThatFailsUnexpectedlyEndsWithNoPreferenceAndIsReported() = runTest {
        val failures = mutableListOf<Exception>()
        var reads = 0
        val values = reducedMotionReads(
            read = {
                reads++
                if (reads == 1) true else error("unexpected")
            },
            rereads = emptyFlow(),
            interval = REREAD_INTERVAL,
        ).orNoPreference { failures += it }.toList()

        assertEquals(listOf(true, false), values, "The read before the failure, then no preference, then the end")
        assertIs<IllegalStateException>(failures.single())
    }

    @Test
    fun aFailureIsLoggedByItsTypeOnly() {
        val home = "C:\\Users\\someone\\.config\\kdeglobals"
        val cases = mapOf(
            IllegalArgumentException(home) to DesktopMotionEvent.UnreadableIllegalArgument,
            IllegalCallerException(home) to DesktopMotionEvent.UnreadableIllegalCaller,
            UnsupportedOperationException(home) to DesktopMotionEvent.UnreadableUnsupportedOperation,
            WrongMethodTypeException(home) to DesktopMotionEvent.UnreadableWrongMethodType,
            ClassCastException(home) to DesktopMotionEvent.UnreadableClassCast,
            IOException(home) to DesktopMotionEvent.UnreadableIo,
            SecurityException(home) to DesktopMotionEvent.UnreadableSecurity,
            IllegalStateException(home) to DesktopMotionEvent.UnreadableOther,
        )

        cases.forEach { (failure, event) -> assertEquals(event, unreadableEvent(failure), failure::class.simpleName) }
    }

    @Test
    fun kdeAnimationsAreOffOnlyForAFactorOfZeroInTheKdeGroup() {
        assertEquals(true, kdeAnimationsOff("[KDE]\nAnimationDurationFactor=0\n"))
        assertEquals(
            true,
            kdeAnimationsOff("[General]\nName=x\n\n[KDE]\nLookAndFeelPackage=a\nAnimationDurationFactor = 0.0"),
        )
        assertEquals(false, kdeAnimationsOff("[KDE]\nAnimationDurationFactor=0.5"))
        assertEquals(false, kdeAnimationsOff("[KDE]\nAnimationDurationFactor=1"))
        assertNull(kdeAnimationsOff("[General]\nAnimationDurationFactor=0\n[KDE]\nSingleClick=false"), "Other group")
        assertNull(kdeAnimationsOff("[KDE]\nAnimationDurationFactor=none"), "Not a number")
        assertNull(kdeAnimationsOff(""))
    }

    @Test
    fun eachSystemHasItsReader() {
        assertIs<WindowsMotionReader>(desktopMotionReader("Windows 11"))
        assertIs<MacMotionReader>(desktopMotionReader("Mac OS X"))
        assertIs<LinuxMotionReader>(desktopMotionReader("Linux"))
        assertNull(desktopMotionReader("FreeBSD"))
    }

    @Test
    fun theRealSettingOfThisSystemIsReadWithoutAFailure() = runTest {
        val logger = RecordingLogger()
        val source = DesktopSystemReducedMotion(TestAppDispatchers(testScheduler), logger)

        // Whatever this machine is set to; what matters is that the native read completes and logs no failure.
        source.observe().first()

        assertEquals(emptyList(), logger.entries)
    }

    private companion object {
        val INSTANT = 1.milliseconds
    }
}
