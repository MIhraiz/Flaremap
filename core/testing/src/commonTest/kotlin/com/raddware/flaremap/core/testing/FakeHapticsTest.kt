package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.platform.HapticEffect
import com.raddware.flaremap.core.platform.HapticResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FakeHapticsTest {
    @Test
    fun anAvailableDevicePlaysAndRecordsEachEffectInOrder() {
        val haptics = FakeHaptics()

        val results = listOf(haptics.play(HapticEffect.Tick), haptics.play(HapticEffect.Confirm))

        assertTrue(haptics.isAvailable)
        assertEquals(listOf(HapticResult.Played, HapticResult.Played), results)
        assertEquals(listOf(HapticEffect.Tick, HapticEffect.Confirm), haptics.played)
    }

    @Test
    fun aDeviceWithoutHapticsAnswersNotAvailableAndPlaysNothing() {
        val haptics = FakeHaptics(isAvailable = false)

        val result = haptics.play(HapticEffect.Confirm)

        assertEquals(HapticResult.NotAvailable, result)
        assertEquals(emptyList(), haptics.played)
    }
}
