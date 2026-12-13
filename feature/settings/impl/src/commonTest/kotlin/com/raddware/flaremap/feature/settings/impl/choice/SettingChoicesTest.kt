package com.raddware.flaremap.feature.settings.impl.choice

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The texts the feature writes are the ones the app's start-up reads (`ThemeSetting`, `MotionSetting`,
 * `DisplaySizeSetting`, `LanguageSetting` in `:composeApp`, which cannot see these types). The literals here are the
 * other half of the pair `:composeApp`'s settings round-trip test checks; a change to either side fails one of them.
 */
class SettingChoicesTest {
    @Test
    fun eachChoiceIsStoredAsItsAgreedText() {
        assertEquals(
            listOf("system", "light", "dark"),
            ThemeChoice.entries.map { it.storedText },
        )
        assertEquals(
            listOf("automatic", "compact", "default"),
            DisplaySizeChoice.entries.map { it.storedText },
        )
        assertEquals(
            listOf("system", "reduced", "full"),
            MotionChoice.entries.map { it.storedText },
        )
        assertEquals(
            listOf("system", "en", "ar"),
            LanguageChoice.entries.map { it.storedText },
        )
        assertEquals("on", HAPTICS_ON)
        assertEquals("off", HAPTICS_OFF)
    }

    @Test
    fun eachStoredTextReadsBackAsItsChoice() {
        ThemeChoice.entries.forEach { assertEquals(it, themeChoiceOf(it.storedText)) }
        DisplaySizeChoice.entries.forEach { assertEquals(it, displaySizeChoiceOf(it.storedText)) }
        MotionChoice.entries.forEach { assertEquals(it, motionChoiceOf(it.storedText)) }
        LanguageChoice.entries.forEach { assertEquals(it, languageChoiceOf(it.storedText)) }
    }

    @Test
    fun nothingStoredAndUnknownTextAreEachSettingsDefault() {
        for (text in listOf(null, "", "Dark", "nope")) {
            assertEquals(ThemeChoice.System, themeChoiceOf(text))
            assertEquals(DisplaySizeChoice.Automatic, displaySizeChoiceOf(text))
            assertEquals(MotionChoice.System, motionChoiceOf(text))
            assertEquals(LanguageChoice.System, languageChoiceOf(text))
        }
    }

    @Test
    fun hapticsAreOffOnlyWhenStoredOff() {
        assertEquals(true, hapticsOn(null))
        assertEquals(true, hapticsOn(HAPTICS_ON))
        assertEquals(true, hapticsOn("OFF"))
        assertEquals(false, hapticsOn(HAPTICS_OFF))
    }

    @Test
    fun eachChangeKnowsItsKeyAndText() {
        assertEquals("dark", SettingChange.Theme(ThemeChoice.Dark).storedText)
        assertEquals("off", SettingChange.Haptics(on = false).storedText)
        assertEquals("on", SettingChange.Haptics(on = true).storedText)
    }
}
