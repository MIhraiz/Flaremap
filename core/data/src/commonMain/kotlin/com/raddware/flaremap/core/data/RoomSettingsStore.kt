package com.raddware.flaremap.core.data

import androidx.sqlite.SQLiteException
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single

/**
 * [SettingsStore] over the `setting` table. A failure of SQLite itself ([SQLiteException], the error type of the
 * SQLite driver API) becomes [AppError.Storage] (ARCH-03); anything else is a programming error and is not caught.
 * A write runs on the [ApplicationScope], so it finishes when the screen that asked for it leaves (MVI-11).
 */
@Single
internal class RoomSettingsStore(private val dao: SettingDao, private val applicationScope: ApplicationScope) :
    SettingsStore {
    override fun observe(key: SettingKey): Flow<Outcome<String?>> = dao.observe(key.storedName)
        .map<String?, Outcome<String?>> { Outcome.Success(it) }
        .catch { error ->
            if (error !is SQLiteException) throw error
            emit(Outcome.Failure(AppError.Storage))
        }

    override suspend fun put(key: SettingKey, value: String?): Outcome<Unit> = applicationScope.finish {
        try {
            if (value == null) dao.delete(key.storedName) else dao.upsert(SettingEntity(key.storedName, value))
            Outcome.Success(Unit)
        } catch (_: SQLiteException) {
            Outcome.Failure(AppError.Storage)
        }
    }
}
