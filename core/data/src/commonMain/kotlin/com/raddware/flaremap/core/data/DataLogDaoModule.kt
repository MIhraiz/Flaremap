package com.raddware.flaremap.core.data

import com.raddware.flaremap.core.data.flare.FlareDao
import com.raddware.flaremap.core.data.inventory.DataInventoryDao
import com.raddware.flaremap.core.data.people.PersonSettingDao
import com.raddware.flaremap.core.data.sleep.SleepDao
import com.raddware.flaremap.core.data.treatments.TreatmentDao
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

/** The DAO definitions of [DataModule] for logs, flare, person settings and the inventory of what is stored. */
@Module
public class DataLogDaoModule {
    @Single
    internal fun personSettingDao(database: AppDatabase): PersonSettingDao = database.personSettingDao()

    @Single
    internal fun sleepDao(database: AppDatabase): SleepDao = database.sleepDao()

    @Single
    internal fun treatmentDao(database: AppDatabase): TreatmentDao = database.treatmentDao()

    @Single
    internal fun flareDao(database: AppDatabase): FlareDao = database.flareDao()

    @Single
    internal fun dataInventoryDao(database: AppDatabase): DataInventoryDao = database.dataInventoryDao()
}
