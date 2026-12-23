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

    /** Privacy and lock's texts. */
    public val privacy: Privacy

    /** What is stored's texts. */
    public val stored: Stored

    /** Logs and reports' texts. */
    public val logs: Logs

    /** About's name line. */
    public val appName: String

    /** About's version line, for example "Version 1.2.3". */
    public fun version(version: String): String

    /** About's not-medical-advice line. */
    public val aboutLine: String

    /** About's button. */
    public val licences: String

    /** The part for What is stored (SPEC I3). */
    public interface Stored {
        /** The list's row and the screen's title. */
        public val title: String

        /** The rows, one for each kind of record. */
        public val people: String
        public val illnesses: String
        public val checkIns: String
        public val meals: String
        public val sleep: String
        public val treatments: String

        /** Where the data is, on Android (16-b7). */
        public val onPhoneOnly: String

        /** Where the data is, on an iPhone (16-b7). */
        public val onPhoneAndItsBackups: String

        /** Where the data is, on desktop (16-b7). */
        public val onComputerAndItsBackups: String

        /** The export's button, and the reason the device's unlock prompt gives (S874). */
        public val export: String

        /** What an export is, under its button (S898). */
        public val exportFormat: String

        /** The note in the button's place where files cannot be saved (S886). */
        public val exportNotAvailable: String

        /** The note of an export that did not finish, over "Try again". */
        public val exportFailed: String

        /** The same failure as a toast, once the screen was left (S944). */
        public val exportFailedToast: String

        /** The toast of an export that was saved. */
        public val exportSaved: String

        /** The message when the counts did not load. */
        public val didNotLoad: String

        /** The toast when the counts stopped loading while they are shown. */
        public val didNotUpdate: String

        /** How far an export is: [done] of [total] stored records read. */
        public fun exporting(done: Int, total: Int): String
    }

    /** The part for Logs and reports (follow-ups F2). */
    public interface Logs {
        /** The list's row and the screen's title. */
        public val title: String

        /** The list's value of the row while the log is on, and while it is off (S526). */
        public val rowOn: String
        public val rowOff: String

        /** The log's switch and the line under it in each position. */
        public val keepLog: String
        public val keepLogOn: String
        public val keepLogOff: String

        /** The toast when the switch did not save. */
        public val didNotSave: String

        /** The row that opens the preview, also the preview's title, and the line under the row. */
        public val reportProblem: String
        public val reportProblemLine: String

        /** The row that deletes the log, also the dialog's button, and the line under the row. */
        public val deleteLog: String
        public val deleteLogLine: String

        /** The dialog that asks before the log is deleted. */
        public val deleteTitle: String
        public val deleteBody: String
        public val cancel: String

        /** The toasts after the log was deleted, or was not. */
        public val logDeleted: String
        public val logNotDeleted: String

        /** The last line of the screen. */
        public val footer: String

        /** The preview: the line under its title and its labels. */
        public val previewLine: String
        public val to: String
        public val subject: String
        public val message: String
        public val attachedFile: String

        /** What "Open email" does, on a phone and on the desktop. */
        public val opensMail: String
        public val savesThenMail: String
        public val openEmail: String

        /** The preview with nothing to share, and with a log that cannot be read. */
        public val empty: String
        public val unreadable: String

        /** The preview's banner when the report file was not written. */
        public val reportNotSaved: String

        /** The banner without a mail app: its title, its line on a phone and on the desktop, its actions (S524). */
        public val noMailApp: String
        public val noMailAppPhone: String
        public val noMailAppDesktop: String
        public val copyAddress: String
        public val shareReport: String

        /** The banner's Dismiss, spoken. */
        public val dismiss: String

        /** The toasts of "Copy address". */
        public val addressCopied: String
        public val copyFailed: String
    }

    /** The part for Privacy and lock (SPEC I1; follow-ups F3). */
    public interface Privacy {
        /** The list's row and the screen's title. */
        public val title: String

        /** The list's value of the Privacy and lock row while the lock is on. */
        public val lockOn: String

        /** The list's value of the Privacy and lock row while the lock is off. */
        public val lockOff: String

        /** The lock's switch, and the name in its toasts. */
        public val appLock: String

        /** The line under the lock's switch, the same on every platform (owner, 2026-12-18, S764). */
        public val appLockLine: String

        /** The label over the timeout's chips, and the name in its toast. */
        public val lockAfter: String
        public val lockAtOnce: String
        public val lockOneMinute: String
        public val lockFiveMinutes: String
        public val lockFifteenMinutes: String

        /** The masking switch, and the name in its toasts. */
        public val maskPreview: String

        /** The line under the masking switch where screenshots are blocked too (Android; owner, 16-b6). */
        public val maskLineScreenshots: String

        /** The line under the masking switch where only the app switcher's preview is hidden (iOS; owner, 16-b6). */
        public val maskLineSwitcher: String

        /** The hidden people's heading, the line under it and the mark of a hidden person. */
        public val hiddenPeople: String
        public val hiddenPeopleLine: String
        public val hidden: String

        /** The note in place of the lock's switch where the device has no lock the app can use. */
        public val lockNotAvailable: String

        /** The note in place of the lock's switch where no screen lock is set (owner, 2026-12-18, S763). */
        public val lockNoCredential: String

        /** Privacy and lock's own failure: nothing is shown. */
        public val privacyDidNotLoad: String

        /** The lock-off dialog's title, its two buttons. */
        public val lockOffTitle: String
        public val turnOffLock: String
        public val keepLockOn: String

        /** The dialog's line with one hidden person; [person] is a name the user wrote. */
        public fun lockOffOne(person: String): String

        /** The dialog's line with two hidden people. */
        public fun lockOffTwo(first: String, second: String): String

        /** The dialog's line with three or more hidden people, as a count (owner, 2026-12-18, S765). */
        public fun lockOffMany(count: Int): String

        /** The reason the device's own prompt shows when the lock is turned on, and when it is turned off. */
        public val unlockToTurnOn: String
        public val unlockToTurnOff: String

        /** The toasts when the device unlock answers that there is no screen lock, or no lock at all (S766). */
        public val noScreenLock: String
        public val lockNotAvailableToast: String

        /** The toast when a switch did not turn on, for example "App lock did not turn on". */
        public fun switchDidNotTurnOn(setting: String): String

        /** The toast when a switch did not turn off. */
        public fun switchDidNotTurnOff(setting: String): String

        /** The toasts when a person was not hidden, or not shown again. */
        public fun personNotHidden(person: String): String
        public fun personNotShown(person: String): String
    }
}

/** This module's texts in [language]. */
public fun settingsStrings(language: AppLanguage): SettingsStrings =
    language.pick(english = EnglishSettingsStrings, arabic = ArabicSettingsStrings)

/** This module's texts in the language the theme provides. */
@Composable
@ReadOnlyComposable
internal fun currentSettingsStrings(): SettingsStrings = settingsStrings(LocalAppLanguage.current)
