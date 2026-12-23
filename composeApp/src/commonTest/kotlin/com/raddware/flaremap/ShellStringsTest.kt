package com.raddware.flaremap

import com.raddware.flaremap.core.data.opening.StorageCause
import com.raddware.flaremap.core.designsystem.designSystemStrings
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.toast.toastStrings
import com.raddware.flaremap.core.ui.uiStrings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/** The counts at each CLDR plural boundary (standards.md Sources, CLDR). */
private val COUNTS = listOf(0, 1, 2, 3, 10, 11, 99, 100, 101, 102, 103, 111, 1000)

/**
 * The app's strings index and the crash overlay's two plural texts, pinned per count in both languages, because a form
 * put in the wrong slot compiles and reads like a real word (S212).
 */
class ShellStringsTest {
    @Test
    fun theSelectorGivesEachLanguageItsOwnObject() {
        assertSame(EnglishShellStrings, shellStrings(AppLanguage.English))
        assertSame(ArabicShellStrings, shellStrings(AppLanguage.Arabic))
        assertSame(EnglishStartError, EnglishShellStrings.startError)
        assertSame(ArabicStartError, ArabicShellStrings.startError)
        assertSame(EnglishShellStrings, EnglishShellStrings.crash)
        assertSame(ArabicShellStrings, ArabicShellStrings.crash)
    }

    /** UI-16; a library that does not load has the general words until its own are chosen (S1185). */
    @Test
    fun eachCauseOfTheStartErrorHasItsOwnWords() {
        val general = setOf(StorageCause.NotKnown, StorageCause.LibraryNotLoaded)
        for (texts in listOf(EnglishStartError, ArabicStartError)) {
            assertEquals(1, general.map(texts::words).toSet().size)
            val each = (StorageCause.entries - StorageCause.LibraryNotLoaded).map(texts::words)
            assertEquals(each.size, each.map { it.title }.toSet().size)
            assertEquals(each.size, each.map { it.what }.toSet().size)
            assertEquals(each.size, each.map { it.advice }.toSet().size)
        }
    }

    @Test
    fun theIndexHoldsEachModulesTextsInItsLanguage() {
        AppLanguage.entries.forEach { language ->
            val strings = appStrings(language)
            assertSame(shellStrings(language), strings.shell)
            assertSame(uiStrings(language), strings.ui)
            assertSame(designSystemStrings(language), strings.designSystem)
            assertSame(toastStrings(language), strings.toast)
        }
        assertSame(EnglishAppStrings, appStrings(AppLanguage.English))
        assertSame(ArabicAppStrings, appStrings(AppLanguage.Arabic))
    }

    @Test
    fun theAppNameIsLatinInBothLanguages() {
        assertEquals("Flaremap", EnglishShellStrings.appName)
        assertEquals("Flaremap", ArabicShellStrings.appName)
    }

    @Test
    fun theEnglishCrashCountHasOneAndOther() {
        val expected = COUNTS.associateWith { if (it == 1) "1 crash" else "$it crashes" }

        assertEquals(expected, COUNTS.associateWith(EnglishShellStrings::crashCount))
    }

    @Test
    fun theEnglishRepeatCountHasOneAndOther() {
        val expected = COUNTS.associateWith { if (it == 1) "Repeated 1 time" else "Repeated $it times" }

        assertEquals(expected, COUNTS.associateWith(EnglishShellStrings::repeated))
    }

    @Test
    fun theArabicCrashCountHasItsSixForms() {
        val expected = mapOf(
            0 to "0 عطل",
            1 to "عطل واحد",
            2 to "عطلان",
            3 to "3 أعطال",
            10 to "10 أعطال",
            11 to "11 عطلًا",
            99 to "99 عطلًا",
            100 to "100 عطل",
            101 to "101 عطل",
            102 to "102 عطل",
            103 to "103 أعطال",
            111 to "111 عطلًا",
            1000 to "1000 عطل",
        )

        assertEquals(expected, COUNTS.associateWith(ArabicShellStrings::crashCount))
    }

    @Test
    fun theArabicRepeatCountHasItsSixForms() {
        val expected = mapOf(
            0 to "تكرر 0 مرة",
            1 to "تكرر مرة واحدة",
            2 to "تكرر مرتين",
            3 to "تكرر 3 مرات",
            10 to "تكرر 10 مرات",
            11 to "تكرر 11 مرة",
            99 to "تكرر 99 مرة",
            100 to "تكرر 100 مرة",
            101 to "تكرر 101 مرة",
            102 to "تكرر 102 مرة",
            103 to "تكرر 103 مرات",
            111 to "تكرر 111 مرة",
            1000 to "تكرر 1000 مرة",
        )

        assertEquals(expected, COUNTS.associateWith(ArabicShellStrings::repeated))
    }
}
