package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.platform.HapticEffect
import com.raddware.flaremap.core.platform.HapticResult
import com.raddware.flaremap.core.platform.Haptics

/** [Haptics] for tests: it records each effect played. Not thread-safe. */
public class FakeHaptics(override val isAvailable: Boolean = true) : Haptics {
    private val recorded = mutableListOf<HapticEffect>()

    /** Every effect played so far, oldest first; none where haptics are not available. */
    public val played: List<HapticEffect> get() = recorded.toList()

    override fun play(effect: HapticEffect): HapticResult {
        if (!isAvailable) return HapticResult.NotAvailable
        recorded += effect
        return HapticResult.Played
    }
}
