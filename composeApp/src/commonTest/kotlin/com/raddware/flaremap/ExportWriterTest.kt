package com.raddware.flaremap

import com.raddware.flaremap.core.data.inventory.ExportTooLargeException
import com.raddware.flaremap.core.logging.LogTag
import com.raddware.flaremap.core.platform.ExportFile
import com.raddware.flaremap.core.platform.ExportResult
import com.raddware.flaremap.core.testing.RecordingLogger
import com.raddware.flaremap.core.testing.TestAppDispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.io.Buffer
import kotlinx.io.IOException
import kotlinx.io.RawSink
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** An export is on disk whole or not at all (P7). The files are real ones, under the test's working directory. */
@OptIn(ExperimentalCoroutinesApi::class)
class ExportWriterTest {
    private val files = SystemFileSystem
    private val folder = Path("build/export-writer-${Random.nextLong().toULong()}")
    private val place = Path(folder, "flaremap.zip")
    private val logger = RecordingLogger()

    private val pieces = listOf(byteArrayOf(1, 2), ByteArray(50_000) { 7 }, byteArrayOf(3))
    private val whole = ExportFile("flaremap.zip") { write -> pieces.forEach(write) }

    /** More than any buffer holds reaches the disk before it fails. */
    private val failing = ExportFile("flaremap.zip") { write ->
        write(ByteArray(500_000))
        throw IOException("disk full")
    }

    @BeforeTest
    fun makeTheFolder() = files.createDirectories(folder)

    @AfterTest
    fun removeTheFolder() {
        files.list(folder).forEach { files.delete(it) }
        files.delete(folder)
    }

    @Test
    fun aSavedFileReadsBackAsItWasAndIsTheOnlyOne() = runTest {
        assertEquals(ExportResult.Saved, writer().write(whole, fileTarget(place, files)))

        assertContentEquals(pieces.reduce(ByteArray::plus), read(place))
        assertEquals(listOf(place), files.list(folder).toList())
        assertEquals(emptyList(), logger.entries)
    }

    @Test
    fun aWriteThatFailsHalfwayLeavesNothing() = runTest {
        assertEquals(ExportResult.NotSaved, writer().write(failing, fileTarget(place, files)))

        assertEquals(emptyList(), files.list(folder).toList())
        // Without the failure, whose message names the folder and the file (SEC-01).
        assertEquals(
            RecordingLogger.Entry(RecordingLogger.Level.Warn, LogTag.App, ExportEvent.NotWritten),
            logger.entries.single(),
        )
    }

    @Test
    fun aFileAlreadyThereIsReplacedOnlyByAWholeOne() = runTest {
        put(place, byteArrayOf(9))

        writer().write(failing, fileTarget(place, files))
        assertContentEquals(byteArrayOf(9), read(place))

        writer().write(whole, fileTarget(place, files))
        assertContentEquals(pieces.reduce(ByteArray::plus), read(place))
    }

    @Test
    fun aPartFileOfTheUsersIsLeftAlone() = runTest {
        val theirs = Path("$place.1.part")
        put(theirs, byteArrayOf(9))

        writer().write(whole, fileTarget(place, files))

        assertContentEquals(byteArrayOf(9), read(theirs))
        assertEquals(setOf(theirs, place), files.list(folder).toSet())
    }

    @Test
    fun aFolderThatIsGoneIsNotSaved() = runTest {
        val target = fileTarget(Path(Path(folder, "gone"), "flaremap.zip"), files)

        assertEquals(ExportResult.NotSaved, writer().write(whole, target))
    }

    @Test
    fun aFailureToOpenToCloseOrToFinishRemovesTheFile() = runTest {
        for (step in listOf("open", "close", "finish")) {
            val target = RecordingTarget(step)

            assertEquals(ExportResult.NotSaved, writer().write(whole, target.target), step)
            assertEquals("discard", target.steps.last(), step)
        }
        val fine = RecordingTarget(failsAt = null)
        assertEquals(ExportResult.Saved, writer().write(whole, fine.target))
        assertEquals(listOf("open", "close", "finish"), fine.steps)
    }

    @Test
    fun aFileThatCannotBeRemovedIsStillNotSavedAndIsLogged() = runTest {
        val target = RecordingTarget(failsAt = "finish", cannotDiscard = true)

        assertEquals(ExportResult.NotSaved, writer().write(whole, target.target))
        assertEquals(
            listOf(ExportEvent.NotWritten, ExportEvent.NotRemoved),
            logger.entries.map { it.event },
        )
    }

