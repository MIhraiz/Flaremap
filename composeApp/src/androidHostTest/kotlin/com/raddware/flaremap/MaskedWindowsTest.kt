package com.raddware.flaremap

import kotlin.test.Test
import kotlin.test.assertEquals

class MaskedWindowsTest {
    private val applied = mutableListOf<Pair<String, Boolean>>()
    private val windows = MaskedWindows<String> { window, masked -> applied += window to masked }

    @Test
    fun aWindowOpenedWhileUnmaskedIsLeftAlone() {
        windows.opened("first")

        assertEquals(emptyList(), applied)
    }

    @Test
    fun maskingSetsTheFlagOnEveryOpenWindowAndUnmaskingClearsIt() {
        windows.opened("first")
        windows.opened("second")

        windows.setMasked(true)
        windows.setMasked(false)

        val expected = listOf("first" to true, "second" to true, "first" to false, "second" to false)
        assertEquals(expected, applied)
    }

    @Test
    fun aWindowOpenedWhileMaskedIsMaskedAtOnce() {
        windows.setMasked(true)

        windows.opened("recreated")

        assertEquals(listOf("recreated" to true), applied)
    }

    @Test
    fun aClosedWindowIsNotTouchedAgain() {
        windows.opened("first")
        windows.closed("first")

        windows.setMasked(true)

        assertEquals(emptyList(), applied)
    }
}
