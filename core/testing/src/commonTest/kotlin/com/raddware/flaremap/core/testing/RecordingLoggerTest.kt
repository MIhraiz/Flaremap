package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.logging.LogEvent
import com.raddware.flaremap.core.logging.LogTag
import com.raddware.flaremap.core.testing.RecordingLogger.Entry
import com.raddware.flaremap.core.testing.RecordingLogger.Level
import kotlin.test.Test
import kotlin.test.assertEquals

class RecordingLoggerTest {
    private enum class Event : LogEvent { Opened, Failed }

    @Test
    fun everyCallIsRecordedInOrderWithItsParts() {
        val logger = RecordingLogger()
        val cause = IllegalStateException("cause")

        logger.debug(LogTag.App, Event.Opened)
        logger.info(LogTag.Navigation, Event.Opened, id = 7)
        logger.warn(LogTag.Data, Event.Failed, cause = cause)
        logger.error(LogTag.Store, Event.Failed, cause = cause, id = 9)

        val expected = listOf(
            Entry(Level.Debug, LogTag.App, Event.Opened),
            Entry(Level.Info, LogTag.Navigation, Event.Opened, id = 7),
            Entry(Level.Warn, LogTag.Data, Event.Failed, cause = cause),
            Entry(Level.Error, LogTag.Store, Event.Failed, cause = cause, id = 9),
        )
        assertEquals(expected, logger.entries)
    }

    @Test
    fun theEntriesAreASnapshot() {
        val logger = RecordingLogger()
        val before = logger.entries

        logger.info(LogTag.App, Event.Opened)

        assertEquals(emptyList(), before)
        assertEquals(1, logger.entries.size)
    }
}
