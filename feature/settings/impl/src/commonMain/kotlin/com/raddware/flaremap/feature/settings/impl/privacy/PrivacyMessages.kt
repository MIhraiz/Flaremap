package com.raddware.flaremap.feature.settings.impl.privacy

import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LocalizedText
import com.raddware.flaremap.feature.settings.impl.SettingsStrings
import com.raddware.flaremap.feature.settings.impl.settingsStrings

/**
 * The toast text of a change that was not stored: "App lock did not turn on", "Lock after did not change to 5 min",
 * "Mask the app preview did not turn off", "Noor was not hidden".
 */
internal data class PrivacyDidNotChange(val change: PrivacyChange) : LocalizedText {
    override fun resolve(language: AppLanguage): String {
        val strings = settingsStrings(language)
        val privacy = strings.privacy
        return when (change) {
            is PrivacyChange.Lock -> privacy.switchText(privacy.appLock, change.on)

            is PrivacyChange.Timeout -> strings.didNotChange(privacy.lockAfter, change.timeout.label(privacy))

            is PrivacyChange.Mask -> privacy.switchText(privacy.maskPreview, change.on)

            is PrivacyChange.Hide ->
                if (change.hidden) privacy.personNotHidden(change.name) else privacy.personNotShown(change.name)
        }
    }
}

/** The toast texts of the device's unlock that cannot be used (owner, 2026-12-18, S766). */
internal enum class PrivacyMessage : LocalizedText {
    /** The device has no screen lock: "No screen lock on this device". */
    NoScreenLock,

    /** The device has no lock the app can use: "App lock is not available on this device". */
    LockNotAvailable,
    ;

    override fun resolve(language: AppLanguage): String = when (this) {
        NoScreenLock -> settingsStrings(language).privacy.noScreenLock
        LockNotAvailable -> settingsStrings(language).privacy.lockNotAvailableToast
    }
}

/** The chip's text of this timeout. */
internal fun LockTimeout.label(strings: SettingsStrings.Privacy): String = when (this) {
    LockTimeout.AtOnce -> strings.lockAtOnce
    LockTimeout.OneMinute -> strings.lockOneMinute
    LockTimeout.FiveMinutes -> strings.lockFiveMinutes
    LockTimeout.FifteenMinutes -> strings.lockFifteenMinutes
}

private fun SettingsStrings.Privacy.switchText(setting: String, on: Boolean) =
    if (on) switchDidNotTurnOn(setting) else switchDidNotTurnOff(setting)
