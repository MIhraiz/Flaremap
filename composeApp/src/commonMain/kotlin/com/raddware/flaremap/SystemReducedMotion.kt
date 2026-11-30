package com.raddware.flaremap

import kotlinx.coroutines.flow.Flow

/**
 * Whether the device asks for reduced motion: one scanned class per platform source set, each reading that platform's
 * own setting (KMP-02; owner, 2026-11-30). A setting that cannot be read is no preference, `false`, never a failure.
 */
internal interface SystemReducedMotion {
    /** The current value when collected, then each change, without repeats, until the collector is cancelled. */
    fun observe(): Flow<Boolean>
}
