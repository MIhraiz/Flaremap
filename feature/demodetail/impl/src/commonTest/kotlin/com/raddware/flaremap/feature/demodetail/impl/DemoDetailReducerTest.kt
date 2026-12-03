package com.raddware.flaremap.feature.demodetail.impl

import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Every partial in each phase the detail uses (MVI-06), with and without a notice (ADR 0010, L8), and each failure
 * kind as its own State (UI-16, L2, L7).
 */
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
    private val notices = listOf(null, DemoDetailNotice.RefreshFailed)
    private val otherKinds = listOf<ScreenError>(DemoDetailFailure.DidNotLoad, ScreenError.Unexpected)

    @Test
    fun loadingWithNoDetailShownIsLoading() {
        for (notice in notices) {
            assertEquals(
                loading.with(notice),
                DemoDetailReducer.reduce(loading.with(notice), DemoDetailPartial.Loading),
            )
            assertEquals(loading.with(notice), DemoDetailReducer.reduce(error.with(notice), DemoDetailPartial.Loading))
        }
    }

    @Test
    fun loadingWithTextShownIsRefreshing() {
        for (notice in notices) {
            for (state in listOf(content, refreshing)) {
                assertEquals(
                    refreshing.with(notice),
                    DemoDetailReducer.reduce(state.with(notice), DemoDetailPartial.Loading),
                )
            }
        }
    }

    /** Dune's name stays on screen while it loads again, not a full-screen loading state. */
    @Test
    fun loadingWithAFoundItemWithNoTextStaysEmptyWithItsName() {
        for (notice in notices) {
            for (state in listOf(found, foundLoading)) {
                assertEquals(
                    found.with(notice),
                    DemoDetailReducer.reduce(state.with(notice), DemoDetailPartial.Loading),
                )
            }
        }
    }

    /** No phase change clears a notice (MVI-02, ADR 0010). */
    @Test
    fun loadedWithTextIsContentAndWithBlankTextIsEmptyKeepingTheDetailAndTheNotice() {
        for (notice in notices) {
            for (state in all) {
                assertEquals(
                    content.with(notice),
                    DemoDetailReducer.reduce(state.with(notice), DemoDetailPartial.Loaded(detail)),
                )
                assertEquals(
                    found.with(notice),
                    DemoDetailReducer.reduce(state.with(notice), DemoDetailPartial.Loaded(blank)),
                )
            }
        }
    }

    /**
     * A removed item replaces whatever is shown with its error and clears the detail (E3; owner, 2026-12-03, "Show
     * 'removed' screen"; ADR 0010). It is not a refresh failure, so it sets no notice, and only an Intent clears one.
     */
    @Test
    fun aRemovedItemReplacesTheDetailInEveryPhase() {
        val removed = loading.copy(phase = ScreenPhase.Error(DemoDetailFailure.Removed))
        for (notice in notices) {
            for (state in all) {
                assertEquals(
                    removed.with(notice),
                    DemoDetailReducer.reduce(state.with(notice), DemoDetailPartial.Failed(DemoDetailFailure.Removed)),
                )
            }
        }
    }

    /** E2, then E6: each other kind with nothing shown is its own error. */
    @Test
    fun eachOtherFailureKindWithNothingShownIsItsOwnError() {
        for (kind in otherKinds) {
            for (notice in notices) {
                for (state in listOf(loading, error)) {
                    assertEquals(
                        loading.copy(phase = ScreenPhase.Error(kind), notice = notice),
                        DemoDetailReducer.reduce(state.with(notice), DemoDetailPartial.Failed(kind)),
                    )
                }
            }
        }
    }

    /** E5: a detail already shown stays, its phase following its text, and the refresh failure is a notice (MVI-02). */
    @Test
    fun eachOtherFailureKindWithTheDetailShownKeepsItAndIsTheRefreshNotice() {
        for (kind in otherKinds) {
            for (notice in notices) {
                for (state in listOf(content, refreshing)) {
                    assertEquals(
                        content.with(DemoDetailNotice.RefreshFailed),
                        DemoDetailReducer.reduce(state.with(notice), DemoDetailPartial.Failed(kind)),
                    )
                }
                for (state in listOf(found, foundLoading)) {
                    assertEquals(
                        found.with(DemoDetailNotice.RefreshFailed),
                        DemoDetailReducer.reduce(state.with(notice), DemoDetailPartial.Failed(kind)),
                    )
                }
            }
        }
    }

    @Test
    fun clearingTheNoticeChangesNothingElse() {
        for (notice in notices) {
            for (state in all) {
                assertEquals(state, DemoDetailReducer.reduce(state.with(notice), DemoDetailPartial.NoticeCleared))
            }
        }
    }

    private fun DemoDetailState.with(notice: DemoDetailNotice?) = copy(notice = notice)
}
