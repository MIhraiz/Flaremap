package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.IllnessTemplate
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeTemplateRepositoryTest {
    private val template = IllnessTemplate("eczema", "Eczema", draft = true, metrics = emptyList())

    @Test
    fun itOffersWhatItWasGivenAndCanBeChanged() = runTest {
        val repository = FakeTemplateRepository(listOf(template))
        assertEquals(Outcome.Success(listOf(template)), repository.templates())

        repository.offered = emptyList()

        assertEquals(Outcome.Success(emptyList()), repository.templates())
    }

    @Test
    fun aSetFailureFailsTheCallUntilItIsCleared() = runTest {
        val repository = FakeTemplateRepository(listOf(template))
        repository.failure = AppError.Unexpected

        assertEquals(Outcome.Failure(AppError.Unexpected), repository.templates())

        repository.failure = null
        assertEquals(Outcome.Success(listOf(template)), repository.templates())
    }
}
