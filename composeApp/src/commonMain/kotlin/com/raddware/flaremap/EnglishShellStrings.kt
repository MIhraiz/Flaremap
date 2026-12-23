package com.raddware.flaremap

import com.raddware.flaremap.core.localization.pluralEnglish

/** [ShellStrings] in English, with its start error and crash parts. */
internal object EnglishShellStrings : ShellStrings, ShellStrings.StartError, ShellStrings.Crash {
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
    override val startDidNotLoad: String = "Couldn't load your data"
    override val startError: ShellStrings.StartError = this
    override val saveCopy: String = "Save a copy"
    override val deleteEverything: String = "Delete everything"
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
