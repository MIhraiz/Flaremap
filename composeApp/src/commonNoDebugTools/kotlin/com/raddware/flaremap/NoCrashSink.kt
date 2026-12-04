package com.raddware.flaremap

import org.koin.core.annotation.Single

/** The sink of a build without the debug tools (ADR 0010, decision 3): it keeps nothing. */
@Single
internal class NoCrashSink : CrashSink {
    override fun tell(failure: Throwable) = Unit
}