    @Test
    fun aFileTooLargeForItsFormatIsNotSavedAndLeavesNothing() = runTest {
        val large = ExportFile("flaremap.zip") { write ->
            write(ByteArray(500_000))
            throw ExportTooLargeException("too large")
        }

        assertEquals(ExportResult.NotSaved, writer().write(large, fileTarget(place, files)))

        assertEquals(emptyList(), files.list(folder).toList())
        assertEquals(ExportEvent.TooLarge, logger.entries.single().event)
    }

    /** `runTest` fails when a failure reaches the default handler, which is what ends the app. */
    @Test
    fun aRemovalNobodyWaitsForOnlyLogsWhatItFailsWith() = runTest {
        val writer = writer()
        var removed = false
        writer.removeLater { throw IOException("still open elsewhere") }
        writer.removeLater { throw IllegalStateException("/home/someone/flaremap.zip") }
        runCurrent()

        assertEquals(
            listOf(
                RecordingLogger.Entry(RecordingLogger.Level.Warn, LogTag.App, ExportEvent.NotRemoved),
                RecordingLogger.Entry(RecordingLogger.Level.Error, LogTag.App, ExportEvent.RemovalFailed),
            ),
            logger.entries,
        )

        writer.removeLater { removed = true }
        runCurrent()
        assertEquals(true, removed)
        assertEquals(2, logger.entries.size)
    }

    @Test
    fun anotherFailureIsNotCaughtButStillLeavesNothing() = runTest {
        val broken = ExportFile("flaremap.zip") { throw IllegalStateException("a bug") }

        assertFailsWith<IllegalStateException> { writer().write(broken, fileTarget(place, files)) }

        assertEquals(emptyList(), files.list(folder).toList())
    }

    /** The dialog that comes after the writing has the whole file, and the waiting copy goes whatever it ended with. */
    @Test
    fun aWaitingFileIsWholeWhileTheDialogIsOpenAndRemovedAfter() = runTest {
        for (answer in listOf(ExportResult.Saved, ExportResult.Cancelled)) {
            val result = writer().writeThenAsk(whole, fileTarget(place, files), ::clear) {
                assertContentEquals(pieces.reduce(ByteArray::plus), read(place))
                answer
            }

            assertEquals(answer, result)
            assertEquals(emptyList(), files.list(folder).toList())
        }
        assertFailsWith<IllegalStateException> {
            writer().writeThenAsk(whole, fileTarget(place, files), ::clear) { error("a bug") }
        }
        assertEquals(emptyList(), files.list(folder).toList())
    }

    /** S950: asked once the file is written, so a user who went elsewhere meanwhile sees no dialog. */
    @Test
    fun aWaitingFileNoLongerWantedOpensNoDialogAndIsRemoved() = runTest {
        var dialogs = 0
        var written = 0
        val unwanted = ExportFile("flaremap.zip", isWanted = { written == 0 }) { write ->
            pieces.forEach(write)
            written++
        }

        val result = writer().writeThenAsk(unwanted, fileTarget(place, files), ::clear) {
            dialogs++
            ExportResult.Saved
        }

        assertEquals(ExportResult.Cancelled, result)
        assertEquals(0, dialogs)
        assertEquals(emptyList(), files.list(folder).toList())
    }

    @Test
    fun aWaitingFileThatCouldNotBeWrittenOpensNoDialog() = runTest {
        val result = writer().writeThenAsk(failing, fileTarget(place, files), ::clear) { error("no dialog") }

        assertEquals(ExportResult.NotSaved, result)
    }

    private fun clear() = files.delete(place)

    private fun TestScope.writer() = ExportWriter(TestAppDispatchers(testScheduler), logger)

    private fun read(path: Path): ByteArray = files.source(path).buffered().use { it.readByteArray() }

    private fun put(path: Path, bytes: ByteArray) = files.sink(path).buffered().use { it.write(bytes) }

    private class RecordingTarget(private val failsAt: String?, private val cannotDiscard: Boolean = false) {
        val steps = mutableListOf<String>()
        val target = ExportTarget(open = ::open, finish = { step("finish") }, discard = ::discard)

        private fun open(): RawSink {
            step("open")
            return object : RawSink {
                override fun write(source: Buffer, byteCount: Long) = source.skip(byteCount)

                override fun flush() = Unit

                override fun close() = step("close")
            }
        }

        private fun discard() {
            steps += "discard"
            if (cannotDiscard) throw IOException("still open elsewhere")
        }

        private fun step(name: String) {
            steps += name
            if (failsAt == name) throw IOException(name)
        }
    }
}
