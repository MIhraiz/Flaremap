package com.raddware.flaremap.feature.settings.impl

import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LocalizedText
import com.raddware.flaremap.feature.settings.impl.choice.SettingChange
import com.raddware.flaremap.feature.settings.impl.choice.didNotChangeText

/** The texts of the settings toasts that are the same each time, resolved when drawn (ADR 0011 amendment, L10N-05). */
internal enum class SettingsMessage : LocalizedText {
    DidNotUpdate,
    TryAgain,
    ;

    override fun resolve(language: AppLanguage): String = when (this) {
        DidNotUpdate -> settingsStrings(language).didNotUpdate
        TryAgain -> settingsStrings(language).tryAgain
    }
}

/** The toast text of a save that failed: "Theme did not change to Dark", "Haptics did not turn off". */
internal data class SettingDidNotChange(val change: SettingChange) : LocalizedText {
    override fun resolve(language: AppLanguage): String = change.didNotChangeText(settingsStrings(language))
}
