package com.raddware.flaremap.feature.illnesses.impl.list

import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import kotlin.test.Test
import kotlin.test.assertEquals

/** Every partial in each phase the list uses (MVI-06), with and without a notice (ADR 0010). */
class IllnessesReducerTest {
    private val eczema = IllnessRow("1", "Eczema", Accent.Olive, IdentityShape.Arch, TodayValue.Level(3))
    private val migraine = IllnessRow("2", "Migraine", Accent.Violet, IdentityShape.Pill, TodayValue.NoEntry)
    private val asthma = IllnessRow("3", "Asthma", Accent.Blue, IdentityShape.Square, TodayValue.NoValue)
    private val active = listOf(eczema, migraine)
    private val archived = listOf(asthma)

    private val loading = IllnessesState()
    private val empty = IllnessesState(phase = ScreenPhase.Empty)
    private val error = IllnessesState(phase = ScreenPhase.Error(IllnessesFailure.DidNotLoad))
    private val content = IllnessesState(phase = ScreenPhase.Content(), active = active, archived = archived)
    private val onlyActive = content.copy(archived = emptyList())
    private val onlyArchived = content.copy(active = emptyList())
    private val shown = listOf(content, onlyActive, onlyArchived)
    private val all = listOf(loading, empty, error) + shown + shown.map { it.refreshing() }
    private val notices = listOf(null, IllnessesNotice.IllnessGone, IllnessesNotice.RefreshFailed)
    private val kinds = listOf<ScreenError>(IllnessesFailure.DidNotLoad, ScreenError.Unexpected, ScreenError.Offline)

    @Test
    fun loadingWithNothingShownIsLoadingAndWithIllnessesShownIsRefreshing() {
        for (notice in notices) {
            for (state in listOf(loading, empty, error)) {
                val reduced = IllnessesReducer.reduce(state.with(notice), IllnessesPartial.Loading)
                assertEquals(loading.with(notice), reduced)
            }
            for (state in shown + shown.map { it.refreshing() }) {
                val expected = state.copy(phase = ScreenPhase.Content(isRefreshing = true)).with(notice)
                assertEquals(expected, IllnessesReducer.reduce(state.with(notice), IllnessesPartial.Loading))
            }
        }
    }

    /** No phase change clears a notice (MVI-02, ADR 0010); the open illness stays too. */
    @Test
    fun loadedWithAnyIllnessIsContentAndWithNoneIsEmptyAndKeepsTheNotice() {
        for (notice in notices) {
            for (state in all) {
                val before = state.with(notice).copy(openIllnessId = "1")
                val loads = mapOf(
                    content to IllnessesPartial.Loaded(active, archived),
                    onlyActive to IllnessesPartial.Loaded(active, emptyList()),
                    onlyArchived to IllnessesPartial.Loaded(emptyList(), archived),
                    empty to IllnessesPartial.Loaded(emptyList(), emptyList()),
                )
                for ((expected, partial) in loads) {
                    assertEquals(
                        expected.with(notice).copy(openIllnessId = "1"),
                        IllnessesReducer.reduce(before, partial),
                    )
                }
            }
        }
    }

    /** Each failure kind reaches State as itself (UI-16) when nothing is shown. */
    @Test
    fun eachFailureKindWithNothingShownIsItsOwnErrorAndKeepsTheNotice() {
        for (kind in kinds) {
            for (notice in notices) {
                for (state in listOf(loading, empty, error)) {
                    assertEquals(
                        IllnessesState(phase = ScreenPhase.Error(kind), notice = notice),
                        IllnessesReducer.reduce(state.with(notice), IllnessesPartial.Failed(kind)),
                    )
                }
            }
        }
    }

    /** The illnesses stay, archived ones alone included, and the failure is the refresh notice (MVI-02). */
    @Test
    fun eachFailureKindWithIllnessesShownKeepsThemAndIsTheRefreshNotice() {
        for (kind in kinds) {
            for (notice in notices) {
                for (state in shown) {
                    for (before in listOf(state, state.refreshing())) {
                        assertEquals(
                            state.with(IllnessesNotice.RefreshFailed),
                            IllnessesReducer.reduce(before.with(notice), IllnessesPartial.Failed(kind)),
                        )
                    }
                }
            }
        }
    }

    @Test
    fun anIllnessGoneIsTheNoticeAndReplacesAnOlderOne() {
        for (notice in notices) {
            for (state in all) {
                val open = state.copy(openIllnessId = "1")
                assertEquals(
                    open.with(IllnessesNotice.IllnessGone),
                    IllnessesReducer.reduce(open.with(notice), IllnessesPartial.IllnessGone),
                )
            }
        }
    }

    @Test
    fun clearingTheNoticeChangesNothingElse() {
        for (notice in notices) {
            for (state in all) {
                val open = state.copy(openIllnessId = "1")
                assertEquals(open, IllnessesReducer.reduce(open.with(notice), IllnessesPartial.NoticeCleared))
            }
        }
    }

    /** The open illness is observed from navigation and changes nothing else (ADR 0010, decision 1). */
    @Test
    fun theOpenIllnessChangesOnlyItself() {
        for (notice in notices) {
            for (state in all) {
                for (id in listOf("2", null)) {
                    val before = state.with(notice).copy(openIllnessId = "1")
                    assertEquals(
                        before.copy(openIllnessId = id),
                        IllnessesReducer.reduce(before, IllnessesPartial.OpenIllnessChanged(id)),
                    )
                }
            }
        }
    }

    private fun IllnessesState.with(notice: IllnessesNotice?) = copy(notice = notice)

    private fun IllnessesState.refreshing() = copy(phase = ScreenPhase.Content(isRefreshing = true))
}
