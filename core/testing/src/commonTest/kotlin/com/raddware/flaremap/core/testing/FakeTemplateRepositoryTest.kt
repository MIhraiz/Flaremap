package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.IllnessTemplate
import com.raddware.flaremap.core.localization.AppLanguage
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeTemplateRepositoryTest {
    private val template = IllnessTemplate("eczema", "Eczema", draft = true, metrics = emptyList())
    private val arabicTemplate = template.copy(name = "الإكزيما")

    @Test
    fun itOffersWhatItWasGivenAndCanBeChanged() = runTest {
        val repository = FakeTemplateRepository(listOf(template))
        assertEquals(Outcome.Success(listOf(template)), repository.templates(AppLanguage.English))

        repository.offered = emptyList()

        assertEquals(Outcome.Success(emptyList()), repository.templates(AppLanguage.English))
    }

    @Test
    fun eachLanguageGetsItsOwnListAndArabicFallsBackToTheEnglishOne() = runTest {
        val repository = FakeTemplateRepository(listOf(template))
        assertEquals(Outcome.Success(listOf(template)), repository.templates(AppLanguage.Arabic))

        repository.arabic = listOf(arabicTemplate)

        assertEquals(Outcome.Success(listOf(arabicTemplate)), repository.templates(AppLanguage.Arabic))
        assertEquals(Outcome.Success(listOf(template)), repository.templates(AppLanguage.English))
    }

    @Test
    fun aSetFailureFailsTheCallUntilItIsCleared() = runTest {
        val repository = FakeTemplateRepository(listOf(template))
        repository.failure = AppError.Unexpected

        assertEquals(Outcome.Failure(AppError.Unexpected), repository.templates(AppLanguage.English))

        repository.failure = null
        assertEquals(Outcome.Success(listOf(template)), repository.templates(AppLanguage.English))
    }
}
