package com.raddware.flaremap.feature.demodetail.impl

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.testing.StoreHarness
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The detail's Processor, Reducer and policy on a real Store (StoreHarness), with the fake navigation (NAV-02). */
class DemoDetailProcessorTest {
    private val detail = DemoDetail("1", "One", "Note")
    private val navigation = FakeDemoDetailNavigation()

    private class FakeSource(var result: Outcome<DemoDetail?>) : DemoDetailSource {
        val asked = mutableListOf<String>()

        override suspend fun detail(id: String): Outcome<DemoDetail?> {
            asked += id
            return result
        }
    }

    private fun TestScope.harness(source: DemoDetailSource, itemId: String = "1") = StoreHarness(
        this,
        DemoDetailState(itemId),
        StoreLogic(DemoDetailProcessor(source, navigation), DemoDetailReducer, ::demoDetailPolicy),
        startIntents = listOf<DemoDetailIntent>(DemoDetailIntent.Load),
    )

    @Test
    fun theStartIntentLoadsTheDetailOfTheStatesItem() = runTest {
        val source = FakeSource(Outcome.Success(detail))
        val harness = harness(source, itemId = "2")
        advanceUntilIdle()

        assertEquals(DemoDetailState("2", ScreenPhase.Content(), detail), harness.state)
        assertEquals(listOf("2"), source.asked)
    }

    @Test
    fun aFailedLoadWithTheDetailShownKeepsItAndIsAnEffect() = runTest {
        val source = FakeSource(Outcome.Success(detail))
        val harness = harness(source)
        advanceUntilIdle()

        source.result = Outcome.Failure(AppError.Storage)
        harness.dispatch(DemoDetailIntent.Retry)
        advanceUntilIdle()

        assertEquals(DemoDetailState("1", ScreenPhase.Content(), detail), harness.state)
        assertEquals(listOf<DemoDetailEffect>(DemoDetailEffect.LoadFailed), harness.effects)
    }

    @Test
    fun aFailedLoadWithNothingShownIsNoEffect() = runTest {
        val harness = harness(FakeSource(Outcome.Failure(AppError.Storage)))
        advanceUntilIdle()

        assertEquals(emptyList(), harness.effects)
    }

    @Test
    fun anUnknownItemIsEmpty() = runTest {
        val harness = harness(FakeSource(Outcome.Success(null)), itemId = "9")
        advanceUntilIdle()

        assertEquals(DemoDetailState("9", ScreenPhase.Empty), harness.state)
    }

    @Test
    fun aFailedLoadIsAnErrorAndRetryLoadsAgain() = runTest {
        val source = FakeSource(Outcome.Failure(AppError.Storage))
        val harness = harness(source)
        advanceUntilIdle()
        assertEquals(ScreenPhase.Error(ScreenError.Unexpected), harness.state.phase)

        source.result = Outcome.Success(detail)
        harness.dispatch(DemoDetailIntent.Retry)
        advanceUntilIdle()

        assertEquals(DemoDetailState("1", ScreenPhase.Content(), detail), harness.state)
        assertEquals(listOf("1", "1"), source.asked)
    }

    @Test
    fun aSecondBackInTheSameEventLeavesOnlyOnce() = runTest {
        val harness = harness(FakeSource(Outcome.Success(detail)))
        advanceUntilIdle()

        harness.dispatch(DemoDetailIntent.Back)
        harness.dispatch(DemoDetailIntent.Back)
        advanceUntilIdle()

        assertEquals(listOf<FakeDemoDetailNavigation.Call>(FakeDemoDetailNavigation.Call.Back), navigation.calls)
    }

    @Test
    fun aSourceThatThrowsIsAFailureAndTheStoreGoesOn() = runTest {
        val throwing = object : DemoDetailSource {
            override suspend fun detail(id: String): Outcome<DemoDetail?> = error("source")
        }
        val harness = harness(throwing)
        advanceUntilIdle()

        assertEquals(ScreenPhase.Error(ScreenError.Unexpected), harness.state.phase)
        assertEquals(1, harness.failures.size)
    }
}
