package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.LayoutDirection
import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The theme sets the language, the layout direction and the fonts together (ADR 0012, S135). */
class LanguageThemeTest {
    @Test
    fun arabicIsRightToLeftWithTheArabicFamiliesAndTallerLines() = runComposeUiTest {
        val seen = mutableMapOf<AppLanguage, Seen>()
        var arabicFamilies: AppFontFamilies? = null
        var latinFamilies: AppFontFamilies? = null
        setContent {
            arabicFamilies = arabicFontFamilies()
            latinFamilies = latinFontFamilies()
            for (language in AppLanguage.entries) {
                AppTheme(darkTheme = false, language = language) {
                    seen[language] = seenHere()
                }
            }
        }
        waitForIdle()

        val arabic = seen.getValue(AppLanguage.Arabic)
        val english = seen.getValue(AppLanguage.English)
        assertEquals(AppLanguage.Arabic, arabic.language)
        assertEquals(LayoutDirection.Rtl, arabic.direction)
        assertEquals(assertNotNull(arabicFamilies).text, arabic.body.fontFamily, "the Arabic text family")
        assertEquals(AppLanguage.English, english.language)
        assertEquals(LayoutDirection.Ltr, english.direction)
        assertEquals(assertNotNull(latinFamilies).text, english.body.fontFamily, "the Latin text family")
        assertTrue(arabic.body.lineHeight.value > english.body.lineHeight.value, "Arabic lines are taller")
    }

    @Test
    fun englishOnARightToLeftDeviceStaysLeftToRight() = runComposeUiTest {
        var seen: Seen? = null
        setContent {
            // What an Arabic device gives the window before the theme.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AppTheme(darkTheme = false, language = AppLanguage.English) {
                    seen = seenHere()
                }
            }
        }
        waitForIdle()

        val english = assertNotNull(seen)
        assertEquals(LayoutDirection.Ltr, english.direction)
        assertEquals(AppLanguage.English, english.language)
    }

    @Test
    fun withNoLanguageTheThemeIsEnglishAtTheRootAndKeepsTheOneAlreadyGiven() = runComposeUiTest {
        var root: Seen? = null
        var nested: Seen? = null
        setContent {
            AppTheme(darkTheme = false) {
                root = seenHere()
            }
            AppTheme(darkTheme = false, language = AppLanguage.Arabic) {
                AppTheme(darkTheme = true) {
                    nested = seenHere()
                }
            }
        }
        waitForIdle()

        val atRoot = assertNotNull(root)
        val inside = assertNotNull(nested)
        assertEquals(AppLanguage.English, atRoot.language)
        assertEquals(LayoutDirection.Ltr, atRoot.direction)
        assertEquals(AppLanguage.Arabic, inside.language)
        assertEquals(LayoutDirection.Rtl, inside.direction)
    }

    @Composable
    private fun seenHere(): Seen =
        Seen(LocalAppLanguage.current, LocalLayoutDirection.current, AppTheme.typography.bodyMedium)

    private class Seen(val language: AppLanguage, val direction: LayoutDirection, val body: TextStyle)
}
