package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.data.trackers.TrackerDefinitionRepository
import com.raddware.flaremap.core.data.trackers.TrackerRepository
import kotlinx.coroutines.flow.first
import org.koin.core.annotation.Factory

/**
 * The trackers step's reads and writes (ADR 0014, decision 2): it offers every tracker in the definition file's order,
 * and "Next" makes the person's switches match the ticks, none ticked included (S914). "Skip" writes nothing.
 */
@Factory
internal class TrackersStepWork(
    private val trackers: TrackerRepository,
    private val definitions: TrackerDefinitionRepository,
    private val activePerson: ActivePerson,
) : OnboardingStepWork {
    /** The trackers offered and those the person has on; none on with nobody. */
    suspend fun read(): Outcome<TrackersAnswer> = when (val offered = definitions.definitions()) {
        is Outcome.Failure -> offered

        is Outcome.Success -> when (val enabled = enabled()) {
            is Outcome.Failure -> enabled

            is Outcome.Success -> {
                val keys = offered.value.map { it.key }
                Outcome.Success(TrackersAnswer(keys, keys.filter { it.storedName in enabled.value }.toSet()))
            }
        }
    }

    private suspend fun enabled(): Outcome<Set<String>> = when (val id = activePerson.idIfAny()) {
        is Outcome.Failure -> id
        is Outcome.Success -> id.value?.let { trackers.observeEnabled(it).first() } ?: Outcome.Success(emptySet())
    }

    override suspend fun <T> next(state: () -> OnboardingState, marker: suspend () -> Outcome<T>): Outcome<T> =
        when (val id = activePerson.idBeingSetUp()) {
            is Outcome.Failure -> id

            is Outcome.Success -> {
                val ticked = state().answers.trackers.ticked.map { it.storedName }.toSet()
                when (val saved = trackers.replaceEnabled(id.value, ticked)) {
                    is Outcome.Failure -> saved
                    is Outcome.Success -> marker()
                }
            }
        }
}
