package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.IdGenerator
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.checkin.CheckInRules
import com.raddware.flaremap.core.data.treatments.Dose
import com.raddware.flaremap.core.data.treatments.DoseStatus
import com.raddware.flaremap.core.data.treatments.ScheduledDose
import com.raddware.flaremap.core.data.treatments.Treatment
import com.raddware.flaremap.core.data.treatments.TreatmentDetails
import com.raddware.flaremap.core.data.treatments.TreatmentRepository
import com.raddware.flaremap.core.data.treatments.TreatmentRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * A [TreatmentRepository] in memory for feature tests, applying the same [TreatmentRules] as the real one. Pass
 * [people] to make an unknown person `AppError.NotFound`; without it every id is accepted. Illness links are not
 * checked against an illness list. Set [failure] to make every call fail with it; a flow collected while it is set
 * emits it once and completes.
 */
public class FakeTreatmentRepository(
    private val clock: Clock,
    private val ids: IdGenerator = SequentialIdGenerator("treatment-"),
    private val people: FakePersonRepository? = null,
) : TreatmentRepository {
    private val treatmentState = MutableStateFlow<List<Treatment>>(emptyList())
    private val doseState = MutableStateFlow<List<Dose>>(emptyList())

    /** Makes every later call fail with this error, until set back to `null`. */
    public var failure: AppError? = null

    /** The treatments stored now, in the order they were made. */
    public val treatments: List<Treatment> get() = treatmentState.value

    /** The doses stored now, in the order they were made. */
    public val doses: List<Dose> get() = doseState.value

    override fun observe(personId: String): Flow<Outcome<List<Treatment>>> = flow {
        val error = failure
        if (error != null) {
            emit(Outcome.Failure(error))
        } else {
            emitAll(
                treatmentState.map { all ->
                    Outcome.Success(
                        all.filter { it.personId == personId }
                            .sortedWith(compareBy({ it.name.lowercase() }, { it.id })),
                    )
                },
            )
        }
    }

    override fun observeDoses(personId: String, fromDay: Long, toDay: Long): Flow<Outcome<List<Dose>>> = flow {
        val error = failure
        if (error != null) {
            emit(Outcome.Failure(error))
        } else {
            emitAll(
                doseState.map { all ->
                    Outcome.Success(
                        all.filter { it.personId == personId && it.localDay in fromDay..toDay }
                            .sortedWith(compareBy({ it.localDay }, { it.scheduledMinute }, { it.markedAt }, { it.id })),
                    )
                },
            )
        }
    }

    override suspend fun create(personId: String, details: TreatmentDetails): Outcome<Treatment> =
        unlessFailing(failure) {
            val valid = TreatmentRules.validate(details)
            when {
                people != null && people.people.none { it.id == personId } -> Outcome.Failure(AppError.NotFound)

                valid == null -> Outcome.Failure(AppError.Invalid)

                else -> {
                    val treatment = valid.details.toTreatment(ids.next(), personId)
                    treatmentState.update { it + treatment }
                    Outcome.Success(treatment)
                }
            }
        }

    override suspend fun update(treatmentId: String, details: TreatmentDetails): Outcome<Treatment> =
        unlessFailing(failure) {
            val current = treatments.firstOrNull { it.id == treatmentId }
            val valid = TreatmentRules.validate(details)
            when {
                current == null -> Outcome.Failure(AppError.NotFound)

                valid == null -> Outcome.Failure(AppError.Invalid)

                else -> {
                    val treatment = valid.details.toTreatment(current.id, current.personId)
                    treatmentState.update { all -> all.map { if (it.id == treatmentId) treatment else it } }
                    Outcome.Success(treatment)
                }
            }
        }

    override suspend fun delete(treatmentId: String): Outcome<Unit> = unlessFailing(failure) {
        if (treatments.none { it.id == treatmentId }) return@unlessFailing Outcome.Failure(AppError.NotFound)
        treatmentState.update { all -> all.filterNot { it.id == treatmentId } }
        doseState.update { all -> all.filterNot { it.treatmentId == treatmentId } }
        Outcome.Success(Unit)
    }

    override suspend fun doseCount(treatmentId: String): Outcome<Int> = unlessFailing(failure) {
        if (treatments.none { it.id == treatmentId }) {
            Outcome.Failure(AppError.NotFound)
        } else {
            Outcome.Success(doses.count { it.treatmentId == treatmentId })
        }
    }

    override suspend fun mark(
        treatmentId: String,
        day: Long,
        minute: Int,
        status: DoseStatus,
        zoneId: String,
    ): Outcome<Dose> = unlessFailing(failure) {
        val treatment = treatments.firstOrNull { it.id == treatmentId }
        val today = CheckInRules.localDay(clock.now(), zoneId)
        val scheduled = treatment != null && TreatmentRules.hasDose(treatment, day, minute)
        when {
            treatment == null -> Outcome.Failure(AppError.NotFound)

            !scheduled || today == null || !TreatmentRules.dayAllowed(day, today) -> Outcome.Failure(AppError.Invalid)

            else -> {
                val old = doses.firstOrNull {
                    it.treatmentId == treatmentId && it.localDay == day && it.scheduledMinute == minute
                }
                val dose = Dose(
                    old?.id ?: ids.next(), treatment.personId, treatmentId, day, minute, status,
                    clock.now(), zoneId, null,
                )
                doseState.update { all ->
                    if (old == null) all + dose else all.map { if (it.id == old.id) dose else it }
                }
                Outcome.Success(dose)
            }
        }
    }

    override suspend fun logAsNeeded(
        treatmentId: String,
        at: Instant,
        zoneId: String,
        reason: String?,
    ): Outcome<Dose> = unlessFailing(failure) {
        val treatment = treatments.firstOrNull { it.id == treatmentId }
        val day = CheckInRules.localDay(at, zoneId)
        val today = CheckInRules.localDay(clock.now(), zoneId)
        val text = TreatmentRules.cleanReason(reason)
        val fits = treatment != null && treatment.asNeeded && day != null && today != null &&
            TreatmentRules.dayAllowed(day, today) && TreatmentRules.runsOn(treatment, day) &&
            (text?.length ?: 0) <= TreatmentRules.MAX_REASON
        when {
            treatment == null -> Outcome.Failure(AppError.NotFound)

            !fits || day == null -> Outcome.Failure(AppError.Invalid)

            else -> {
                val dose =
                    Dose(ids.next(), treatment.personId, treatmentId, day, null, DoseStatus.Taken, at, zoneId, text)
                doseState.update { it + dose }
                Outcome.Success(dose)
            }
        }
    }

    override suspend fun deleteDose(doseId: String): Outcome<Unit> = unlessFailing(failure) {
        if (doses.none { it.id == doseId }) return@unlessFailing Outcome.Failure(AppError.NotFound)
        doseState.update { all -> all.filterNot { it.id == doseId } }
        Outcome.Success(Unit)
    }

    override suspend fun isMarked(treatmentId: String, day: Long, minute: Int): Outcome<Boolean> =
        unlessFailing(failure) {
            if (treatments.none { it.id == treatmentId }) {
                Outcome.Failure(AppError.NotFound)
            } else {
                Outcome.Success(
                    doses.any { it.treatmentId == treatmentId && it.localDay == day && it.scheduledMinute == minute },
                )
            }
        }

    override suspend fun next(personId: String, zoneId: String): Outcome<List<ScheduledDose>> = unlessFailing(failure) {
        val day = CheckInRules.localDay(clock.now(), zoneId)
        when {
            people != null && people.people.none { it.id == personId } -> Outcome.Failure(AppError.NotFound)

            day == null -> Outcome.Failure(AppError.Invalid)

            else -> Outcome.Success(
                TreatmentRules.next(
                    treatments.filter { it.personId == personId },
                    doses.filter { it.personId == personId && it.localDay == day },
                    clock.now(),
                    zoneId,
                ),
            )
        }
    }
}

private fun TreatmentDetails.toTreatment(id: String, personId: String) = Treatment(
    id, personId, name, kind, doseNote, asNeeded, times, weekdays, startDay, stopDay, reminderOn, illnessIds,
)

private inline fun <T> unlessFailing(error: AppError?, work: () -> Outcome<T>): Outcome<T> =
    error?.let { Outcome.Failure(it) } ?: work()
