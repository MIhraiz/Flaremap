package com.raddware.flaremap.feature.people.impl.switcher

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.checkin.CheckIn
import com.raddware.flaremap.core.data.checkin.CheckInRepository
import com.raddware.flaremap.core.data.checkin.LocalToday
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformWhile
import org.koin.core.annotation.Single

/** What the switcher's source tells its Processor. */
internal sealed interface SwitcherUpdate {
    /** The rows to show, each with today's status. */
    data class Rows(val rows: List<SwitcherRow>) : SwitcherUpdate

    /** Today's check-ins stopped loading: told once each time they go from loaded to failed (S682). */
    data object TodayFailed : SwitcherUpdate

    /** The people or the active person did not load; the updates end here. */
    data class Failed(val error: AppError) : SwitcherUpdate
}

/** Where the person switcher gets its people. */
internal interface SwitcherPeopleSource {
    /**
     * The rows, then the rows again each time the people, the active person, the day or anyone's check-ins of the day
     * change (KT-06), so the dot turns at midnight and as soon as a check-in is saved. Rows come only once every
     * person's day has answered, so a pending read is never shown as "Not yet today".
     */
    fun updates(): Flow<SwitcherUpdate>
}

/**
 * The rows read from the repositories (D3a): the people the user may see now ([PersonRepository.observeVisible], so
 * hidden people leave no hint, 03-b13), the [ActivePerson], and each person's check-ins on the day [today] gives. A
 * person is "Logged today" with at least one check-in that day (03-b6; S678).
 */
@Single
internal class RepositorySwitcherPeopleSource(
    private val people: PersonRepository,
    private val activePerson: ActivePerson,
    private val checkIns: CheckInRepository,
    private val today: LocalToday,
) : SwitcherPeopleSource {
    override fun updates(): Flow<SwitcherUpdate> = flow {
        // Whether the rows last told had a person whose day did not load, so a failure is told once until it heals.
        var todayFailing = false
        // A failure ends the updates: the flows still running would otherwise tell it again on their next change.
        rows().transformWhile { result ->
            when (result) {
                is Outcome.Failure -> emit(SwitcherUpdate.Failed(result.error))

                is Outcome.Success -> {
                    emit(SwitcherUpdate.Rows(result.value))
                    val failing = result.value.any { it.today == TodayStatus.Unknown }
                    if (failing && !todayFailing) emit(SwitcherUpdate.TodayFailed)
                    todayFailing = failing
                }
            }
            result is Outcome.Success
        }.collect { emit(it) }
    }

    private fun rows(): Flow<Outcome<List<SwitcherRow>>> =
        combine(people.observeVisible(), activePerson.observe()) { all, active -> all to active }
            .switchLatest { (all, active) ->
                when {
                    all is Outcome.Failure -> flowOf(all)
                    active is Outcome.Failure -> flowOf(active)
                    all is Outcome.Success && active is Outcome.Success -> withToday(all.value, active.value?.id)
                    else -> flowOf(Outcome.Failure(AppError.Unexpected))
                }
            }

    private fun withToday(all: List<Person>, activeId: String?): Flow<Outcome<List<SwitcherRow>>> =
        today.days().switchLatest { day ->
            when {
                all.isEmpty() -> flowOf(Outcome.Success(emptyList()))

                // A zone that does not exist, which the system never gives: no day, so no dot.
                day == null -> flowOf(Outcome.Success(all.map { it.toRow(activeId, TodayStatus.Unknown) }))

                else -> {
                    val days = all.map { person -> checkIns.observeDay(person.id, day).map { it.status() } }
                    combine(days) { statuses ->
                        Outcome.Success(all.mapIndexed { index, person -> person.toRow(activeId, statuses[index]) })
                    }
                }
            }
        }
}

/** Today's status from a person's check-ins of the day: [TodayStatus.Unknown] when they did not load. */
private fun Outcome<List<CheckIn>>.status(): TodayStatus = when (this) {
    is Outcome.Failure -> TodayStatus.Unknown
    is Outcome.Success -> if (value.isEmpty()) TodayStatus.NotYet else TodayStatus.Logged
}

private fun Person.toRow(activeId: String?, today: TodayStatus) =
    SwitcherRow(id = id, name = name, accent = accent, shape = shape, active = id == activeId, today = today)

/**
 * Collects the flow [transform] gives for each value of this one, ending the earlier one when a newer value comes, as
 * `flatMapLatest` does without its experimental opt-in (KT-02), as the Illnesses list's source does.
 */
private fun <T, R> Flow<T>.switchLatest(transform: (T) -> Flow<R>): Flow<R> = channelFlow {
    collectLatest { value -> transform(value).collect { send(it) } }
}
