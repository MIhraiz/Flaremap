package com.raddware.flaremap.core.logging

import com.raddware.flaremap.core.common.BuildInfo
import kotlinx.io.IOException
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlin.random.Random
import kotlin.test.fail
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.TimeSource

internal enum class TestEvent : LogEvent { Started, SaveFailed, Sentinel }

/** 2026-11-28T10:00:00Z. */
internal val FIXED_TIME: Instant = Instant.fromEpochMilliseconds(1_795_860_000_000)

internal object FixedClock : Clock {
    override fun now(): Instant = FIXED_TIME
}

internal object TestBuildInfo : BuildInfo {
    override val isDebug: Boolean = true
    override val appVersion: String = "1.2.3"
    override val platform: String = "Desktop"
    override val buildNumber: String = "7"
    override val systemVersion: String = "Windows 11 10.0"
}

/** The real builder, on the fixed clock, the test build and the fake frames. */
internal val TestReportBuilder: CrashReportBuilder = MaskedCrashReportBuilder(TestBuildInfo, FixedClock, FakeFrames)

/** Frames as a platform gives them, line numbers included: two per throwable, named after its type. */
internal object FakeFrames : ThrowableFrames {
    override fun of(throwable: Throwable): List<String> {
        val type = throwable::class.simpleName
        return listOf(
            "com.raddware.flaremap.$type.first($type.kt:12)",
            "com.raddware.flaremap.$type.second($type.kt:345)",
        )
    }
}

/** Keeps every admitted line. */
internal class RecordingSink : LogSink {
    val lines = mutableListOf<LogLine>()

    override fun write(line: LogLine) {
        lines += line
    }
}

/** Puts a non-empty directory where [path] should be a file, so reading, writing, replacing or deleting it fails. */
internal fun LogFiles.blockWithDirectory(path: Path) {
    fileSystem.createDirectories(path)
    fileSystem.sink(Path(path, "occupied")).close()
}

/**
 * A new directory path under the working directory's `build` (not created), deleted with its files after [block].
 * Kermit's writer thread may still hold a file open; its deletion is then left to the next clean.
 */
internal inline fun <T> withLogDirectory(block: (LogFiles) -> T): T {
    val files = LogFiles(Path("build", "logging-test-${Random.nextLong().toULong()}"), SystemFileSystem)
    try {
        return block(files)
    } finally {
        deleteQuietly(files)
    }
}

/** Removes what the test wrote; a file Kermit still holds open on Windows is left for the next clean. */
internal fun deleteQuietly(files: LogFiles) {
    (files.contents(files.directory) + files.directory).forEach { path ->
        try {
            files.fileSystem.delete(path, mustExist = false)
        } catch (_: IOException) {
            println("left for the next clean: $path")
        }
    }
}

/** Everything below [path], deepest first; nothing when it is a file or missing. */
private fun LogFiles.contents(path: Path): List<Path> = if (fileSystem.metadataOrNull(path)?.isDirectory == true) {
    fileSystem.list(path).flatMap { contents(it) + it }
} else {
    emptyList()
}

internal fun LogFiles.read(path: Path): String = fileSystem.source(path).buffered().use { it.readString() }

/** Puts a file where the logs directory should be, so it cannot be created. */
internal fun LogFiles.blockDirectoryWithFile() {
    fileSystem.sink(directory).close()
}

internal fun LogFiles.names(): Set<String> =
    if (fileSystem.exists(directory)) fileSystem.list(directory).map { it.name }.toSet() else emptySet()

/** The one bounded wait for Kermit's writer thread: the current log file, once it contains [text]. */
internal fun LogFiles.awaitLog(text: String): String {
    val path = logs.last()
    val start = TimeSource.Monotonic.markNow()
    while (start.elapsedNow() < FILE_WAIT) {
        val content = if (fileSystem.exists(path)) read(path) else ""
        if (text in content) return content
    }
    fail("$path did not contain \"$text\" within $FILE_WAIT")
}

private val FILE_WAIT = 10.seconds
