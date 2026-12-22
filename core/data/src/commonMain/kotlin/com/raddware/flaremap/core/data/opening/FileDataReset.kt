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
    override suspend fun startFresh(): ResetResult = applicationScope.finish {
        access.whileClosed(ifOpen = ResetResult.DataOpened) {
            withContext(dispatchers.io) {
                when {
                    !pending.begin() -> ResetResult.NothingDeleted
                    pending.finish() -> ResetResult.Done
                    else -> ResetResult.Unfinished
                }
            }
        }
    }
}
