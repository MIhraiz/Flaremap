package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.IdGenerator
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.sleep.Nap
import com.raddware.flaremap.core.data.sleep.NapDetails
import com.raddware.flaremap.core.data.sleep.Night
import com.raddware.flaremap.core.data.sleep.NightDetails
import com.raddware.flaremap.core.data.sleep.SleepEntry
import com.raddware.flaremap.core.data.sleep.SleepPrefill
import com.raddware.flaremap.core.data.sleep.SleepRepository
import com.raddware.flaremap.core.data.sleep.SleepRules
import com.raddware.flaremap.core.data.sleep.SleepSave
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlin.time.Clock

/**
 * A [SleepRepository] in memory for feature tests, applying the same [SleepRules] as the real one, including the
 * overlap refusals, the one night per wake day and the label from the work days in [data]. Pass [people] to make an
 * unknown person `AppError.NotFound`; without it every id is accepted. An illness a night was woken by is not checked.
 */
public class FakeSleepRepository(
    private val data: FakeSleepData,
    private val clock: Clock,
    private val ids: IdGenerator = SequentialIdGenerator("sleep-"),
    private val people: FakePersonRepository? = null,
) : SleepRepository {
    override fun observeNights(personId: String, fromDay: Long, toDay: Long): Flow<Outcome<List<Night>>> = flow {
        val error = data.failure
        if (error != null) {
            emit(Outcome.Failure(error))
        } else {
            emitAll(
                data.nightState.map { all ->
                    Outcome.Success(
                        all.filter { it.personId == personId && it.wakeDay in fromDay..toDay }
                            .sortedWith(compareBy({ it.wake }, { it.id })),
                    )
                },
            )
        }
    }

    override fun observeNaps(personId: String, fromDay: Long, toDay: Long): Flow<Outcome<List<Nap>>> = flow {
        val error = data.failure
        if (error != null) {
            emit(Outcome.Failure(error))
        } else {
            emitAll(
                data.napState.map { all ->
                    Outcome.Success(
                        all.filter { it.personId == personId && it.localDay in fromDay..toDay }
                            .sortedWith(compareBy({ it.start }, { it.id })),
                    )
                },
            )
        }
    }

    override suspend fun prefill(personId: String, wakeDay: Long): Outcome<SleepPrefill> = unlessFailing {
        if (data.unknown(people, personId)) return@unlessFailing Outcome.Failure(AppError.NotFound)
        val workDays = data.workDayState.value[personId]
        val kind = workDays?.let { SleepRules.dayKindOf(it, wakeDay) }
        val latest = data.nights.filter { it.personId == personId && (kind == null || it.dayKind == kind) }
            .sortedByDescending { it.wakeDay }
            .take(SleepRules.SCHEDULE_NIGHTS)
        Outcome.Success(SleepRules.typicalSchedule(latest))
    }

    override suspend fun createNight(personId: String, details: NightDetails): Outcome<SleepSave<Night>> =
        unlessFailing {
            val valid = SleepRules.validateNight(details, clock.now())
            when {
                data.unknown(people, personId) -> Outcome.Failure(AppError.NotFound)

                valid == null -> Outcome.Failure(AppError.Invalid)

                else -> {
                    val workDays = data.workDayState.value[personId]
                    val kind = workDays?.let { SleepRules.dayKindOf(it, valid.wakeDay) }
                    val night = Night(
                        ids.next(), personId, details.bed, details.wake, details.zoneId, valid.wakeDay,
                        details.quality, details.wakings, details.wokeForIllnessId, kind, details.tags,
                    )
                    data.saveNight(night, replacing = false)
                }
            }
        }

    override suspend fun updateNight(nightId: String, details: NightDetails): Outcome<SleepSave<Night>> =
        unlessFailing {
            val current = data.nights.firstOrNull { it.id == nightId }
            val valid = SleepRules.validateNight(details, clock.now(), current?.wakeDay)
            when {
                current == null -> Outcome.Failure(AppError.NotFound)

                valid == null -> Outcome.Failure(AppError.Invalid)

                else -> data.saveNight(
                    Night(
                        current.id, current.personId, details.bed, details.wake, details.zoneId, valid.wakeDay,
                        details.quality, details.wakings, details.wokeForIllnessId, current.dayKind, details.tags,
                    ),
                    replacing = true,
                )
            }
        }

    override suspend fun deleteNight(nightId: String): Outcome<Unit> = unlessFailing {
        if (data.nights.none { it.id == nightId }) return@unlessFailing Outcome.Failure(AppError.NotFound)
        data.nightState.update { all -> all.filterNot { it.id == nightId } }
        Outcome.Success(Unit)
    }

    override suspend fun createNap(personId: String, details: NapDetails): Outcome<SleepSave<Nap>> = unlessFailing {
        val valid = SleepRules.validateNap(details, clock.now())
        when {
            data.unknown(people, personId) -> Outcome.Failure(AppError.NotFound)

            valid == null -> Outcome.Failure(AppError.Invalid)

            else -> data.saveNap(
                Nap(ids.next(), personId, details.start, details.minutes, details.zoneId, valid.localDay),
                false,
            )
        }
    }

    override suspend fun updateNap(napId: String, details: NapDetails): Outcome<SleepSave<Nap>> = unlessFailing {
        val current = data.naps.firstOrNull { it.id == napId }
        val valid = SleepRules.validateNap(details, clock.now(), current?.localDay)
        when {
            current == null -> Outcome.Failure(AppError.NotFound)

            valid == null -> Outcome.Failure(AppError.Invalid)

            else -> data.saveNap(
                Nap(current.id, current.personId, details.start, details.minutes, details.zoneId, valid.localDay),
                true,
            )
        }
    }

    override suspend fun deleteNap(napId: String): Outcome<Unit> = unlessFailing {
        if (data.naps.none { it.id == napId }) return@unlessFailing Outcome.Failure(AppError.NotFound)
        data.napState.update { all -> all.filterNot { it.id == napId } }
        Outcome.Success(Unit)
    }

    private inline fun <T> unlessFailing(work: () -> Outcome<T>): Outcome<T> =
        data.failure?.let { Outcome.Failure(it) } ?: work()
}

