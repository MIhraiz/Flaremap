package com.raddware.flaremap.core.data.checkin

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.raddware.flaremap.core.data.illnesses.IllnessEntity
import com.raddware.flaremap.core.data.illnesses.MetricEntity
import com.raddware.flaremap.core.data.people.PersonEntity
import kotlin.time.Instant

/**
 * A row of `check_in`, one saved sheet. [time] is the instant (epoch milliseconds), [zoneId] the zone it was logged
 * in and [localDay] the local day (days since 1970-01-01) worked out from both when it was saved, so queries by day
 * never move when the zone changes (P1 plan, decision 7). Every table of the sheet carries `person_id` (DATA-04) and
 * cascades from the person and from its parent, so deleting either deletes the rows below.
 */
@Entity(
    tableName = "check_in",
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["person_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("person_id", "local_day"), Index("person_id", "time")],
)
internal data class CheckInEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "person_id") val personId: String,
    val time: Long,
    @ColumnInfo(name = "zone_id") val zoneId: String,
    @ColumnInfo(name = "local_day") val localDay: Long,
    val note: String?,
    val travel: Boolean,
    val stress: Boolean,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

/**
 * A row of `illness_entry`: one illness's part of a sheet. [source] is the stored key of [EntrySource]. [localDay] is
 * the sheet's day, repeated so the database allows one entry per illness per day.
 */
@Entity(
    tableName = "illness_entry",
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["person_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = CheckInEntity::class,
            parentColumns = ["id"],
            childColumns = ["check_in_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = IllnessEntity::class,
            parentColumns = ["id"],
            childColumns = ["illness_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("person_id"),
        Index("check_in_id"),
        Index("illness_id", "person_id"),
        Index("illness_id", "local_day", unique = true),
    ],
)
internal data class IllnessEntryEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "person_id") val personId: String,
    @ColumnInfo(name = "check_in_id") val checkInId: String,
    @ColumnInfo(name = "illness_id") val illnessId: String,
    @ColumnInfo(name = "local_day") val localDay: Long,
    val source: String,
)

/**
 * A row of `metric_value`: what one metric recorded in one entry. A number reading has [number] (and [band] for a
 * band entry, 11-b1), a note has [text], a body-area reading has neither and its rows in `region_value`.
 */
@Entity(
    tableName = "metric_value",
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["person_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = IllnessEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["illness_entry_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = MetricEntity::class,
            parentColumns = ["id"],
            childColumns = ["metric_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("person_id"), Index("illness_entry_id"), Index("metric_id", "person_id")],
)
internal data class MetricValueEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "person_id") val personId: String,
    @ColumnInfo(name = "illness_entry_id") val illnessEntryId: String,
    @ColumnInfo(name = "metric_id") val metricId: String,
    val number: Double?,
    val text: String?,
    val band: Boolean,
)

/** A row of `region_value`: one region of a body-area reading, [region] being the stored key of [BodyRegion]. */
@Entity(
    tableName = "region_value",
    primaryKeys = ["metric_value_id", "region"],
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["person_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = MetricValueEntity::class,
            parentColumns = ["id"],
            childColumns = ["metric_value_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("person_id")],
)
internal data class RegionValueEntity(
    @ColumnInfo(name = "person_id") val personId: String,
    @ColumnInfo(name = "metric_value_id") val metricValueId: String,
    val region: String,
    val severity: Int,
)

/** The rows of one sheet below `check_in`, as they are written and read together. */
internal data class SheetRows(
    val entries: List<IllnessEntryEntity>,
    val values: List<MetricValueEntity>,
    val regions: List<RegionValueEntity>,
) {
    // Grouped once, so reading a long history is linear and not a scan of every row for every sheet.
    val entriesBySheet: Map<String, List<IllnessEntryEntity>> by lazy { entries.groupBy { it.checkInId } }
    val valuesByEntry: Map<String, List<MetricValueEntity>> by lazy { values.groupBy { it.illnessEntryId } }
    val regionsByValue: Map<String, List<RegionValueEntity>> by lazy { regions.groupBy { it.metricValueId } }
}

/** Sheets with the rows below all of them, as one read returned them. */
internal data class LoadedSheets(val sheets: List<CheckInEntity>, val rows: SheetRows)

/** The model of the sheet and its rows, or `null` when a stored key names no known entry (a newer or broken build). */
internal fun CheckInEntity.toCheckInOrNull(rows: SheetRows): CheckIn? {
    val entries = rows.entriesBySheet[id].orEmpty().map { entry -> entry.toEntryOrNull(rows) }
    if (entries.any { it == null }) return null
    return CheckIn(
        id = id,
        personId = personId,
        time = Instant.fromEpochMilliseconds(time),
        zoneId = zoneId,
        localDay = localDay,
        note = note,
        travel = travel,
        stress = stress,
        created = Instant.fromEpochMilliseconds(createdAt),
        updated = Instant.fromEpochMilliseconds(updatedAt),
        entries = entries.filterNotNull(),
    )
}

internal fun IllnessEntryEntity.toEntryOrNull(rows: SheetRows): IllnessEntry? {
    val entrySource = EntrySource.entries.firstOrNull { it.storedName == source }
    val readings = rows.valuesByEntry[id].orEmpty().map { it.toReadingOrNull(rows) }
    if (entrySource == null || readings.any { it == null }) return null
    return IllnessEntry(id, illnessId, entrySource, readings.filterNotNull())
}

private fun MetricValueEntity.toReadingOrNull(rows: SheetRows): MetricReading? {
    val value = when {
        text != null -> ReadingValue.Text(text)

        number != null -> ReadingValue.Number(number, band)

        else -> {
            val parsed = rows.regionsByValue[id].orEmpty().map { row ->
                BodyRegion.entries.firstOrNull { it.storedName == row.region }?.let { RegionSeverity(it, row.severity) }
            }
            if (parsed.any { it == null }) null else ReadingValue.BodyAreas(parsed.filterNotNull())
        }
    }
    return value?.let { MetricReading(metricId, it) }
}

/** The rows for [details] under the sheet [checkInId] of [personId], with new ids from [nextId]. */
internal fun rowsOf(
    personId: String,
    checkInId: String,
    localDay: Long,
    entries: List<EntryDetails>,
    nextId: () -> String,
): SheetRows {
    val entryRows = mutableListOf<IllnessEntryEntity>()
    val valueRows = mutableListOf<MetricValueEntity>()
    val regionRows = mutableListOf<RegionValueEntity>()
    entries.forEach { entry ->
        val entryRow =
            IllnessEntryEntity(nextId(), personId, checkInId, entry.illnessId, localDay, entry.source.storedName)
        entryRows += entryRow
        entry.readings.forEach { reading ->
            val valueRow = reading.toRow(nextId(), personId, entryRow.id)
            valueRows += valueRow
            val areas = reading.value as? ReadingValue.BodyAreas
            areas?.regions?.mapTo(regionRows) {
                RegionValueEntity(personId, valueRow.id, it.region.storedName, it.severity)
            }
        }
    }
    return SheetRows(entryRows, valueRows, regionRows)
}

private fun MetricReading.toRow(id: String, personId: String, entryId: String): MetricValueEntity {
    val number = value as? ReadingValue.Number
    val text = value as? ReadingValue.Text
    return MetricValueEntity(id, personId, entryId, metricId, number?.value, text?.text, number?.band ?: false)
}
