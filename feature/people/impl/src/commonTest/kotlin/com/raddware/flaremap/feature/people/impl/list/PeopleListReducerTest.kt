package com.raddware.flaremap.feature.people.impl.list

import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import kotlin.test.Test
import kotlin.test.assertEquals

/** Every partial in each phase the list uses (MVI-06), with and without a notice. */
class PeopleListReducerTest {
    private val one = listOf(PersonRow("p1", "Sam", Accent.Blue, IdentityShape.Square, Relation.Me))
    private val several = one + PersonRow("p2", "Noor", Accent.Olive, IdentityShape.Arch, Relation.CaredFor)
    private val loading = PeopleListState()
    private val empty = PeopleListState(phase = ScreenPhase.Empty)
    private val error = PeopleListState(phase = ScreenPhase.Error(ScreenError.Unexpected))
    private val content = PeopleListState(phase = ScreenPhase.Content(), people = several)
    private val nothingShown = listOf(loading, empty, error)
    private val all = nothingShown + content
    private val notices = listOf(null, PeopleListNotice.RefreshFailed)
    private val kinds = listOf(ScreenError.Unexpected, ScreenError.Offline)

    @Test
    fun loadingWithNothingShownIsLoading() {
        for (notice in notices) {
            for (state in nothingShown) {
                assertEquals(
                    loading.with(notice),
                    PeopleListReducer.reduce(state.with(notice), PeopleListPartial.Loading),
                )
            }
        }
    }

    /** The people stay as they are while they load again (S402). */
    @Test
    fun loadingWithPeopleShownChangesNothing() {
        for (notice in notices) {
            assertEquals(
                content.with(notice),
                PeopleListReducer.reduce(content.with(notice), PeopleListPartial.Loading),
            )
        }
    }

    /** One person and several are both content; nobody is empty; no phase change clears a notice (MVI-02). */
    @Test
    fun loadedPeopleAreContentAndNobodyIsEmptyAndTheNoticeStays() {
        for (notice in notices) {
            for (state in all) {
                assertEquals(
                    PeopleListState(ScreenPhase.Content(), one, notice),
                    PeopleListReducer.reduce(state.with(notice), PeopleListPartial.Loaded(one)),
                )
                assertEquals(
                    PeopleListState(ScreenPhase.Content(), several, notice),
                    PeopleListReducer.reduce(state.with(notice), PeopleListPartial.Loaded(several)),
                )
                assertEquals(
                    PeopleListState(ScreenPhase.Empty, emptyList(), notice),
                    PeopleListReducer.reduce(state.with(notice), PeopleListPartial.Loaded(emptyList())),
                )
            }
        }
    }

    /** Each failure kind reaches State as itself (UI-16). */
    @Test
    fun eachFailureWithNothingShownIsItsOwnErrorAndKeepsTheNotice() {
        for (kind in kinds) {
            for (notice in notices) {
                for (state in nothingShown) {
                    assertEquals(
                        PeopleListState(phase = ScreenPhase.Error(kind), notice = notice),
                        PeopleListReducer.reduce(state.with(notice), PeopleListPartial.Failed(kind)),
                    )
                }
            }
        }
    }

    /** MVI-02: the people stay and the failure is the refresh notice. */
    @Test
    fun eachFailureWithPeopleShownKeepsThemAndIsTheRefreshNotice() {
        for (kind in kinds) {
            for (notice in notices) {
                assertEquals(
                    content.with(PeopleListNotice.RefreshFailed),
                    PeopleListReducer.reduce(content.with(notice), PeopleListPartial.Failed(kind)),
                )
            }
        }
    }

    @Test
    fun clearingTheNoticeChangesNothingElse() {
        for (notice in notices) {
            for (state in all) {
                assertEquals(state, PeopleListReducer.reduce(state.with(notice), PeopleListPartial.NoticeCleared))
            }
        }
    }

    private fun PeopleListState.with(notice: PeopleListNotice?) = copy(notice = notice)
}
