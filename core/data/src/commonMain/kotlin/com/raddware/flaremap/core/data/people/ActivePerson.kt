package com.raddware.flaremap.core.data.people

import com.raddware.flaremap.core.common.Outcome
import kotlinx.coroutines.flow.Flow

/**
 * The person every screen shows (SPEC A1); remembered across starts. Which person that is follows
 * [PersonRules.activePerson]. A storage failure is `AppError.Storage`, emitted once before the flow completes.
 */
public interface ActivePerson {
    /** The active person, then each change; `null` while there is nobody. */
    public fun observe(): Flow<Outcome<Person?>>

    /** Makes [personId] the active person. `AppError.NotFound` for an unknown id. */
    public suspend fun select(personId: String): Outcome<Unit>
}
