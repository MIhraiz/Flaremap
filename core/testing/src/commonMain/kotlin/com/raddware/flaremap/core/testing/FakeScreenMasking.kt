package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.platform.MaskingCoverage
import com.raddware.flaremap.core.platform.MaskingResult
import com.raddware.flaremap.core.platform.ScreenMasking

/** [ScreenMasking] for tests: it keeps whether the screens are masked. Not thread-safe. */
public class FakeScreenMasking(override val coverage: MaskingCoverage = MaskingCoverage.AppSwitcherAndScreenshots) :
    ScreenMasking {
    /** Whether the screens are masked now; never true where masking is not available. */
    public var isMasked: Boolean = false
        private set

    override fun setMasked(masked: Boolean): MaskingResult {
        if (coverage == MaskingCoverage.NotAvailable) return MaskingResult.NotAvailable
        isMasked = masked
        return MaskingResult.Applied
    }
}
