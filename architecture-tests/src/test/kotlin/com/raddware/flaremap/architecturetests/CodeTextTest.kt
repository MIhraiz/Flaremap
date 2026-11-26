package com.raddware.flaremap.architecturetests

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The text rules are only as good as the split between code and text. */
class CodeTextTest {
    @Test
    fun `comments are blanked, nested ones too`() = assertHidden("// X\na /* X /* X */ X */ b /** X */")

    @Test
    fun `strings, characters and sentences are blanked`() =
        assertHidden("a(\"X \\\" X\", 'X', '\\'', \"\"\"X \" X\"\"\"\", `a sentence with X`)")

    @Test
    fun `code after and inside strings stays`() {
        listOf(
            "\"a\" X",
            "'\"' X",
            "\"\"\"a\"\"\"\" X",
            "\"a // b\" X",
            "\"a ${'$'}{\"b ${'$'}{X}\"}\"",
            "\"\"\"${'$'}{ run { X } }\"\"\"",
            "${'$'}${'$'}\"\"\"${'$'}${'$'}{X}\"\"\"",
            "`X`",
        ).forEach { assertTrue('X' in codeOf(it), it) }
    }

    @Test
    fun `one dollar is text in a string that needs two`() = assertHidden("${'$'}${'$'}\"${'$'}{X}\"")

    @Test
    fun `length and line breaks stay`() {
        val text = "/* a\nb */ \"c\" \"\"\"d\ne\"\"\" // f\n"

        val code = codeOf(text)

        assertEquals(text.length, code.length)
        assertEquals(text.count { it == '\n' }, code.count { it == '\n' })
    }

    private fun assertHidden(text: String) = assertFalse('X' in codeOf(text), codeOf(text))
}
