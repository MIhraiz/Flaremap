package com.raddware.flaremap.core.data.trackers

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Every call fails with what [failure] throws. */
internal class FailingTrackerDao(private val failure: () -> Nothing) : TrackerDao {
    override fun observeEnabled(personId: String): Flow<List<String>> = flow { failure() }

    override suspend fun putSwitches(switches: List<TrackerSwitchEntity>) = failure()

    override fun observeEntries(personId: String, fromDay: Long, toDay: Long): Flow<List<TrackerEntryEntity>> =
        flow { failure() }

    override suspend fun insert(entry: TrackerEntryEntity) = failure()

    override suspend fun get(id: String): TrackerEntryEntity? = failure()

    override suspend fun update(entry: TrackerEntryEntity): Int = failure()

    override suspend fun delete(id: String): Int = failure()

    override suspend fun personExists(id: String): Boolean = failure()

    override suspend fun mealOwner(id: String): String? = failure()

    override suspend fun sheetOwner(id: String): String? = failure()
}
