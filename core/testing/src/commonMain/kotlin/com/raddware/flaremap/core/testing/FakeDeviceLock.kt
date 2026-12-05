package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.platform.DeviceLock
import com.raddware.flaremap.core.platform.LockAvailability
import com.raddware.flaremap.core.platform.UnlockResult

/**
 * [DeviceLock] for tests. Where the lock is [LockAvailability.Available], [unlock] answers [nextUnlock] and records
 * the reason; otherwise it answers the matching result and shows no prompt. Not thread-safe.
 */
public class FakeDeviceLock(public var availability: LockAvailability = LockAvailability.Available) : DeviceLock {
    private val recorded = mutableListOf<String>()

    /** What the user does at the next prompt. */
    public var nextUnlock: UnlockResult = UnlockResult.Unlocked

    /** The reason of every prompt shown so far, oldest first. */
    public val reasons: List<String> get() = recorded.toList()

    override suspend fun availability(): LockAvailability = availability

    override suspend fun unlock(reason: String): UnlockResult = when (availability) {
        LockAvailability.Available -> {
            recorded += reason
            nextUnlock
        }

        LockAvailability.NoCredential -> UnlockResult.NoCredential

        LockAvailability.NotAvailable -> UnlockResult.NotAvailable
    }
}
