package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.IdGenerator
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.checkin.CheckIn
import com.raddware.flaremap.core.data.checkin.CheckInDetails
import com.raddware.flaremap.core.data.checkin.CheckInRepository
import com.raddware.flaremap.core.data.checkin.CheckInRules
import com.raddware.flaremap.core.data.checkin.CheckInSave
import com.raddware.flaremap.core.data.checkin.IllnessEntry
import com.raddware.flaremap.core.data.checkin.ValidCheckIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * A [CheckInRepository] in memory for feature tests, applying the same [CheckInRules] as the real one. The illnesses
 * and metrics a sheet is checked against are those of [illnesses]. Pass [people] to make an unknown person
 * `AppError.NotFound` and to drop a deleted person's sheets, as the real one does; without it every person id is
 * accepted and nothing is dropped. It allows one entry per illness per day, as the real one does
 * ([CheckInSave.EntryTaken]). Set [failure] to make every later call fail with it, as storage would; a flow
 * collected while it is set emits it once and completes.
 */
public class FakeCheckInRepository(
    private val illnesses: FakeIllnessRepository,
    private val ids: IdGenerator = SequentialIdGenerator("checkin-"),
    private val clock: Clock = TestClock(),
    private val people: FakePersonRepository? = null,
) : CheckInRepository {
    private val stored = MutableStateFlow<List<CheckIn>>(emptyList())

    init {
        people?.onDeleted?.add { personId -> stored.update { all -> all.filterNot { it.personId == personId } } }
    }

    /** Makes every later call fail with this error, until set back to `null`. */
    public var failure: AppError? = null

    /** Every sheet stored now, in the order they were made. */
    public val checkIns: List<CheckIn> get() = stored.value

    override fun observeDay(personId: String, epochDay: Long): Flow<Outcome<List<CheckIn>>> =
        observeRange(personId, epochDay, epochDay)

    override fun observeRange(personId: String, fromDay: Long, toDay: Long): Flow<Outcome<List<CheckIn>>> = orFailure(
        { failure },
        stored.map { all ->
            Outcome.Success(
                all.filter { it.personId == personId && it.localDay in fromDay..toDay }.sortedWith(byTime),
            )
        },
    )

    override fun observe(checkInId: String): Flow<Outcome<CheckIn?>> = orFailure(
        { failure },
        stored.map { all -> all.firstOrNull { it.id == checkInId } }
            .distinctUntilChanged()
            .map { Outcome.Success(it) },
    )

    override suspend fun lastEntry(personId: String, illnessId: String): Outcome<IllnessEntry?> = unlessFailing {
        val now = clock.now()
        val retired = illnesses.metrics.filter { it.isRetired }.map { it.id }.toSet()
        val latest = stored.value
            .filter { it.personId == personId && it.time <= now && it.entries.any { e -> e.illnessId == illnessId } }
            .maxWithOrNull(byTime)
        val entry = latest?.entries?.first { it.illnessId == illnessId }
        Outcome.Success(entry?.copy(readings = entry.readings.filterNot { it.metricId in retired }))
    }

    override suspend fun entryOn(personId: String, illnessId: String, epochDay: Long): Outcome<CheckIn?> =
        unlessFailing {
            Outcome.Success(
                stored.value.firstOrNull {
                    it.personId == personId && it.localDay == epochDay &&
                        it.entries.any { e -> e.illnessId == illnessId }
                },
            )
        }

    override suspend fun create(personId: String, details: CheckInDetails): Outcome<CheckInSave> = unlessFailing {
        when {
            people != null && people.people.none { it.id == personId } -> Outcome.Failure(AppError.NotFound)

            else -> when (val valid = validated(personId, details, emptySet(), previousDay = null, activeOnly = true)) {
                null -> Outcome.Failure(AppError.Invalid)

                else -> {
                    val now = clock.now()
                    val sheet = valid.toCheckIn(ids.next(), personId, created = now, updated = now)
                    val taken = stored.value.entryTakenBy(sheet)
                    if (taken == null) stored.update { it + sheet }
                    Outcome.Success(taken ?: CheckInSave.Saved(sheet))
                }
            }
        }
    }

    override suspend fun update(checkInId: String, details: CheckInDetails): Outcome<CheckInSave> = unlessFailing {
        val current = stored.value.firstOrNull { it.id == checkInId }
        if (current == null) return@unlessFailing Outcome.Failure(AppError.NotFound)
        val keep = current.entries.flatMap { entry -> entry.readings.map { it.metricId } }.toSet()
        when (val valid = validated(current.personId, details, keep, current.localDay, activeOnly = false)) {
            null -> Outcome.Failure(AppError.Invalid)

            else -> {
                val sheet = valid.toCheckIn(current.id, current.personId, current.created, clock.now())
                val taken = stored.value.entryTakenBy(sheet)
                if (taken == null) stored.update { all -> all.map { if (it.id == checkInId) sheet else it } }
                Outcome.Success(taken ?: CheckInSave.Saved(sheet))
            }
        }
    }

    override suspend fun delete(checkInId: String): Outcome<Unit> = unlessFailing {
        if (stored.value.none { it.id == checkInId }) return@unlessFailing Outcome.Failure(AppError.NotFound)
        stored.update { all -> all.filterNot { it.id == checkInId } }
        Outcome.Success(Unit)
    }

    /** A new sheet may use the person's active illnesses, an edit all of them (an archived one may be in the sheet). */
    private fun validated(
        personId: String,
        details: CheckInDetails,
        keep: Set<String>,
        previousDay: Long?,
        activeOnly: Boolean,
    ) = CheckInRules.validate(
        details = details,
        now = clock.now(),
        metricsByIllness = illnesses.illnesses
            .filter { it.personId == personId && !(activeOnly && it.isArchived) }
            .associate { illness -> illness.id to illnesses.metrics.filter { it.illnessId == illness.id } },
        keepMetricIds = keep,
        previousDay = previousDay,
    )

    private fun ValidCheckIn.toCheckIn(id: String, personId: String, created: Instant, updated: Instant) = CheckIn(
        id = id,
        personId = personId,
        time = details.time,
        zoneId = details.zoneId,
        localDay = localDay,
        note = details.note,
        travel = details.travel,
        stress = details.stress,
        created = created,
        updated = updated,
        entries = details.entries.map { IllnessEntry(ids.next(), it.illnessId, it.source, it.readings) },
    )

    /** The set [failure], else what [work] returns. */
    private inline fun <T> unlessFailing(work: () -> Outcome<T>): Outcome<T> =
        failure?.let { Outcome.Failure(it) } ?: work()

    private companion object {
        val byTime: Comparator<CheckIn> = compareBy({ it.time }, { it.id })
    }
}

/** The refusal for the first illness of [sheet] that has an entry that day in another stored sheet. */
private fun List<CheckIn>.entryTakenBy(sheet: CheckIn): CheckInSave.EntryTaken? =
    sheet.entries.firstNotNullOfOrNull { entry ->
        firstOrNull { other ->
            other.id != sheet.id && other.localDay == sheet.localDay &&
                other.entries.any { it.illnessId == entry.illnessId }
        }?.let { CheckInSave.EntryTaken(entry.illnessId, sheet.localDay, it.id) }
    }

/** Reads the failure when the flow is collected, not when it is made. */
private fun <T> orFailure(failure: () -> AppError?, values: Flow<Outcome<T>>): Flow<Outcome<T>> = flow {
    val error = failure()
    if (error != null) emit(Outcome.Failure(error)) else emitAll(values)
}
