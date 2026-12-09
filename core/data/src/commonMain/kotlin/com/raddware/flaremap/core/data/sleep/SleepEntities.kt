package com.raddware.flaremap.core.data.sleep

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.raddware.flaremap.core.data.illnesses.IllnessEntity
import com.raddware.flaremap.core.data.people.PersonEntity
import kotlin.time.Instant

/**
 * A row of `night`. It goes with its person. A person has one night per [wakeDay] (a unique index). [dayKind] is the
 * stored key of [DayKind], written when the night is recorded and never changed. The illness it was woken by is cleared
 * if that illness is deleted.
 */
@Entity(
    tableName = "night",
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["person_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = IllnessEntity::class,
            parentColumns = ["id"],
            childColumns = ["woke_for_illness_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("person_id", "wake_day", unique = true), Index("person_id", "bed"), Index("woke_for_illness_id")],
)
internal data class NightEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "person_id") val personId: String,
    val bed: Long,
    val wake: Long,
    @ColumnInfo(name = "zone_id") val zoneId: String,
    @ColumnInfo(name = "wake_day") val wakeDay: Long,
    val quality: Int?,
    val wakings: Int?,
    @ColumnInfo(name = "woke_for_illness_id") val wokeForIllnessId: String?,
    @ColumnInfo(name = "day_kind") val dayKind: String?,
)

/** A row of `night_tag`: one tag of a night. It goes with the night and the person. */
@Entity(
    tableName = "night_tag",
    primaryKeys = ["night_id", "tag"],
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["person_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = NightEntity::class,
            parentColumns = ["id"],
            childColumns = ["night_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("person_id")],
)
internal data class NightTagEntity(
    @ColumnInfo(name = "person_id") val personId: String,
    @ColumnInfo(name = "night_id") val nightId: String,
    val tag: String,
)

/** A row of `nap`. It goes with its person. [localDay] is the day it was taken, worked out when it was saved. */
@Entity(
    tableName = "nap",
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["person_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("person_id", "local_day"), Index("person_id", "start_time")],
)
internal data class NapEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "person_id") val personId: String,
    @ColumnInfo(name = "start_time") val startTime: Long,
    val minutes: Int,
    @ColumnInfo(name = "zone_id") val zoneId: String,
    @ColumnInfo(name = "local_day") val localDay: Long,
)

/** What a save ran into, as the rows that are in the way. */
internal sealed interface SleepConflict {
    class OverlapsNight(val row: NightEntity) : SleepConflict

    class OverlapsNap(val row: NapEntity) : SleepConflict

    class WakeDayTaken(val row: NightEntity) : SleepConflict
}

/** Nights with the tag rows of all of them, as one read returned them. */
internal class LoadedNights(val nights: List<NightEntity>, val tags: List<NightTagEntity>)

internal fun NightEntity.toNightOrNull(tags: List<NightTagEntity>): Night? {
    val kind = dayKind?.let { stored -> DayKind.entries.firstOrNull { it.storedName == stored } }
    val models = tags.map { row -> SleepTag.entries.firstOrNull { it.storedName == row.tag } }
    return if ((dayKind != null && kind == null) || models.any { it == null }) {
        null
    } else {
        Night(
            id = id,
            personId = personId,
            bed = Instant.fromEpochMilliseconds(bed),
            wake = Instant.fromEpochMilliseconds(wake),
            zoneId = zoneId,
            wakeDay = wakeDay,
            quality = quality,
            wakings = wakings,
            wokeForIllnessId = wokeForIllnessId,
            dayKind = kind,
            tags = models.filterNotNull(),
        )
    }
}

internal fun LoadedNights.toNightsOrNull(): List<Night>? {
    val tagsByNight = tags.groupBy { it.nightId }
    val models = nights.map { it.toNightOrNull(tagsByNight[it.id].orEmpty()) }
    return if (models.any { it == null }) null else models.filterNotNull()
}

internal fun NapEntity.toNap() = Nap(
    id = id,
    personId = personId,
    start = Instant.fromEpochMilliseconds(startTime),
    minutes = minutes,
    zoneId = zoneId,
    localDay = localDay,
)

internal fun SleepConflict.toSave(): SleepSave<Nothing>? = when (this) {
    is SleepConflict.OverlapsNight -> row.toNightOrNull(emptyList())?.let { SleepSave.Overlaps(it) }
    is SleepConflict.OverlapsNap -> SleepSave.Overlaps(row.toNap())
    is SleepConflict.WakeDayTaken -> row.toNightOrNull(emptyList())?.let { SleepSave.WakeDayTaken(it) }
}
