package com.raddware.flaremap.feature.settings.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.raddware.flaremap.core.designsystem.LocalAppLanguage
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.pick

/**
 * The texts of `feature:settings` (ADR 0012, L10N-02): the Settings list, Appearance and About. The names of the
 * languages are not here: each is written in its own script, the same in every language (`AppLanguage.ownName`).
 */
public interface SettingsStrings {
    /** The list's title and top bar. */
    public val title: String

    /** The top bar's Back, spoken. */
    public val back: String

    /** The failure's action; also the toasts' action. */
    public val tryAgain: String

    /** A screen's own failure: nothing is shown. */
    public val didNotLoad: String

    /** The toast when the settings stop loading while they are shown. */
    public val didNotUpdate: String

    /** The list's row and Appearance's title. */
    public val appearance: String

    /** The list's switch. */
    public val haptics: String

    /** The list's row and About's title. */
    public val about: String

    /** Appearance's first group, and the name in the toast "Theme did not change to Dark". */
    public val theme: String
    public val themeSystem: String
    public val themeLight: String
    public val themeDark: String

    /** The line under a System choice: it follows the device. */
    public val followsDevice: String

    /** Appearance's language row, its sheet's title and the name in the toast. */
    public val language: String

    /** The sheet's first choice: the device's language. */
    public val languageSystem: String

    /** The sheet's Close, spoken. */
    public val close: String

    /** Appearance's second group, and the name in its toast. */
    public val displaySize: String
    public val displaySizeAutomatic: String

    /** The line under Automatic. */
    public val displaySizeAutomaticLine: String
    public val displaySizeCompact: String
    public val displaySizeDefault: String

    /** Appearance's third group, and the name in its toast. */
    public val motion: String
    public val motionSystem: String
    public val motionReduced: String
    public val motionFull: String

    /** The line under the Motion group. */
    public val motionHelper: String

    /** The list's row, and the top bar when no person is shown. */
    public val trackers: String

    /** Trackers' top bar, for example "Sam's trackers"; [person] is a name the user wrote. */
    public fun trackersOf(person: String): String

    /** The line under Trackers' top bar. */
    public val trackersLine: String

    /** Trackers' own failure: nothing is shown. */
    public val trackersDidNotLoad: String

    /** The toast when a tracker's switch did not turn on, for example "Stress did not turn on". */
    public fun trackerDidNotTurnOn(tracker: String): String

    /** The toast when a tracker's switch did not turn off. */
    public fun trackerDidNotTurnOff(tracker: String): String

    /** The toast when a choice did not save, for example "Theme did not change to Dark". */
    public fun didNotChange(setting: String, value: String): String

    /** The toast when the Haptics switch did not turn on. */
    public val hapticsDidNotTurnOn: String

    /** The toast when the Haptics switch did not turn off. */
    public val hapticsDidNotTurnOff: String

    /** About's name line. */
    public val appName: String

    /** About's version line, for example "Version 1.2.3". */
    public fun version(version: String): String

    /** About's not-medical-advice line. */
    public val aboutLine: String

    /** About's button. */
    public val licences: String
}

/** This module's texts in [language]. */
public fun settingsStrings(language: AppLanguage): SettingsStrings =
    language.pick(english = EnglishSettingsStrings, arabic = ArabicSettingsStrings)

/** This module's texts in the language the theme provides. */
@Composable
@ReadOnlyComposable
internal fun currentSettingsStrings(): SettingsStrings = settingsStrings(LocalAppLanguage.current)
