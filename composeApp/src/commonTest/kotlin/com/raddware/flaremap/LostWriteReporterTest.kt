package com.raddware.flaremap

import com.raddware.flaremap.core.logging.LogTag
import com.raddware.flaremap.core.testing.RecordingLogger
import kotlin.test.Test
import kotlin.test.assertEquals

class LostWriteReporterTest {
    @Test
    fun aLostWriteFailureIsLoggedAsATypedErrorWithItsCause() {
        val logger = RecordingLogger()
        val failure = IllegalStateException("write failed")

        lostWriteReporter(logger)(failure)

        val expected = RecordingLogger.Entry(
            RecordingLogger.Level.Error,
            LogTag.Data,
            ApplicationScopeEvent.LostWriteFailure,
            failure,
        )
        assertEquals(listOf(expected), logger.entries)
    }
}
