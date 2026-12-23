package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.isolate
import kotlin.test.Test
import kotlin.test.assertEquals

/** The toast of illnesses kept because records name them, in both languages (S1091). */
class IllnessesKeptStringsTest {
    private val migraine = isolate("Migraine")
    private val eczema = isolate("Eczema")
    private val asthma = isolate("Asthma")

    @Test
    fun englishNamesOneOrJoinsSeveral() {
        val strings = onboardingStrings(AppLanguage.English)
        assertEquals("$migraine already has records, so it stays.", strings.illnessesKept(listOf("Migraine")))
        assertEquals(
            "$migraine and $eczema already have records, so they stay.",
            strings.illnessesKept(listOf("Migraine", "Eczema")),
        )
        assertEquals(
            "$migraine, $eczema and $asthma already have records, so they stay.",
            strings.illnessesKept(listOf("Migraine", "Eczema", "Asthma")),
        )
    }

    @Test
    fun arabicNamesOneTwoOrSeveral() {
        val strings = onboardingStrings(AppLanguage.Arabic)
        assertEquals("يبقى $migraine لأنّ له سجلات بالفعل.", strings.illnessesKept(listOf("Migraine")))
        assertEquals(
            "يبقى $migraine و$eczema لأنّ لهما سجلات بالفعل.",
            strings.illnessesKept(listOf("Migraine", "Eczema")),
        )
        assertEquals(
            "تبقى $migraine، $eczema و$asthma لأنّ لها سجلات بالفعل.",
            strings.illnessesKept(listOf("Migraine", "Eczema", "Asthma")),
        )
    }
}
