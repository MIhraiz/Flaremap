package com.raddware.flaremap.core.data.checkin

import com.raddware.flaremap.core.common.Outcome

/**
 * Told after a sheet is saved, edited or deleted which illnesses had entries in it, so that what is computed from the
 * entries (flare episodes) is brought up to date. [zoneId] is the zone of the sheet, which gives today's day. A
 * failure makes the write report it: the sheet is saved, and the next write runs the update again.
 */
internal fun interface EntryWriteListener {
    suspend fun entriesChanged(personId: String, illnessIds: Set<String>, zoneId: String): Outcome<Unit>
}
