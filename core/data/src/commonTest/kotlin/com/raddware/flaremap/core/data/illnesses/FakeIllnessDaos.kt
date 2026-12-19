package com.raddware.flaremap.core.data.illnesses

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Every call fails with what [failure] throws; the transaction functions are the DAO's own, run on these. */
internal class FailingIllnessDao(private val failure: () -> Nothing) : IllnessDao {
    override fun observeActive(personId: String): Flow<List<IllnessEntity>> = flow { failure() }

    override fun observeArchived(personId: String): Flow<List<IllnessEntity>> = flow { failure() }

    override fun observe(id: String): Flow<IllnessEntity?> = flow { failure() }

    override suspend fun personExists(id: String): Boolean = failure()

    override suspend fun nextPosition(personId: String): Int = failure()

    override suspend fun insert(illness: IllnessEntity) = failure()

    override suspend fun insertMetrics(metrics: List<MetricEntity>) = failure()

    override suspend fun updateDetails(id: String, name: String, accent: String, shape: String): Int = failure()

    override suspend fun archive(id: String, at: Long): Int = failure()

    override suspend fun restore(id: String): Int = failure()

    override suspend fun activeIds(personId: String): List<String> = failure()

    override suspend fun setPosition(id: String, position: Int) = failure()
}

/** Every call fails with what [failure] throws; the transaction functions are the DAO's own, run on these. */
internal class FailingMetricDao(private val failure: () -> Nothing) : MetricDao {
    override fun observeActive(illnessId: String): Flow<List<MetricEntity>> = flow { failure() }

    override fun observeAll(illnessId: String): Flow<List<MetricEntity>> = flow { failure() }

    override suspend fun get(id: String): MetricEntity? = failure()

    override suspend fun illnessOwner(id: String): String? = failure()

    override suspend fun nextPosition(illnessId: String): Int = failure()

    override suspend fun activeIds(illnessId: String): List<String> = failure()

    override suspend fun otherActiveNames(illnessId: String, exceptId: String): List<String> = failure()

    override suspend fun insert(metric: MetricEntity) = failure()

    override suspend fun update(metric: MetricEntity): Int = failure()

    override suspend fun retire(id: String, at: Long): Int = failure()

    override suspend fun illnessArchived(id: String): Boolean = failure()

    override suspend fun updateIllnessDetails(id: String, name: String, accent: String, shape: String): Int = failure()
}
