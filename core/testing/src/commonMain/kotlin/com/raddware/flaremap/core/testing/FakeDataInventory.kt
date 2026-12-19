package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.inventory.DataCounts
import com.raddware.flaremap.core.data.inventory.DataInventory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/** A [DataInventory] for tests that holds the [counts] it is given and follows their changes. */
public class FakeDataInventory(counts: DataCounts = DataCounts(0, 0, 0, 0, 0, 0)) : DataInventory {
    private val stored = MutableStateFlow(counts)

    /** The counts every collector of [observeCounts] gets. */
    public var counts: DataCounts by stored::value

    /** Makes every later call fail with this error until set back to `null`; a flow emits it once and completes. */
    public var failure: AppError? = null

    override fun observeCounts(): Flow<Outcome<DataCounts>> = flow {
        when (val error = failure) {
            null -> stored.map { Outcome.Success(it) }.collect { emit(it) }
            else -> emit(Outcome.Failure(error))
        }
    }
}
