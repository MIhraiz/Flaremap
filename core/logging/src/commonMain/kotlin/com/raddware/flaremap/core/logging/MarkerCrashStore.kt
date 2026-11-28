package com.raddware.flaremap.core.logging

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.BuildInfo
import com.raddware.flaremap.core.common.Outcome
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.io.IOException
import kotlinx.io.buffered
import kotlinx.io.readString
import kotlinx.io.writeString
import org.koin.core.annotation.Single
import kotlin.time.Clock

/**
 * The single crash record of ADR 0008 and D16, as a marker file under the logs directory. It is written synchronously
 * and on its own, because Kermit's writer cannot be flushed: first to a temporary file, then moved over the marker, so
 * a newer crash replaces an older one whole.
 */
@Single
internal class MarkerCrashStore(
    private val gate: LogGate,
    private val files: LogFiles,
    private val buildInfo: BuildInfo,
    private val clock: Clock,
    private val frames: ThrowableFrames,
    private val dispatchers: AppDispatchers,
) : CrashRecorder,
    CrashReports {
    override fun record(throwable: Throwable): Outcome<Unit> {
        if (gate.mode == LogMode.Off) return Outcome.Success(Unit)
        val report =
            CrashReport(clock.now(), buildInfo.appVersion, buildInfo.platform, exceptionRecords(throwable, frames))
        return storage {
            files.fileSystem.createDirectories(files.directory)
            files.fileSystem.sink(files.crashMarkerTemporary).buffered().use {
                it.writeString(CrashMarker.format(report))
            }
            files.fileSystem.atomicMove(files.crashMarkerTemporary, files.crashMarker)
        }
    }

    override suspend fun pending(): Outcome<CrashReport?> {
        val mode = gate.state.first { it.mode != LogMode.Unknown }.mode
        return withContext(dispatchers.io) {
            when (mode) {
                LogMode.Off -> when (val deleted = deleteMarker()) {
                    is Outcome.Success -> Outcome.Success(null)
                    is Outcome.Failure -> deleted
                }

                LogMode.On -> readMarker()

                LogMode.Unknown, LogMode.Unreadable -> Outcome.Success(null)
            }
        }
    }

    override suspend fun dismiss(): Outcome<Unit> = withContext(dispatchers.io) { deleteMarker() }

    private fun readMarker(): Outcome<CrashReport?> = when (val read = storage { markerText() }) {
        is Outcome.Failure -> read
        is Outcome.Success -> parsed(read.value)
    }

    private fun markerText(): String? = if (files.fileSystem.exists(files.crashMarker)) {
        files.fileSystem.source(files.crashMarker).buffered().use { it.readString() }
    } else {
        null
    }

    /** No marker is no crash; a marker that does not parse is [AppError.Invalid] and stays until dismissed. */
    private fun parsed(text: String?): Outcome<CrashReport?> {
        if (text == null) return Outcome.Success(null)
        return CrashMarker.parse(text)?.let { Outcome.Success(it) } ?: Outcome.Failure(AppError.Invalid)
    }

    private fun deleteMarker(): Outcome<Unit> =
        storage { files.fileSystem.delete(files.crashMarker, mustExist = false) }

    /** A failure of the file system is [AppError.Storage] (ARCH-03); anything else is a programming error. */
    private fun <T> storage(block: () -> T): Outcome<T> = try {
        Outcome.Success(block())
    } catch (_: IOException) {
        Outcome.Failure(AppError.Storage)
    }
}
