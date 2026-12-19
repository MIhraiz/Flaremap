package com.raddware.flaremap.core.data.inventory

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.storageFailures
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single

/**
 * [DataInventory] over the whole database. A failure of SQLite itself becomes `AppError.Storage` (ARCH-03); anything
 * else is a programming error and is not caught.
 */
@Single
internal class RoomDataInventory(private val dao: DataInventoryDao) : DataInventory {
    override fun observeCounts(): Flow<Outcome<DataCounts>> = dao.observeCounts()
        .map { Outcome.Success(it.toCounts()) }
        .storageFailures()
}
