package com.raddware.flaremap.feature.demo.impl.list

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.testing.StoreHarness
import com.raddware.flaremap.feature.demo.impl.FakeDemoNavigation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The list's Processor, Reducer and policy on a real Store (StoreHarness), with the fake navigation (NAV-02). */
class DemoListProcessorTest {
    private val items = listOf(DemoItem("1", "One", "First line"), DemoItem("2", "Two", null))
    private val navigation = FakeDemoNavigation()

    /**
     * Each subscription first gets [result] as it is then, and later whatever [updates] sends, as a repository's stream
     * would (KT-06).
     */
    private class FakeSource(var result: Outcome<List<DemoItem>>) : DemoItemSource {
        val updates = MutableSharedFlow<Outcome<List<DemoItem>>>()
        var subscriptions = 0

        override fun items(): Flow<Outcome<List<DemoItem>>> = flow {
            subscriptions++
            emit(result)
            emitAll(updates)
        }
    }

    private fun TestScope.harness(source: DemoItemSource) = StoreHarness(
        this,
        DemoListState(),
        StoreLogic(DemoListProcessor(source, navigation), DemoListReducer, ::demoListPolicy),
        startIntents = listOf(DemoListIntent.Load, DemoListIntent.ObserveOpenItem),
    )

    @Test
    fun theStartIntentLoadsTheItems() = runTest {
        val harness = harness(FakeSource(Outcome.Success(items)))
        advanceUntilIdle()

        assertEquals(DemoListState(ScreenPhase.Content(), items), harness.state)
    }

    /** The highlight follows the detail that navigation has open, and its closing (ADR 0010, decision 1; L4). */
    @Test
    fun theOpenItemFollowsNavigation() = runTest {
        val harness = harness(FakeSource(Outcome.Success(items)))
        advanceUntilIdle()
        assertEquals(null, harness.state.openItemId)

        navigation.openItem.value = "2"
        advanceUntilIdle()
        assertEquals(DemoListState(ScreenPhase.Content(), items, openItemId = "2"), harness.state)

        navigation.openItem.value = null
        advanceUntilIdle()
        assertEquals(DemoListState(ScreenPhase.Content(), items), harness.state)
    }

    @Test
    fun theOpenItemIsObservedOnceAndRetryDoesNotEndIt() = runTest {
        val harness = harness(FakeSource(Outcome.Success(items)))
        advanceUntilIdle()

        harness.dispatch(DemoListIntent.ObserveOpenItem)
        harness.dispatch(DemoListIntent.Retry)
        advanceUntilIdle()
        navigation.openItem.value = "1"
        advanceUntilIdle()

        assertEquals(1, navigation.openItemSubscriptions)
        assertEquals("1", harness.state.openItemId)
    }

    /** A restored back stack gives its open item before anything is tapped. */
    @Test
    fun anItemAlreadyOpenAtTheStartIsTheFirstOpenItem() = runTest {
        navigation.openItem.value = "3"
        val harness = harness(FakeSource(Outcome.Success(items)))
        advanceUntilIdle()

        assertEquals("3", harness.state.openItemId)
    }

    @Test
    fun aFailedLoadIsAnErrorAndRetryLoadsAgain() = runTest {
        val source = FakeSource(Outcome.Failure(AppError.Storage))
        val harness = harness(source)
        advanceUntilIdle()
        assertEquals(ScreenPhase.Error(DemoListFailure.DidNotLoad), harness.state.phase)

        source.result = Outcome.Success(items)
        harness.dispatch(DemoListIntent.Retry)
        advanceUntilIdle()

        assertEquals(DemoListState(ScreenPhase.Content(), items), harness.state)
        assertEquals(2, source.subscriptions)
    }

