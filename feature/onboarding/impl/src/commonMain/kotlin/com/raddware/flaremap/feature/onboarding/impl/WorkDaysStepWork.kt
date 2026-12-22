package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.data.sleep.Weekday
import com.raddware.flaremap.core.data.sleep.WorkDaysRepository
import com.raddware.flaremap.core.localization.RegionWeek
import kotlinx.coroutines.flow.first
import org.koin.core.annotation.Factory

private const val DAYS = 7

/**
 * The work or school days step's reads and writes (ADR 0014, decision 2): the week starts as the device's region does
 * (ADR 0012), and "Next" stores the chosen days, none chosen meaning that every day is free (S902). It has no "Skip"
 * (S928).
 */
@Factory
internal class WorkDaysStepWork(
    private val workDays: WorkDaysRepository,
    private val activePerson: ActivePerson,
    private val week: RegionWeek,
) : OnboardingStepWork {
    /** The week in the region's order with the person's stored days; none with nobody or none stored. */
    suspend fun read(): Outcome<WorkDaysAnswer> {
        val order = weekFrom(week.firstDay())
        return when (val id = activePerson.idIfAny()) {
            is Outcome.Failure -> id
            is Outcome.Success -> id.value?.let { storedOf(it, order) } ?: Outcome.Success(WorkDaysAnswer(order))
        }
    }

    private suspend fun storedOf(personId: String, order: List<Weekday>): Outcome<WorkDaysAnswer> =
        when (val read = workDays.observe(personId).first()) {
            is Outcome.Failure -> read
            is Outcome.Success -> Outcome.Success(WorkDaysAnswer(order, read.value.orEmpty()))
        }

    override suspend fun <T> next(state: () -> OnboardingState, marker: suspend () -> Outcome<T>): Outcome<T> =
        when (val id = activePerson.idBeingSetUp()) {
            is Outcome.Failure -> id

            is Outcome.Success -> when (val saved = workDays.set(id.value, state().answers.workDays.chosen)) {
                is Outcome.Failure -> saved
                is Outcome.Success -> marker()
            }
        }
}

/**
 * The seven days from the region's first, given as the platforms number it ([RegionWeek.firstDay]: 1 for Sunday to 7
 * for Saturday); any other number starts on Monday.
 */
internal fun weekFrom(firstDay: Int): List<Weekday> {
    // Weekday counts from Monday; the platforms count from Sunday.
    val start = if (firstDay in 1..DAYS) (firstDay + DAYS - 2) % DAYS else 0
    return List(DAYS) { Weekday.entries[(start + it) % DAYS] }
}
