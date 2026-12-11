package com.raddware.flaremap.architecturetests

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LocalizationTest {
    @Test
    fun `only a module's Arabic strings files and core localization's AppLanguage are exempt by path`() {
        assertTrue(
            isArabicStringsFile("core/ui/src/commonMain/kotlin/com/raddware/flaremap/core/ui/ArabicUiStrings.kt"),
        )
        assertFalse(isArabicStringsFile("core/ui/src/commonMain/kotlin/com/raddware/flaremap/core/ui/ArabicUi.kt"))
        assertFalse(isArabicStringsFile("core/ui/src/commonMain/kotlin/ArabicUiStrings.kt/Other.kt"))
        assertTrue(isLanguageNamesFile("core/localization/src/commonMain/kotlin/com/raddware/AppLanguage.kt"))
        assertFalse(isLanguageNamesFile("core/ui/src/commonMain/kotlin/com/raddware/AppLanguage.kt"))
        assertFalse(isLanguageNamesFile("core/localization/src/commonMain/kotlin/com/raddware/AppLanguages.kt"))
    }

    @Test
    fun `Arabic-script characters are found once per line, and Latin text and escapes are not`() {
        val text = "val a = \"plain\"\nval b = \"\u0646\u0635\"\nval c = \"\\u0646\"\nval d = '\u0660'"

        assertEquals(listOf("2: U+0646", "4: U+0660"), arabicCharacters(text))
    }

    @Test
    fun `a literal has a letter only in its own text, not in its templates or escapes`() {
        val cases = mapOf(
            "f(title = \"Settings\")" to true,
            "f(title = \"\")" to false,
            "f(title = \"\$count\")" to false,
            "f(title = \"\${count + 1} \")" to false,
            "f(title = \"\\n\\u0041\")" to false,
            "f(title = \"\$count items\")" to true,
            "f(title = \"\"\"Raw\"\"\")" to true,
        )

        cases.forEach { (text, expected) ->
            val code = codeOf(text)
            assertEquals(expected, literalHasLetter(text, code, code.indexOf('"')), text)
        }
    }
}
