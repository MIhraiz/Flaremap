package com.raddware.flaremap.core.data.inventory

import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.common.TimeZoneSource
import com.raddware.flaremap.core.data.dataStrings
import com.raddware.flaremap.core.data.flare.guardedStorage
import com.raddware.flaremap.core.data.people.storageFailures
import com.raddware.flaremap.core.data.trackers.TrackerDefinition
import com.raddware.flaremap.core.data.trackers.TrackerDefinitionRepository
import com.raddware.flaremap.core.localization.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.koin.core.annotation.Single
import kotlin.time.Clock

/**
 * [DataInventory] over the whole database. A failure of SQLite itself becomes `AppError.Storage` (ARCH-03); anything
 * else is a programming error and is not caught. The export runs on the [ApplicationScope] (MVI-11), on the
 * default dispatcher.
 */
@Single
internal class RoomDataInventory(
    private val dao: DataInventoryDao,
    private val reader: DataExportReader,
    private val trackers: TrackerDefinitionRepository,
    private val clock: Clock,
    private val zones: TimeZoneSource,
    private val applicationScope: ApplicationScope,
) : DataInventory {
    override fun observeCounts(): Flow<Outcome<DataCounts>> = dao.observeCounts()
        .map { Outcome.Success(it.toCounts()) }
        .storageFailures()

    override suspend fun export(language: AppLanguage, onProgress: (ExportProgress) -> Unit): Outcome<ExportedFile> =
        guardedStorage(applicationScope) {
            when (val definitions = trackers.definitions()) {
                is Outcome.Failure -> definitions
                is Outcome.Success -> Outcome.Success(zip(reader.read(onProgress), definitions.value, language))
            }
        }

    private fun zip(rows: StoredRows, definitions: List<TrackerDefinition>, language: AppLanguage): ExportedFile {
        val zone = TimeZone.of(zones.zoneId())
        val now = clock.now()
        val cells = ExportCells(dataStrings(language), definitions.associateBy { it.key.storedName }, zone)
        val local = now.toLocalDateTime(zone)
        val files = exportFiles(rows, cells, now, local.date.toString())
        return ExportedFile("flaremap-${local.date}.zip", "application/zip") { write ->
            writeZip(files, local, write = write)
        }
    }
}
