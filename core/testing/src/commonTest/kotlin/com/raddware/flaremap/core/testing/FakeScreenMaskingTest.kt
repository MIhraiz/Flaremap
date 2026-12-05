package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.platform.MaskingCoverage
import com.raddware.flaremap.core.platform.MaskingResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FakeScreenMaskingTest {
    @Test
    fun maskingStartsOffAndFollowsEachCall() {
        val masking = FakeScreenMasking(MaskingCoverage.AppSwitcher)

        assertFalse(masking.isMasked)
        assertEquals(MaskingResult.Applied, masking.setMasked(true))
        assertTrue(masking.isMasked)
        assertEquals(MaskingResult.Applied, masking.setMasked(false))
        assertFalse(masking.isMasked)
        assertEquals(MaskingCoverage.AppSwitcher, masking.coverage)
    }

    @Test
    fun withoutCoverageItAnswersNotAvailableAndStaysUnmasked() {
        val masking = FakeScreenMasking(MaskingCoverage.NotAvailable)

        val result = masking.setMasked(true)

        assertEquals(MaskingResult.NotAvailable, result)
        assertFalse(masking.isMasked)
    }
}
