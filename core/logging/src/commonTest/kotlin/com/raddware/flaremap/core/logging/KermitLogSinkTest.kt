package com.raddware.flaremap.core.logging

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.testing.TestAppDispatchers
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KermitLogSinkTest {
    @Test
    fun aLogsDirectoryThatCannotBeCreatedDropsLinesWithoutFailingTheCaller() = runTest {
        withLogDirectory { files ->
            files.blockDirectoryWithFile()
            val gate = LogGate(KermitLogSink(files, FixedClock))
            val logger = GatedLogger(gate, FakeFrames)
            val store =
                MarkerCrashStore(gate, files, TestBuildInfo, FixedClock, FakeFrames, TestAppDispatchers(testScheduler))

            logger.info(LogTag.App, TestEvent.Started)
            gate.setEnabled(true)
            logger.error(LogTag.Data, TestEvent.SaveFailed, cause = IllegalStateException())

            assertTrue(files.fileSystem.metadataOrNull(files.directory)?.isRegularFile == true)
            assertEquals(Outcome.Failure(AppError.Storage), store.record(IllegalStateException()))
        }
    }
}
