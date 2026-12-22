package com.raddware.flaremap.core.data.opening

import kotlinx.io.IOException
import org.koin.core.annotation.Single

/**
 * A delete of the data that survives being stopped halfway (ADR 0015, decision 4): an empty marker file is written
 * first and removed last, and while it is there the data is only ever deleted further, never opened or copied. Called
 * under [DataAccess]'s lock, off the main thread.
 */
@Single
internal class PendingReset(private val files: DataFiles) {
    /** A delete began and has not ended. */
    val isPending: Boolean get() = files.exists(DataFile.ResetPending)

    /** Writes the marker. `false`: it is not there, so nothing may be deleted. */
    fun begin(): Boolean {
        if (isPending) return true
        return try {
            files.create(DataFile.ResetPending)
            true
        } catch (_: IOException) {
            // It may be there all the same, and would then delete the data at the next start, unasked.
            !isGone(DataFile.ResetPending)
        }
    }

    /** Deletes the files, then the marker. `false`: something is still there, the marker included. */
    fun finish(): Boolean {
        // Room's lock file holds nothing, so one that stays does not count.
        isGone(DataFile.Lock)
        val left = DATA.filterNot(::isGone)
        return left.isEmpty() && isGone(DataFile.ResetPending)
    }

    private fun isGone(file: DataFile): Boolean = try {
        files.delete(file)
        true
    } catch (_: IOException) {
        false
    }

    private companion object {
        /** The database last, so its `-wal` never stands beside another database. */
        val DATA = listOf(DataFile.Wal, DataFile.SharedMemory, DataFile.Journal, DataFile.Database)
    }
}
