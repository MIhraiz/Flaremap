package com.raddware.flaremap

/** A [CrashSink] that keeps what it is told, and runs [onTell] first so a test can see what had happened by then. */
internal class RecordingCrashSink(private val onTell: () -> Unit = {}) : CrashSink {
    private val told = mutableListOf<Throwable>()

    /** Every failure told so far, oldest first. */
    val failures: List<Throwable> get() = told.toList()

    override fun tell(failure: Throwable) {
        onTell()
        told += failure
    }
}
