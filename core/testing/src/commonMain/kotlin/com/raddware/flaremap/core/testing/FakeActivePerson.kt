package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/**
 * An [ActivePerson] over a [FakePersonRepository]'s people, choosing as the real one does ([PersonRules.activePerson]).
 * Set [failure] to make every later call fail with it; a flow collected while it is set emits it once and completes.
 */
public class FakeActivePerson(private val people: FakePersonRepository) : ActivePerson {
    private val selected = MutableStateFlow<String?>(null)

    /** Makes every later call fail with this error, until set back to `null`. */
    public var failure: AppError? = null

    /** The id last selected, kept even when that person is gone, as the stored setting is. */
    public val selectedId: String? get() = selected.value

    /** The active person now, or `null` with nobody. */
    internal val current: Person? get() = PersonRules.activePerson(people.people, selected.value)

    override fun observe(): Flow<Outcome<Person?>> = flow {
        val error = failure
        if (error != null) {
            emit(Outcome.Failure(error))
        } else {
            val active = combine(people.state, selected) { all, id -> PersonRules.activePerson(all, id) }
            emitAll(active.distinctUntilChanged().map { Outcome.Success(it) })
        }
    }

    override suspend fun select(personId: String): Outcome<Unit> {
        val error = failure ?: AppError.NotFound.takeIf { people.people.none { person -> person.id == personId } }
        if (error != null) return Outcome.Failure(error)
        selected.value = personId
        return Outcome.Success(Unit)
    }
}
