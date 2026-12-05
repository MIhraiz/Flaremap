package com.raddware.flaremap

import com.raddware.flaremap.core.platform.MaskingCoverage
import com.raddware.flaremap.core.platform.MaskingResult
import com.raddware.flaremap.core.platform.ScreenMasking
import org.koin.core.annotation.Single

/** Found by the common scan. The desktop masks nothing, and its setting row is hidden (owner, 16-b6; ARCH-02). */
@Single
internal class DesktopScreenMasking : ScreenMasking {
    override val coverage: MaskingCoverage = MaskingCoverage.NotAvailable

    override fun setMasked(masked: Boolean): MaskingResult = MaskingResult.NotAvailable
}
