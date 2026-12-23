package com.raddware.flaremap

import com.raddware.flaremap.core.data.opening.StorageCause
import com.raddware.flaremap.core.localization.isolate
import com.raddware.flaremap.core.localization.pluralEnglish

/** [ShellStrings] in English, with its crash part. */
internal object EnglishShellStrings : ShellStrings, ShellStrings.Crash {
    override val appName: String = "Flaremap"
    override val navToday: String = "Today"
    override val navIllnesses: String = "Illnesses"
    override val navInsights: String = "Insights"
    override val quickLog: String = "Quick log"
    override val quickLogShort: String = "Log"
    override val exitHint: String = "Press Back again to exit"
    override val discardTitle: String = "Discard changes?"
    override val discardBody: String = "Anything you haven't saved will be lost."
    override val keepEditing: String = "Keep editing"
    override val discard: String = "Discard"
    override val closeQuestion: String = "Close"
    override val startError: ShellStrings.StartError = EnglishStartError
    override val crash: ShellStrings.Crash = this
    override val crashOffer: ShellStrings.CrashOffer = EnglishCrashOffer
    override val crashRecordNotDeleted: String =
        "The crash record was not deleted. It is offered again at the next start."
    override val bannerTitle: String = "Something crashed"
    override val details: String = "Details"
    override val dismiss: String = "Dismiss"
    override val recordTitle: String = "Crash record"
    override val recordTitleSeveral: String = "Crash records"
    override val close: String = "Close"
    override val trace: String = "Stack trace"
    override val copy: String = "Copy"
    override val copied: String = "Copied"
    override val copyFailed: String = "Couldn't copy"

    override fun crashCount(count: Int): String = pluralEnglish(count, one = "$count crash", other = "$count crashes")

    override fun repeated(count: Int): String =
        pluralEnglish(count, one = "Repeated $count time", other = "Repeated $count times")
}

/** The crash offer in English (follow-ups design F2; the body shortened to one sentence, S546). */
internal object EnglishCrashOffer : ShellStrings.CrashOffer {
    override val title: String = "Flaremap closed unexpectedly"
    override val bodyPhone: String =
        "A record of the problem is saved on this phone: you can read it before you send anything, " +
            "and Dismiss deletes it."
    override val bodyDesktop: String =
        "A record of the problem is saved on this device: you can read it before you send anything, " +
            "and Dismiss deletes it."
    override val viewReport: String = "View report"
    override val dismiss: String = "Dismiss"
    override val close: String = "Close"
}

/** The start error in English, in the draft's words; those the draft has none for are named in S1185 and S1186. */
internal object EnglishStartError : ShellStrings.StartError {
    override val tryingAgain: String = "Trying again"
    override val saveCopy: String = "Save a copy"
    override val saving: String = "Saving"
    override val updateApp: String = "Update the app"
    override val startFreshLabel: String = "Start fresh"
    override val startFreshHint: String = "Deletes everything stored on this device"
    override val copySaved: String = "Copy saved"
    override val copyNotWritten: String = "Couldn't save the copy"
    override val copyNotWrittenLine: String = "The place you chose can't be written to. Choose another place."
    override val copyNotRead: String = "Couldn't read the data file"
    override val copyNotReadLine: String = "It may be damaged or missing, so no copy was made."
    override val unlockNotConfirmed: String = "Couldn't confirm it's you"
    override val unlockNotConfirmedLine: String = "Unlock your device to continue."
    override val updateNotBuilt: String = "Not built yet"
    override val updateNotBuiltLine: String = "Updating from here isn't built yet."
    override val dismiss: String = "Dismiss"
    override val startFresh: ShellStrings.StartFresh = EnglishStartFresh
    override val report: ShellStrings.ProblemEmail = EnglishProblemEmail

    override fun words(cause: StorageCause): StartErrorWords = when (cause) {
        StorageCause.Damaged -> StartErrorWords(
            title = "Your data file is damaged",
            what = "Flaremap can't read the data on this device. Nothing was sent anywhere.",
            advice = "Save a copy, then report the problem. Start fresh is the last resort.",
        )

        StorageCause.NewerVersion -> StartErrorWords(
            title = "Your data needs a newer version",
            what = "It was saved by a newer version of Flaremap than this one. Nothing was sent anywhere.",
            advice = "Update the app to open it.",
        )

        StorageCause.NoSpace -> StartErrorWords(
            title = "Not enough space",
            what = "Flaremap needs free space on this device to open your data. Nothing was sent anywhere.",
            advice = "Free some space, then try again.",
        )

        StorageCause.InUse -> StartErrorWords(
            title = "Your data is in use",
            what = "Another program is using Flaremap's data. Nothing was sent anywhere.",
            advice = "Close it, then try again.",
        )

        // The words of the question after such a delete, which are true here too (S1193).
        StorageCause.ResetPending -> with(EnglishStartFresh) {
            StartErrorWords(title = unfinishedTitle, what = unfinishedText, advice = deleteBrokeLine)
        }

        // For a library that does not load these are the nearest words of the draft, not its own (S1111, S1185).
        StorageCause.NotKnown, StorageCause.LibraryNotLoaded -> StartErrorWords(
            title = "Couldn't load your data",
            what = "Flaremap couldn't open the data on this device. Nothing was sent anywhere.",
            advice = "Try again. If it keeps failing, save a copy and report the problem.",
        )
    }

    override fun copySavedLine(name: String): String = "${isolate(name)}. It holds your data, so keep it private."
}

/** The question "Start fresh?" in English. */
internal object EnglishStartFresh : ShellStrings.StartFresh {
    override val title: String = "Start fresh?"
    override val text: String =
        "This deletes everything Flaremap stores on this device: people, illnesses, entries and settings. " +
            "It can't be undone. Files you saved or exported are not deleted."
    override val saveCopyFirst: String = "Save a copy first, so the data file isn't lost."
    override val copyWasSaved: String = "A copy was saved. You can still cancel."
    override val copyWasSavedBefore: String = "A copy was saved."
    override val understood: String = "I understand everything will be deleted"
    override val cancel: String = "Cancel"
    override val deleteEverything: String = "Delete everything"
    override val deleting: String = "Deleting"
    override val nothingDeleted: String = "Nothing was deleted"
    override val nothingDeletedLine: String = "Your data is as it was."
    override val deleteBroke: String = "Couldn't delete everything"
    override val deleteBrokeLine: String = "Some of your data may still be on this device. Try again."
    override val unfinishedTitle: String = "Couldn't finish deleting"
    override val unfinishedText: String = "Flaremap will finish deleting by itself, now or the next time it opens."
    override val close: String = "Close"
}

/** "Report a problem" in English. */
internal object EnglishProblemEmail : ShellStrings.ProblemEmail {
    override val title: String = "Report a problem"
    override val text: String =
        "This opens your email app with the message below. Nothing is sent until you send it."
    override val to: String = "To"
    override val subject: String = "Subject"
    override val message: String = "Message"
    override val isMasked: String =
        "No health data or notes are included. Numbers, emails and paths are hidden."
    override val openEmail: String = "Open email"
    override val copy: String = "Copy"
    override val copied: String = "Copied"
    override val copyFailed: String = "Couldn't copy"
    override val close: String = "Close"

    override fun noMailApp(address: String): String =
        "No email app found. Copy the message and send it to ${isolate(address)}."
}
