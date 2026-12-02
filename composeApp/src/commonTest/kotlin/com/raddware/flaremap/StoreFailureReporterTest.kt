package com.raddware.flaremap

import com.raddware.flaremap.core.logging.LogTag
import com.raddware.flaremap.core.mvi.StoreFailure
import com.raddware.flaremap.core.testing.RecordingLogger
import kotlin.test.Test
import kotlin.test.assertEquals

class StoreFailureReporterTest {
    @Test
    fun eachStoreFailureIsLoggedAsATypedErrorWithItsCause() {
        val logger = RecordingLogger()
        val processor = IllegalStateException("processor")
        val reducer = IllegalArgumentException("reducer")

        storeFailureReporter(logger)(StoreFailure.InProcessor(processor))
        storeFailureReporter(logger)(StoreFailure.InReducer(reducer))

        val expected = listOf(
            RecordingLogger.Entry(
                RecordingLogger.Level.Error,
                LogTag.Store,
                StoreFailureEvent.ProcessorFailed,
                processor,
            ),
            RecordingLogger.Entry(RecordingLogger.Level.Error, LogTag.Store, StoreFailureEvent.ReducerFailed, reducer),
        )
        assertEquals(expected, logger.entries)
    }
}
