package com.raddware.flaremap.core.data.sleep

import androidx.sqlite.SQLiteException
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.PersonSettingDao
import com.raddware.flaremap.core.data.people.PersonSettingEntity
import com.raddware.flaremap.core.data.people.storageFailures
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single

/**
 * [WorkDaysRepository] over `person_setting`. A failure of SQLite itself ([SQLiteException]) becomes
 * [AppError.Storage] (ARCH-03); anything else is a programming error and is not caught. A write runs on the
 * [ApplicationScope] (MVI-11).
 */
@Single
internal class RoomWorkDaysRepository(
    private val dao: PersonSettingDao,
    private val applicationScope: ApplicationScope,
) : WorkDaysRepository {
    override fun observe(personId: String): Flow<Outcome<Set<Weekday>?>> = dao.observe(personId, WorkDaysCodec.KEY)
        .map { stored -> decoded(stored) }
        .storageFailures()

    override suspend fun set(personId: String, workDays: Set<Weekday>): Outcome<Unit> = applicationScope.finish {
        try {
            if (dao.personExists(personId)) {
                dao.put(PersonSettingEntity(personId, WorkDaysCodec.KEY, WorkDaysCodec.encode(workDays)))
                Outcome.Success(Unit)
            } else {
                Outcome.Failure(AppError.NotFound)
            }
        } catch (_: SQLiteException) {
            Outcome.Failure(AppError.Storage)
        }
    }
}

/** The work days in [stored] (`null` for none set), or `AppError.Storage` when it cannot be read. */
internal fun decoded(stored: String?): Outcome<Set<Weekday>?> = when {
    stored == null -> Outcome.Success(null)
    else -> WorkDaysCodec.decode(stored)?.let { Outcome.Success(it) } ?: Outcome.Failure(AppError.Storage)
}
