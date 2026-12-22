package com.raddware.flaremap.core.data.opening

import com.raddware.flaremap.core.common.TimeZoneSource
import com.raddware.flaremap.core.data.inventory.MAX_ZIP_SIZE
import com.raddware.flaremap.core.data.inventory.MeasuredContent
import com.raddware.flaremap.core.data.inventory.ZipEntry
import com.raddware.flaremap.core.data.inventory.fitsInZip
import com.raddware.flaremap.core.data.inventory.measure
import com.raddware.flaremap.core.data.inventory.writeZip
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.io.IOException
import org.koin.core.annotation.Single
import kotlin.time.Clock

/** The database's files as one ZIP, dated [modified], each read again when it is written. */
internal class DataZip private constructor(
    private val contents: Map<String, MeasuredContent>,
    private val modified: LocalDateTime,
) {
    val name: String get() = "flaremap-data-${modified.date}.zip"

    /** Whether the last [writeTo] stopped at one of the files and not at the place they were written to. */
    var sourceFailed: Boolean = false
        private set

    /** Hands the ZIP, in pieces, to [write]. Fails with an [IOException], whichever side failed. */
    fun writeTo(write: (ByteArray) -> Unit) {
        sourceFailed = false
        var placeFailed = false
        try {
            writeZip(contents.map { (name, content) -> ZipEntry(name, content) }, modified) { bytes ->
                try {
                    write(bytes)
                } catch (failure: IOException) {
                    placeFailed = true
                    throw failure
                }
            }
        } catch (failure: IOException) {
            sourceFailed = !placeFailed
            throw failure
        }
    }

    companion object {
        /**
         * Reads [files] once for their sizes and checksums: the database and, when there is anything in it, its `-wal`,
         * which holds the newest writes. `null` when one cannot be read or they do not fit in a ZIP below [limit].
         */
        fun of(files: DataFiles, modified: LocalDateTime, limit: Long = MAX_ZIP_SIZE): DataZip? = try {
            val there = listOf(DataFile.Database) + listOf(DataFile.Wal).filter(files::exists)
            val measured = there.associateWith { file -> measure { piece -> files.read(file, piece) } }
            val contents = measured.filter { (file, content) -> file == DataFile.Database || content.size > 0 }
                .mapKeys { (file, _) -> file.fileName }
            val fits = fitsInZip(contents.mapValues { (_, content) -> content.size }, limit)
            if (fits) DataZip(contents, modified) else null
        } catch (_: IOException) {
            null
        }
    }
}

/** Makes the [DataZip] of the files as they are now. Called under [DataAccess]'s lock, off the main thread. */
@Single
internal class DataZips(
    private val files: DataFiles,
    private val pending: PendingReset,
    private val clock: Clock,
    private val zones: TimeZoneSource,
) {
    /** `null` when they cannot be copied, and when a delete has begun: the rest is not the data any more (S1076). */
    fun current(): DataZip? {
        if (pending.isPending) return null
        return DataZip.of(files, clock.now().toLocalDateTime(TimeZone.of(zones.zoneId())))
    }
}
