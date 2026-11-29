package com.raddware.flaremap

import com.raddware.flaremap.core.logging.CrashRecorder
import org.koin.core.annotation.Single
import kotlin.native.getUnhandledExceptionHook
import kotlin.native.setUnhandledExceptionHook
import kotlin.native.terminateWithUnhandledException

/**
 * Found by the common scan. Kotlin/Native's unhandled-exception hook, which an uncaught Kotlin exception reaches
 * (not Swift or Objective-C exceptions, nor signals; ADR 0008). The hook that was set before is called after the
 * record; when there was none, the app ends as it would without a hook, through `terminateWithUnhandledException`,
 * because a hook that returns does not end it. The hook API needs `ExperimentalNativeApi`, opted in for the iOS
 * compilations of this module by `flaremap.composeApp` (owner, 2026-11-28; KT-02).
 */
@Single
internal class IosCrashHook(private val recorder: CrashRecorder) : CrashHook {
    override fun install() {
        setUnhandledExceptionHook(RecordingHook(recorder, getUnhandledExceptionHook()))
    }

    private class RecordingHook(private val recorder: CrashRecorder, private val previous: ((Throwable) -> Unit)?) :
        (Throwable) -> Unit {
        override fun invoke(throwable: Throwable) {
            try {
                // A failed record has nowhere to go: the process is ending, and the record is the only report.
                recorder.record(throwable)
            } finally {
                if (previous != null) previous.invoke(throwable) else terminateWithUnhandledException(throwable)
            }
        }
    }
}
