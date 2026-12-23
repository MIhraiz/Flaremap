package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppDirectories
import com.raddware.flaremap.core.common.BuildInfo
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.logging.CrashIssueLink
import com.raddware.flaremap.core.logging.CrashRecorder
import com.raddware.flaremap.core.logging.CrashReport
import com.raddware.flaremap.core.logging.CrashReports
import com.raddware.flaremap.core.logging.LogControl
import kotlinx.coroutines.test.runTest
import org.koin.core.Koin
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * The desktop crash hook end to end: the started app over test directories, its hook installed as the start installs
 * it, and a real uncaught exception on a thread of its own. The default handler is global to the test JVM, so each
 * test puts a handler of its own in front as the one that was there before, and restores the original afterwards.
 */
class DesktopCrashHookTest {
    private val original = Thread.getDefaultUncaughtExceptionHandler()
    private val previous = PreviousHandler()

    @BeforeTest
    fun putThePreviousHandlerInPlace() {
        Thread.setDefaultUncaughtExceptionHandler(previous)
    }

    @AfterTest
    fun restore() {
        Thread.setDefaultUncaughtExceptionHandler(original)
        stopTestApp()
    }

    @Test
    fun aCrashBeforeTheSettingIsKnownIsRecordedMaskedAndOfferedOnceItIsOn() = runTest {
        val koin = startAppWithTheHook()

        val thread = crash(personalCrash())

        assertEquals(1, previous.calls)
        assertSame(thread, previous.thread)
        assertTrue(previous.markerExisted, "The record is written before the previous handler is called")
        assertMasked(koin.crashMarker().readText())
        koin.get<LogControl>().setEnabled(true)
        val report = assertNotNull(assertIs<Outcome.Success<CrashReport?>>(koin.get<CrashReports>().pending()).value)
        assertEquals("Desktop", report.platform)
        assertEquals(
            listOf(IllegalStateException::class, IllegalArgumentException::class).map { it.qualifiedName },
            report.exceptions.map { it.type },
        )
        val frame = report.exceptions.first().frames.first()
        assertTrue(frame.startsWith("com.raddware.flaremap.DesktopCrashHookTest") && ".kt:" in frame, frame)
        assertMasked(report.text())
        // The address is cut at 6000 characters inside the first exception's frames, so only its message is in it.
        val address = CrashIssueLink("owner/name").issueUrl(report)
        assertFalse(EMAIL in address || NUMBER in address, address)
        assertTrue("Mail%20%3Cemail%3E%20about%20%3Cnumber%3E" in address, address)
    }

    @Test
    fun anEarlyCrashIsDeletedUnseenOnceLoggingIsKnownToBeOff() = runTest {
        val koin = startAppWithTheHook()
        crash(personalCrash())
        assertTrue(koin.crashMarker().exists())

        koin.get<LogControl>().setEnabled(false)

        assertEquals(Outcome.Success(null), koin.get<CrashReports>().pending())
        assertFalse(koin.crashMarker().exists())
    }

    @Test
    fun anEarlyCrashIsKeptAndNotOfferedWhileTheSettingCannotBeRead() = runTest {
        val koin = startAppWithTheHook()
        crash(personalCrash())

        koin.get<LogControl>().settingUnreadable()

        assertEquals(Outcome.Success(null), koin.get<CrashReports>().pending())
        assertMasked(koin.crashMarker().readText())
    }

    @Test
    fun aCrashAfterTheSettingFailedToLoadIsRecordedMasked() {
        val koin = startAppWithTheHook()
        koin.get<LogControl>().settingUnreadable()

        crash(personalCrash())

        assertEquals(1, previous.calls)
        assertTrue(previous.markerExisted)
        assertMasked(koin.crashMarker().readText())
    }

    @Test
    fun aCrashWithLoggingOnIsRecorded() {
        val koin = startAppWithTheHook()
        koin.get<LogControl>().setEnabled(true)

        crash(personalCrash())

        assertEquals(1, previous.calls)
        assertTrue(previous.markerExisted)
        assertMasked(koin.crashMarker().readText())
    }

    @Test
    fun aCrashWithLoggingOffWritesNothingAndIsStillHandedOn() {
        val koin = startAppWithTheHook()
        koin.get<LogControl>().setEnabled(false)
        val crashed = personalCrash()

        val thread = crash(crashed)

        assertEquals(1, previous.calls)
        assertSame(crashed, previous.throwable)
        assertSame(thread, previous.thread)
        assertFalse(File(koin.get<AppDirectories>().logs).exists())
    }

    @Test
    fun aRecordThatCannotBeStoredIsStillHandedOn() {
        val koin = startAppWithTheHook()
        val logs = File(koin.get<AppDirectories>().logs)
        // The data is open, so the folder of both is there.
        assertTrue(logs.parentFile.isDirectory && logs.createNewFile(), "A file in place of the logs directory")
        val crashed = personalCrash()

        crash(crashed)

        assertEquals(1, previous.calls)
        assertSame(crashed, previous.throwable)
        assertTrue(logs.isFile)
    }

    /** The handler has no catch (KT-08): its own failure leaves it, but only after the crash is handed on. */
    @Test
    fun aRecorderThatThrowsStillTellsTheSinkAndHandsTheCrashOn() {
        val recorder = ThrowingRecorder()
        val sink = RecordingCrashSink()
        DesktopCrashHook(recorder, sink).install()
        val crashed = personalCrash()

        val escaped = assertFailsWith<IllegalStateException> { handOnHere(crashed) }

        assertSame(recorder.failure, escaped)
        assertEquals(listOf(crashed), sink.failures)
        assertEquals(1, previous.calls)
        assertSame(crashed, previous.throwable)
        assertSame(Thread.currentThread(), previous.thread)
    }

