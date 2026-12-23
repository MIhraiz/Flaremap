package com.raddware.flaremap.core.data.opening

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.common.ApplicationScope
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single

@Single
internal class FileDataReset(
    private val pending: PendingReset,
    private val access: DataAccess,
    private val dispatchers: AppDispatchers,
    private val applicationScope: ApplicationScope,
) : DataReset {
    override suspend fun startFresh(mayDelete: (StorageCause) -> Boolean): ResetResult = applicationScope.finish {
        access.whileClosed(ifOpen = ResetResult.DataOpened) {
            // Only an attempt writes it, and none runs while this has the lock.
            val refused = access.state.value as? DataState.Refused
            if (refused != null && mayDelete(refused.cause)) delete() else ResetResult.NotOffered
        }
    }

    private suspend fun delete(): ResetResult = withContext(dispatchers.io) {
        when {
            !pending.begin() -> ResetResult.NothingDeleted
            pending.finish() -> ResetResult.Done
            else -> ResetResult.Unfinished
        }
    }
}
