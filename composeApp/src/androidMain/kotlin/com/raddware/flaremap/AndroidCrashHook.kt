package com.raddware.flaremap

import com.raddware.flaremap.core.logging.CrashRecorder
import org.koin.core.annotation.Single

/**
 * Found by the common scan. The default uncaught-exception handler of the process's threads. The handler that was
 * the default before, the platform's own on Android, is called after the record, so the system still ends the
 * process and shows the crash (ADR 0008).
 */
@Single
internal class AndroidCrashHook(private val recorder: CrashRecorder) : CrashHook {
    override fun install() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler(RecordingHandler(recorder, previous))
    }

    private class RecordingHandler(
        private val recorder: CrashRecorder,
        private val previous: Thread.UncaughtExceptionHandler?,
    ) : Thread.UncaughtExceptionHandler {
        override fun uncaughtException(thread: Thread, throwable: Throwable) {
            try {
                // A failed record has nowhere to go: the process is ending, and the record is the only report.
                recorder.record(throwable)
            } finally {
                previous?.uncaughtException(thread, throwable)
            }
        }
    }
}
