package com.raddware.flaremap.feature.checkin.impl.form

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.common.TimeZoneSource
import com.raddware.flaremap.core.data.checkin.CheckInDetails
import com.raddware.flaremap.core.data.checkin.CheckInRepository
import com.raddware.flaremap.core.data.checkin.CheckInSave
import com.raddware.flaremap.core.data.checkin.EntryDetails
import com.raddware.flaremap.core.data.illnesses.Illness
import com.raddware.flaremap.core.data.illnesses.IllnessRepository
import com.raddware.flaremap.core.data.illnesses.Metric
import com.raddware.flaremap.core.data.illnesses.MetricRepository
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonRepository
import com.raddware.flaremap.core.data.people.Relation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single
import kotlin.time.Clock

/** Where the check-in reads and writes; every failure is an `Outcome.Failure`, never a throw. */
internal interface CheckInSource {
    /** The active person now, then each change; `null` with nobody. A failure is emitted once and ends the flow. */
    fun activePerson(): Flow<Outcome<CheckInPerson?>>

    /**
     * The person's active illnesses in their order, each with the metrics to fill in and its last entry, then each
     * change of an illness or a metric (KT-06). `AppError.NotFound` once the person is deleted. Any other failure is
     * emitted once and ends the flow.
     */
    fun illnesses(personId: String): Flow<Outcome<List<CheckInIllness>>>

    /**
     * Saves a new sheet of [entries] for the person, about now in the device's zone. A save that fails after its caller
     * has left is told with a toast ([CheckInSaves]).
     */
    suspend fun save(personId: String, entries: List<EntryDetails>): Outcome<CheckInSave>
}

/** The check-in's reads and writes through the repositories of `core:data`. */
@Single
internal class RepositoryCheckInSource(
    private val activePerson: ActivePerson,
    private val offered: OfferedIllnesses,
    private val saves: CheckInSaves,
    private val clock: Clock,
    private val zones: TimeZoneSource,
) : CheckInSource {
    override fun activePerson(): Flow<Outcome<CheckInPerson?>> = activePerson.observe().map { active ->
        when (active) {
            is Outcome.Failure -> active

            is Outcome.Success -> Outcome.Success(
                active.value?.let { CheckInPerson(it.id, it.name, isMe = it.relation == Relation.Me) },
            )
        }
    }

    override fun illnesses(personId: String): Flow<Outcome<List<CheckInIllness>>> = offered.of(personId)

    override suspend fun save(personId: String, entries: List<EntryDetails>): Outcome<CheckInSave> = saves.create(
        personId,
        CheckInDetails(
            time = clock.now(),
            zoneId = zones.zoneId(),
            note = null,
            travel = false,
            stress = false,
            entries = entries,
        ),
    )
}

/** What a check-in offers for a person, joined from the repositories that hold its parts. */
@Single
internal class OfferedIllnesses(
    private val people: PersonRepository,
    private val illnesses: IllnessRepository,
    private val metrics: MetricRepository,
    private val checkIns: CheckInRepository,
) {
    /** As [CheckInSource.illnesses] says. */
    fun of(personId: String): Flow<Outcome<List<CheckInIllness>>> =
        illnesses.observeActive(personId).switchLatest { active ->
            when (active) {
                is Outcome.Failure -> flowOf(active)
                is Outcome.Success -> withMetrics(personId, active.value)
            }
        }

    private fun withMetrics(personId: String, active: List<Illness>): Flow<Outcome<List<CheckInIllness>>> =
        if (active.isEmpty()) {
            noneUnlessGone(personId)
        } else {
            combine(active.map { metrics.observeActive(it.id) }) { all ->
                val offered = active.zip(all) { illness, its -> offered(personId, illness, its) }
                offered.firstNotNullOfOrNull { it as? Outcome.Failure }
                    ?: Outcome.Success(offered.mapNotNull { (it as? Outcome.Success)?.value })
            }
        }

    /**
     * No illness, or `AppError.NotFound` once the person is deleted. A delete takes the person's illnesses with it, so
     * an open check-in sees it as an empty list first.
     */
    private fun noneUnlessGone(personId: String): Flow<Outcome<List<CheckInIllness>>> =
        people.observe(personId).map { noIllness(it) }.distinctUntilChanged()

    private fun noIllness(person: Outcome<Person?>): Outcome<List<CheckInIllness>> = when (person) {
        is Outcome.Failure -> person

        is Outcome.Success ->
            if (person.value == null) Outcome.Failure(AppError.NotFound) else Outcome.Success(emptyList())
    }

    private suspend fun offered(
        personId: String,
        illness: Illness,
        metrics: Outcome<List<Metric>>,
    ): Outcome<CheckInIllness> = when (metrics) {
        is Outcome.Failure -> metrics

        is Outcome.Success -> when (val last = checkIns.lastEntry(personId, illness.id)) {
            is Outcome.Failure -> last

            is Outcome.Success -> Outcome.Success(
                CheckInIllness(
                    id = illness.id,
                    name = illness.name,
                    accent = illness.accent,
                    shape = illness.shape,
                    metrics = metrics.value.filter { it.required && it.type.hasInput }
                        .map { CheckInMetric(it.id, it.name, it.type, it.unit) },
                    last = last.value?.readings.orEmpty().associate { it.metricId to it.value },
                ),
            )
        }
    }
}

/**
 * Collects the flow [transform] gives for each value of this one, ending the earlier one when a newer value comes, as
 * `flatMapLatest` does without its experimental opt-in (KT-02).
 */
private fun <T, R> Flow<T>.switchLatest(transform: (T) -> Flow<R>): Flow<R> = channelFlow {
    collectLatest { value -> transform(value).collect { send(it) } }
}
