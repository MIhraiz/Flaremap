package com.raddware.flaremap

import com.raddware.flaremap.core.common.BuildInfo
import com.raddware.flaremap.core.logging.CrashRecorder
import org.koin.core.annotation.Single
import kotlin.system.exitProcess

/** The status a debug build ends with after an uncaught exception. */
private const val CRASH_STATUS = 1

/**
 * Found by the common scan. The JVM's default uncaught-exception handler, which every thread without its own handler
 * reaches. The handler that was the default before is called after the record; when there was none, the JVM's own
 * printing of the trace is not repeated, because that would write unmasked messages (SEC-01, ADR 0008).
 *
 * In a debug build ([BuildInfo.isDebug]) the process then ends, so a crash is fatal and visible even on the event
 * thread, which AWT keeps alive (ADR 0008); whether it stays is pending the owner (plan, section 0, item 13). A release
 * build keeps running as before.
 */
@Single
internal class DesktopCrashHook(private val recorder: CrashRecorder, private val buildInfo: BuildInfo) : CrashHook {
    override fun install() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        val endProcess: (() -> Unit)? = if (buildInfo.isDebug) ({ exitProcess(CRASH_STATUS) }) else null
        Thread.setDefaultUncaughtExceptionHandler(RecordingHandler(recorder, previous, endProcess))
    }
}

/**
 * Records the crash, hands it to [previous], and then calls [endProcess] if there is one, in that order and each even
 * when the step before it threw.
 */
internal class RecordingHandler(
    private val recorder: CrashRecorder,
    private val previous: Thread.UncaughtExceptionHandler?,
    private val endProcess: (() -> Unit)?,
) : Thread.UncaughtExceptionHandler {
    /** Whether this handler ends the process after a crash (a debug build). */
    val endsProcess: Boolean get() = endProcess != null

    override fun uncaughtException(thread: Thread, throwable: Throwable) {
        try {
            // A failed record has nowhere to go: the process is ending, and the record is the only report.
            recorder.record(throwable)
        } finally {
            try {
                previous?.uncaughtException(thread, throwable)
            } finally {
                endProcess?.invoke()
            }
        }
    }
}
