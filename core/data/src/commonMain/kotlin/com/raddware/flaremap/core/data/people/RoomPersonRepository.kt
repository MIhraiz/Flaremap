package com.raddware.flaremap.core.data.people

import androidx.sqlite.SQLiteException
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.IdGenerator
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.storedName
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformWhile
import org.koin.core.annotation.Single
import kotlin.time.Clock

/**
 * [PersonRepository] over the `person` table. A failure of SQLite itself ([SQLiteException]) becomes
 * [AppError.Storage] (ARCH-03); anything else is a programming error and is not caught. Writes run on the
 * [ApplicationScope] (MVI-11). Hidden people are not filtered yet: that arrives with the lock (SPEC I1).
 */
@Single
internal class RoomPersonRepository(
    private val dao: PersonDao,
    private val edits: PersonEditDao,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val applicationScope: ApplicationScope,
) : PersonRepository {
    override fun observeVisible(): Flow<Outcome<List<Person>>> = dao.observeAll()
        .map { rows -> rows.toPeopleOutcome() }
        .storageFailures()

    override fun observe(personId: String): Flow<Outcome<Person?>> = dao.observe(personId)
        .map { row ->
            when (row) {
                null -> Outcome.Success(null)
                else -> row.toPersonOrNull()?.let { Outcome.Success(it) } ?: Outcome.Failure(AppError.Storage)
            }
        }
        .storageFailures()

    override suspend fun create(details: PersonDetails): Outcome<Person> = create(details, takeMe = false)

    private suspend fun create(details: PersonDetails, takeMe: Boolean): Outcome<Person> {
        val name = PersonRules.validName(details.name) ?: return Outcome.Failure(AppError.Invalid)
        val row = newRow(ids.next(), name, details)
        return write {
            val placed = edits.insertLast(row, takeMe) ?: return@write Outcome.Failure(AppError.Invalid)
            placed.toPersonOrNull()?.let { Outcome.Success(it) } ?: Outcome.Failure(AppError.Storage)
        }
    }

    override suspend fun update(personId: String, details: PersonDetails): Outcome<Unit> =
        change(personId, details, takeMe = false)

    override suspend fun saveAsMe(personId: String?, details: PersonDetails): Outcome<Unit> {
        val asMe = details.copy(relation = Relation.Me)
        return if (personId != null) {
            change(personId, asMe, takeMe = true)
        } else {
            when (val created = create(asMe, takeMe = true)) {
                is Outcome.Success -> Outcome.Success(Unit)
                is Outcome.Failure -> created
            }
        }
    }

    override suspend fun setHidden(personId: String, hidden: Boolean): Outcome<Unit> = write {
        when (edits.setHiddenChecked(personId, hidden)) {
            PersonHide.Done -> Outcome.Success(Unit)
            PersonHide.NotFound -> Outcome.Failure(AppError.NotFound)
            PersonHide.Me -> Outcome.Failure(AppError.Invalid)
        }
    }

    override suspend fun delete(personId: String): Outcome<Unit> = write {
        when (dao.deleteUnlessLast(personId)) {
            PersonDeletion.Deleted -> Outcome.Success(Unit)
            PersonDeletion.NotFound -> Outcome.Failure(AppError.NotFound)
            PersonDeletion.LastPerson -> Outcome.Failure(AppError.Invalid)
        }
    }

    private suspend fun change(personId: String, details: PersonDetails, takeMe: Boolean): Outcome<Unit> {
        val name = PersonRules.validName(details.name) ?: return Outcome.Failure(AppError.Invalid)
        val row = newRow(personId, name, details)
        return write {
            when (edits.updateDetailsChecked(row, takeMe)) {
                PersonUpdate.Updated -> Outcome.Success(Unit)
                PersonUpdate.NotFound -> Outcome.Failure(AppError.NotFound)
                PersonUpdate.AnotherMe, PersonUpdate.HiddenPerson -> Outcome.Failure(AppError.Invalid)
            }
        }
    }

    private fun newRow(id: String, name: String, details: PersonDetails) = PersonEntity(
        id = id,
        name = name,
        accent = details.accent.storedName,
        shape = details.shape.storedName,
        relation = details.relation.storedName,
        hidden = false,
        position = 0,
        createdAt = clock.now().toEpochMilliseconds(),
    )

    private suspend fun <T> write(work: suspend () -> Outcome<T>): Outcome<T> = applicationScope.finish {
        try {
            work()
        } catch (_: SQLiteException) {
            Outcome.Failure(AppError.Storage)
        }
    }
}

/** Every row as a model, or [AppError.Storage] when one cannot be read. */
internal fun List<PersonEntity>.toPeopleOutcome(): Outcome<List<Person>> {
    val people = mapNotNull { it.toPersonOrNull() }
    return if (people.size == size) Outcome.Success(people) else Outcome.Failure(AppError.Storage)
}

/**
 * Ends the flow after its first failure, so a failure is emitted once (the contract of [PersonRepository]); a failure
 * of SQLite becomes one [AppError.Storage], anything else is rethrown (KT-08).
 */
internal fun <T> Flow<Outcome<T>>.storageFailures(): Flow<Outcome<T>> = transformWhile { outcome ->
    emit(outcome)
    outcome is Outcome.Success
}.catch { error ->
    if (error !is SQLiteException) throw error
    emit(Outcome.Failure(AppError.Storage))
}
