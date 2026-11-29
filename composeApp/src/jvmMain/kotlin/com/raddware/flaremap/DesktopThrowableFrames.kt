package com.raddware.flaremap

import com.raddware.flaremap.core.logging.ThrowableFrames
import org.koin.core.annotation.Single

/** Found by the common scan. Each frame as the JVM writes it, `Class.method(File.kt:12)` (ADR 0008). */
@Single
internal class DesktopThrowableFrames : ThrowableFrames {
    override fun of(throwable: Throwable): List<String> = throwable.stackTrace.map(StackTraceElement::toString)
}
