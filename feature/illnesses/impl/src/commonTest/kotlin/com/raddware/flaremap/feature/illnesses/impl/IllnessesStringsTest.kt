package com.raddware.flaremap.feature.illnesses.impl

import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.test.Test
import kotlin.test.assertSame

/** The list's texts in each language (ADR 0012, L10N-02); the screen tests read the English ones. */
class IllnessesStringsTest {
    @Test
    fun theSelectorGivesEachLanguageItsOwnObject() {
        assertSame(EnglishIllnessesStrings, illnessesStrings(AppLanguage.English))
        assertSame(ArabicIllnessesStrings, illnessesStrings(AppLanguage.Arabic))
    }
}
