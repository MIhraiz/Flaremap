package com.raddware.flaremap.feature.illnesses.impl

import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.isolate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/** The list's texts in each language (ADR 0012, L10N-02); the screen tests read the English ones. */
class IllnessesStringsTest {
    @Test
    fun theSelectorGivesEachLanguageItsOwnObject() {
        assertSame(EnglishIllnessesStrings, illnessesStrings(AppLanguage.English))
        assertSame(ArabicIllnessesStrings, illnessesStrings(AppLanguage.Arabic))
    }

    /** In Arabic a band keeps its low-to-high order inside right-to-left text (S457); English needs no isolate. */
    @Test
    fun anArabicBandIsIsolated() {
        assertEquals(isolate("7–8"), ArabicIllnessesStrings.band(7, 8))
        assertEquals("7–8", EnglishIllnessesStrings.band(7, 8))
    }
}
