package com.raddware.flaremap.core.data.illnesses

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.raddware.flaremap.core.data.people.PersonEntity
import kotlin.time.Instant

/**
 * A row of `metric`. It belongs to its illness and, through [personId], to that illness's person (DATA-04): both
 * foreign keys cascade on delete. [personId] is always the illness's person; the data layer sets it. [replacesMetricId]
 * names the retired metric it took over from; it is not a foreign key, so it never blocks or cascades. [retiredAt] is
 * `null` while the metric is active.
 */
@Entity(
    tableName = "metric",
    foreignKeys = [
        ForeignKey(
            entity = IllnessEntity::class,
            parentColumns = ["id"],
            childColumns = ["illness_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["person_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("illness_id"), Index("person_id")],
)
internal data class MetricEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "person_id") val personId: String,
    @ColumnInfo(name = "illness_id") val illnessId: String,
    val type: String,
    val name: String,
    val required: Boolean,
    val direction: String,
    val unit: String?,
    val position: Int,
    @ColumnInfo(name = "retired_at") val retiredAt: Long?,
    @ColumnInfo(name = "replaces_metric_id") val replacesMetricId: String?,
)

/** The model of this row, or `null` when a stored key names no known entry (written by a newer or broken build). */
internal fun MetricEntity.toMetricOrNull(): Metric? {
    val type = MetricType.entries.firstOrNull { it.storedName == type }
    val direction = MetricDirection.entries.firstOrNull { it.storedName == direction }
    if (type == null || direction == null) return null
    return Metric(
        id = id,
        illnessId = illnessId,
        type = type,
        name = name,
        required = required,
        direction = direction,
        unit = unit,
        position = position,
        retiredAt = retiredAt?.let { Instant.fromEpochMilliseconds(it) },
        replacesMetricId = replacesMetricId,
    )
}

/** A new row for [details] (already through [IllnessRules.validMetric]). */
internal fun MetricDetails.toEntity(
    id: String,
    personId: String,
    illnessId: String,
    position: Int,
    replacesMetricId: String? = null,
) = MetricEntity(
    id = id,
    personId = personId,
    illnessId = illnessId,
    type = type.storedName,
    name = name,
    required = required,
    direction = direction.storedName,
    unit = unit,
    position = position,
    retiredAt = null,
    replacesMetricId = replacesMetricId,
)
