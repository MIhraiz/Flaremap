package com.raddware.flaremap.feature.illnesses.impl.templates

import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import kotlin.test.Test
import kotlin.test.assertEquals

/** Every partial in each phase the screen uses (MVI-06), with and without a notice (ADR 0010). */
class TemplatesReducerTest {
    private val eczema = TemplateOption("eczema", "Eczema", listOf("Itch", "Notes"))
    private val ibs = TemplateOption("ibs", "IBS", listOf("Abdominal pain"))
    private val offered = listOf(eczema, ibs)

    private val loading = TemplatesState()
    private val error = TemplatesState(phase = ScreenPhase.Error(TemplatesFailure.DidNotLoad))
    private val content = TemplatesState(phase = ScreenPhase.Content(), templates = offered)

    /** Blank is always offered, so no templates at all is still content. */
    private val contentWithNone = TemplatesState(phase = ScreenPhase.Content())
    private val shown = listOf(content, contentWithNone)
    private val all = listOf(loading, error) + shown + shown.map { it.refreshing() }
    private val notices = listOf(null, TemplatesNotice.RefreshFailed)
    private val kinds = listOf<ScreenError>(TemplatesFailure.DidNotLoad, ScreenError.Unexpected, ScreenError.Offline)

    @Test
    fun loadingWithNothingShownIsLoadingAndWithContentShownIsRefreshing() {
        for (notice in notices) {
            for (state in listOf(loading, error)) {
                val reduced = TemplatesReducer.reduce(state.with(notice), TemplatesPartial.Loading)
                assertEquals(loading.with(notice), reduced)
            }
            for (state in shown + shown.map { it.refreshing() }) {
                val expected = state.copy(phase = ScreenPhase.Content(isRefreshing = true)).with(notice)
                assertEquals(expected, TemplatesReducer.reduce(state.with(notice), TemplatesPartial.Loading))
            }
        }
    }

    /** No phase change clears a notice (MVI-02, ADR 0010); a list of none is content, never empty. */
    @Test
    fun loadedIsContentWhateverWasShownAndKeepsTheNotice() {
        for (notice in notices) {
            for (state in all) {
                assertEquals(
                    content.with(notice),
                    TemplatesReducer.reduce(state.with(notice), TemplatesPartial.Loaded(offered)),
                )
                assertEquals(
                    contentWithNone.with(notice),
                    TemplatesReducer.reduce(state.with(notice), TemplatesPartial.Loaded(emptyList())),
                )
            }
        }
    }

    /** Each failure kind reaches State as itself (UI-16) when nothing is shown. */
    @Test
    fun eachFailureKindWithNothingShownIsItsOwnErrorAndKeepsTheNotice() {
        for (kind in kinds) {
            for (notice in notices) {
                for (state in listOf(loading, error)) {
                    assertEquals(
                        TemplatesState(phase = ScreenPhase.Error(kind), notice = notice),
                        TemplatesReducer.reduce(state.with(notice), TemplatesPartial.Failed(kind)),
                    )
                }
            }
        }
    }

    /** The templates stay, and the failure is the refresh notice (MVI-02). */
    @Test
    fun eachFailureKindWithContentShownKeepsItAndIsTheRefreshNotice() {
        for (kind in kinds) {
            for (notice in notices) {
                for (state in shown) {
                    for (before in listOf(state, state.refreshing())) {
                        assertEquals(
                            state.with(TemplatesNotice.RefreshFailed),
                            TemplatesReducer.reduce(before.with(notice), TemplatesPartial.Failed(kind)),
                        )
                    }
                }
            }
        }
    }

    @Test
    fun clearingTheNoticeChangesNothingElse() {
        for (notice in notices) {
            for (state in all) {
                assertEquals(state, TemplatesReducer.reduce(state.with(notice), TemplatesPartial.NoticeCleared))
            }
        }
    }

    private fun TemplatesState.with(notice: TemplatesNotice?) = copy(notice = notice)

    private fun TemplatesState.refreshing() = copy(phase = ScreenPhase.Content(isRefreshing = true))
}
