package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.data.reminders.EveningTimeRepository
import kotlinx.coroutines.flow.first
import org.koin.core.annotation.Factory

/**
 * The reminder step's reads and writes (ADR 0014, decisions 2 and 6): "Start" saves the evening time with the person
 * (S924), and "Skip" sets no reminder, clearing a time saved earlier (S911, S929).
 */
@Factory
internal class ReminderStepWork(private val evening: EveningTimeRepository, private val activePerson: ActivePerson) :
    OnboardingStepWork {
    /** The person's stored time, or 8:00 PM with nobody or none stored (onboarding drafts; S1018). */
    suspend fun read(): Outcome<ReminderAnswer> = when (val id = activePerson.idIfAny()) {
        is Outcome.Failure -> id
        is Outcome.Success -> id.value?.let { storedOf(it) } ?: Outcome.Success(ReminderAnswer())
    }

    private suspend fun storedOf(personId: String): Outcome<ReminderAnswer> =
        when (val read = evening.observe(personId).first()) {
            is Outcome.Failure -> read
            is Outcome.Success -> Outcome.Success(read.value?.let(::ReminderAnswer) ?: ReminderAnswer())
        }

    override suspend fun <T> next(state: () -> OnboardingState, marker: suspend () -> Outcome<T>): Outcome<T> =
        saved({ state().answers.reminder.minuteOfDay }, marker)

    override suspend fun <T> skip(marker: suspend () -> Outcome<T>): Outcome<T> = saved({ null }, marker)

    /**
     * Stores [minuteOfDay], `null` for no reminder, then the step after it through [marker]. The time is read only
     * after the person, as every step reads its answer, so a change sent just before "Start" is in it.
     */
    private suspend fun <T> saved(minuteOfDay: () -> Int?, marker: suspend () -> Outcome<T>): Outcome<T> =
        when (val id = activePerson.idBeingSetUp()) {
            is Outcome.Failure -> id

            is Outcome.Success -> when (val set = evening.set(id.value, minuteOfDay())) {
                is Outcome.Failure -> set
                is Outcome.Success -> marker()
            }
        }
}
