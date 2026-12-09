package com.raddware.flaremap.core.data.treatments

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Every call fails with what [failure] throws. */
internal class FailingTreatmentDao(private val failure: () -> Nothing) : TreatmentDao {
    override fun observeTreatmentChanges(personId: String): Flow<Int> = flow { failure() }

    override suspend fun treatmentsOf(personId: String): List<TreatmentEntity> = failure()

    override suspend fun timesOfPerson(personId: String): List<TreatmentTimeEntity> = failure()

    override suspend fun linksOfPerson(personId: String): List<TreatmentIllnessEntity> = failure()

    override suspend fun treatmentById(id: String): TreatmentEntity? = failure()

    override suspend fun timesOf(treatmentId: String): List<TreatmentTimeEntity> = failure()

    override suspend fun linksOf(treatmentId: String): List<TreatmentIllnessEntity> = failure()

    override suspend fun illnessOwner(id: String): String? = failure()

    override suspend fun personExists(id: String): Boolean = failure()

    override suspend fun insertTreatment(treatment: TreatmentEntity) = failure()

    override suspend fun updateTreatment(treatment: TreatmentEntity): Int = failure()

    override suspend fun deleteTreatment(id: String): Int = failure()

    override suspend fun insertTimes(times: List<TreatmentTimeEntity>) = failure()

    override suspend fun insertLinks(links: List<TreatmentIllnessEntity>) = failure()

    override suspend fun deleteTimes(treatmentId: String) = failure()

    override suspend fun deleteLinks(treatmentId: String) = failure()

    override fun observeDoseChanges(personId: String): Flow<Int> = flow { failure() }

    override suspend fun dosesInRange(personId: String, fromDay: Long, toDay: Long): List<DoseEntity> = failure()

    override suspend fun doseById(id: String): DoseEntity? = failure()

    override suspend fun scheduledDose(treatmentId: String, day: Long, minute: Int): DoseEntity? = failure()

    override suspend fun doseCount(treatmentId: String): Int = failure()

    override suspend fun insertDose(dose: DoseEntity) = failure()

    override suspend fun updateDose(dose: DoseEntity): Int = failure()

    override suspend fun deleteDose(id: String): Int = failure()
}
