package com.raddware.flaremap

/**
 * Says which of the two debug-tools directories this build compiled (ADR 0010, decision 3): this one, compiled while
 * `flaremap.debugTools` is on. It is the only declaration here until the crash banner's sink and overlay arrive (plan,
 * C34 steps 26 and 32).
 */
internal object DebugTools {
    const val IS_COMPILED_IN: Boolean = true
}