    @Test
    fun aRemovedItemLeavesTheListWithoutAReload() = runTest {
        val source = FakeSource(Outcome.Success(items))
        val harness = harness(source)
        advanceUntilIdle()

        source.updates.emit(Outcome.Success(items.drop(1)))
        advanceUntilIdle()

        assertEquals(DemoListState(ScreenPhase.Content(), items.drop(1)), harness.state)
        assertEquals(1, source.subscriptions)
    }

    @Test
    fun theLastItemRemovedIsEmpty() = runTest {
        val source = FakeSource(Outcome.Success(items))
        val harness = harness(source)
        advanceUntilIdle()

        source.updates.emit(Outcome.Success(emptyList()))
        advanceUntilIdle()

        assertEquals(DemoListState(ScreenPhase.Empty, emptyList()), harness.state)
    }

    @Test
    fun retrySubscribesAgainAndEndsTheEarlierSubscription() = runTest {
        val source = FakeSource(Outcome.Success(items))
        val harness = harness(source)
        advanceUntilIdle()

        harness.dispatch(DemoListIntent.Retry)
        advanceUntilIdle()
        source.updates.emit(Outcome.Success(items.take(1)))
        advanceUntilIdle()

        assertEquals(2, source.subscriptions)
        assertEquals(1, source.updates.subscriptionCount.value)
        assertEquals(DemoListState(ScreenPhase.Content(), items.take(1)), harness.state)
    }

    @Test
    fun aFailureLaterInTheStreamKeepsTheItemsShownAndIsTheRefreshNotice() = runTest {
        val source = FakeSource(Outcome.Success(items))
        val harness = harness(source)
        advanceUntilIdle()

        source.updates.emit(Outcome.Failure(AppError.Storage))
        advanceUntilIdle()

        assertEquals(DemoListState(ScreenPhase.Content(), items, DemoListNotice.RefreshFailed), harness.state)
    }

    /** The Reducer decides the notice from the State the failure lands on, so no earlier read can be stale. */
    @Test
    fun aSuccessStraightAfterByAFailureIsTheRefreshNotice() = runTest {
        val source = object : DemoItemSource {
            override fun items(): Flow<Outcome<List<DemoItem>>> =
                flowOf(Outcome.Success(items), Outcome.Failure(AppError.Storage))
        }
        val harness = harness(source)
        advanceUntilIdle()

        assertEquals(DemoListState(ScreenPhase.Content(), items, DemoListNotice.RefreshFailed), harness.state)
    }

    /** A throw after content goes through the Store's `failureOutput`, and the user is still told (E5). */
    @Test
    fun aStreamThatThrowsAfterContentKeepsTheItemsAndIsTheRefreshNotice() = runTest {
        val source = object : DemoItemSource {
            override fun items(): Flow<Outcome<List<DemoItem>>> = flow {
                emit(Outcome.Success(items))
                error("source")
            }
        }
        val harness = harness(source)
        advanceUntilIdle()

        assertEquals(DemoListState(ScreenPhase.Content(), items, DemoListNotice.RefreshFailed), harness.state)
        assertEquals(1, harness.failures.size)
    }

    @Test
    fun aNoticeStaysWhenTheItemsChange() = runTest {
        val source = FakeSource(Outcome.Success(items))
        val harness = harness(source)
        advanceUntilIdle()
        harness.dispatch(DemoListIntent.Open("9"))
        advanceUntilIdle()

        source.updates.emit(Outcome.Success(items.drop(1)))
        advanceUntilIdle()

        assertEquals(DemoListState(ScreenPhase.Content(), items.drop(1), DemoListNotice.ItemGone), harness.state)
    }

    @Test
    fun dismissingTheNoticeClearsIt() = runTest {
        val harness = harness(FakeSource(Outcome.Success(items)))
        advanceUntilIdle()
        harness.dispatch(DemoListIntent.Open("9"))
        advanceUntilIdle()

        harness.dispatch(DemoListIntent.DismissNotice)
        advanceUntilIdle()

        assertEquals(DemoListState(ScreenPhase.Content(), items), harness.state)
    }

