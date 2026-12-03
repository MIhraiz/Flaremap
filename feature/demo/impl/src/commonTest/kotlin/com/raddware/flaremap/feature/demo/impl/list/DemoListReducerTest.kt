package com.raddware.flaremap.feature.demo.impl.list

import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import kotlin.test.Test
import kotlin.test.assertEquals

/** Every partial in each phase the list uses (MVI-06), with and without a notice (ADR 0010, L8). */
class DemoListReducerTest {
    private val items = listOf(DemoItem("1", "One", "First line"), DemoItem("2", "Two", null))
    private val loading = DemoListState()
    private val empty = DemoListState(phase = ScreenPhase.Empty)
    private val error = DemoListState(phase = ScreenPhase.Error(DemoListFailure.DidNotLoad))
    private val content = DemoListState(phase = ScreenPhase.Content(), items = items)
    private val refreshing = content.copy(phase = ScreenPhase.Content(isRefreshing = true))
    private val all = listOf(loading, empty, error, content, refreshing)
    private val notices = listOf(null, DemoListNotice.ItemGone, DemoListNotice.RefreshFailed)

    @Test
    fun loading() {
        for (notice in notices) {
            assertEquals(loading.with(notice), DemoListReducer.reduce(loading.with(notice), DemoListPartial.Loading))
            assertEquals(loading.with(notice), DemoListReducer.reduce(empty.with(notice), DemoListPartial.Loading))
            assertEquals(loading.with(notice), DemoListReducer.reduce(error.with(notice), DemoListPartial.Loading))
            assertEquals(refreshing.with(notice), DemoListReducer.reduce(content.with(notice), DemoListPartial.Loading))
            assertEquals(
                refreshing.with(notice),
                DemoListReducer.reduce(refreshing.with(notice), DemoListPartial.Loading),
            )
        }
    }

    /** No phase change clears a notice (MVI-02, ADR 0010). */
    @Test
    fun loadedWithItemsIsContentAndWithNoneIsEmptyAndKeepsTheNotice() {
        for (notice in notices) {
            for (state in all) {
                assertEquals(
                    content.with(notice),
                    DemoListReducer.reduce(state.with(notice), DemoListPartial.Loaded(items)),
                )
                assertEquals(
                    empty.with(notice),
                    DemoListReducer.reduce(state.with(notice), DemoListPartial.Loaded(emptyList())),
                )
            }
        }
    }

    /** Each failure kind the list can show reaches State as itself (UI-16, L7): E1, then E6. */
    @Test
    fun eachFailureKindWithNothingShownIsItsOwnErrorAndKeepsTheNotice() {
        val kinds = listOf<ScreenError>(DemoListFailure.DidNotLoad, ScreenError.Unexpected, ScreenError.Offline)
        for (kind in kinds) {
            for (notice in notices) {
                for (state in listOf(loading, empty, error)) {
                    assertEquals(
                        DemoListState(phase = ScreenPhase.Error(kind), notice = notice),
                        DemoListReducer.reduce(state.with(notice), DemoListPartial.Failed(kind)),
                    )
                }
            }
        }
    }

    /** E5: the items stay and the refresh failure is a notice, decided here from the State it lands on (MVI-02). */
    @Test
    fun eachFailureKindWithItemsShownKeepsThemAndIsTheRefreshNotice() {
        val kinds = listOf<ScreenError>(DemoListFailure.DidNotLoad, ScreenError.Unexpected, ScreenError.Offline)
        for (kind in kinds) {
            for (notice in notices) {
                for (state in listOf(content, refreshing)) {
                    assertEquals(
                        content.with(DemoListNotice.RefreshFailed),
                        DemoListReducer.reduce(state.with(notice), DemoListPartial.Failed(kind)),
                    )
                }
            }
        }
    }

    /** E4, replacing any older notice, in every phase; the phase and items stay. */
    @Test
    fun anItemGoneIsTheNoticeAndReplacesAnOlderOne() {
        for (notice in notices) {
            for (state in all) {
                assertEquals(
                    state.with(DemoListNotice.ItemGone),
                    DemoListReducer.reduce(state.with(notice), DemoListPartial.ItemGone),
                )
            }
        }
    }

    @Test
    fun clearingTheNoticeChangesNothingElse() {
        for (notice in notices) {
            for (state in all) {
                assertEquals(state, DemoListReducer.reduce(state.with(notice), DemoListPartial.NoticeCleared))
            }
        }
    }

    /** The open item is observed from navigation and changes nothing else, in every phase (ADR 0010, decision 1). */
    @Test
    fun theOpenItemChangesOnlyItself() {
        for (notice in notices) {
            for (state in all) {
                for (id in listOf("2", null)) {
                    val before = state.with(notice).copy(openItemId = "1")
                    assertEquals(
                        before.copy(openItemId = id),
                        DemoListReducer.reduce(before, DemoListPartial.OpenItemChanged(id)),
                    )
                }
            }
        }
    }

    private fun DemoListState.with(notice: DemoListNotice?) = copy(notice = notice)
}
