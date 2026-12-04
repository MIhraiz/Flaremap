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

        storeFailureReporter(logger, RecordingCrashSink())(StoreFailure.InProcessor(processor))
        storeFailureReporter(logger, RecordingCrashSink())(StoreFailure.InReducer(reducer))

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

    /** The banner's Store source (ADR 0010, decision 3): the sink hears of each failure after its log line. */
    @Test
    fun eachStoreFailureIsToldToTheSinkAfterItIsLogged() {
        val logger = RecordingLogger()
        val loggedWhenTold = mutableListOf<Int>()
        val sink = RecordingCrashSink(onTell = { loggedWhenTold += logger.entries.size })
        val processor = IllegalStateException("processor")
        val reducer = IllegalArgumentException("reducer")
        val report = storeFailureReporter(logger, sink)

        report(StoreFailure.InProcessor(processor))
        report(StoreFailure.InReducer(reducer))

        assertEquals(listOf<Throwable>(processor, reducer), sink.failures)
        assertEquals(listOf(1, 2), loggedWhenTold)
    }
}
