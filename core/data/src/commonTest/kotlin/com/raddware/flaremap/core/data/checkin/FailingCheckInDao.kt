package com.raddware.flaremap.core.data.checkin

import com.raddware.flaremap.core.data.illnesses.IllnessEntity
import com.raddware.flaremap.core.data.illnesses.MetricEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Every call fails with what [failure] throws; the transaction functions are the DAO's own, run on these. */
internal class FailingCheckInDao(private val failure: () -> Nothing) : CheckInDao {
    override fun observeRange(personId: String, fromDay: Long, toDay: Long): Flow<List<CheckInEntity>> =
        flow { failure() }

    override fun observe(id: String): Flow<CheckInEntity?> = flow { failure() }

    override suspend fun get(id: String): CheckInEntity? = failure()

    override suspend fun latestFor(personId: String, illnessId: String, atMost: Long): CheckInEntity? = failure()

    override suspend fun observeRangeOnce(personId: String, fromDay: Long, toDay: Long): List<CheckInEntity> = failure()

    override suspend fun entriesOn(personId: String, illnessId: String, day: Long): List<IllnessEntryEntity> = failure()

    override suspend fun entriesInRange(personId: String, fromDay: Long, toDay: Long): List<IllnessEntryEntity> =
        failure()

    override suspend fun valuesInRange(personId: String, fromDay: Long, toDay: Long): List<MetricValueEntity> =
        failure()

    override suspend fun regionsInRange(personId: String, fromDay: Long, toDay: Long): List<RegionValueEntity> =
        failure()

    override suspend fun entriesOfSheet(checkInId: String): List<IllnessEntryEntity> = failure()

    override suspend fun valuesOfSheet(checkInId: String): List<MetricValueEntity> = failure()

    override suspend fun regionsOfSheet(checkInId: String): List<RegionValueEntity> = failure()

    override suspend fun illnessesOf(personId: String): List<IllnessEntity> = failure()

    override suspend fun metricsOf(personId: String): List<MetricEntity> = failure()

    override suspend fun personExists(id: String): Boolean = failure()

    override suspend fun insert(checkIn: CheckInEntity) = failure()

    override suspend fun insertEntries(entries: List<IllnessEntryEntity>) = failure()

    override suspend fun insertValues(values: List<MetricValueEntity>) = failure()

    override suspend fun insertRegions(regions: List<RegionValueEntity>) = failure()

    override suspend fun update(checkIn: CheckInEntity): Int = failure()

    override suspend fun deleteSheet(id: String): Int = failure()

    override suspend fun deleteEntries(checkInId: String) = failure()
}
