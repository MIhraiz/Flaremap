package com.raddware.flaremap.feature.treatments.impl

import com.raddware.flaremap.core.data.treatments.TreatmentKind
import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/** This module's texts in each language (ADR 0012, L10N-02). */
class TreatmentsStringsTest {
    @Test
    fun theSelectorGivesEachLanguageItsOwnObject() {
        assertSame(EnglishTreatmentsStrings, treatmentsStrings(AppLanguage.English))
        assertSame(ArabicTreatmentsStrings, treatmentsStrings(AppLanguage.Arabic))
    }

    @Test
    fun eachKindHasItsOwnName() {
        assertEquals(
            listOf("Med", "Cream", "Supplement", "Therapy"),
            TreatmentKind.entries.map(EnglishTreatmentsStrings::kind),
        )
        assertEquals(TreatmentKind.entries.size, TreatmentKind.entries.map(ArabicTreatmentsStrings::kind).toSet().size)
    }
}
