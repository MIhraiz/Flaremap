package com.raddware.flaremap

/** Between two records in the copied text: a blank line can occur inside a report, so it would not mark the edge. */
private const val RECORD_DIVIDER = "\n\n---\n\n"

/**
 * What the crash record's "Copy" puts on the clipboard (B3; plan step 33): every record of this run in the feed's
 * order, newest first, each as its masked `CrashReport.text()` (ADR 0010, SEC-01), with a line "Repeated N times"
 * after a record that repeated, and a `---` line between records. A pasted debug report, so it is English and not a
 * string resource, like `text()` (main session's calls, 2026-12-05, ADR 0010).
 */
internal fun crashCopyText(records: List<CrashFeedRecord>): String = records.joinToString(RECORD_DIVIDER) { record ->
    val repeated = if (record.count > 1) "\nRepeated ${record.count} times" else ""
    record.report.text() + repeated
}
