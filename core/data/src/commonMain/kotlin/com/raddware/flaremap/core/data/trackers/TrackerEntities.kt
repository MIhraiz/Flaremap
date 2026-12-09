package com.raddware.flaremap.core.data.trackers

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.raddware.flaremap.core.data.checkin.CheckInEntity
import com.raddware.flaremap.core.data.meals.MealEntity
import com.raddware.flaremap.core.data.people.PersonEntity
import kotlin.time.Instant

/** A row of `tracker_switch`: whether [trackerKey] is on for a person. Absent means off. Goes with the person. */
@Entity(
    tableName = "tracker_switch",
    primaryKeys = ["person_id", "tracker_key"],
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["person_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
internal data class TrackerSwitchEntity(
    @ColumnInfo(name = "person_id") val personId: String,
    @ColumnInfo(name = "tracker_key") val trackerKey: String,
    val enabled: Boolean,
)

/**
 * A row of `tracker_entry`. It goes with its person, with the sheet it was logged with and with the meal it was
 * logged with (a drink with a meal is this one record, 05-b6), when it has them.
 */
@Entity(
    tableName = "tracker_entry",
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
            entity = MealEntity::class,
            parentColumns = ["id"],
            childColumns = ["meal_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("person_id", "local_day"), Index("check_in_id"), Index("meal_id")],
)
internal data class TrackerEntryEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "person_id") val personId: String,
    @ColumnInfo(name = "tracker_key") val trackerKey: String,
    val time: Long,
    @ColumnInfo(name = "zone_id") val zoneId: String,
    @ColumnInfo(name = "local_day") val localDay: Long,
    val amount: Int,
    @ColumnInfo(name = "check_in_id") val checkInId: String?,
    @ColumnInfo(name = "meal_id") val mealId: String?,
)

internal fun TrackerEntryEntity.toEntry() = TrackerEntry(
    id = id,
    personId = personId,
    trackerKey = trackerKey,
    time = Instant.fromEpochMilliseconds(time),
    zoneId = zoneId,
    localDay = localDay,
    amount = amount,
    checkInId = checkInId,
    mealId = mealId,
)
