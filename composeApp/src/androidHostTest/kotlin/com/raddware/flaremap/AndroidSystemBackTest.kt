package com.raddware.flaremap

import kotlin.test.Test
import kotlin.test.assertTrue

class AndroidSystemBackTest {
    @Test
    fun backLeavesTheAppAtTheRoot() {
        assertTrue(AndroidSystemBack().leavesAppAtRoot)
    }
}
