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
import org.koin.core.context.stopKoin
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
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
        stopKoin()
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
        assertTrue(logs.parentFile.mkdirs() && logs.createNewFile(), "A file in place of the logs directory")
        val crashed = personalCrash()

        crash(crashed)

        assertEquals(1, previous.calls)
        assertSame(crashed, previous.throwable)
        assertTrue(logs.isFile)
    }

    @Test
    fun aRecorderThatThrowsStillHandsTheCrashOn() {
        DesktopCrashHook(ThrowingRecorder(), FixedBuildInfo(isDebug = false)).install()
        val crashed = personalCrash()

        val thread = crash(crashed)

        assertEquals(1, previous.calls)
        assertSame(crashed, previous.throwable)
        assertSame(thread, previous.thread)
    }

    @Test
    fun aReleaseBuildKeepsTheProcessAfterACrash() {
        val koin = startAppWithTheHook()
        assertFalse(koin.get<BuildInfo>().isDebug)

        assertFalse(assertIs<RecordingHandler>(Thread.getDefaultUncaughtExceptionHandler()).endsProcess)
    }

    @Test
    fun aDebugBuildInstallsAHandlerThatEndsTheProcess() {
        DesktopCrashHook(ThrowingRecorder(), FixedBuildInfo(isDebug = true)).install()

        assertTrue(assertIs<RecordingHandler>(Thread.getDefaultUncaughtExceptionHandler()).endsProcess)
        // Put back before any crash: this handler would end the test JVM.
        Thread.setDefaultUncaughtExceptionHandler(previous)
    }

    @Test
    fun theProcessEndsAfterTheRecordAndThePreviousHandler() {
        val koin = startAppWithTheHook()
        val order = mutableListOf<String>()
        val recorder = koin.get<CrashRecorder>()
        val handler = RecordingHandler(recorder, { _, _ -> order += "previous" }) {
            order += if (koin.crashMarker().exists()) "end after record" else "end before record"
        }

        handler.uncaughtException(Thread.currentThread(), personalCrash())

        assertEquals(listOf("previous", "end after record"), order)
    }

    @Test
    fun theProcessEndsEvenWhenTheRecorderAndThePreviousHandlerThrow() {
        var ended = 0
        val handler = RecordingHandler(ThrowingRecorder(), { _, _ -> error("previous failed") }) { ended++ }

        assertFails { handler.uncaughtException(Thread.currentThread(), personalCrash()) }

        assertEquals(1, ended)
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

    private class FixedBuildInfo(override val isDebug: Boolean) : BuildInfo {
        override val appVersion: String = ""
        override val platform: String = "Desktop"
    }

    private class ThrowingRecorder : CrashRecorder {
        override fun record(throwable: Throwable): Outcome<Unit> = error("The recorder failed")
    }

    private companion object {
        const val EMAIL = "jane.doe@example.org"
        const val NUMBER = "8675309"
    }
}
