package com.raddware.flaremap

import com.raddware.flaremap.core.platform.HapticEffect
import com.raddware.flaremap.core.platform.HapticResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** The desktop has no haptics (SPEC H4, ARCH-02). */
class DesktopHapticsTest {
    @Test
    fun hapticsAreNotAvailable() {
        val haptics = DesktopHaptics()

        assertFalse(haptics.isAvailable)
        assertEquals(HapticResult.NotAvailable, haptics.play(HapticEffect.Confirm))
    }
}
