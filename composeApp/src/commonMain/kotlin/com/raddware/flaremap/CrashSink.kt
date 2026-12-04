package com.raddware.flaremap

/**
 * Told of each failure the debug crash banner shows (ADR 0010, decision 3): a crash, by `DesktopCrashHook`, and a
 * failure a Store caught, by its reporter, each after its own record or log line, and nothing else. Always in the
 * graph: the debug-tools directory holds the feed, the directory compiled in its place a sink that does nothing.
 *
 * It returns normally on the crash path, whatever it is told: the only throw that leaves it is a
 * `CancellationException` raised by its own work, which it passes on (owner, 2026-12-04; KT-04).
 */
internal interface CrashSink {
    fun tell(failure: Throwable)
}
