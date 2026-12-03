package com.raddware.flaremap.feature.demo.impl.list

import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import kotlin.test.Test
import kotlin.test.assertEquals

/** Every partial in each phase the list uses (MVI-06). */
class DemoListReducerTest {
    private val items = listOf(DemoItem("1", "One", "First line"), DemoItem("2", "Two", null))
    private val loading = DemoListState()
    private val empty = DemoListState(phase = ScreenPhase.Empty)
    private val error = DemoListState(phase = ScreenPhase.Error(ScreenError.Unexpected))
    private val content = DemoListState(phase = ScreenPhase.Content(), items = items)
    private val refreshing = content.copy(phase = ScreenPhase.Content(isRefreshing = true))

    @Test
    fun loading() {
        assertEquals(loading, DemoListReducer.reduce(loading, DemoListPartial.Loading))
        assertEquals(loading, DemoListReducer.reduce(empty, DemoListPartial.Loading))
        assertEquals(loading, DemoListReducer.reduce(error, DemoListPartial.Loading))
        assertEquals(refreshing, DemoListReducer.reduce(content, DemoListPartial.Loading))
        assertEquals(refreshing, DemoListReducer.reduce(refreshing, DemoListPartial.Loading))
    }

    @Test
    fun loadedWithItemsIsContentAndWithNoneIsEmpty() {
        for (state in listOf(loading, empty, error, content, refreshing)) {
            assertEquals(content, DemoListReducer.reduce(state, DemoListPartial.Loaded(items)))
            assertEquals(empty, DemoListReducer.reduce(state, DemoListPartial.Loaded(emptyList())))
        }
    }

    @Test
    fun aFailureWithNothingShownIsAnErrorAndWithItemsShownKeepsThem() {
        val failed = DemoListPartial.Failed(ScreenError.Offline)
        assertEquals(
            DemoListState(phase = ScreenPhase.Error(ScreenError.Offline)),
            DemoListReducer.reduce(loading, failed),
        )
        assertEquals(
            DemoListState(phase = ScreenPhase.Error(ScreenError.Offline)),
            DemoListReducer.reduce(empty, failed),
        )
        assertEquals(
            DemoListState(phase = ScreenPhase.Error(ScreenError.Offline)),
            DemoListReducer.reduce(error, failed),
        )
        assertEquals(content, DemoListReducer.reduce(refreshing, failed))
        assertEquals(content, DemoListReducer.reduce(content, failed))
    }

    /** Each failure kind the list can show reaches State as itself (UI-16, L7): E1, then E6. */
    @Test
    fun eachFailureKindWithNothingShownIsItsOwnError() {
        val kinds = listOf<ScreenError>(DemoListFailure.DidNotLoad, ScreenError.Unexpected)
        for (kind in kinds) {
            for (state in listOf(loading, empty, error)) {
                assertEquals(
                    DemoListState(phase = ScreenPhase.Error(kind)),
                    DemoListReducer.reduce(state, DemoListPartial.Failed(kind)),
                )
            }
            assertEquals(content, DemoListReducer.reduce(refreshing, DemoListPartial.Failed(kind)))
            assertEquals(content, DemoListReducer.reduce(content, DemoListPartial.Failed(kind)))
        }
    }
}
