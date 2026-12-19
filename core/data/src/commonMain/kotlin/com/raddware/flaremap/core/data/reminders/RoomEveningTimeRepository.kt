package com.raddware.flaremap.core.data.reminders

import androidx.sqlite.SQLiteException
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.PersonSettingDao
import com.raddware.flaremap.core.data.people.PersonSettingEntity
import com.raddware.flaremap.core.data.people.storageFailures
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single

/**
 * [EveningTimeRepository] over `person_setting`: the minute of the day as a number, and no row for none, so it goes
 * with its person and a reset of the app's settings leaves it. A failure of SQLite itself ([SQLiteException]) becomes
 * [AppError.Storage] (ARCH-03); anything else is a programming error and is not caught. A write runs on the
 * [ApplicationScope] (MVI-11).
 */
@Single
internal class RoomEveningTimeRepository(
    private val dao: PersonSettingDao,
    private val applicationScope: ApplicationScope,
) : EveningTimeRepository {
    override fun observe(personId: String): Flow<Outcome<Int?>> = dao.observe(personId, KEY)
        .map { stored -> decoded(stored) }
        .distinctUntilChanged()
        .storageFailures()

    override suspend fun set(personId: String, minuteOfDay: Int?): Outcome<Unit> {
        if (!EveningTimeRules.isValid(minuteOfDay)) return Outcome.Failure(AppError.Invalid)
        return applicationScope.finish {
            try {
                if (dao.personExists(personId)) {
                    store(personId, minuteOfDay)
                    Outcome.Success(Unit)
                } else {
                    Outcome.Failure(AppError.NotFound)
                }
            } catch (_: SQLiteException) {
                Outcome.Failure(AppError.Storage)
            }
        }
    }

    private suspend fun store(personId: String, minuteOfDay: Int?) {
        if (minuteOfDay == null) {
            dao.delete(personId, KEY)
        } else {
            dao.put(PersonSettingEntity(personId, KEY, minuteOfDay.toString()))
        }
    }

    /** The minute in [stored] (`null` for none), or [AppError.Storage] when it is not one (a newer or broken build). */
    private fun decoded(stored: String?): Outcome<Int?> {
        val minute = stored?.toIntOrNull()
        val readable = (stored == null || minute != null) && EveningTimeRules.isValid(minute)
        return if (readable) Outcome.Success(minute) else Outcome.Failure(AppError.Storage)
    }

    private companion object {
        /** The `person_setting` key; it never changes. */
        const val KEY = "evening_minute"
    }
}
