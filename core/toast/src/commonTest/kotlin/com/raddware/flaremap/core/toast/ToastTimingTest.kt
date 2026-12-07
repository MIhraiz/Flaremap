package com.raddware.flaremap.core.toast

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

/** 17-b4: the base time, the platform's longer time, and a second more for each 40 characters past the first 40. */
class ToastTimingTest {
    @Test
    fun `text up to 40 characters adds nothing and each started 40 after that adds a second`() {
        assertEquals(0.seconds, textGrowth(0))
        assertEquals(0.seconds, textGrowth(40))
        assertEquals(1.seconds, textGrowth(41))
        assertEquals(1.seconds, textGrowth(80))
        assertEquals(2.seconds, textGrowth(81))
        assertEquals(3.seconds, textGrowth(160))
    }

    @Test
    fun `the timeout is the longer of the base and the platform time, plus the growth`() {
        assertEquals(4.seconds, toastTimeout(4.seconds, 1.seconds, 10))
        assertEquals(30.seconds, toastTimeout(4.seconds, 30.seconds, 10))
        assertEquals(6.seconds, toastTimeout(4.seconds, 1.seconds, 120))
        assertEquals(32.seconds, toastTimeout(4.seconds, 30.seconds, 120))
    }

    @Test
    fun `a toast that stays has no timeout whatever the text`() {
        assertNull(toastTimeout(null, 30.seconds, 500))
    }
}
