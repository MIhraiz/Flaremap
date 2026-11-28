package com.raddware.flaremap.core.logging

import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import co.touchlab.kermit.StaticConfig
import co.touchlab.kermit.io.RollingFileLogWriter
import co.touchlab.kermit.io.RollingFileLogWriterConfig
import kotlinx.io.IOException
import org.koin.core.annotation.Single
import kotlin.time.Clock

/**
 * Writes lines through Kermit's rolling file writer under the logs directory. The writer, its thread and the directory
 * are created on the first line, so a run whose lines never pass the gate touches no file. A [Throwable] is never
 * given to Kermit, which would append its full text, message included; the line is already formatted (ADR 0008).
 *
 * If the logs directory cannot be created, the sink stays without a writer and drops every line for the run: logging
 * must never make the caller fail (ARCH-03).
 */
@Single
internal class KermitLogSink(private val files: LogFiles, private val clock: Clock) : LogSink {
    private val logger: Logger? by lazy {
        try {
            files.fileSystem.createDirectories(files.directory)
            createLogger()
        } catch (_: IOException) {
            null
        }
    }

    override fun write(line: LogLine) {
        logger?.log(line.level.severity(), line.tag.name, throwable = null, message = line.text)
    }

    private fun createLogger(): Logger {
        val writer = RollingFileLogWriter(
            config = RollingFileLogWriterConfig(
                logFileName = LOG_FILE_NAME,
                logFilePath = files.directory,
                rollOnSize = ROLL_ON_SIZE,
                maxLogFiles = MAX_LOG_FILES,
                logTag = true,
                prependTimestamp = true,
            ),
            clock = clock,
            fileSystem = files.fileSystem,
        )
        return Logger(StaticConfig(minSeverity = Severity.Verbose, logWriterList = listOf(writer)), tag = "")
    }

    private fun LogLevel.severity(): Severity = when (this) {
        LogLevel.Debug -> Severity.Debug
        LogLevel.Info -> Severity.Info
        LogLevel.Warn -> Severity.Warn
        LogLevel.Error -> Severity.Error
    }
}
