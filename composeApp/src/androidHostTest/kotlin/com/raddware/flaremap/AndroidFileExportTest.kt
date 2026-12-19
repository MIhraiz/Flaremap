package com.raddware.flaremap

import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteFullException
import android.os.OperationCanceledException
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.logging.AppLogger
import com.raddware.flaremap.core.logging.LogEvent
import com.raddware.flaremap.core.logging.LogTag
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.io.buffered
import java.io.ByteArrayOutputStream
import java.io.FileNotFoundException
import java.io.OutputStream
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** What the chosen document's provider answers, without the system (P7). */
@OptIn(ExperimentalCoroutinesApi::class)
class AndroidFileExportTest {
    @Test
    fun theDocumentGetsTheBytes() {
        val stream = ByteArrayOutputStream()

        target(stream = { stream }).open().buffered().use { it.write(byteArrayOf(1, 2)) }

        assertContentEquals(byteArrayOf(1, 2), stream.toByteArray())
    }

    @Test
    fun aProviderThatRefusesIsAFailedWrite() {
        assertFailsWith<IOException> { target(stream = { null }).open() }
        assertFailsWith<IOException> { target(delete = { false }).discard() }
        val refusals = listOf(
            SecurityException("refused"),
            IllegalArgumentException("unknown"),
            UnsupportedOperationException("unsupported"),
            FileNotFoundException("gone"),
            IllegalStateException("broken"),
            SQLiteException("database"),
            SQLiteFullException("storage full"),
            OperationCanceledException("given up"),
        )
        for (refusal in refusals) {
            val refuse = { throw refusal }
            val refusing = target(stream = refuse, delete = refuse)
            assertFailsWith<IOException>("open, $refusal") { refusing.open() }
            assertFailsWith<IOException>("delete, $refusal") { refusing.discard() }
            assertFailsWith<IOException>("is it empty, $refusal") { target(empty = refuse).discard() }
        }
    }

    @Test
    fun theCoroutinesOwnCancellationIsNoRefusal() {
        assertFailsWith<CancellationException> { target(stream = { throw CancellationException("left") }).open() }
    }

    /** The app was ended under the dialog. `runTest` fails when a failure reaches the handler that ends the app. */
    @Test
    fun anEmptyDocumentNobodyAskedForIsRemovedOrTheFailureIsLogged() = runTest {
        val deleted = mutableListOf<String>()
        val logger = EventLogger()
        val writer = ExportWriter(OneDispatcher(StandardTestDispatcher(testScheduler)), logger)
        val returned = DocumentQuestion<String, () -> Boolean> { delete ->
            writer.removeLater { target(delete = delete).discard() }
        }

        returned.answered { deleted.add("doc") }
        runCurrent()
        assertEquals(listOf("doc"), deleted)
        assertEquals(emptyList(), logger.events)

        returned.answered { throw IllegalStateException("broken") }
        returned.answered { throw ClassCastException("a type nothing here knows") }
        runCurrent()
        assertEquals(listOf<LogEvent>(ExportEvent.NotRemoved, ExportEvent.RemovalFailed), logger.events)
    }

    @Test
    fun onlyADocumentOfThisExportIsDeleted() {
        val deleted = mutableListOf<String>()

        target(empty = { true }, delete = { deleted.add("new") }).discard()
        target(empty = { false }, delete = { deleted.add("older file, never opened") }).discard()
        target(empty = { false }, delete = { deleted.add("opened") }).apply { open() }.discard()

        assertEquals(listOf("new", "opened"), deleted)
    }

    private fun target(
        stream: () -> OutputStream? = { ByteArrayOutputStream() },
        empty: () -> Boolean = { true },
        delete: () -> Boolean = { true },
    ) = documentTarget(stream, empty, delete)
}

/** `:core:testing`'s own fakes are outside this source set's tree (D12), so it has these two. */
private class OneDispatcher(dispatcher: CoroutineDispatcher) : AppDispatchers {
    override val main = dispatcher
    override val default = dispatcher
    override val io = dispatcher
}

private class EventLogger : AppLogger {
    val events = mutableListOf<LogEvent>()

    override fun debug(tag: LogTag, event: LogEvent, id: Long?) = record(event)

    override fun info(tag: LogTag, event: LogEvent, id: Long?) = record(event)

    override fun warn(tag: LogTag, event: LogEvent, cause: Throwable?, id: Long?) = record(event)

    override fun error(tag: LogTag, event: LogEvent, cause: Throwable?, id: Long?) = record(event)

    private fun record(event: LogEvent) {
        events += event
    }
}
