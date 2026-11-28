package com.raddware.flaremap.core.logging

import kotlinx.io.files.FileSystem
import kotlinx.io.files.Path

/** The rolling log's base name: Kermit writes `app.log`, then rolls it to `app-1.log` and so on. */
internal const val LOG_FILE_NAME: String = "app"

/** A file rolls at 256 KiB, and three are kept, so the log stays below 1 MiB. */
internal const val ROLL_ON_SIZE: Long = 256L * 1024L
internal const val MAX_LOG_FILES: Int = 3

private const val CRASH_MARKER_NAME = "crash.txt"
private const val CRASH_MARKER_TEMPORARY_NAME = "crash.tmp"

/** The files under the logs directory, on one [fileSystem]. */
internal class LogFiles(val directory: Path, val fileSystem: FileSystem) {
    val crashMarker: Path get() = Path(directory, CRASH_MARKER_NAME)

    val crashMarkerTemporary: Path get() = Path(directory, CRASH_MARKER_TEMPORARY_NAME)

    /** The log files Kermit may write, oldest first: `app-2.log`, `app-1.log`, `app.log`. */
    val logs: List<Path>
        get() = (MAX_LOG_FILES - 1 downTo 0).map { index ->
            Path(directory, if (index == 0) "$LOG_FILE_NAME.log" else "$LOG_FILE_NAME-$index.log")
        }
}
