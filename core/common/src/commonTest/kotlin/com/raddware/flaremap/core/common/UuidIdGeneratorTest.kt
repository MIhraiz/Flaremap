package com.raddware.flaremap.core.common

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class UuidIdGeneratorTest {
    @Test
    fun idsAreDistinctUuidTexts() {
        val generator = UuidIdGenerator()

        val ids = List(COUNT) { generator.next() }

        assertEquals(COUNT, ids.toSet().size)
        assertTrue(ids.all { UUID_TEXT.matches(it) }, "not UUID text: $ids")
    }

    private companion object {
        const val COUNT = 100
        val UUID_TEXT = Regex("[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}")
    }
}
