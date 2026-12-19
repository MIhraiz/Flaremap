package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.reminders.EveningTimeRepository
import com.raddware.flaremap.core.data.reminders.EveningTimeRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * An [EveningTimeRepository] in memory with the same [EveningTimeRules] as the real one. Pass [people] to make an
 * unknown person `AppError.NotFound`; without it every person id is accepted. Deleting a person does not remove their
 * time here. Set [failure] to make every later call fail with it, as storage would; a flow collected while it is set
 * emits it once and completes.
 */
public class FakeEveningTimeRepository(private val people: FakePersonRepository? = null) : EveningTimeRepository {
    private val stored = MutableStateFlow<Map<String, Int>>(emptyMap())

    /** Makes every later call fail with this error, until set back to `null`. */
    public var failure: AppError? = null

    /** The minute stored for each person id; a person with none is not in it. */
    public val minutes: Map<String, Int> get() = stored.value

    override fun observe(personId: String): Flow<Outcome<Int?>> = flow {
        val error = failure
        if (error != null) {
            emit(Outcome.Failure(error))
        } else {
            emitAll(stored.map { it[personId] }.distinctUntilChanged().map { Outcome.Success(it) })
        }
    }

    override suspend fun set(personId: String, minuteOfDay: Int?): Outcome<Unit> {
        val error = failure
        return when {
            !EveningTimeRules.isValid(minuteOfDay) -> Outcome.Failure(AppError.Invalid)

            error != null -> Outcome.Failure(error)

            people != null && people.people.none { it.id == personId } -> Outcome.Failure(AppError.NotFound)

            else -> {
                stored.update { if (minuteOfDay == null) it - personId else it + (personId to minuteOfDay) }
                Outcome.Success(Unit)
            }
        }
    }
}
