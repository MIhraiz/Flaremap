package com.raddware.flaremap.core.logging

import com.raddware.flaremap.core.logging.MessageMasker.EMAIL
import com.raddware.flaremap.core.logging.MessageMasker.NUMBER
import kotlin.test.Test
import kotlin.test.assertEquals

class GatedLoggerTest {
    private val sink = RecordingSink()
    private val gate = LogGate(sink).apply { setEnabled(true) }
    private val logger = GatedLogger(gate, FakeFrames)

    @Test
    fun eachLevelWritesTheEventNameUnderItsTag() {
        logger.debug(LogTag.App, TestEvent.Started)
        logger.info(LogTag.Navigation, TestEvent.Started)
        logger.warn(LogTag.Data, TestEvent.SaveFailed)
        logger.error(LogTag.Store, TestEvent.SaveFailed)

        val expected = listOf(
            LogLine(LogLevel.Debug, LogTag.App, "Started"),
            LogLine(LogLevel.Info, LogTag.Navigation, "Started"),
            LogLine(LogLevel.Warn, LogTag.Data, "SaveFailed"),
            LogLine(LogLevel.Error, LogTag.Store, "SaveFailed"),
        )
        assertEquals(expected, sink.lines)
    }

    @Test
    fun theIdIsWrittenUnmasked() {
        logger.info(LogTag.Data, TestEvent.Started, id = 4417)

        assertEquals("Started id=4417", sink.lines.single().text)
    }

    @Test
    fun aCauseIsItsTypeMaskedMessageAndFramesThenEachOfItsCauses() {
        val cause = IllegalArgumentException("for jane@example.com at 72.5", IllegalStateException("row 12"))

        logger.error(LogTag.Data, TestEvent.SaveFailed, cause = cause, id = 3)

        val expected = """
            SaveFailed id=3
            exception ${cause::class.qualifiedName}: for $EMAIL at $NUMBER.$NUMBER
                at com.raddware.flaremap.IllegalArgumentException.first(IllegalArgumentException.kt:12)
                at com.raddware.flaremap.IllegalArgumentException.second(IllegalArgumentException.kt:345)
            caused by ${IllegalStateException::class.qualifiedName}: row $NUMBER
                at com.raddware.flaremap.IllegalStateException.first(IllegalStateException.kt:12)
                at com.raddware.flaremap.IllegalStateException.second(IllegalStateException.kt:345)
        """.trimIndent()
        assertEquals(expected, sink.lines.single().text)
    }

    @Test
    fun aCauseWithoutAMessageHasNoMessagePart() {
        logger.warn(LogTag.App, TestEvent.SaveFailed, cause = IllegalStateException())

        assertEquals(
            "exception ${IllegalStateException::class.qualifiedName}",
            sink.lines.single().text.lines()[1],
        )
    }

    @Test
    fun nothingIsBuiltWhileLoggingIsOffOrUnreadable() {
        listOf<(LogGate) -> Unit>({ it.setEnabled(false) }, { it.settingUnreadable() }).forEach { decide ->
            val counting = CountingFrames()
            val closed = LogGate(RecordingSink()).also(decide)

            GatedLogger(closed, counting).error(LogTag.Data, TestEvent.SaveFailed, cause = IllegalStateException("x"))

            assertEquals(0, counting.calls, "mode ${closed.mode}")
        }
    }

    @Test
    fun aWarningWithoutCauseIsTheEventAlone() {
        logger.warn(LogTag.App, TestEvent.SaveFailed, id = 1)

        assertEquals("SaveFailed id=1", sink.lines.single().text)
    }

    /** Counts how often frames are asked for, which happens only while a line is built. */
    private class CountingFrames : ThrowableFrames {
        var calls = 0

        override fun of(throwable: Throwable): List<String> {
            calls += 1
            return emptyList()
        }
    }
}
