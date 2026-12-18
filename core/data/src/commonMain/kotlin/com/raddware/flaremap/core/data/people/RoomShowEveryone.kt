package com.raddware.flaremap.core.data.people

import androidx.sqlite.SQLiteException
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingDao
import com.raddware.flaremap.core.data.SettingEntity
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.checkin.TransactionRunner
import org.koin.core.annotation.Single

/**
 * [ShowEveryone] over the `person` and `setting` tables: both writes run in one writer transaction on the
 * [ApplicationScope] (MVI-11). A failure of SQLite itself becomes [AppError.Storage] (ARCH-03) and rolls both back;
 * anything else is a programming error and is not caught.
 */
@Single
internal class RoomShowEveryone(
    private val people: PersonEditDao,
    private val settings: SettingDao,
    private val transactions: TransactionRunner,
    private val applicationScope: ApplicationScope,
) : ShowEveryone {
    override suspend fun andStore(key: SettingKey, value: String): Outcome<Unit> = applicationScope.finish {
        try {
            transactions.run {
                people.showEveryone()
                settings.upsert(SettingEntity(key.storedName, value))
                Outcome.Success(Unit)
            }
        } catch (_: SQLiteException) {
            Outcome.Failure(AppError.Storage)
        }
    }
}
