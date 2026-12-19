package com.raddware.flaremap.feature.today.impl.today

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.testing.FakeActivePerson
import com.raddware.flaremap.core.testing.FakePersonRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.transformWhile

/** Gives [result] and its changes, and ends after a failure, as the real one does when a read fails. */
internal class BreakingActivePerson(
    person: Person?,
    val result: MutableStateFlow<Outcome<Person?>> = MutableStateFlow(Outcome.Success(person)),
) : ActivePerson by FakeActivePerson(FakePersonRepository()) {
    var reads = 0

    override fun observe(): Flow<Outcome<Person?>> {
        reads++
        return result.transformWhile {
            emit(it)
            it is Outcome.Success
        }
    }
}
