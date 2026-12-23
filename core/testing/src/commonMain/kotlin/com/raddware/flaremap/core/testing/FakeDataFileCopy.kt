package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.data.inventory.ExportedFile
import com.raddware.flaremap.core.data.opening.CopyResult
import com.raddware.flaremap.core.data.opening.DataFileCopy

/**
 * [DataFileCopy] for tests: hands the save an empty file called [fileName] and answers what it did, or [refusal]
 * without asking. Not thread-safe.
 */
public class FakeDataFileCopy(public val fileName: String = "flaremap-data-2026-01-02.zip") : DataFileCopy {
    /** What the next copy answers in place of asking, or `null`. */
    public var refusal: CopyResult<Nothing>? = null

    /** Whether the data's files fail while they are written. */
    public var sourceFailed: Boolean = false

    /** How many copies were begun. */
    public var copies: Int = 0
        private set

    override suspend fun <T> copy(save: suspend (ExportedFile) -> T): CopyResult<T> {
        copies++
        return refusal ?: CopyResult.Asked(save(ExportedFile(fileName) {}), sourceFailed)
    }
}
