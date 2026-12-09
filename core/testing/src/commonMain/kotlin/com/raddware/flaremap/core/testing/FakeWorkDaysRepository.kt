package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.sleep.Weekday
import com.raddware.flaremap.core.data.sleep.WorkDaysRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** A [WorkDaysRepository] in memory over [data]. Pass [people] to make an unknown person `AppError.NotFound`. */
public class FakeWorkDaysRepository(
    private val data: FakeSleepData,
    private val people: FakePersonRepository? = null,
) : WorkDaysRepository {
    override fun observe(personId: String): Flow<Outcome<Set<Weekday>?>> = flow {
        val error = data.failure
        if (error != null) {
            emit(Outcome.Failure(error))
        } else {
            emitAll(data.workDayState.map { Outcome.Success(it[personId]) })
        }
    }

    override suspend fun set(personId: String, workDays: Set<Weekday>): Outcome<Unit> {
        val error = data.failure
        return when {
            error != null -> Outcome.Failure(error)

            people != null && people.people.none { it.id == personId } -> Outcome.Failure(AppError.NotFound)

            else -> {
                data.workDayState.update { it + (personId to workDays) }
                Outcome.Success(Unit)
            }
        }
    }
}
