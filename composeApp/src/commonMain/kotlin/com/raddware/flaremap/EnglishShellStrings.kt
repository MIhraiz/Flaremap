package com.raddware.flaremap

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
    override val crash: ShellStrings.Crash = this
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
