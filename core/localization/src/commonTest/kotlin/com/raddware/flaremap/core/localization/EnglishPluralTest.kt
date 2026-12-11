package com.raddware.flaremap.core.localization

import kotlin.test.Test
import kotlin.test.assertEquals

// Expected forms from the CLDR cardinal rules for English (standards.md Sources, CLDR).
class EnglishPluralTest {
    @Test
    fun oneIsTheOnlyCountThatTakesTheOneForm() {
        assertEquals("1 crash", pluralEnglish(1, one = "1 crash", other = "x crashes"))
        listOf(0, 2, 3, 11, 21, 100, 101, 1000).forEach { count ->
            assertEquals("other", pluralEnglish(count, one = "one", other = "other"), "count $count")
        }
    }

    @Test
    fun aNegativeCountTakesTheFormOfItsAbsoluteValue() {
        assertEquals("one", pluralEnglish(-1, one = "one", other = "other"))
        assertEquals("other", pluralEnglish(-2, one = "one", other = "other"))
        assertEquals("other", pluralEnglish(Int.MIN_VALUE, one = "one", other = "other"))
    }
}
