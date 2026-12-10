package com.raddware.flaremap.core.data.flare

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.raddware.flaremap.core.data.illnesses.IllnessEntity
import com.raddware.flaremap.core.data.people.PersonEntity
import kotlin.time.Instant

/** A row of `flare_setting`: the threshold and calm days one illness overrides. It goes with its illness and person. */
@Entity(
    tableName = "flare_setting",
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
            childColumns = ["illness_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("person_id")],
)
internal data class FlareSettingEntity(
    @PrimaryKey @ColumnInfo(name = "illness_id") val illnessId: String,
    @ColumnInfo(name = "person_id") val personId: String,
    val threshold: Double?,
    @ColumnInfo(name = "calm_days") val calmDays: Int?,
)

/** A row of `flare_mode`: present while the illness is in flare mode. */
@Entity(
    tableName = "flare_mode",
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
            childColumns = ["illness_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("person_id")],
)
internal data class FlareModeEntity(
    @PrimaryKey @ColumnInfo(name = "illness_id") val illnessId: String,
    @ColumnInfo(name = "person_id") val personId: String,
    @ColumnInfo(name = "entered_at") val enteredAt: Long,
    val source: String,
)

/** A row of `episode`. [source] and the two edited flags say whether detection may replace it. */
@Entity(
    tableName = "episode",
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
            childColumns = ["illness_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("person_id"), Index("illness_id", "start_day")],
)
internal data class EpisodeEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "person_id") val personId: String,
    @ColumnInfo(name = "illness_id") val illnessId: String,
    @ColumnInfo(name = "start_day") val startDay: Long,
    @ColumnInfo(name = "end_day") val endDay: Long?,
    val peak: Double?,
    val source: String,
    @ColumnInfo(name = "start_edited") val startEdited: Boolean,
    @ColumnInfo(name = "end_edited") val endEdited: Boolean,
)

/** A row of `episode_exclusion`: days marked "Not a flare". */
@Entity(
    tableName = "episode_exclusion",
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
            childColumns = ["illness_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("person_id"), Index("illness_id", "from_day")],
)
internal data class ExclusionEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "person_id") val personId: String,
    @ColumnInfo(name = "illness_id") val illnessId: String,
    @ColumnInfo(name = "from_day") val fromDay: Long,
    @ColumnInfo(name = "to_day") val toDay: Long,
)

/** A row of `insight_seen`: a finding already shown to the person, and the day it was first shown. */
@Entity(
    tableName = "insight_seen",
    primaryKeys = ["person_id", "rule_key", "finding_key"],
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["person_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("person_id", "day")],
)
internal data class InsightSeenEntity(
    @ColumnInfo(name = "person_id") val personId: String,
    @ColumnInfo(name = "rule_key") val ruleKey: String,
    @ColumnInfo(name = "finding_key") val findingKey: String,
    val day: Long,
)

/** One reading of an illness's severity metric: the check-in's time and day, and the value with its band flag. */
internal data class SeverityRow(val time: Long, val day: Long, val number: Double, val band: Boolean)

/** What one detection run reads for one illness, in one transaction. */
internal class LoadedDetection(
    val setting: FlareSettingEntity?,
    val readings: List<SeverityRow>,
    val exclusions: List<ExclusionEntity>,
    val episodes: List<EpisodeEntity>,
)

/** What a detection run writes: the detected episodes that replace the old ones, and the pinned ones re-peaked. */
internal class DetectionWrite(val detected: List<EpisodeEntity>, val pinned: List<EpisodeEntity>)

internal fun FlareModeEntity.toModeOrNull(): FlareMode? = ModeSource.entries.firstOrNull { it.storedName == source }
    ?.let { FlareMode(personId, illnessId, Instant.fromEpochMilliseconds(enteredAt), it) }

internal fun EpisodeEntity.toEpisodeOrNull(): Episode? = EpisodeSource.entries.firstOrNull { it.storedName == source }
    ?.let { Episode(id, personId, illnessId, startDay, endDay, peak, it, startEdited, endEdited) }

internal fun ExclusionEntity.toExclusion() = Exclusion(id, personId, illnessId, fromDay, toDay)

internal fun EpisodeEntity.isPinned(): Boolean = source == EpisodeSource.Manual.storedName || startEdited || endEdited
