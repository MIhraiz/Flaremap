package com.raddware.flaremap.feature.settings.impl

import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.isolate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/** The module's texts in each language (ADR 0012, L10N-02, L10N-04). */
class SettingsStringsTest {
    private val english = EnglishSettingsStrings
    private val arabic = ArabicSettingsStrings

    @Test
    fun theSelectorGivesEachLanguageItsOwnObject() {
        assertSame(EnglishSettingsStrings, settingsStrings(AppLanguage.English))
        assertSame(ArabicSettingsStrings, settingsStrings(AppLanguage.Arabic))
    }

    @Test
    fun theFailureTextNamesTheSettingAndTheValue() {
        assertEquals("Theme did not change to Dark", english.didNotChange(english.theme, english.themeDark))
        assertEquals("Version 1.2.3", english.version("1.2.3"))
    }

    /** L10N-04: a value the app did not write sits inside bidirectional isolates in the Arabic text. */
    @Test
    fun theArabicTextIsolatesTheValuesInIt() {
        assertEquals(true, arabic.version("1.2.3").contains(isolate("1.2.3")))
        val failure = arabic.didNotChange(arabic.theme, "English")
        assertEquals(true, failure.contains(isolate("English")))
        assertEquals(true, failure.contains(isolate(arabic.theme)))
        assertEquals(true, arabic.aboutLine.startsWith(isolate("Flaremap")))
        assertEquals(isolate("Flaremap"), arabic.appName)
    }
}
