package com.raddware.flaremap

/**
 * Says which of the two debug-tools directories this build compiled (ADR 0010, decision 3): this one, compiled in
 * place of the debug tools while `flaremap.debugTools` is off. `DebugToolsDirectoryTest` reads it.
 */
internal object DebugTools {
    const val IS_COMPILED_IN: Boolean = false
}
