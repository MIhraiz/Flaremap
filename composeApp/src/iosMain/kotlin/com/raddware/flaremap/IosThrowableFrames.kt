package com.raddware.flaremap

import com.raddware.flaremap.core.logging.ThrowableFrames
import org.koin.core.annotation.Single

/**
 * Found by the common scan. Each frame as Kotlin/Native writes it. `getStackTrace()` needs
 * `ExperimentalNativeApi`, opted in for the iOS compilations of this module by `flaremap.composeApp` (owner,
 * 2026-11-28; ADR 0008, KT-02).
 */
@Single
internal class IosThrowableFrames : ThrowableFrames {
    override fun of(throwable: Throwable): List<String> = throwable.getStackTrace().toList()
}
