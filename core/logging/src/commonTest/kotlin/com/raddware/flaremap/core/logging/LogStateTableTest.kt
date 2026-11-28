package com.raddware.flaremap.core.logging

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.testing.TestAppDispatchers
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** One test per row of the state table in ADR 0008: what happens to log lines, and whether a crash is recorded. */
class LogStateTableTest {
    @Test
    fun unknownHoldsLinesInMemoryAndRecordsACrash() = withState { sink, gate, store, files ->
        gate.offer { line("held") }

        assertEquals(LogMode.Unknown, gate.mode)
        assertEquals(emptyList(), sink.lines)
        assertEquals(listOf(line("held")), gate.state.value.buffer)
        assertEquals(Outcome.Success(Unit), store.record(IllegalStateException()))
        assertTrue(files.fileSystem.exists(files.crashMarker))
    }

    @Test
    fun unreadableDiscardsTheBufferDropsLaterLinesAndRecordsACrash() = withState { sink, gate, store, files ->
        gate.offer { line("discarded") }
        gate.settingUnreadable()
        gate.offer { line("dropped") }

        assertEquals(LogMode.Unreadable, gate.mode)
        assertEquals(emptyList(), sink.lines)
        assertEquals(emptyList(), gate.state.value.buffer)
        assertEquals(Outcome.Success(Unit), store.record(IllegalStateException()))
        assertTrue(files.fileSystem.exists(files.crashMarker))
    }

    @Test
    fun onWritesTheBufferThenEveryLineAndRecordsACrash() = withState { sink, gate, store, files ->
        gate.offer { line("buffered") }
        gate.setEnabled(true)
        gate.offer { line("direct") }

        assertEquals(LogMode.On, gate.mode)
        assertEquals(listOf(line("buffered"), line("direct")), sink.lines)
        assertEquals(Outcome.Success(Unit), store.record(IllegalStateException()))
        assertTrue(files.fileSystem.exists(files.crashMarker))
    }

    @Test
    fun offDiscardsTheBufferDropsLaterLinesAndRecordsNothing() = withState { sink, gate, store, files ->
        gate.offer { line("discarded") }
        gate.setEnabled(false)
        gate.offer { line("dropped") }

        assertEquals(LogMode.Off, gate.mode)
        assertEquals(emptyList(), sink.lines)
        assertEquals(emptyList(), gate.state.value.buffer)
        assertEquals(Outcome.Success(Unit), store.record(IllegalStateException()))
        assertFalse(files.fileSystem.exists(files.directory))
    }

    private fun line(text: String) = LogLine(LogLevel.Info, LogTag.App, text)

    private fun withState(block: suspend TestScope.(RecordingSink, LogGate, MarkerCrashStore, LogFiles) -> Unit) =
        runTest {
            withLogDirectory { files ->
                val sink = RecordingSink()
                val gate = LogGate(sink)
                val store = MarkerCrashStore(
                    gate,
                    files,
                    TestBuildInfo,
                    FixedClock,
                    FakeFrames,
                    TestAppDispatchers(testScheduler),
                )
                block(sink, gate, store, files)
            }
        }
}
