package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.IdGenerator
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.trackers.TrackerDefinitionRepository
import com.raddware.flaremap.core.data.trackers.TrackerEntry
import com.raddware.flaremap.core.data.trackers.TrackerEntryDetails
import com.raddware.flaremap.core.data.trackers.TrackerRepository
import com.raddware.flaremap.core.data.trackers.TrackerRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlin.time.Clock

/**
 * A [TrackerRepository] in memory for feature tests, applying the same [TrackerRules] as the real one and reading the
 * keys it accepts from [definitions]. Pass [people] to make an unknown person `AppError.NotFound` as the real one
 * does; without it every person id is accepted. A sheet id is accepted as it is: the fake has no sheets to look up.
 * Set [failure] to make every later call fail with it; a flow collected while it is set emits it once and completes.
 */
public class FakeTrackerRepository(
    private val definitions: TrackerDefinitionRepository,
    private val ids: IdGenerator = SequentialIdGenerator("tracker-"),
    private val clock: Clock = TestClock(),
    private val people: FakePersonRepository? = null,
) : TrackerRepository {
    private val switches = MutableStateFlow<Map<Pair<String, String>, Boolean>>(emptyMap())
    private val entries = MutableStateFlow<List<TrackerEntry>>(emptyList())

    /** Makes every later call fail with this error, until set back to `null`. */
    public var failure: AppError? = null

    /** Every entry stored now, in the order they were made. */
    public val allEntries: List<TrackerEntry> get() = entries.value

    override fun observeEnabled(personId: String): Flow<Outcome<Set<String>>> = orFailure(
        switches.map { all ->
            Outcome.Success(all.filter { (id, on) -> id.first == personId && on }.keys.map { it.second }.toSet())
        },
    )

    override suspend fun setEnabled(personId: String, trackerKey: String, enabled: Boolean): Outcome<Unit> =
        unlessFailing {
            when {
                unknown(personId) -> Outcome.Failure(AppError.NotFound)

                definitionOf(trackerKey) == null -> Outcome.Failure(AppError.Invalid)

                else -> {
                    switches.update { it + ((personId to trackerKey) to enabled) }
                    Outcome.Success(Unit)
                }
            }
        }

    override suspend fun replaceEnabled(personId: String, trackerKeys: Set<String>): Outcome<Unit> = unlessFailing {
        val known = when (val read = definitions.definitions()) {
            is Outcome.Success -> read.value.map { it.key.storedName }
            is Outcome.Failure -> return@unlessFailing read
        }
        when {
            unknown(personId) -> Outcome.Failure(AppError.NotFound)

            !known.containsAll(trackerKeys) -> Outcome.Failure(AppError.Invalid)

            else -> {
                switches.update { all ->
                    all.filterKeys { it.first != personId } +
                        known.associate { (personId to it) to (it in trackerKeys) }
                }
                Outcome.Success(Unit)
            }
        }
    }

    override fun observeEntries(personId: String, fromDay: Long, toDay: Long): Flow<Outcome<List<TrackerEntry>>> =
        orFailure(
            entries.map { all ->
                Outcome.Success(
                    all.filter { it.personId == personId && it.localDay in fromDay..toDay }
                        .sortedWith(compareBy({ it.time }, { it.id })),
                )
            },
        )

    override suspend fun add(personId: String, details: TrackerEntryDetails): Outcome<TrackerEntry> = unlessFailing {
        val day = TrackerRules.validate(details, definitionOf(details.trackerKey), clock.now())
        when {
            unknown(personId) -> Outcome.Failure(AppError.NotFound)

            day == null -> Outcome.Failure(AppError.Invalid)

            else -> {
                val entry = TrackerEntry(
                    id = ids.next(),
                    personId = personId,
                    trackerKey = details.trackerKey,
                    time = details.time,
                    zoneId = details.zoneId,
                    localDay = day,
                    amount = details.amount,
                    checkInId = details.checkInId,
                    mealId = details.mealId,
                )
                entries.update { it + entry }
                Outcome.Success(entry)
            }
        }
    }

    override suspend fun update(entryId: String, details: TrackerEntryDetails): Outcome<TrackerEntry> = unlessFailing {
        val current = entries.value.firstOrNull { it.id == entryId }
        if (current == null) return@unlessFailing Outcome.Failure(AppError.NotFound)
        val day = TrackerRules.validate(details, definitionOf(details.trackerKey), clock.now(), current.localDay)
        if (day == null ||
            details.trackerKey != current.trackerKey
        ) {
            return@unlessFailing Outcome.Failure(AppError.Invalid)
        }
        val entry = current.copy(
            time = details.time,
            zoneId = details.zoneId,
            localDay = day,
            amount = details.amount,
            checkInId = details.checkInId,
            mealId = details.mealId,
        )
        entries.update { all -> all.map { if (it.id == entryId) entry else it } }
        Outcome.Success(entry)
    }

    override suspend fun delete(entryId: String): Outcome<Unit> = unlessFailing {
        if (entries.value.none { it.id == entryId }) return@unlessFailing Outcome.Failure(AppError.NotFound)
        entries.update { all -> all.filterNot { it.id == entryId } }
        Outcome.Success(Unit)
    }

    private fun unknown(personId: String) = people != null && people.people.none { it.id == personId }

    private suspend fun definitionOf(key: String) =
        (definitions.definitions() as? Outcome.Success)?.value?.firstOrNull { it.key.storedName == key }

    private inline fun <T> unlessFailing(work: () -> Outcome<T>): Outcome<T> =
        failure?.let { Outcome.Failure(it) } ?: work()

    private fun <T> orFailure(values: Flow<Outcome<T>>): Flow<Outcome<T>> = flow {
        val error = failure
        if (error != null) emit(Outcome.Failure(error)) else emitAll(values)
    }
}