private fun FakeSleepData.unknown(people: FakePersonRepository?, personId: String) =
    people != null && people.people.none { it.id == personId }

private fun FakeSleepData.saveNight(night: Night, replacing: Boolean): Outcome<SleepSave<Night>> {
    val others = nights.filter { it.personId == night.personId && it.id != night.id }
    val sameDay = others.firstOrNull { it.wakeDay == night.wakeDay }
    val overlap = SleepRules.firstOverlap(night.bed, night.wake, others + naps.filter { it.personId == night.personId })
    return when {
        overlap != null -> Outcome.Success(SleepSave.Overlaps(overlap))

        sameDay != null -> Outcome.Success(SleepSave.WakeDayTaken(sameDay))

        else -> {
            nightState.update { all ->
                if (replacing) all.map { if (it.id == night.id) night else it } else all + night
            }
            Outcome.Success(SleepSave.Saved(night))
        }
    }
}

private fun FakeSleepData.saveNap(nap: Nap, replacing: Boolean): Outcome<SleepSave<Nap>> {
    val others: List<SleepEntry> = nights.filter { it.personId == nap.personId } +
        naps.filter { it.personId == nap.personId && it.id != nap.id }
    val overlap = SleepRules.firstOverlap(nap.start, nap.end, others)
    return if (overlap != null) {
        Outcome.Success(SleepSave.Overlaps(overlap))
    } else {
        napState.update { all -> if (replacing) all.map { if (it.id == nap.id) nap else it } else all + nap }
        Outcome.Success(SleepSave.Saved(nap))
    }
}
