package com.raddware.flaremap.core.data.treatments

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.raddware.flaremap.core.data.illnesses.IllnessEntity
import com.raddware.flaremap.core.data.people.PersonEntity
import com.raddware.flaremap.core.data.sleep.WorkDaysCodec
import kotlin.time.Instant

/** A row of `treatment`. It goes with its person. [weekdays] is the codec text of the weekdays. */
@Entity(
    tableName = "treatment",
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["person_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("person_id")],
)
internal data class TreatmentEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "person_id") val personId: String,
    val name: String,
    val kind: String,
    @ColumnInfo(name = "dose_note") val doseNote: String?,
    @ColumnInfo(name = "as_needed") val asNeeded: Boolean,
    val weekdays: String,
    @ColumnInfo(name = "start_day") val startDay: Long,
    @ColumnInfo(name = "stop_day") val stopDay: Long?,
    @ColumnInfo(name = "reminder_on") val reminderOn: Boolean,
)

/** A row of `treatment_time`: one scheduled time of a treatment. It goes with the treatment and the person. */
@Entity(
    tableName = "treatment_time",
    primaryKeys = ["treatment_id", "minute_of_day"],
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["person_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = TreatmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["treatment_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("person_id")],
)
internal data class TreatmentTimeEntity(
    @ColumnInfo(name = "person_id") val personId: String,
    @ColumnInfo(name = "treatment_id") val treatmentId: String,
    @ColumnInfo(name = "minute_of_day") val minuteOfDay: Int,
)

/** A row of `treatment_illness`: a treatment linked to one of the person's illnesses (10-b4). */
@Entity(
    tableName = "treatment_illness",
    primaryKeys = ["treatment_id", "illness_id"],
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["person_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = TreatmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["treatment_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = IllnessEntity::class,
            parentColumns = ["id"],
            childColumns = ["illness_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("person_id"), Index("illness_id")],
)
internal data class TreatmentIllnessEntity(
    @ColumnInfo(name = "person_id") val personId: String,
    @ColumnInfo(name = "treatment_id") val treatmentId: String,
    @ColumnInfo(name = "illness_id") val illnessId: String,
)

/**
 * A row of `dose`: the mark on a scheduled dose, or one use of an as-needed treatment. A scheduled dose is marked once
 * (unique on treatment, day and minute; as-needed rows have no minute and do not collide). It goes with its
 * treatment, so deleting the treatment removes its doses, and with its person.
 */
@Entity(
    tableName = "dose",
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["person_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = TreatmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["treatment_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("treatment_id", "local_day", "scheduled_minute", unique = true),
        Index("person_id", "local_day"),
    ],
)
internal data class DoseEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "person_id") val personId: String,
    @ColumnInfo(name = "treatment_id") val treatmentId: String,
    @ColumnInfo(name = "local_day") val localDay: Long,
    @ColumnInfo(name = "scheduled_minute") val scheduledMinute: Int?,
    val status: String,
    @ColumnInfo(name = "marked_at") val markedAt: Long,
    @ColumnInfo(name = "zone_id") val zoneId: String,
    val reason: String?,
)

/** The treatments of one read with the time and link rows of all of them. */
internal class LoadedTreatments(
    val treatments: List<TreatmentEntity>,
    val times: List<TreatmentTimeEntity>,
    val links: List<TreatmentIllnessEntity>,
)

/** [LoadedTreatments] with the doses of one day range read in the same transaction. */
internal class LoadedWithDoses(val loaded: LoadedTreatments, val doses: List<DoseEntity>)

internal fun LoadedTreatments.toTreatmentsOrNull(): List<Treatment>? {
    val timesBy = times.groupBy { it.treatmentId }
    val linksBy = links.groupBy { it.treatmentId }
    val models = treatments.map { it.toTreatmentOrNull(timesBy[it.id].orEmpty(), linksBy[it.id].orEmpty()) }
    return if (models.any { it == null }) null else models.filterNotNull()
}

internal fun TreatmentEntity.toTreatmentOrNull(
    times: List<TreatmentTimeEntity>,
    links: List<TreatmentIllnessEntity>,
): Treatment? {
    val kindModel = TreatmentKind.entries.firstOrNull { it.storedName == kind }
    val days = WorkDaysCodec.decode(weekdays)
    return if (kindModel == null || days == null) {
        null
    } else {
        Treatment(
            id = id,
            personId = personId,
            name = name,
            kind = kindModel,
            doseNote = doseNote,
            asNeeded = asNeeded,
            times = times.map { it.minuteOfDay }.sorted(),
            weekdays = days,
            startDay = startDay,
            stopDay = stopDay,
            reminderOn = reminderOn,
            illnessIds = links.map { it.illnessId },
        )
    }
}

internal fun DoseEntity.toDoseOrNull(): Dose? {
    val statusModel = DoseStatus.entries.firstOrNull { it.storedName == status }
    return statusModel?.let {
        Dose(
            id = id,
            personId = personId,
            treatmentId = treatmentId,
            localDay = localDay,
            scheduledMinute = scheduledMinute,
            status = it,
            markedAt = Instant.fromEpochMilliseconds(markedAt),
            zoneId = zoneId,
            reason = reason,
        )
    }
}
