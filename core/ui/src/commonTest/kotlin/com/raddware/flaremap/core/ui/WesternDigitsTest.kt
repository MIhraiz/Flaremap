package com.raddware.flaremap.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals

/** Western digits everywhere, Arabic included (owner, 2026-11-30; `DESIGN_SYSTEM.md` section 4.2). */
class WesternDigitsTest {
    @Test
    fun easternArabicDigitsBecomeWesternDigits() {
        assertEquals("0123456789", "٠١٢٣٤٥٦٧٨٩".withWesternDigits())
    }

    @Test
    fun extendedArabicIndicDigitsBecomeWesternDigits() {
        assertEquals("0123456789", "۰۱۲۳۴۵۶۷۸۹".withWesternDigits())
    }

    @Test
    fun theArabicSeparatorsAndPercentSignBecomeWesternOnes() {
        val arabic = "\u0661\u066C\u0662\u0663\u0664\u066B\u0665 and \u0667\u0662\u066A"

        assertEquals("1,234.5 and 72%", arabic.withWesternDigits())
    }

    @Test
    fun everythingElseStays() {
        val text = "٣ من 4, 7:30 ص"

        assertEquals("3 من 4, 7:30 ص", text.withWesternDigits())
        assertEquals("Eczema 4/10", "Eczema 4/10".withWesternDigits())
    }
}
