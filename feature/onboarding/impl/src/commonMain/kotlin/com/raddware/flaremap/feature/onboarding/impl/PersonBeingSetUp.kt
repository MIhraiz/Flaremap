package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.ActivePerson
import kotlinx.coroutines.flow.first

/**
 * The id of the person being set up, the active person (ADR 0014, decision 2). A step after the name step writes for
 * them, and the name step has stored them by then, so nobody is `AppError.Invalid`.
 */
internal suspend fun ActivePerson.idBeingSetUp(): Outcome<String> = when (val person = observe().first()) {
    is Outcome.Failure -> person

    is Outcome.Success -> when (val id = person.value?.id) {
        null -> Outcome.Failure(AppError.Invalid)
        else -> Outcome.Success(id)
    }
}

/** The id of the person being set up, or `null` while nobody exists, as before the name step stores them. */
internal suspend fun ActivePerson.idIfAny(): Outcome<String?> = when (val person = observe().first()) {
    is Outcome.Failure -> person
    is Outcome.Success -> Outcome.Success(person.value?.id)
}
