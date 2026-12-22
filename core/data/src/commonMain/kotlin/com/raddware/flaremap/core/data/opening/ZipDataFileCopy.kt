package com.raddware.flaremap.core.data.opening

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.data.inventory.ExportedFile
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single

@Single
internal class ZipDataFileCopy(
    private val zips: DataZips,
    private val access: DataAccess,
    private val dispatchers: AppDispatchers,
    private val applicationScope: ApplicationScope,
) : DataFileCopy {
    override suspend fun <T> copy(save: suspend (ExportedFile) -> T): CopyResult<T> = applicationScope.finish {
        access.whileClosed<CopyResult<T>>(ifOpen = CopyResult.DataOpened) {
            val zip = withContext(dispatchers.io) { zips.current() }
            if (zip == null) {
                CopyResult.Unreadable
            } else {
                val answer = save(ExportedFile(zip.name, zip::writeTo))
                CopyResult.Asked(answer, zip.sourceFailed)
            }
        }
    }
}
