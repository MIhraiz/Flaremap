package com.raddware.flaremap.core.testing

import kotlin.test.Test
import kotlin.test.assertEquals

class SequentialIdGeneratorTest {
    @Test
    fun idsCountUpFromOneAfterThePrefix() {
        val generator = SequentialIdGenerator("p")

        assertEquals(listOf("p1", "p2", "p3"), List(3) { generator.next() })
    }
}
