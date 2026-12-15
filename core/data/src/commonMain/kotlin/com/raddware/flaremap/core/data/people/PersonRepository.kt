package com.raddware.flaremap.core.data.people

import com.raddware.flaremap.core.common.Outcome
import kotlinx.coroutines.flow.Flow

/**
 * The people of the app (SPEC A1). Every write runs to the end even if its caller is cancelled (MVI-11). A storage
 * failure is `AppError.Storage`; a flow emits it once and completes, so collect it again to retry (ARCH-03).
 */
public interface PersonRepository {
    /**
     * The people the user may see now, in position order, then each change. Until the lock arrives (SPEC I1) that is
     * everyone; then hidden people are left out while the app is locked.
     */
    public fun observeVisible(): Flow<Outcome<List<Person>>>

    /** One person, then each change; `null` when there is no person with [personId] (or no longer). */
    public fun observe(personId: String): Flow<Outcome<Person?>>

    /**
     * Adds a person after the others. A blank name is `AppError.Invalid` (see [PersonRules.validName]); so is
     * [Relation.Me] while another person is "Me" (at most one is, S580): use [saveAsMe] to take it over.
     */
    public suspend fun create(details: PersonDetails): Outcome<Person>

    /**
     * Replaces the person's details. `AppError.Invalid`, changing nothing, for a blank name, for [Relation.Me] while
     * another person is "Me" (use [saveAsMe]), or for [Relation.Me] for a hidden person ("Me" is never hidden);
     * `AppError.NotFound` for an unknown id.
     */
    public suspend fun update(personId: String, details: PersonDetails): Outcome<Unit>

    /**
     * Saves [details] as "Me" (whatever its relation says) for the person [personId], or for a new person when it is
     * `null`, and in the same transaction makes any other "Me" "Someone I care for". Nothing can leave two "Me"
     * people, even with concurrent writes. Errors as [create] and [update]: a hidden person cannot be saved as "Me"
     * (`AppError.Invalid`, and the current "Me" stays).
     */
    public suspend fun saveAsMe(personId: String?, details: PersonDetails): Outcome<Unit>

    /**
     * Hides or shows the person while the app is locked. Hiding the person who is "Me" is `AppError.Invalid` and
     * changes nothing ("Me" is never hidden); showing them is fine. `AppError.NotFound` for an unknown id.
     */
    public suspend fun setHidden(personId: String, hidden: Boolean): Outcome<Unit>

    /**
     * Deletes the person and all their data. The last person cannot be deleted (07-b9): that is `AppError.Invalid`
     * and nothing changes. `AppError.NotFound` for an unknown id.
     */
    public suspend fun delete(personId: String): Outcome<Unit>
}
