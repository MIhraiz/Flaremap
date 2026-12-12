package com.raddware.flaremap.feature.demodetail.impl

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.testing.StoreHarness
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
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

        override fun detail(id: String): Flow<Outcome<DemoDetail?>> {
            asked += id
            return flowOf(result)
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
    fun aFailedRetryWithTheDetailShownKeepsItAndIsTheRefreshNotice() = runTest {
        val source = FakeSource(Outcome.Success(detail))
        val harness = harness(source)
        advanceUntilIdle()

        source.result = Outcome.Failure(AppError.Storage)
        harness.dispatch(DemoDetailIntent.Retry)
        advanceUntilIdle()

        assertEquals(DemoDetailState("1", ScreenPhase.Content(), detail, DemoDetailNotice.RefreshFailed), harness.state)
    }

    @Test
    fun aFailedLoadWithNothingShownIsNoNotice() = runTest {
        val harness = harness(FakeSource(Outcome.Failure(AppError.Storage)))
        advanceUntilIdle()

        assertEquals(DemoDetailState("1", ScreenPhase.Error(DemoDetailFailure.DidNotLoad)), harness.state)
    }

    @Test
    fun aMissingItemIsRemoved() = runTest {
        val harness = harness(FakeSource(Outcome.Success(null)), itemId = "9")
        advanceUntilIdle()

        assertEquals(DemoDetailState("9", ScreenPhase.Error(DemoDetailFailure.Removed)), harness.state)
    }

    @Test
    fun anItemFoundRemovedWhileShownReplacesTheDetailWithNoNotice() = runTest {
        val source = FakeSource(Outcome.Success(detail))
        val harness = harness(source)
        advanceUntilIdle()

        source.result = Outcome.Success(null)
        harness.dispatch(DemoDetailIntent.Retry)
        advanceUntilIdle()

        assertEquals(DemoDetailState("1", ScreenPhase.Error(DemoDetailFailure.Removed)), harness.state)
    }

    @Test
    fun anItemWithNoTextIsEmptyAndKeepsItsName() = runTest {
        val blank = DemoDetail("4", "Dune sample", "")
        val harness = harness(FakeSource(Outcome.Success(blank)), itemId = "4")
        advanceUntilIdle()

        assertEquals(DemoDetailState("4", ScreenPhase.Empty, blank), harness.state)
    }

    /** `NotFound` from the source is the removed item (E3); every other error is "did not load" (E2), never generic. */
    @Test
    fun eachSourceErrorIsTheDetailsOwnFailure() = runTest {
        val expected = mapOf(
            AppError.NotFound to DemoDetailFailure.Removed,
            AppError.Invalid to DemoDetailFailure.DidNotLoad,
            AppError.Storage to DemoDetailFailure.DidNotLoad,
            AppError.NotAvailable to DemoDetailFailure.DidNotLoad,
            AppError.Unexpected to DemoDetailFailure.DidNotLoad,
        )
        for ((error, failure) in expected) {
            val harness = harness(FakeSource(Outcome.Failure(error)))
            advanceUntilIdle()

            assertEquals(ScreenPhase.Error(failure), harness.state.phase, "$error")
        }
    }

    @Test
    fun aFailedLoadIsAnErrorAndRetryLoadsAgain() = runTest {
        val source = FakeSource(Outcome.Failure(AppError.Storage))
        val harness = harness(source)
        advanceUntilIdle()
        assertEquals(ScreenPhase.Error(DemoDetailFailure.DidNotLoad), harness.state.phase)

        source.result = Outcome.Success(detail)
        harness.dispatch(DemoDetailIntent.Retry)
        advanceUntilIdle()

        assertEquals(DemoDetailState("1", ScreenPhase.Content(), detail), harness.state)
        assertEquals(listOf("1", "1"), source.asked)
    }

    /** A throw while the detail is shown goes through the Store's `failureOutput`, and the user is still told (E5). */
    @Test
    fun aSourceThatThrowsWhileTheDetailIsShownKeepsItAndIsTheRefreshNotice() = runTest {
        var throws = false
        val source = object : DemoDetailSource {
            override fun detail(id: String): Flow<Outcome<DemoDetail?>> =
                flow { if (throws) error("source") else emit(Outcome.Success(detail)) }
        }
        val harness = harness(source)
        advanceUntilIdle()

        throws = true
        harness.dispatch(DemoDetailIntent.Retry)
        advanceUntilIdle()

        assertEquals(DemoDetailState("1", ScreenPhase.Content(), detail, DemoDetailNotice.RefreshFailed), harness.state)
        assertEquals(1, harness.failures.size)
    }

    @Test
    fun dismissingTheNoticeClearsIt() = runTest {
        val source = FakeSource(Outcome.Success(detail))
        val harness = harness(source)
        advanceUntilIdle()
        source.result = Outcome.Failure(AppError.Storage)
        harness.dispatch(DemoDetailIntent.Retry)
        advanceUntilIdle()

        harness.dispatch(DemoDetailIntent.DismissNotice)
        advanceUntilIdle()

        assertEquals(DemoDetailState("1", ScreenPhase.Content(), detail), harness.state)
    }

    /** "Try again" on E5 is `Retry`: it clears the notice and loads again. */
    @Test
    fun retryClearsTheNoticeAndLoadsAgain() = runTest {
        val source = FakeSource(Outcome.Success(detail))
        val harness = harness(source)
        advanceUntilIdle()
        source.result = Outcome.Failure(AppError.Storage)
        harness.dispatch(DemoDetailIntent.Retry)
        advanceUntilIdle()

        source.result = Outcome.Success(detail)
        harness.dispatch(DemoDetailIntent.Retry)
        advanceUntilIdle()

        assertEquals(DemoDetailState("1", ScreenPhase.Content(), detail), harness.state)
        assertEquals(listOf("1", "1", "1"), source.asked)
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
            override fun detail(id: String): Flow<Outcome<DemoDetail?>> = flow { error("source") }
        }
        val harness = harness(throwing)
        advanceUntilIdle()

        assertEquals(ScreenPhase.Error(ScreenError.Unexpected), harness.state.phase)
        assertEquals(1, harness.failures.size)
    }

    /** S138: a detail that is open follows the app language, with no intent. */
    @Test
    fun anOpenDetailSwitchesItsTitleAndNoteWhenTheLanguageChanges() = runTest {
        val language = TestLanguageSource()
        val harness = harness(SampleDemoDetailSource(language), itemId = "2")
        advanceUntilIdle()
        val english = EnglishDemoDetailStrings.samples
        assertEquals(DemoDetail("2", english.birchTitle, english.birchNote), harness.state.detail)

        language.change(AppLanguage.Arabic)
        advanceUntilIdle()

        val arabic = ArabicDemoDetailStrings.samples
        assertEquals(DemoDetail("2", arabic.birchTitle, arabic.birchNote), harness.state.detail)
        assertEquals(ScreenPhase.Content(), harness.state.phase)
    }
}
