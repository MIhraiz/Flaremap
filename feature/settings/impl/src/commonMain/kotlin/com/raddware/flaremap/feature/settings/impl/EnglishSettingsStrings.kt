package com.raddware.flaremap.feature.settings.impl

import com.raddware.flaremap.core.localization.groupedNumber
import com.raddware.flaremap.core.localization.isolate
import com.raddware.flaremap.core.localization.pluralEnglish

/** The end of the lock-off dialog's line, after who will show again. */
private const val SHOW_AGAIN = "will show again in the switcher and on Today."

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
    override val privacy: SettingsStrings.Privacy = EnglishPrivacy
    override val stored: SettingsStrings.Stored = EnglishStored
    override val appName: String = "Flaremap"
    override val aboutLine: String = "Flaremap is a personal tracker. It is not medical advice and does not diagnose."
    override val licences: String = "Open-source licences"

    override fun didNotChange(setting: String, value: String): String = "$setting did not change to $value"

    override fun trackersOf(person: String): String = "${isolate(person)}'s trackers"

    override fun trackerDidNotTurnOn(tracker: String): String = "$tracker did not turn on"

    override fun trackerDidNotTurnOff(tracker: String): String = "$tracker did not turn off"

    override fun version(version: String): String = "Version $version"
}

/** [SettingsStrings.Privacy] in English. */
private object EnglishPrivacy : SettingsStrings.Privacy {
    override val title: String = "Privacy and lock"
    override val lockOn: String = "Lock on"
    override val lockOff: String = "Lock off"
    override val appLock: String = "App lock"
    override val appLockLine: String = "The device's own unlock"
    override val lockAfter: String = "Lock after"
    override val lockAtOnce: String = "At once"
    override val lockOneMinute: String = "1 min"
    override val lockFiveMinutes: String = "5 min"
    override val lockFifteenMinutes: String = "15 min"
    override val maskPreview: String = "Mask the app preview"
    override val maskLineScreenshots: String = "Hides Flaremap in the app switcher and blocks screenshots"
    override val maskLineSwitcher: String = "Hides Flaremap in the app switcher"
    override val hiddenPeople: String = "Hidden people"
    override val hiddenPeopleLine: String = "Hidden people show only after unlocking."
    override val hidden: String = "Hidden"
    override val lockNotAvailable: String = "App lock is not available on this device."
    override val lockNoCredential: String = "Set a screen lock on this device to use App lock."
    override val privacyDidNotLoad: String = "Couldn't load privacy settings"
    override val lockOffTitle: String = "Turn off the lock?"
    override val turnOffLock: String = "Turn off lock"
    override val keepLockOn: String = "Keep lock on"
    override val unlockToTurnOn: String = "Turn on App lock"
    override val unlockToTurnOff: String = "Turn off App lock"
    override val noScreenLock: String = "No screen lock on this device"
    override val lockNotAvailableToast: String = "App lock is not available on this device"

    override fun lockOffOne(person: String): String = "${isolate(person)} $SHOW_AGAIN"

    override fun lockOffTwo(first: String, second: String): String =
        "${isolate(first)} and ${isolate(second)} $SHOW_AGAIN"

    override fun lockOffMany(count: Int): String =
        pluralEnglish(count, one = "$count person $SHOW_AGAIN", other = "$count people $SHOW_AGAIN")

    override fun switchDidNotTurnOn(setting: String): String = "$setting did not turn on"

    override fun switchDidNotTurnOff(setting: String): String = "$setting did not turn off"

    override fun personNotHidden(person: String): String = "${isolate(person)} was not hidden"

    override fun personNotShown(person: String): String = "${isolate(person)} was not shown"
}

/** [SettingsStrings.Stored] in English. */
private object EnglishStored : SettingsStrings.Stored {
    override val title: String = "What is stored"
    override val people: String = "People"
    override val illnesses: String = "Illnesses"
    override val checkIns: String = "Check-ins"
    override val meals: String = "Meals"
    override val sleep: String = "Sleep"
    override val treatments: String = "Treatments"
    override val onPhoneOnly: String = "Stored only on this phone. It is not part of any cloud backup."
    override val onPhoneAndItsBackups: String =
        "Stored on this iPhone. It is included in your iCloud or computer backup if you use one."
    override val onComputerAndItsBackups: String =
        "Stored on this computer. It can be included in your computer's backup if you use one."
    override val export: String = "Export everything"
    override val exportFormat: String = "The export is one ZIP file with a JSON file and a set of CSV files."
    override val exportNotAvailable: String = "Saving an export is not available on this device."
    override val exportFailed: String = "The export didn't finish."
    override val exportFailedToast: String = "The export didn't finish"
    override val exportSaved: String = "Export saved"
    override val didNotLoad: String = "Couldn't load what is stored"
    override val didNotUpdate: String = "The counts did not update"

    override fun exporting(done: Int, total: Int): String {
        val progress = "Exporting ${groupedNumber(done)} of ${groupedNumber(total)}"
        return pluralEnglish(total, one = "$progress record", other = "$progress records")
    }
}
