package com.raddware.flaremap.core.logging

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.testing.TestAppDispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.writeString
import kotlin.test.Test
import kotlin.test.assertEquals

class FileLogArchiveTest {
    @Test
    fun withoutLogFilesTheLogIsEmpty() = runTest {
        withLogDirectory { files ->
            assertEquals(Outcome.Success(""), FileLogArchive(files, TestAppDispatchers(testScheduler)).read())
        }
    }

    @Test
    fun theFilesAreReadOldestFirst() = runTest {
        withLogDirectory { files ->
            val oldest = Path(files.directory, "app-2.log")
            val older = Path(files.directory, "app-1.log")
            val current = Path(files.directory, "app.log")
            files.write(current, "3\n")
            files.write(oldest, "1\n")
            files.write(older, "2\n")

            assertEquals(Outcome.Success("1\n2\n3\n"), FileLogArchive(files, TestAppDispatchers(testScheduler)).read())
        }
    }

    @Test
    fun clearEmptiesEveryLogFileAndLeavesTheCrashRecord() = runTest {
        withLogDirectory { files ->
            files.logs.forEach { files.write(it, "line\n") }
            files.write(files.crashMarker, "record\n")
            val archive = FileLogArchive(files, TestAppDispatchers(testScheduler))

            assertEquals(Outcome.Success(Unit), archive.clear())

            assertEquals(Outcome.Success(""), archive.read())
            assertEquals("record\n", files.read(files.crashMarker))
        }
    }

    @Test
    fun aFileSystemFailureIsAStorageFailure() = runTest {
        withLogDirectory { files ->
            files.blockWithDirectory(files.logs.last())
            val archive = FileLogArchive(files, TestAppDispatchers(testScheduler))

            assertEquals(Outcome.Failure(AppError.Storage), archive.read())
            assertEquals(Outcome.Failure(AppError.Storage), archive.clear())
        }
    }

    private fun LogFiles.write(path: Path, text: String) {
        fileSystem.createDirectories(directory)
        fileSystem.sink(path).buffered().use { it.writeString(text) }
    }
}
