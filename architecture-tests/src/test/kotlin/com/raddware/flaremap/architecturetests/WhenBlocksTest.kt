package com.raddware.flaremap.architecturetests

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The UI-06 rule is only as good as the reading of `when` branches. */
class WhenBlocksTest {
    @Test
    fun `a branch of the when itself is found, one in a nested when is not`() {
        val outer = whenBlocks("when (a) { 1 -> when (b) { 2 -> x; else -> y } 3 -> z }").first()
        val inner = whenBlocks("when (a) { 1 -> when (b) { 2 -> x; else -> y } 3 -> z }").last()

        assertFalse(outer.hasElse)
        assertTrue(inner.hasElse)
    }

    @Test
    fun `else inside a lambda or a call of a branch is not a branch`() {
        val block =
            whenBlocks("when (a) {\n 1 -> run { when { c -> d; else -> e } }\n 2 -> f(if (g) h else i)\n}").first()

        assertFalse(block.hasElse)
    }

    @Test
    fun `the subject and the conditions are read`() {
        val block =
            whenBlocks("when (state.phase) {\n is Loading -> a\n Empty,\n is Content -> b\n else -> c\n}").single()

        assertEquals("state.phase", block.subject)
        assertEquals(listOf("is Loading", "is Content", "else"), block.conditions.map { it.trim() })
        assertTrue(block.hasElse)
    }

    @Test
    fun `a when without a subject is read, a word called when is not`() {
        assertEquals(null, whenBlocks("when { a -> b }").single().subject)
        assertTrue(whenBlocks("val whenever = 1").isEmpty())
    }
}
