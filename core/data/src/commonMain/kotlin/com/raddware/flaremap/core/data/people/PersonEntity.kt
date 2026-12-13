package com.raddware.flaremap.core.data.people

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.raddware.flaremap.core.data.storedName
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import kotlin.time.Instant

/**
 * A row of `person`, the root of every person's data: the other tables point at it with a foreign key that cascades
 * on delete, so it carries no person id itself (DATA-04 allowlist). Enumerations are stored by their stable text
 * keys; [created] is in epoch milliseconds.
 */
@Entity(tableName = "person")
internal data class PersonEntity(
    @PrimaryKey val id: String,
    val name: String,
    val accent: String,
    val shape: String,
    val relation: String,
    val hidden: Boolean,
    val position: Int,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

/** The model of this row, or `null` when a stored key names no known entry (written by a newer or broken build). */
internal fun PersonEntity.toPersonOrNull(): Person? {
    val accent = Accent.entries.firstOrNull { it.storedName == accent }
    val shape = IdentityShape.entries.firstOrNull { it.storedName == shape }
    val relation = Relation.entries.firstOrNull { it.storedName == relation }
    if (accent == null || shape == null || relation == null) return null
    return Person(id, name, accent, shape, relation, hidden, position, Instant.fromEpochMilliseconds(createdAt))
}
