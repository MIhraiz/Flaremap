package com.raddware.flaremap.core.logging

import com.raddware.flaremap.core.common.BuildInfo
import org.koin.core.annotation.Single
import kotlin.time.Clock

/**
 * Turns a throwable into a [CrashReport] whose messages are masked (ADR 0008), whatever the logging setting, because
 * the debug crash banner keeps its list whether or not logging is on (ADR 0010, decision 3). The crash record is built
 * by the same code. Nothing here reads the throwable's `toString()` or `stackTraceToString()`.
 */
public interface CrashReportBuilder {
    /** [throwable] and its causes, now, for this build and platform. */
    public fun reportOf(throwable: Throwable): CrashReport
}

/** The one [CrashReportBuilder]; it does not know the logging setting. */
@Single
internal class MaskedCrashReportBuilder(
    private val buildInfo: BuildInfo,
    private val clock: Clock,
    private val frames: ThrowableFrames,
) : CrashReportBuilder {
    override fun reportOf(throwable: Throwable): CrashReport =
        CrashReport(clock.now(), buildInfo.appVersion, buildInfo.platform, exceptionRecords(throwable, frames))
}
