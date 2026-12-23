package com.raddware.flaremap.feature.settings.impl.choice

import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.feature.settings.impl.SettingsStrings

/** The name of each choice, as the radio rows and the failure toasts say it. */
internal fun ThemeChoice.label(strings: SettingsStrings): String = when (this) {
    ThemeChoice.System -> strings.themeSystem
    ThemeChoice.Light -> strings.themeLight
    ThemeChoice.Dark -> strings.themeDark
}

internal fun DisplaySizeChoice.label(strings: SettingsStrings): String = when (this) {
    DisplaySizeChoice.Automatic -> strings.displaySizeAutomatic
    DisplaySizeChoice.Compact -> strings.displaySizeCompact
    DisplaySizeChoice.Default -> strings.displaySizeDefault
}

internal fun MotionChoice.label(strings: SettingsStrings): String = when (this) {
    MotionChoice.System -> strings.motionSystem
    MotionChoice.Reduced -> strings.motionReduced
    MotionChoice.Full -> strings.motionFull
}

/** A language is named in its own script, the same in every app language (`AppLanguage.ownName`). */
internal fun LanguageChoice.label(strings: SettingsStrings): String = when (this) {
    LanguageChoice.System -> strings.languageSystem
    LanguageChoice.English -> AppLanguage.English.ownName
    LanguageChoice.Arabic -> AppLanguage.Arabic.ownName
}

/** The setting's name and this change's value, for "Theme did not change to Dark". */
internal fun SettingChange.didNotChangeText(strings: SettingsStrings): String = when (this) {
    is SettingChange.Theme -> strings.didNotChange(strings.theme, choice.label(strings))
    is SettingChange.DisplaySize -> strings.didNotChange(strings.displaySize, choice.label(strings))
    is SettingChange.Motion -> strings.didNotChange(strings.motion, choice.label(strings))
    is SettingChange.Language -> strings.didNotChange(strings.language, choice.label(strings))
    is SettingChange.Haptics -> if (on) strings.hapticsDidNotTurnOn else strings.hapticsDidNotTurnOff
    is SettingChange.Logging -> strings.logs.didNotSave
}
