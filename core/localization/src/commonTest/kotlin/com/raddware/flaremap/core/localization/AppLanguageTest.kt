package com.raddware.flaremap.core.localization

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppLanguageTest {
    @Test
    fun englishIsLeftToRightAndNamedInLatinScript() {
        assertEquals("en", AppLanguage.English.tag)
        assertFalse(AppLanguage.English.isRightToLeft)
        assertEquals("English", AppLanguage.English.ownName)
    }

    @Test
    fun arabicIsRightToLeftAndNamedInArabicScript() {
        assertEquals("ar", AppLanguage.Arabic.tag)
        assertTrue(AppLanguage.Arabic.isRightToLeft)
        // Escapes, so a file saved in the wrong encoding fails here.
        assertEquals("\u0627\u0644\u0639\u0631\u0628\u064A\u0629", AppLanguage.Arabic.ownName)
    }

    @Test
    fun pickReturnsTheValueOfEachLanguage() {
        assertEquals("english", AppLanguage.English.pick(english = "english", arabic = "arabic"))
        assertEquals("arabic", AppLanguage.Arabic.pick(english = "english", arabic = "arabic"))
    }

    @Test
    fun equalDeferredTextsAreEqualAndResolveInTheLanguageAsked() {
        assertEquals(Deleted("Amber"), Deleted("Amber"))
        assertEquals("Deleted Amber", Deleted("Amber").resolve(AppLanguage.English))
        assertEquals("Arabic Amber", Deleted("Amber").resolve(AppLanguage.Arabic))
    }

    private data class Deleted(val name: String) : LocalizedText {
        override fun resolve(language: AppLanguage): String =
            language.pick(english = "Deleted $name", arabic = "Arabic $name")
    }
}
