package com.raddware.flaremap

import com.raddware.flaremap.core.platform.DeviceLock
import com.raddware.flaremap.core.platform.LockAvailability
import com.raddware.flaremap.core.platform.UnlockResult
import org.koin.core.annotation.Single

/**
 * Found by the common scan. For now the desktop cannot lock: the OS unlock (S527) waits for the desktop-lock ADR and
 * the owner's approval, and this class keeps the Koin graph whole meanwhile (S760, S770). That work replaces it.
 */
@Single
internal class DesktopDeviceLock : DeviceLock {
    override suspend fun availability(): LockAvailability = LockAvailability.NotAvailable

    override suspend fun unlock(reason: String): UnlockResult = UnlockResult.NotAvailable
}
