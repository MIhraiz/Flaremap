package com.raddware.flaremap.feature.checkin.impl

import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.test.Test
import kotlin.test.assertSame

/** The check-in's texts in each language (ADR 0012, L10N-02); the screen tests read the English ones. */
class CheckInStringsTest {
    @Test
    fun theSelectorGivesEachLanguageItsOwnObject() {
        assertSame(EnglishCheckInStrings, checkInStrings(AppLanguage.English))
        assertSame(ArabicCheckInStrings, checkInStrings(AppLanguage.Arabic))
    }
}
