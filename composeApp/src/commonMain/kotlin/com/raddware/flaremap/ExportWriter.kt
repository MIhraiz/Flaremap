package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.data.inventory.ExportTooLargeException
import com.raddware.flaremap.core.logging.AppLogger
import com.raddware.flaremap.core.logging.LogEvent
import com.raddware.flaremap.core.logging.LogTag
import com.raddware.flaremap.core.platform.ExportFile
import com.raddware.flaremap.core.platform.ExportResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import kotlinx.io.IOException
import kotlinx.io.RawSink
import kotlinx.io.buffered
import kotlinx.io.files.FileSystem
import kotlinx.io.files.Path
import org.koin.core.annotation.Single

/**
 * What saving an export logs: the event and at most a failure's type, because a failure's message names the folder and
 * the file (SEC-01).
 */
internal enum class ExportEvent : LogEvent {
    /** The file could not be written. */
    NotWritten,

    /** The export is larger than its file format can hold. */
    TooLarge,

    /** An unfinished file or a temporary copy could not be removed; an unfinished one does not open as a ZIP. */
    NotRemoved,

    /** The same for a removal that nobody waits for, with a failure nothing here expects. */
    RemovalFailed,

    /** A save failed in a way nothing here expects; logged with the failure's type only. */
    SaveFailed,
}

/**
 * The place an export is written to. Each call may fail with an [IOException].
 *
 * @param finish makes the fully written and closed file the one the user sees.
 * @param discard tries to remove what was written of a file that was not finished; where it cannot, the part stays.
 */
internal class ExportTarget(val open: () -> RawSink, val finish: () -> Unit, val discard: () -> Unit)

/**
 * Found by the common scan. Writes an export to the place the platform's dialog gave, the same way on every platform:
 * the file is written, closed and finished, or the answer is [ExportResult.NotSaved] and it tries to remove what there
 * is of the file. A removal that fails is logged and changes no answer. Nothing is removed when the app is ended while
 * it writes.
 */
@Single
internal class ExportWriter(private val dispatchers: AppDispatchers, private val logger: AppLogger) {
    private val removals = CoroutineScope(SupervisorJob() + dispatchers.io)

    suspend fun write(file: ExportFile, target: ExportTarget): ExportResult = withContext(dispatchers.io) {
        var finished = false
        try {
            target.open().buffered().use { sink -> file.writeTo { bytes -> sink.write(bytes) } }
            target.finish()
            finished = true
            ExportResult.Saved
        } catch (_: IOException) {
            logger.warn(LogTag.App, ExportEvent.NotWritten)
            ExportResult.NotSaved
        } catch (_: ExportTooLargeException) {
            logger.warn(LogTag.App, ExportEvent.TooLarge)
            ExportResult.NotSaved
        } finally {
            if (!finished) removeNow(target.discard)
        }
    }

    /**
     * For a platform whose dialog hands on a file that is already written: writes [file] whole to [waiting], then runs
     * [ask] on the main thread, unless the file is no longer wanted by then (S950). [clear] removes the waiting copy
     * after either.
     */
    suspend fun writeThenAsk(
        file: ExportFile,
        waiting: ExportTarget,
        clear: () -> Unit,
        ask: suspend () -> ExportResult,
    ): ExportResult {
        val written = write(file, waiting)
        if (written != ExportResult.Saved) return written
        return try {
            withContext(dispatchers.main) { if (file.isWanted()) ask() else ExportResult.Cancelled }
        } finally {
            withContext(dispatchers.io) { removeNow(clear) }
        }
    }

    /**
     * Runs [remove] off the main thread for a file that nobody waits for. Whatever it fails with is logged and goes no
     * further: `async` holds the failure, as in `ApplicationScope`, so it never reaches the handler that ends the app.
     */
    fun removeLater(remove: suspend () -> Unit) {
        removals.async { removeNow { remove() } }.invokeOnCompletion { failure ->
            // Without the failure, whose message may name the file (SEC-01).
            if (failure != null && failure !is CancellationException) {
                logger.error(LogTag.App, ExportEvent.RemovalFailed)
            }
        }
    }

    /** Runs [remove] and logs that it could not. */
    inline fun removeNow(remove: () -> Unit) {
        try {
            remove()
        } catch (_: IOException) {
            logger.warn(LogTag.App, ExportEvent.NotRemoved)
        }
    }
}

/**
 * A file at [path]. It is written beside it under a `.part` name that no file has yet and moved into place when it is
 * complete, so [path] never holds a part of a file and a file already there stays until then.
 */
internal fun fileTarget(path: Path, files: FileSystem): ExportTarget {
    val part by lazy {
        generateSequence(1) { it + 1 }
            .map { number -> Path("$path.$number.part") }
            .first { !files.exists(it) }
    }
    return ExportTarget(
        open = { files.sink(part) },
        finish = { files.atomicMove(part, path) },
        discard = { files.delete(part, mustExist = false) },
    )
}
