package com.raddware.flaremap

import com.raddware.flaremap.core.platform.MaskingCoverage
import com.raddware.flaremap.core.platform.MaskingResult
import kotlin.test.Test
import kotlin.test.assertEquals

/** The desktop masks nothing, and its setting row is hidden (owner, 16-b6; ARCH-02). */
class DesktopScreenMaskingTest {
    @Test
    fun maskingIsNotAvailable() {
        val masking = DesktopScreenMasking()

        assertEquals(MaskingCoverage.NotAvailable, masking.coverage)
        assertEquals(MaskingResult.NotAvailable, masking.setMasked(true))
    }
}
