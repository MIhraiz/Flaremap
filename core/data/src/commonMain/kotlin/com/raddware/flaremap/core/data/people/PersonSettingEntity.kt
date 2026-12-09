package com.raddware.flaremap.core.data.people

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey

/**
 * A row of `person_setting`: one text value of one person, by [key] (quiet hours, usual sleep times, work days and
 * other per-person scalars). It goes with its person (DATA-04). A key is added with the feature that needs it.
 */
@Entity(
    tableName = "person_setting",
    primaryKeys = ["person_id", "key"],
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["person_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
internal data class PersonSettingEntity(
    @ColumnInfo(name = "person_id") val personId: String,
    val key: String,
    val value: String,
)
