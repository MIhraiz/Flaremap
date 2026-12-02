package com.raddware.flaremap.feature.demodetail.impl

import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import kotlin.test.Test
import kotlin.test.assertEquals

/** Every partial in each phase the detail uses (MVI-06). */
class DemoDetailReducerTest {
    private val detail = DemoDetail("1", "One", "Note")
    private val loading = DemoDetailState("1")
    private val empty = loading.copy(phase = ScreenPhase.Empty)
    private val error = loading.copy(phase = ScreenPhase.Error(ScreenError.Unexpected))
    private val content = loading.copy(phase = ScreenPhase.Content(), detail = detail)
    private val refreshing = content.copy(phase = ScreenPhase.Content(isRefreshing = true))

    @Test
    fun loading() {
        assertEquals(loading, DemoDetailReducer.reduce(loading, DemoDetailPartial.Loading))
        assertEquals(loading, DemoDetailReducer.reduce(empty, DemoDetailPartial.Loading))
        assertEquals(loading, DemoDetailReducer.reduce(error, DemoDetailPartial.Loading))
        assertEquals(refreshing, DemoDetailReducer.reduce(content, DemoDetailPartial.Loading))
        assertEquals(refreshing, DemoDetailReducer.reduce(refreshing, DemoDetailPartial.Loading))
    }

    @Test
    fun loadedIsContentAndNotFoundIsEmpty() {
        for (state in listOf(loading, empty, error, content, refreshing)) {
            assertEquals(content, DemoDetailReducer.reduce(state, DemoDetailPartial.Loaded(detail)))
            assertEquals(empty, DemoDetailReducer.reduce(state, DemoDetailPartial.NotFound))
        }
    }

    @Test
    fun aFailureWithNothingShownIsAnErrorAndWithTheDetailShownKeepsIt() {
        val failed = DemoDetailPartial.Failed(ScreenError.Offline)
        assertEquals(
            loading.copy(phase = ScreenPhase.Error(ScreenError.Offline)),
            DemoDetailReducer.reduce(loading, failed),
        )
        assertEquals(
            loading.copy(phase = ScreenPhase.Error(ScreenError.Offline)),
            DemoDetailReducer.reduce(empty, failed),
        )
        assertEquals(
            loading.copy(phase = ScreenPhase.Error(ScreenError.Offline)),
            DemoDetailReducer.reduce(error, failed),
        )
        assertEquals(content, DemoDetailReducer.reduce(refreshing, failed))
        assertEquals(content, DemoDetailReducer.reduce(content, failed))
    }
}
