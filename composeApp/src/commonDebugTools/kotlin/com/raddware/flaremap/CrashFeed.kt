package com.raddware.flaremap

import com.raddware.flaremap.core.common.BuildInfo
import com.raddware.flaremap.core.logging.AppLogger
import com.raddware.flaremap.core.logging.CrashReport
import com.raddware.flaremap.core.logging.CrashReportBuilder
import com.raddware.flaremap.core.logging.LogEvent
import com.raddware.flaremap.core.logging.LogTag
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.koin.core.annotation.Single
import kotlin.coroutines.cancellation.CancellationException

/** At most this many records are kept; the oldest goes first (ADR 0008: nothing is kept without a bound). */
internal const val MAX_CRASH_RECORDS: Int = 20

/** One masked report and how many times it came in a row. */
internal data class CrashFeedRecord(val report: CrashReport, val count: Int = 1)

/** What the feed logs; no user data (SEC-01). */
internal enum class CrashFeedEvent : LogEvent {
    /** A failure's report could not be built, so it was not kept. */
    RecordDropped,
}

/**
 * The debug crash banner's list for this run (ADR 0010, decision 3), newest first. Each failure is turned into a masked
 * report on the calling thread and added in one atomic update, without `dispatch`, because the callers are the crash
 * thread and whichever thread a Store runs on. A report whose exceptions equal the newest one's is counted on that
 * record instead of added, so a crash on every frame cannot flood it; at most [MAX_CRASH_RECORDS] are kept.
 *
 * It keeps nothing unless [BuildInfo.isDebug]. It is a named last-resort boundary (owner, 2026-12-04; KT-08): reading a
 * throwable's message or cause can throw anything, so a report that cannot be built is dropped and logged without its
 * cause, which would be read again; a `CancellationException` from that work is passed on (KT-04).
 */
@Single
internal class CrashFeed(
    private val reportBuilder: CrashReportBuilder,
    private val buildInfo: BuildInfo,
    private val logger: AppLogger,
) : CrashSink {
    private val kept = MutableStateFlow<List<CrashFeedRecord>>(emptyList())

    val records: StateFlow<List<CrashFeedRecord>> = kept.asStateFlow()

    override fun tell(failure: Throwable) {
        if (!buildInfo.isDebug) return
        // Built before the update, whose lambda may run more than once.
        runCatching { reportBuilder.reportOf(failure) }.fold(
            onSuccess = { report -> kept.update { records -> records.adding(report) } },
            onFailure = { broken ->
                if (broken is CancellationException) throw broken
                logger.warn(LogTag.App, CrashFeedEvent.RecordDropped)
            },
        )
    }

    private fun List<CrashFeedRecord>.adding(report: CrashReport): List<CrashFeedRecord> {
        val newest = firstOrNull()
        return if (newest != null && newest.report.exceptions == report.exceptions) {
            listOf(newest.copy(count = newest.count + 1)) + drop(1)
        } else {
            (listOf(CrashFeedRecord(report)) + this).take(MAX_CRASH_RECORDS)
        }
    }
}
