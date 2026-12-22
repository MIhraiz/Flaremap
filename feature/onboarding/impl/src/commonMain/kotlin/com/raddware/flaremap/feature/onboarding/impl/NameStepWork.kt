package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.PersonRepository
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import kotlinx.coroutines.flow.first
import org.koin.core.annotation.Factory

/**
 * The name step's reads and writes (ADR 0014, decision 2). The person being set up is the active person, who during
 * onboarding is the only one. With nobody yet the marker is stored first, then the person: a process that ends between
 * the two finds a marker and nobody, which is the name step again, never a person with no marker, which would be the
 * app. With the person there, the person is saved first and the marker after, so an edited name is never lost.
 */
@Factory
internal class NameStepWork(private val people: PersonRepository, private val activePerson: ActivePerson) :
    OnboardingStepWork {
    /** The stored name and who it is for; with nobody yet, an empty name and "Me". */
    suspend fun read(): Outcome<NameAnswer> = when (val person = activePerson.observe().first()) {
        is Outcome.Failure -> person
        is Outcome.Success -> Outcome.Success(person.value?.let { NameAnswer(it.name, it.relation) } ?: NameAnswer())
    }

    override suspend fun <T> next(state: () -> OnboardingState, marker: suspend () -> Outcome<T>): Outcome<T> {
        val answer = state().answers.name
        val person = when (val read = activePerson.observe().first()) {
            is Outcome.Failure -> return read
            is Outcome.Success -> read.value
        }
        return if (person == null) {
            // The first person gets the first colour and shape (S913, S581); both are changed in the person editor.
            val first =
                PersonDetails(answer.name, Accent.entries.first(), IdentityShape.entries.first(), answer.relation)
            when (val moved = marker()) {
                is Outcome.Failure -> moved

                is Outcome.Success -> when (val saved = save(null, first)) {
                    is Outcome.Failure -> saved
                    is Outcome.Success -> moved
                }
            }
        } else {
            val details = PersonDetails(answer.name, person.accent, person.shape, answer.relation)
            when (val saved = save(person.id, details)) {
                is Outcome.Failure -> saved
                is Outcome.Success -> marker()
            }
        }
    }

    /** "Me" goes through [PersonRepository.saveAsMe], so at most one person is "Me" (S580). */
    private suspend fun save(personId: String?, details: PersonDetails): Outcome<Unit> = when {
        details.relation == Relation.Me -> people.saveAsMe(personId, details)

        personId != null -> people.update(personId, details)

        else -> when (val made = people.create(details)) {
            is Outcome.Failure -> made
            is Outcome.Success -> Outcome.Success(Unit)
        }
    }
}
