package com.raddware.flaremap

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ResumedTest {
    @Test
    fun nothingIsResumedAtFirst() {
        assertNull(Resumed<String>().current)
    }

    @Test
    fun theLastResumedIsCurrentUntilItPauses() {
        val resumed = Resumed<String>()

        resumed.onResumed("first")
        assertEquals("first", resumed.current)

        resumed.onPaused("first")
        assertNull(resumed.current)
    }

    @Test
    fun anOlderOnePausingAfterANewerResumedKeepsTheNewer() {
        val resumed = Resumed<String>()

        resumed.onResumed("first")
        resumed.onResumed("second")
        resumed.onPaused("first")

        assertEquals("second", resumed.current)
    }
}
