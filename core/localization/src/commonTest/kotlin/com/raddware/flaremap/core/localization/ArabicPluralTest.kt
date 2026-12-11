package com.raddware.flaremap.core.localization

import kotlin.test.Test
import kotlin.test.assertEquals

// Expected forms from the CLDR cardinal rules and samples for Arabic (standards.md Sources, CLDR).
class ArabicPluralTest {
    private val forms = ArabicPlural(
        zero = "zero",
        one = "one",
        two = "two",
        few = "few",
        many = "many",
        other = "other",
    )

    @Test
    fun eachCountTakesItsCldrForm() {
        val table = listOf(
            0 to "zero",
            1 to "one",
            2 to "two",
            3 to "few",
            10 to "few",
            11 to "many",
            26 to "many",
            99 to "many",
            100 to "other",
            101 to "other",
            102 to "other",
            103 to "few",
            110 to "few",
            111 to "many",
            200 to "other",
            1000 to "other",
            1003 to "few",
            1011 to "many",
        )
        table.forEach { (count, expected) ->
            assertEquals(expected, forms.forCount(count), "count $count")
        }
    }

    @Test
    fun aNegativeCountTakesTheFormOfItsAbsoluteValue() {
        assertEquals("zero", forms.forCount(-0))
        assertEquals("one", forms.forCount(-1))
        assertEquals("two", forms.forCount(-2))
        assertEquals("few", forms.forCount(-3))
        assertEquals("many", forms.forCount(-11))
        assertEquals("other", forms.forCount(-100))
    }

    @Test
    fun theExtremeCountsDoNotOverflow() {
        // 2147483648 and 2147483647: 48 and 47 modulo 100.
        assertEquals("many", forms.forCount(Int.MIN_VALUE))
        assertEquals("many", forms.forCount(Int.MAX_VALUE))
    }
}
