package com.raddware.flaremap.core.data.opening

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.data.AppDatabase
import com.raddware.flaremap.core.data.appDatabase
import org.koin.core.annotation.Single

/** Makes the database that one attempt to open the data uses, which that attempt closes. No gate is around it. */
internal fun interface StartDatabase {
    fun make(): AppDatabase
}

@Single
internal class RoomStartDatabase(private val files: DataFiles, private val dispatchers: AppDispatchers) :
    StartDatabase {
    override fun make(): AppDatabase = appDatabase(files.pathOf(DataFile.Database), dispatchers, BundledSQLiteDriver())
}
