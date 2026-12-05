package com.raddware.flaremap.core.data.people

import androidx.sqlite.SQLiteException
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingDao
import com.raddware.flaremap.core.data.SettingEntity
import com.raddware.flaremap.core.data.SettingKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import org.koin.core.annotation.Single

/**
 * [ActivePerson] from the [SettingKey.ActivePerson] setting and the `person` table, chosen by
 * [PersonRules.activePerson]. The setting keeps a deleted person's id; the rule then falls back to the first person.
 */
@Single
internal class RoomActivePerson(
    private val people: PersonDao,
    private val settings: SettingDao,
    private val applicationScope: ApplicationScope,
) : ActivePerson {
    override fun observe(): Flow<Outcome<Person?>> =
        combine(people.observeAll(), settings.observe(SettingKey.ActivePerson.storedName)) { rows, selectedId ->
            when (val all = rows.toPeopleOutcome()) {
                is Outcome.Success -> Outcome.Success(PersonRules.activePerson(all.value, selectedId))
                is Outcome.Failure -> all
            }
        }
            .distinctUntilChanged()
            .storageFailures()

    override suspend fun select(personId: String): Outcome<Unit> = applicationScope.finish {
        try {
            if (people.exists(personId)) {
                settings.upsert(SettingEntity(SettingKey.ActivePerson.storedName, personId))
                Outcome.Success(Unit)
            } else {
                Outcome.Failure(AppError.NotFound)
            }
        } catch (_: SQLiteException) {
            Outcome.Failure(AppError.Storage)
        }
    }
}
