package com.raddware.flaremap

/**
 * Says which of the two debug-tools directories this build compiled (ADR 0010, decision 3): this one, compiled in
 * place of the debug tools while `flaremap.debugTools` is off. It is the only declaration here until the do-nothing
 * sink and overlay arrive (plan, C34 steps 26 and 32).
 */
internal object DebugTools {
    const val IS_COMPILED_IN: Boolean = false
}
