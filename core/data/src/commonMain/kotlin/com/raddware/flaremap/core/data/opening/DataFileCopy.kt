package com.raddware.flaremap.core.data.opening

import com.raddware.flaremap.core.data.inventory.ExportedFile

/** "Save a copy" on the start error: the data as its files are, without opening it (ADR 0015, decision 5). */
public interface DataFileCopy {
    /**
     * Hands [save] one ZIP of the database's files and answers what it did. The files are read once before [save] is
     * called, so one that cannot be read opens no dialog, and again while [save] writes them.
     *
     * Until [save] returns, the data is neither opened nor deleted, so the [ExportedFile] is written only inside it. It
     * runs to its end also when the caller leaves (MVI-11), off the main thread or not as [save] itself chooses. What
     * [save] throws reaches the caller.
     */
    public suspend fun <T> copy(save: suspend (ExportedFile) -> T): CopyResult<T>
}

public sealed interface CopyResult<out T> {
    /**
     * [answer] is what the caller's save returned. [sourceFailed]: the last writing stopped because the data's files
     * could not be read again or had changed, not because of the place it was written to.
     */
    public data class Asked<T>(val answer: T, val sourceFailed: Boolean) : CopyResult<T>

    /**
     * The database's files are missing, cannot be read or are too large for a ZIP, or a delete of them has begun.
     * Nothing was asked.
     */
    public data object Unreadable : CopyResult<Nothing>

    /** The data opened before the copy began. Nothing was read. */
    public data object DataOpened : CopyResult<Nothing>
}
