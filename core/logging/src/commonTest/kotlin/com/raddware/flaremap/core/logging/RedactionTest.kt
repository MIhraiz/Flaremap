package com.raddware.flaremap.core.logging

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.logging.MessageMasker.EMAIL
import com.raddware.flaremap.core.logging.MessageMasker.NUMBER
import com.raddware.flaremap.core.testing.TestAppDispatchers
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The redaction tests of ADR 0008, through the real Kermit writer, the real marker file and the email report. Marker
 * values are planted in exception and cause messages; the email and number markers must be absent everywhere, and the
 * masked message must be present, so an empty file cannot pass. Kermit writes on its own thread, so the tests that
 * read its file wait through the one shared, bounded helper `awaitLog` (a monotonic deadline and a sentinel line).
 */
class RedactionTest {
    private val numbers = listOf("4417", "9931", "٧٣")
    private val emails = listOf("jane.doe@example.com", "x@mail.example.org")

    /** What must be absent everywhere besides the whole addresses: their hosts. */
    private val encodedEmails = listOf("example.com", "mail.example.org")

    private val crash = IllegalStateException(
        "Jane 4417 jane.doe@example.com",
        IllegalArgumentException("cause 9931 x@mail.example.org ٧٣"),
    )

    @Test
    fun plantedNumbersAndEmailsReachNoLogFileCrashRecordOrAddress() = runTest {
        withLogDirectory { files ->
            val gate = LogGate(KermitLogSink(files, FixedClock))
            val logger = GatedLogger(gate, FakeFrames)
            val store = MarkerCrashStore(gate, files, TestReportBuilder, TestAppDispatchers(testScheduler))

            logger.error(LogTag.Data, TestEvent.SaveFailed, cause = crash, id = 5)
            gate.setEnabled(true)
            logger.warn(LogTag.Data, TestEvent.SaveFailed, cause = crash)
            logger.info(LogTag.App, TestEvent.Sentinel)
            assertEquals(Outcome.Success(Unit), store.record(crash))

            val log = files.awaitLog(TestEvent.Sentinel.name)
            val marker = files.read(files.crashMarker)
            val report = (store.pending() as Outcome.Success).value
            val email = MaskedProblemReports(TestBuildInfo, FixedClock).ofLog(log, checkNotNull(report))
            val attachment = checkNotNull(email.attachment).text
            val texts = mapOf(
                "log" to log,
                "crash marker" to marker,
                "report" to report.text(),
                "email" to email.body,
                "attachment" to attachment,
            )

            texts.forEach { (name, text) ->
                (numbers + emails + encodedEmails).forEach { assertFalse(it in text, "$name contains $it:\n$text") }
            }
            listOf(log, marker, report.text(), attachment).forEach { text ->
                assertTrue("Jane $NUMBER $EMAIL" in text, text)
                assertTrue("cause $NUMBER $EMAIL $NUMBER" in text, text)
                assertTrue("(IllegalStateException.kt:345)" in text, text)
            }
            assertEquals(2, Regex("SaveFailed").findAll(log).count(), log)
            assertTrue("SaveFailed id=5" in log, log)
            assertEquals(Outcome.Success(log), FileLogArchive(files, TestAppDispatchers(testScheduler)).read())
        }
    }

    /** The banner's reports are built whether or not logging is on, so they are masked on their own (ADR 0010). */
    @Test
    fun aBuiltReportCarriesNoPlantedNumberOrEmail() {
        val report = TestReportBuilder.reportOf(crash)
        val texts = mapOf(
            "text" to report.text(),
            "report" to report.toString(),
            "messages" to report.exceptions.joinToString("\n") { it.message.orEmpty() },
        )

        texts.forEach { (name, text) ->
            (numbers + emails + encodedEmails).forEach { assertFalse(it in text, "$name contains $it:\n$text") }
            assertTrue("Jane $NUMBER $EMAIL" in text, text)
            assertTrue("cause $NUMBER $EMAIL $NUMBER" in text, text)
        }
    }

    @Test
    fun linesThatNeverPassTheGateTouchNoFile() = runTest {
        listOf<(LogGate) -> Unit>({}, { it.settingUnreadable() }, { it.setEnabled(false) }).forEach { decide ->
            withLogDirectory { files ->
                val gate = LogGate(KermitLogSink(files, FixedClock))
                val logger = GatedLogger(gate, FakeFrames)

                logger.error(LogTag.App, TestEvent.SaveFailed, cause = crash)
                decide(gate)
                logger.info(LogTag.App, TestEvent.Started)

                assertFalse(files.fileSystem.exists(files.directory), "mode ${gate.mode}: ${files.names()}")
            }
        }
    }

    @Test
    fun clearingTheLogWhileTheWriterIsOpenStartsItAgain() = runTest {
        withLogDirectory { files ->
            val gate = LogGate(KermitLogSink(files, FixedClock)).apply { setEnabled(true) }
            val logger = GatedLogger(gate, FakeFrames)
            val archive = FileLogArchive(files, TestAppDispatchers(testScheduler))
            logger.info(LogTag.App, TestEvent.Started)
            files.awaitLog(TestEvent.Started.name)

            assertEquals(Outcome.Success(Unit), archive.clear())
            logger.info(LogTag.App, TestEvent.Sentinel)
            val log = files.awaitLog(TestEvent.Sentinel.name)

            assertFalse(TestEvent.Started.name in log, log)
            assertFalse('\u0000' in log, "the cleared file has a gap")
            assertEquals(Outcome.Success(log), archive.read())
        }
    }
}
