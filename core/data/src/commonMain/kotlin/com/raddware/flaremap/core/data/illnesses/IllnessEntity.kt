package com.raddware.flaremap.core.data.illnesses

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.raddware.flaremap.core.data.people.PersonEntity
import com.raddware.flaremap.core.data.storedName
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import kotlin.time.Instant

/**
 * A row of `illness`. It belongs to a person and goes with them: the foreign key cascades on delete (DATA-04).
 * Enumerations are stored by their stable text keys; the times are in epoch milliseconds, [archivedAt] `null` while
 * the illness is active.
 */
@Entity(
    tableName = "illness",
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
internal data class IllnessEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "person_id") val personId: String,
    val name: String,
    val accent: String,
    val shape: String,
    @ColumnInfo(name = "template_key") val templateKey: String?,
    val position: Int,
    @ColumnInfo(name = "archived_at") val archivedAt: Long?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

/** The model of this row, or `null` when a stored key names no known entry (written by a newer or broken build). */
internal fun IllnessEntity.toIllnessOrNull(): Illness? {
    val accent = Accent.entries.firstOrNull { it.storedName == accent }
    val shape = IdentityShape.entries.firstOrNull { it.storedName == shape }
    if (accent == null || shape == null) return null
    return Illness(
        id = id,
        personId = personId,
        name = name,
        accent = accent,
        shape = shape,
        templateKey = templateKey,
        position = position,
        archivedAt = archivedAt?.let { Instant.fromEpochMilliseconds(it) },
        created = Instant.fromEpochMilliseconds(createdAt),
    )
}
