package com.raddware.flaremap.feature.settings.impl.privacy

import com.raddware.flaremap.core.localization.LanguageSource
import com.raddware.flaremap.core.platform.DeviceLock
import com.raddware.flaremap.core.platform.UnlockResult
import com.raddware.flaremap.feature.settings.impl.settingsStrings
import org.koin.core.annotation.Single

/**
 * The device's own unlock before the lock turns on or off (S528, S761), its prompt giving the reason in the app's
 * language: "Turn on App lock", "Turn off App lock".
 */
@Single
internal class PrivacyUnlock(private val lock: DeviceLock, private val languages: LanguageSource) {
    /** Asks for the unlock to turn the lock [on] or off, and returns what the user did. */
    suspend fun unlock(on: Boolean): UnlockResult {
        val strings = settingsStrings(languages.language.value).privacy
        return lock.unlock(if (on) strings.unlockToTurnOn else strings.unlockToTurnOff)
    }
}
