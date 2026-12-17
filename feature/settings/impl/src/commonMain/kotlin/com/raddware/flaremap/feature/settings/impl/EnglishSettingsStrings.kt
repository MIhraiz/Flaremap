package com.raddware.flaremap.feature.settings.impl

import com.raddware.flaremap.core.localization.isolate

/** [SettingsStrings] in English. */
internal object EnglishSettingsStrings : SettingsStrings {
    override val title: String = "Settings"
    override val back: String = "Back"
    override val tryAgain: String = "Try again"
    override val didNotLoad: String = "Couldn't load settings"
    override val didNotUpdate: String = "Settings did not update"
    override val appearance: String = "Appearance"
    override val haptics: String = "Haptics"
    override val about: String = "About"
    override val theme: String = "Theme"
    override val themeSystem: String = "System"
    override val themeLight: String = "Light"
    override val themeDark: String = "Dark"
    override val followsDevice: String = "Follows the device's setting"
    override val language: String = "Language"
    override val languageSystem: String = "System default"
    override val close: String = "Close"
    override val displaySize: String = "Display size"
    override val displaySizeAutomatic: String = "Automatic"
    override val displaySizeAutomaticLine: String = "Compact with a mouse, Default with touch"
    override val displaySizeCompact: String = "Compact"
    override val displaySizeDefault: String = "Default"
    override val motion: String = "Motion"
    override val motionSystem: String = "System"
    override val motionReduced: String = "Reduced"
    override val motionFull: String = "Full"
    override val motionHelper: String =
        "Follows the device's reduce-motion setting; flare mode always reduces motion"
    override val trackers: String = "Trackers"
    override val trackersLine: String = "Trackers that are on appear in the check-in."
    override val trackersDidNotLoad: String = "Couldn't load trackers"
    override val hapticsDidNotTurnOn: String = "Haptics did not turn on"
    override val hapticsDidNotTurnOff: String = "Haptics did not turn off"
    override val appName: String = "Flaremap"
    override val aboutLine: String = "Flaremap is a personal tracker. It is not medical advice and does not diagnose."
    override val licences: String = "Open-source licences"

    override fun didNotChange(setting: String, value: String): String = "$setting did not change to $value"

    override fun trackersOf(person: String): String = "${isolate(person)}'s trackers"

    override fun trackerDidNotTurnOn(tracker: String): String = "$tracker did not turn on"

    override fun trackerDidNotTurnOff(tracker: String): String = "$tracker did not turn off"

    override fun version(version: String): String = "Version $version"
}
