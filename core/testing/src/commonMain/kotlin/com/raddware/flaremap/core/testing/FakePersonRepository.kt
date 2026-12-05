package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.IdGenerator
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.PersonRepository
import com.raddware.flaremap.core.data.people.PersonRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlin.time.Clock

/**
 * A [PersonRepository] in memory for feature tests, applying the same [PersonRules] as the real one. Everyone is
 * visible: the lock's filter is not built yet. Set [failure] to make every later call fail with it, as storage would;
 * a flow collected while it is set emits it once and completes.
 */
public class FakePersonRepository(
    private val ids: IdGenerator = SequentialIdGenerator("person-"),
    private val clock: Clock = TestClock(),
) : PersonRepository {
    private val stored = MutableStateFlow<List<Person>>(emptyList())

    /** Makes every later call fail with this error, until set back to `null`. */
    public var failure: AppError? = null

    /** Everyone stored now, in position order. */
    public val people: List<Person> get() = stored.value

    internal val state: StateFlow<List<Person>> get() = stored

    override fun observeVisible(): Flow<Outcome<List<Person>>> = orFailure(stored.map { Outcome.Success(it) })

    override fun observe(personId: String): Flow<Outcome<Person?>> = orFailure(
        stored.map { people -> people.firstOrNull { it.id == personId } }
            .distinctUntilChanged()
            .map { Outcome.Success(it) },
    )

    override suspend fun create(details: PersonDetails): Outcome<Person> = unlessFailing {
        when (val name = PersonRules.validName(details.name)) {
            null -> Outcome.Failure(AppError.Invalid)

            else -> {
                val person = Person(
                    id = ids.next(),
                    name = name,
                    accent = details.accent,
                    shape = details.shape,
                    relation = details.relation,
                    hidden = false,
                    position = (stored.value.maxOfOrNull { it.position } ?: -1) + 1,
                    created = clock.now(),
                )
                stored.update { it + person }
                Outcome.Success(person)
            }
        }
    }

    override suspend fun update(personId: String, details: PersonDetails): Outcome<Unit> = unlessFailing {
        when (val name = PersonRules.validName(details.name)) {
            null -> Outcome.Failure(AppError.Invalid)

            else -> change(personId) {
                it.copy(name = name, accent = details.accent, shape = details.shape, relation = details.relation)
            }
        }
    }

    override suspend fun setHidden(personId: String, hidden: Boolean): Outcome<Unit> = unlessFailing {
        change(personId) { it.copy(hidden = hidden) }
    }

    override suspend fun delete(personId: String): Outcome<Unit> = unlessFailing {
        val people = stored.value
        when {
            people.none { it.id == personId } -> Outcome.Failure(AppError.NotFound)

            !PersonRules.canDelete(people.size) -> Outcome.Failure(AppError.Invalid)

            else -> {
                stored.value = people.filterNot { it.id == personId }
                Outcome.Success(Unit)
            }
        }
    }

    private fun change(personId: String, edit: (Person) -> Person): Outcome<Unit> {
        val people = stored.value
        if (people.none { it.id == personId }) return Outcome.Failure(AppError.NotFound)
        stored.value = people.map { if (it.id == personId) edit(it) else it }
        return Outcome.Success(Unit)
    }

    /** The set [failure], else what [work] returns. */
    private inline fun <T> unlessFailing(work: () -> Outcome<T>): Outcome<T> =
        failure?.let { Outcome.Failure(it) } ?: work()

    private fun <T> orFailure(values: Flow<Outcome<T>>): Flow<Outcome<T>> = flow {
        val error = failure
        if (error != null) emit(Outcome.Failure(error)) else emitAll(values)
    }
}
