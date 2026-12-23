package com.raddware.flaremap.feature.treatments.impl.list

import com.raddware.flaremap.core.data.treatments.TreatmentKind
import com.raddware.flaremap.core.mvi.ScreenPhase
import kotlin.test.Test
import kotlin.test.assertEquals

/** Every partial of the list in the phases it uses (MVI-06). */
class TreatmentsReducerTest {
    private val row = TreatmentRow("t1", "Cream", TreatmentKind.Cream, false, listOf(480), false, false, emptyList())
    private val loading = TreatmentsState()
    private val content = TreatmentsState(ScreenPhase.Content(), listOf(row))
    private val empty = TreatmentsState(ScreenPhase.Empty)
    private val error = TreatmentsState(ScreenPhase.Error(TreatmentsFailure.DidNotLoad))

    private fun reduce(state: TreatmentsState, partial: TreatmentsPartial) = TreatmentsReducer.reduce(state, partial)

    @Test
    fun loadingKeepsShownTreatments() {
        assertEquals(loading, reduce(loading, TreatmentsPartial.Loading))
        assertEquals(loading, reduce(empty, TreatmentsPartial.Loading))
        assertEquals(loading, reduce(error, TreatmentsPartial.Loading))
        assertEquals(
            content.copy(phase = ScreenPhase.Content(isRefreshing = true)),
            reduce(content, TreatmentsPartial.Loading),
        )
    }

    @Test
    fun loadedRowsMoveBetweenEmptyAndContent() {
        assertEquals(content, reduce(loading, TreatmentsPartial.Loaded(listOf(row))))
        assertEquals(content, reduce(empty, TreatmentsPartial.Loaded(listOf(row))))
        assertEquals(content, reduce(error, TreatmentsPartial.Loaded(listOf(row))))
        assertEquals(empty, reduce(error, TreatmentsPartial.Loaded(emptyList())))
        assertEquals(empty, reduce(content, TreatmentsPartial.Loaded(emptyList())))
        assertEquals(empty, reduce(loading, TreatmentsPartial.Loaded(emptyList())))
    }

    @Test
    fun aFailureWithNothingShownIsTheErrorAndWithRowsIsTheNotice() {
        val failed = TreatmentsPartial.Failed(TreatmentsFailure.DidNotLoad)

        assertEquals(error, reduce(loading, failed))
        assertEquals(error, reduce(empty, failed))
        assertEquals(
            content.copy(notice = TreatmentsNotice.RefreshFailed),
            reduce(content.copy(phase = ScreenPhase.Content(isRefreshing = true)), failed),
        )
    }

    @Test
    fun aGoneTreatmentIsANoticeThatNoPhaseChangeClears() {
        val noticed = reduce(content, TreatmentsPartial.TreatmentGone)

        assertEquals(content.copy(notice = TreatmentsNotice.TreatmentGone), noticed)
        assertEquals(TreatmentsNotice.TreatmentGone, reduce(noticed, TreatmentsPartial.Loaded(emptyList())).notice)
        assertEquals(content, reduce(noticed, TreatmentsPartial.NoticeCleared))
    }

    @Test
    fun aTreatmentNotInUseIsItsOwnNotice() {
        val noticed = reduce(content, TreatmentsPartial.TreatmentNotInUse)

        assertEquals(content.copy(notice = TreatmentsNotice.NotInUse), noticed)
        assertEquals(content, reduce(noticed, TreatmentsPartial.NoticeCleared))
    }

    /** MVI-06: these change their own field in every phase and leave the phase alone. */
    @Test
    fun noticesAndTheOpenTreatmentKeepThePhaseInEveryPhase() {
        for (state in listOf(loading, empty, error, content)) {
            val notices = mapOf(
                TreatmentsPartial.TreatmentGone to TreatmentsNotice.TreatmentGone,
                TreatmentsPartial.TreatmentNotInUse to TreatmentsNotice.NotInUse,
            )
            for ((partial, notice) in notices) {
                assertEquals(state.copy(notice = notice), reduce(state, partial))
                assertEquals(state, reduce(state.copy(notice = notice), TreatmentsPartial.NoticeCleared))
            }
            assertEquals(
                state.copy(openTreatmentId = "t1"),
                reduce(state, TreatmentsPartial.OpenTreatmentChanged("t1")),
            )
        }
    }

    @Test
    fun theOpenTreatmentIsKept() {
        val opened = reduce(content, TreatmentsPartial.OpenTreatmentChanged("t1"))

        assertEquals(content.copy(openTreatmentId = "t1"), opened)
        assertEquals(content, reduce(opened, TreatmentsPartial.OpenTreatmentChanged(null)))
    }
}
