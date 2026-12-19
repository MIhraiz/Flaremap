package com.raddware.flaremap.feature.today.impl.today

import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import kotlin.test.Test
import kotlin.test.assertEquals

/** Every partial in each phase Today uses (MVI-06), with and without a notice. */
class TodayReducerTest {
    private val sam = TodayPerson("Sam", Accent.Blue, IdentityShape.Square)
    private val noor = TodayPerson("Noor", Accent.Olive, IdentityShape.Arch)
    private val loading = TodayState()
    private val error = TodayState(phase = ScreenPhase.Error(ScreenError.Unexpected))
    private val someone = TodayState(phase = ScreenPhase.Content(), person = sam)
    private val nobody = TodayState(phase = ScreenPhase.Content())
    private val notShown = listOf(loading, error)
    private val shown = listOf(someone, nobody, someone.copy(isOutOfDate = true), nobody.copy(isOutOfDate = true))
    private val notices = listOf(null, TodayNotice.RefreshFailed)
    private val kinds = listOf(TodayFailure.DidNotLoad, ScreenError.Unexpected, ScreenError.Offline)

    @Test
    fun loadingBeforeTodayIsShownIsLoading() = forEach(notShown) { state, notice ->
        assertEquals(loading.copy(notice = notice), TodayReducer.reduce(state, TodayPartial.Loading))
    }

    @Test
    fun loadingWithSomeoneOrNobodyShownChangesNothing() = forEach(shown) { state, _ ->
        assertEquals(state, TodayReducer.reduce(state, TodayPartial.Loading))
    }

    /**
     * What is shown is up to date again. Nobody is content too, so Today is blank under a bar with no avatar (S930).
     */
    @Test
    fun thePersonOrNobodyLoadedIsContentAndTheNoticeStays() = forEach(notShown + shown) { state, notice ->
        for (person in listOf(noor, null)) {
            assertEquals(
                TodayState(ScreenPhase.Content(), person, notice),
                TodayReducer.reduce(state, TodayPartial.Loaded(person)),
            )
        }
    }

    /** Each failure kind reaches State as itself (UI-16). */
    @Test
    fun eachFailureBeforeTodayIsShownIsItsOwnErrorAndKeepsTheNotice() = forEach(notShown) { state, notice ->
        for (kind in kinds) {
            assertEquals(
                TodayState(phase = ScreenPhase.Error(kind), notice = notice),
                TodayReducer.reduce(state, TodayPartial.Failed(kind)),
            )
        }
    }

    /** MVI-02: the person, or nobody, stays and the failure is the refresh notice. */
    @Test
    fun eachFailureWithSomeoneOrNobodyShownKeepsThemAndIsTheRefreshNotice() = forEach(shown) { state, _ ->
        for (kind in kinds) {
            assertEquals(
                state.copy(notice = TodayNotice.RefreshFailed, isOutOfDate = true),
                TodayReducer.reduce(state, TodayPartial.Failed(kind)),
            )
        }
    }

    @Test
    fun clearingTheNoticeChangesNothingElse() = forEach(notShown + shown) { state, _ ->
        assertEquals(state.copy(notice = null), TodayReducer.reduce(state, TodayPartial.NoticeCleared))
    }

    private fun forEach(states: List<TodayState>, check: (TodayState, TodayNotice?) -> Unit) {
        for (notice in notices) for (state in states) check(state.copy(notice = notice), notice)
    }
}
