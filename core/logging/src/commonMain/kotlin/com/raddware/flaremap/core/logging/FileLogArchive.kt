package com.raddware.flaremap.core.logging

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import kotlinx.coroutines.withContext
import kotlinx.io.IOException
import kotlinx.io.buffered
import kotlinx.io.readString
import org.koin.core.annotation.Single

/**
 * [LogArchive] over Kermit's files. Clearing truncates each file instead of deleting it: Kermit keeps the current file
 * open in append mode and never closes it, so on Windows it cannot be deleted while the writer lives, and after a
 * truncation the writer's next line starts the file again.
 */
@Single
internal class FileLogArchive(private val files: LogFiles, private val dispatchers: AppDispatchers) : LogArchive {
    override suspend fun read(): Outcome<String> = withContext(dispatchers.io) {
        try {
            val text = files.logs
                .filter { files.fileSystem.exists(it) }
                .joinToString(separator = "") { path ->
                    files.fileSystem.source(path).buffered().use { it.readString() }
                }
            Outcome.Success(text)
        } catch (_: IOException) {
            Outcome.Failure(AppError.Storage)
        }
    }

    override suspend fun clear(): Outcome<Unit> = withContext(dispatchers.io) {
        try {
            files.logs
                .filter { files.fileSystem.exists(it) }
                .forEach { path -> files.fileSystem.sink(path, append = false).close() }
            Outcome.Success(Unit)
        } catch (_: IOException) {
            Outcome.Failure(AppError.Storage)
        }
    }
}