    /**
     * The banner's crash source (ADR 0010, decision 3), half of its redaction path: the sink is told the crash itself
     * after the record is written and before the crash is handed on. The other half, that the feed keeps only a masked
     * report, is `CrashFeedTest`'s.
     */
    @Test
    fun theSinkIsToldAfterTheRecordAndBeforeTheCrashIsHandedOn() {
        val recorder = CountingRecorder()
        val seenWhenTold = mutableListOf<Pair<Int, Int>>()
        val sink = RecordingCrashSink(onTell = { seenWhenTold += recorder.records to previous.calls })
        DesktopCrashHook(recorder, sink).install()
        val crashed = personalCrash()

        crash(crashed)

        assertEquals(listOf(crashed), sink.failures)
        assertEquals(listOf(1 to 0), seenWhenTold)
        assertEquals(1, previous.calls)
    }

    @Test
    fun aSinkThatThrowsStillHandsTheCrashOn() {
        val sink = ThrowingSink()
        DesktopCrashHook(CountingRecorder(), sink).install()
        val crashed = personalCrash()

        val escaped = assertFailsWith<IllegalStateException> { handOnHere(crashed) }

        assertSame(sink.failure, escaped)
        assertEquals(1, previous.calls)
        assertSame(crashed, previous.throwable)
    }

    /** When both throw, the sink's failure is the one that leaves the handler; the recorder's is lost. */
    @Test
    fun aRecorderAndASinkThatBothThrowStillHandTheCrashOn() {
        val sink = ThrowingSink()
        DesktopCrashHook(ThrowingRecorder(), sink).install()
        val crashed = personalCrash()

        val escaped = assertFailsWith<IllegalStateException> { handOnHere(crashed) }

        assertSame(sink.failure, escaped)
        assertEquals(1, previous.calls)
        assertSame(crashed, previous.throwable)
        assertSame(Thread.currentThread(), previous.thread)
    }

    @Test
    fun aDebugBuildKeepsRunningAfterACrash() {
        // A debug build, as `:desktopApp:run` starts it; if the hook ended the process, this test JVM would end here.
        System.setProperty(DEBUG_PROPERTY, "true")
        try {
            val koin = startAppWithTheHook()
            assertTrue(koin.get<BuildInfo>().isDebug)

            crash(personalCrash())

            assertEquals(1, previous.calls)
            assertTrue(previous.markerExisted)
        } finally {
            System.clearProperty(DEBUG_PROPERTY)
        }
    }

    private fun startAppWithTheHook(): Koin = startTestApp().also { koin ->
        assertIs<TestDirectories>(koin.get<AppDirectories>())
        installCrashHook(koin)
        assertIs<DesktopCrashHook>(koin.get<CrashHook>())
        previous.marker = koin.crashMarker()
    }

    /** Throws [throwable] on a new thread and waits for it, so the handler has run when this returns. */
    private fun crash(throwable: Throwable): Thread = Thread { throw throwable }.apply {
        start()
        join()
    }

    /**
     * Calls the installed default handler on this thread, as the JVM would for a thread that died of [throwable], so
     * that a failure of the handler itself reaches the test instead of the JVM's printing.
     */
    private fun handOnHere(throwable: Throwable) {
        val handler = assertNotNull(Thread.getDefaultUncaughtExceptionHandler())
        handler.uncaughtException(Thread.currentThread(), throwable)
    }

    private fun Koin.crashMarker(): File = File(get<AppDirectories>().logs, "crash.txt")

    private fun personalCrash(): Throwable =
        IllegalStateException("Mail $EMAIL about $NUMBER", IllegalArgumentException("Weight $NUMBER kg"))

    private fun assertMasked(text: String) {
        assertFalse(EMAIL in text, text)
        assertFalse(NUMBER in text, text)
        assertTrue("Mail <email> about <number>" in text, text)
        assertTrue("Weight <number> kg" in text, text)
    }

    /** The handler that was the default before the hook; it notes whether the record existed when it was called. */
    private class PreviousHandler : Thread.UncaughtExceptionHandler {
        var marker: File? = null
        var thread: Thread? = null
        var throwable: Throwable? = null
        var markerExisted = false
        var calls = 0

        override fun uncaughtException(thread: Thread, throwable: Throwable) {
            calls += 1
            this.thread = thread
            this.throwable = throwable
            markerExisted = marker?.exists() == true
        }
    }

    private class ThrowingRecorder : CrashRecorder {
        val failure = IllegalStateException("The recorder failed")

        override fun record(throwable: Throwable): Outcome<Unit> = throw failure
    }

    private class CountingRecorder : CrashRecorder {
        var records = 0
            private set

        override fun record(throwable: Throwable): Outcome<Unit> {
            records += 1
            return Outcome.Success(Unit)
        }
    }

    private class ThrowingSink : CrashSink {
        val failure = IllegalStateException("The sink failed")

        override fun tell(failure: Throwable): Unit = throw this.failure
    }

    private companion object {
        const val EMAIL = "jane.doe@example.org"
        const val NUMBER = "8675309"
        const val DEBUG_PROPERTY = "flaremap.debug"
    }
}
