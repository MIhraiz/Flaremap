package com.raddware.flaremap.core.logging

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.logging.MessageMasker.NUMBER
import com.raddware.flaremap.core.testing.TestAppDispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlinx.io.buffered
import kotlinx.io.writeString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The crash record's life after the state table (D16). */
class MarkerCrashStoreTest {
    @Test
    fun aRecordedCrashIsOfferedWhenLoggingIsOn() = withStore { gate, store, _ ->
        val crash = IllegalStateException("row 7", IllegalArgumentException())
        store.record(crash)
        gate.setEnabled(true)

        val expected = CrashReport(
            FIXED_TIME,
            TestBuildInfo.appVersion,
            TestBuildInfo.platform,
            listOf(
                ExceptionRecord(
                    IllegalStateException::class.qualifiedName.orEmpty(),
                    "row $NUMBER",
                    FakeFrames.of(crash),
                ),
                ExceptionRecord(
                    IllegalArgumentException::class.qualifiedName.orEmpty(),
                    message = null,
                    FakeFrames.of(IllegalArgumentException()),
                ),
            ),
        )
        assertEquals(Outcome.Success(expected), store.pending())
    }

    /** The record is built by the seam the banner uses too, not by code of its own (ADR 0010, decision 3). */
    @Test
    fun theRecordIsTheReportTheBuilderMakes() = runTest {
        withLogDirectory { files ->
            val records = listOf(ExceptionRecord("a.Built", "made", frames = emptyList()))
            val built = CrashReport(FIXED_TIME, appVersion = "9.9.9", platform = "Built", exceptions = records)
            val builder = object : CrashReportBuilder {
                override fun reportOf(throwable: Throwable): CrashReport = built
            }
            val gate = LogGate(RecordingSink())
            val store = MarkerCrashStore(gate, files, builder, TestAppDispatchers(testScheduler))

            store.record(IllegalStateException("not this"))
            gate.setEnabled(true)

            assertEquals(Outcome.Success(built), store.pending())
        }
    }

    @Test
    fun aNewerCrashReplacesTheOlder() = withStore { gate, store, _ ->
        store.record(IllegalStateException("first"))
        store.record(IllegalArgumentException("second"))
        gate.setEnabled(true)

        val report = (store.pending() as Outcome.Success).value
        assertEquals(listOf("second"), report?.exceptions?.map { it.message })
    }

    @Test
    fun whenLoggingIsOffTheRecordIsDeletedUnseen() = withStore { gate, store, files ->
        store.record(IllegalStateException())
        gate.setEnabled(false)

        assertEquals(Outcome.Success(null), store.pending())
        assertFalse(files.fileSystem.exists(files.crashMarker))
    }

    @Test
    fun whenTheSettingIsUnreadableTheRecordIsKeptAndNothingIsOffered() = withStore { gate, store, files ->
        store.record(IllegalStateException())
        gate.settingUnreadable()

        assertEquals(Outcome.Success(null), store.pending())
        assertTrue(files.fileSystem.exists(files.crashMarker))
    }

    @Test
    fun withoutARecordNothingIsOffered() = withStore { gate, store, _ ->
        gate.setEnabled(true)

        assertEquals(Outcome.Success(null), store.pending())
    }

    @Test
    fun pendingWaitsUntilTheChoiceIsDecided() = withStore { gate, store, _ ->
        store.record(IllegalStateException())
        val pending = async { store.pending() }
        yield()
        assertFalse(pending.isCompleted)

        gate.setEnabled(true)

        assertTrue((pending.await() as Outcome.Success).value != null)
    }

    @Test
    fun dismissDeletesTheRecord() = withStore { gate, store, files ->
        store.record(IllegalStateException())
        gate.setEnabled(true)

        assertEquals(Outcome.Success(Unit), store.dismiss())

        assertFalse(files.fileSystem.exists(files.crashMarker))
        assertEquals(Outcome.Success(null), store.pending())
    }

    @Test
    fun aMarkerThatDoesNotParseIsInvalidUntilDismissed() = withStore { gate, store, files ->
        files.fileSystem.createDirectories(files.directory)
        files.fileSystem.sink(files.crashMarker).buffered().use { it.writeString("not a crash record\n") }
        gate.setEnabled(true)

        assertEquals(Outcome.Failure(AppError.Invalid), store.pending())
        assertEquals(Outcome.Success(Unit), store.dismiss())
        assertEquals(Outcome.Success(null), store.pending())
    }

    @Test
    fun aFileSystemFailureIsAStorageFailure() = withStore { gate, store, files ->
        files.blockWithDirectory(files.crashMarker)
        val failure = Outcome.Failure(AppError.Storage)

        assertEquals(failure, store.record(IllegalStateException()))
        assertEquals(failure, store.dismiss())
        gate.setEnabled(true)
        assertEquals(failure, store.pending())
        gate.setEnabled(false)
        assertEquals(failure, store.pending())
    }

    private fun withStore(block: suspend TestScope.(LogGate, MarkerCrashStore, LogFiles) -> Unit) = runTest {
        withLogDirectory { files ->
            val gate = LogGate(RecordingSink())
            val store = MarkerCrashStore(gate, files, TestReportBuilder, TestAppDispatchers(testScheduler))
            block(gate, store, files)
        }
    }
}
