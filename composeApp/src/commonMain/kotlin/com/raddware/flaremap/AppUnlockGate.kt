package com.raddware.flaremap

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.platform.DeviceLock
import com.raddware.flaremap.core.platform.LockAvailability
import com.raddware.flaremap.core.platform.UnlockGate
import com.raddware.flaremap.core.platform.UnlockResult
import kotlinx.coroutines.flow.first
import org.koin.core.annotation.Single

/**
 * The stored text of [SettingKey.LockOn] that is App lock on; anything else, or nothing, is off (S775). The settings
 * feature writes it with its own constant, which `:composeApp` cannot see; each side's test holds its literal
 * (`AppUnlockGateTest` here, `LockTimeoutTest` in the feature), as for [MASK_SCREENS_ON].
 */
internal const val APP_LOCK_ON: String = "on"

/** Found by the common scan. Reads the setting for each question, so a lock just turned on counts (S874). */
@Single
internal class AppUnlockGate(private val settings: SettingsStore, private val lock: DeviceLock) : UnlockGate {
    override suspend fun ask(reason: String): UnlockResult? =
        when (val locked = settings.observe(SettingKey.LockOn).first()) {
            is Outcome.Failure -> null
            is Outcome.Success -> if (locked.value == APP_LOCK_ON) lock.unlock(reason) else UnlockResult.Unlocked
        }

    override suspend fun askDevice(reason: String): UnlockResult = when (lock.availability()) {
        LockAvailability.Available -> lock.unlock(reason)
        LockAvailability.NoCredential, LockAvailability.NotAvailable -> UnlockResult.Unlocked
    }
}
