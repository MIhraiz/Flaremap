package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.IdGenerator
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.PersonRepository
import com.raddware.flaremap.core.data.people.PersonRules
import com.raddware.flaremap.core.data.people.Relation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

/**
 * A [PersonRepository] in memory for feature tests, applying the same [PersonRules] as the real one, and its rules
 * that at most one person is "Me" and that "Me" is never hidden (S580). Everyone is visible: the lock's filter is not
 * built yet. Set [failure] to make every later call fail with it, as storage would; a flow collected while it is set
 * emits it once and completes.
 */
public class FakePersonRepository(
    private val ids: IdGenerator = SequentialIdGenerator("person-"),
    private val clock: Clock = TestClock(),
) : PersonRepository {
    internal val stored = MutableStateFlow<List<Person>>(emptyList())

    /** Called with each deleted person's id, so a fake made over these people drops that person's data as Room does. */
    internal val onDeleted = mutableListOf<(personId: String) -> Unit>()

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

    override suspend fun create(details: PersonDetails): Outcome<Person> =
        unlessFailing { add(details, takeMe = false) }

    override suspend fun update(personId: String, details: PersonDetails): Outcome<Unit> = unlessFailing {
        replace(personId, details, takeMe = false)
    }

    override suspend fun saveAsMe(personId: String?, details: PersonDetails): Outcome<Unit> = unlessFailing {
        val asMe = details.copy(relation = Relation.Me)
        if (personId != null) {
            replace(personId, asMe, takeMe = true)
        } else {
            when (val added = add(asMe, takeMe = true)) {
                is Outcome.Success -> Outcome.Success(Unit)
                is Outcome.Failure -> added
            }
        }
    }

    override suspend fun setHidden(personId: String, hidden: Boolean): Outcome<Unit> = unlessFailing {
        val people = stored.value
        val person = people.firstOrNull { it.id == personId }
        when {
            person == null -> Outcome.Failure(AppError.NotFound)

            hidden && person.relation == Relation.Me -> Outcome.Failure(AppError.Invalid)

            else -> {
                stored.value = people.map { if (it.id == personId) it.copy(hidden = hidden) else it }
                Outcome.Success(Unit)
            }
        }
    }

    override suspend fun delete(personId: String): Outcome<Unit> = unlessFailing {
        val people = stored.value
        when {
            people.none { it.id == personId } -> Outcome.Failure(AppError.NotFound)

            !PersonRules.canDelete(people.size) -> Outcome.Failure(AppError.Invalid)

            else -> {
                stored.value = people.filterNot { it.id == personId }
                onDeleted.forEach { it(personId) }
                Outcome.Success(Unit)
            }
        }
    }

    private fun add(details: PersonDetails, takeMe: Boolean): Outcome<Person> {
        val name = PersonRules.validName(details.name)
        val others = name?.let { stored.value.takingMe(null, details.relation, takeMe) }
        if (name == null || others == null) return Outcome.Failure(AppError.Invalid)
        val person = Person(
            id = ids.next(),
            name = name,
            accent = details.accent,
            shape = details.shape,
            relation = details.relation,
            hidden = false,
            position = (others.maxOfOrNull { it.position } ?: -1) + 1,
            created = clock.now(),
        )
        stored.value = others + person
        return Outcome.Success(person)
    }

    private fun replace(personId: String, details: PersonDetails, takeMe: Boolean): Outcome<Unit> {
        val name = PersonRules.validName(details.name)
        val people = stored.value
        val taken = people.takingMe(personId, details.relation, takeMe)
        return when {
            name == null -> Outcome.Failure(AppError.Invalid)

            people.none { it.id == personId } -> Outcome.Failure(AppError.NotFound)

            details.relation == Relation.Me && people.first { it.id == personId }.hidden ->
                Outcome.Failure(AppError.Invalid)

            taken == null -> Outcome.Failure(AppError.Invalid)

            else -> {
                stored.value = taken.map {
                    if (it.id == personId) {
                        it.copy(
                            name = name,
                            accent = details.accent,
                            shape = details.shape,
                            relation = details.relation,
                        )
                    } else {
                        it
                    }
                }
                Outcome.Success(Unit)
            }
        }
    }

    /** The set [failure], else what [work] returns. */
    private inline fun <T> unlessFailing(work: () -> Outcome<T>): Outcome<T> =
        failure?.let { Outcome.Failure(it) } ?: work()

    private fun <T> orFailure(values: Flow<Outcome<T>>): Flow<Outcome<T>> = flow {
        val error = failure
        if (error != null) emit(Outcome.Failure(error)) else emitAll(values)
    }
}

/** Leaves nobody, as deleting everyone at once does; [FakePersonRepository.delete] refuses the last person. */
public fun FakePersonRepository.deleteEveryone() {
    val gone = stored.value
    stored.value = emptyList()
    gone.forEach { person -> onDeleted.forEach { it(person.id) } }
}

/**
 * These people ready for [id] (`null`: a new person) to get [relation]: unchanged, or with another "Me" made "Someone
 * I care for" when [takeMe]; `null` when another is "Me" and may not be replaced.
 */
private fun List<Person>.takingMe(id: String?, relation: Relation, takeMe: Boolean): List<Person>? {
    val others = filter { it.relation == Relation.Me && it.id != id }
    return when {
        relation != Relation.Me || others.isEmpty() -> this
        !takeMe -> null
        else -> map { if (it in others) it.copy(relation = Relation.CaredFor) else it }
    }
}
