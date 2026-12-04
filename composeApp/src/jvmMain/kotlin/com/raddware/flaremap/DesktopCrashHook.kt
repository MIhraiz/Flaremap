package com.raddware.flaremap

import com.raddware.flaremap.core.logging.CrashRecorder
import org.koin.core.annotation.Single

/**
 * Found by the common scan. The JVM's default uncaught-exception handler, which every thread without its own handler
 * reaches. The handler that was the default before is called after the record; when there was none, the JVM's own
 * printing of the trace is not repeated, because that would write unmasked messages (SEC-01, ADR 0008).
 *
 * The process is never ended here, in any build (owner, 2026-12-02: "record, keep running, banner"). After the record,
 * the debug crash banner's sink is told (ADR 0010, decision 3); the crash is handed on whatever either does.
 */
@Single
internal class DesktopCrashHook(private val recorder: CrashRecorder, private val sink: CrashSink) : CrashHook {
    override fun install() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler(RecordingHandler(recorder, sink, previous))
    }

    private class RecordingHandler(
        private val recorder: CrashRecorder,
        private val sink: CrashSink,
        private val previous: Thread.UncaughtExceptionHandler?,
    ) : Thread.UncaughtExceptionHandler {
        override fun uncaughtException(thread: Thread, throwable: Throwable) {
            try {
                // A failed record has nowhere to go; the record is the only report.
                recorder.record(throwable)
            } finally {
                try {
                    sink.tell(throwable)
                } finally {
                    previous?.uncaughtException(thread, throwable)
                }
            }
        }
    }
}
