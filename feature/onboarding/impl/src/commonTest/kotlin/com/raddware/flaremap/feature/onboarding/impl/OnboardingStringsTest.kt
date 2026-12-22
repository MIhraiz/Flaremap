package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/** Onboarding's texts in each language (ADR 0012, L10N-02, L10N-04). */
class OnboardingStringsTest {
    @Test
    fun theSelectorGivesEachLanguageItsOwnObject() {
        assertSame(EnglishOnboardingStrings, onboardingStrings(AppLanguage.English))
        assertSame(ArabicOnboardingStrings, onboardingStrings(AppLanguage.Arabic))
    }

    @Test
    fun theCountHasItsNumbersInWesternDigits() {
        assertEquals("2 of 6", EnglishOnboardingStrings.count(2, 6))
        assertEquals("Step 2 of 6", EnglishOnboardingStrings.spokenCount(2, 6))
        assertEquals("2 من 6", ArabicOnboardingStrings.count(2, 6))
        assertEquals("الخطوة 2 من 6", ArabicOnboardingStrings.spokenCount(2, 6))
    }

    @Test
    fun theToastTextsFollowTheLanguage() {
        assertEquals(EnglishOnboardingStrings.didNotSave, OnboardingMessage.DidNotSave.resolve(AppLanguage.English))
        assertEquals(ArabicOnboardingStrings.didNotSave, OnboardingMessage.DidNotSave.resolve(AppLanguage.Arabic))
        assertEquals(EnglishOnboardingStrings.tryAgain, OnboardingMessage.TryAgain.resolve(AppLanguage.English))
        assertEquals(ArabicOnboardingStrings.tryAgain, OnboardingMessage.TryAgain.resolve(AppLanguage.Arabic))
    }
}
