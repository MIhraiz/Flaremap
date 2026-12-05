package com.raddware.flaremap

import com.raddware.flaremap.core.platform.HapticEffect
import com.raddware.flaremap.core.platform.HapticResult
import com.raddware.flaremap.core.platform.Haptics
import org.koin.core.annotation.Single

/** Found by the common scan. The desktop has no haptics (SPEC H4, ARCH-02). */
@Single
internal class DesktopHaptics : Haptics {
    override val isAvailable: Boolean = false

    override fun play(effect: HapticEffect): HapticResult = HapticResult.NotAvailable
}