    /** "Reload" on E4 and "Try again" on E5 are `Retry`: it clears the notice and loads again. */
    @Test
    fun retryClearsTheNoticeAndLoadsAgain() = runTest {
        val source = FakeSource(Outcome.Success(items))
        val harness = harness(source)
        advanceUntilIdle()
        source.updates.emit(Outcome.Failure(AppError.Storage))
        advanceUntilIdle()

        harness.dispatch(DemoListIntent.Retry)
        advanceUntilIdle()

        assertEquals(DemoListState(ScreenPhase.Content(), items), harness.state)
        assertEquals(2, source.subscriptions)
    }

    @Test
    fun aFailedRetryWithItemsShownKeepsThemAndIsTheRefreshNotice() = runTest {
        val source = FakeSource(Outcome.Success(items))
        val harness = harness(source)
        advanceUntilIdle()

        source.result = Outcome.Failure(AppError.Storage)
        harness.dispatch(DemoListIntent.Retry)
        advanceUntilIdle()

        assertEquals(DemoListState(ScreenPhase.Content(), items, DemoListNotice.RefreshFailed), harness.state)
    }

    /** Every error the source can give is the list's own "did not load" (E1), never the generic message (UI-16). */
    @Test
    fun everySourceErrorIsTheListsOwnDidNotLoad() = runTest {
        val errors = listOf(
            AppError.NotFound,
            AppError.Invalid,
            AppError.Storage,
            AppError.NotAvailable,
            AppError.Unexpected,
        )
        for (error in errors) {
            val harness = harness(FakeSource(Outcome.Failure(error)))
            advanceUntilIdle()

            assertEquals(ScreenPhase.Error(DemoListFailure.DidNotLoad), harness.state.phase, "$error")
        }
    }

    @Test
    fun aFailedLoadWithNothingShownIsNoNotice() = runTest {
        val harness = harness(FakeSource(Outcome.Failure(AppError.Storage)))
        advanceUntilIdle()

        assertEquals(DemoListState(ScreenPhase.Error(DemoListFailure.DidNotLoad)), harness.state)
    }

    @Test
    fun noItemsIsEmpty() = runTest {
        val harness = harness(FakeSource(Outcome.Success(emptyList())))
        advanceUntilIdle()

        assertEquals(ScreenPhase.Empty, harness.state.phase)
    }

    @Test
    fun aSecondTapInTheSameEventOpensTheDetailOnlyOnce() = runTest {
        val harness = harness(FakeSource(Outcome.Success(items)))
        advanceUntilIdle()

        harness.dispatch(DemoListIntent.Open("2"))
        harness.dispatch(DemoListIntent.Open("2"))
        advanceUntilIdle()

        assertEquals(listOf<FakeDemoNavigation.Call>(FakeDemoNavigation.Call.OpenDetail("2")), navigation.calls)
        assertEquals(null, harness.state.notice)
    }

    @Test
    fun openingAnItemThatIsNotShownIsTheItemGoneNoticeAndNavigatesNowhere() = runTest {
        val harness = harness(FakeSource(Outcome.Success(items)))
        advanceUntilIdle()

        harness.dispatch(DemoListIntent.Open("9"))
        advanceUntilIdle()

        assertEquals(emptyList(), navigation.calls)
        assertEquals(DemoListState(ScreenPhase.Content(), items, DemoListNotice.ItemGone), harness.state)
    }

    @Test
    fun aSourceThatThrowsIsAFailureAndTheStoreGoesOn() = runTest {
        val throwing = object : DemoItemSource {
            override fun items(): Flow<Outcome<List<DemoItem>>> = flow { error("source") }
        }
        val harness = harness(throwing)
        advanceUntilIdle()

        assertEquals(ScreenPhase.Error(ScreenError.Unexpected), harness.state.phase)
        assertEquals(1, harness.failures.size)
    }
}
