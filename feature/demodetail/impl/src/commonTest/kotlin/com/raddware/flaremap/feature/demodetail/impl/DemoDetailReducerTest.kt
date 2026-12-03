package com.raddware.flaremap.feature.demodetail.impl

import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import kotlin.test.Test
import kotlin.test.assertEquals

/** Every partial in each phase the detail uses (MVI-06), and each failure kind as its own State (UI-16, L2, L7). */
class DemoDetailReducerTest {
    private val detail = DemoDetail("1", "One", "Note")
    private val blank = DemoDetail("1", "One", " ")
    private val loading = DemoDetailState("1")
    private val error = loading.copy(phase = ScreenPhase.Error(DemoDetailFailure.DidNotLoad))
    private val content = loading.copy(phase = ScreenPhase.Content(), detail = detail)
    private val refreshing = content.copy(phase = ScreenPhase.Content(isRefreshing = true))

    /** Found, with no text (L2): the detail stays, so its name shows. */
    private val found = loading.copy(phase = ScreenPhase.Empty, detail = blank)
    private val foundLoading = found.copy(phase = ScreenPhase.Loading)
    private val all = listOf(loading, error, found, foundLoading, content, refreshing)

    @Test
    fun loadingWithNoDetailShownIsLoading() {
        assertEquals(loading, DemoDetailReducer.reduce(loading, DemoDetailPartial.Loading))
        assertEquals(loading, DemoDetailReducer.reduce(error, DemoDetailPartial.Loading))
    }

    @Test
    fun loadingWithTextShownIsRefreshing() {
        assertEquals(refreshing, DemoDetailReducer.reduce(content, DemoDetailPartial.Loading))
        assertEquals(refreshing, DemoDetailReducer.reduce(refreshing, DemoDetailPartial.Loading))
    }

    /** Dune's name stays on screen while it loads again, not a full-screen loading state. */
    @Test
    fun loadingWithAFoundItemWithNoTextStaysEmptyWithItsName() {
        assertEquals(found, DemoDetailReducer.reduce(found, DemoDetailPartial.Loading))
        assertEquals(found, DemoDetailReducer.reduce(foundLoading, DemoDetailPartial.Loading))
    }

    @Test
    fun loadedWithTextIsContentAndWithBlankTextIsEmptyKeepingTheDetail() {
        for (state in all) {
            assertEquals(content, DemoDetailReducer.reduce(state, DemoDetailPartial.Loaded(detail)))
            assertEquals(found, DemoDetailReducer.reduce(state, DemoDetailPartial.Loaded(blank)))
        }
    }

    /**
     * A removed item replaces whatever is shown with its error and clears the detail (E3; owner, 2026-12-03, "Show
     * 'removed' screen"; ADR 0010).
     */
    @Test
    fun aRemovedItemReplacesTheDetailInEveryPhase() {
        val removed = loading.copy(phase = ScreenPhase.Error(DemoDetailFailure.Removed))
        for (state in all) {
            assertEquals(removed, DemoDetailReducer.reduce(state, DemoDetailPartial.Failed(DemoDetailFailure.Removed)))
        }
    }

    /** E2 and E3, then E6: each kind with nothing shown is its own error. */
    @Test
    fun eachFailureKindWithNothingShownIsItsOwnError() {
        val kinds = listOf<ScreenError>(DemoDetailFailure.DidNotLoad, DemoDetailFailure.Removed, ScreenError.Unexpected)
        for (kind in kinds) {
            for (state in listOf(loading, error)) {
                assertEquals(
                    loading.copy(phase = ScreenPhase.Error(kind)),
                    DemoDetailReducer.reduce(state, DemoDetailPartial.Failed(kind)),
                )
            }
        }
    }

    /** A detail already shown stays shown for every other failure (MVI-02); its phase follows its text. */
    @Test
    fun eachOtherFailureKindWithTheDetailShownKeepsIt() {
        val kinds = listOf<ScreenError>(DemoDetailFailure.DidNotLoad, ScreenError.Unexpected)
        for (kind in kinds) {
            assertEquals(content, DemoDetailReducer.reduce(content, DemoDetailPartial.Failed(kind)))
            assertEquals(content, DemoDetailReducer.reduce(refreshing, DemoDetailPartial.Failed(kind)))
            assertEquals(found, DemoDetailReducer.reduce(found, DemoDetailPartial.Failed(kind)))
            assertEquals(found, DemoDetailReducer.reduce(foundLoading, DemoDetailPartial.Failed(kind)))
        }
    }
}
