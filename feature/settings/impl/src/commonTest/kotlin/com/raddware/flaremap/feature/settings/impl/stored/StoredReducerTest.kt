package com.raddware.flaremap.feature.settings.impl.stored

import com.raddware.flaremap.core.data.inventory.DataCounts
import com.raddware.flaremap.core.data.inventory.ExportProgress
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.platform.DataPlace
import com.raddware.flaremap.feature.settings.impl.NoticeEntry
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Every partial in Loading, Content and Error (MVI-06), each with every export step, without and with a notice, no-ops
 * included. The Store's tests are `StoredProcessorTest`.
 */
class StoredReducerTest {
    private val counts = DataCounts(people = 1, illnesses = 2, checkIns = 3, meals = 4, sleep = 5, treatments = 6)
    private val more = counts.copy(meals = 9)
    private val notice = NoticeEntry<StoredNotice>(0, StoredNotice.RefreshFailed)
    private val loading = StoredState(DataPlace.PhoneOnly, canExport = true, counts = counts)
    private val phases = listOf(
        loading,
        loading.copy(phase = ScreenPhase.Content()),
        loading.copy(phase = ScreenPhase.Error(StoredFailure.DidNotLoad)),
    )
    private val exports = listOf(
        ExportStep.Ready,
        ExportStep.Running(),
        ExportStep.Running(ExportProgress(done = 1, total = 2)),
        ExportStep.Failed,
    )
    private val states = phases.flatMap { phase ->
        exports.flatMap { export ->
            listOf(phase.copy(export = export), phase.copy(export = export, notices = listOf(notice), noticeCount = 1))
        }
    }

    private fun reduce(state: StoredState, partial: StoredPartial) = StoredReducer.reduce(state, partial)

    /** Loading again with the counts shown changes nothing. */
    @Test
    fun loadingIsTheLoadingPhaseUnlessTheCountsShow() {
        for (state in states) {
            val expected = if (state.phase is ScreenPhase.Content) state else state.copy(phase = ScreenPhase.Loading)
            assertEquals(expected, reduce(state, StoredPartial.Loading), "$state")
        }
    }

    @Test
    fun loadedCountsAreContentAndLeaveTheExportAndTheNotices() {
        for (state in states) {
            val expected = state.copy(phase = ScreenPhase.Content(), counts = more)
            assertEquals(expected, reduce(state, StoredPartial.Loaded(more)), "$state")
        }
    }

    /** MVI-02: `Failed` in Content keeps the counts and the export and adds a numbered notice; elsewhere, the error. */
    @Test
    fun failedInContentIsANumberedNoticeAndElsewhereTheError() {
        for (state in states) {
            val expected = if (state.phase is ScreenPhase.Content) {
                val added = NoticeEntry<StoredNotice>(state.noticeCount, StoredNotice.RefreshFailed)
                state.copy(notices = state.notices + added, noticeCount = state.noticeCount + 1)
            } else {
                state.copy(phase = ScreenPhase.Error(ScreenError.Unexpected))
            }
            assertEquals(expected, reduce(state, StoredPartial.Failed(ScreenError.Unexpected)), "$state")
        }
    }

    /** The export's start and ends change the export and nothing else, in every phase. */
    @Test
    fun theExportsStepsChangeOnlyTheExport() {
        for (state in states) {
            val steps = listOf(
                StoredPartial.ExportStarted to ExportStep.Running(),
                StoredPartial.ExportEnded to ExportStep.Ready,
                StoredPartial.ExportFailed to ExportStep.Failed,
            )
            for ((partial, step) in steps) assertEquals(state.copy(export = step), reduce(state, partial), "$state")
        }
    }

    /** A late progress of an export that has ended does not bring "Exporting" back. */
    @Test
    fun aProgressCountsOnlyWhileAnExportRuns() {
        val later = ExportProgress(done = 2, total = 2)
        for (state in states) {
            val running = state.export is ExportStep.Running
            val expected = if (running) state.copy(export = ExportStep.Running(later)) else state
            assertEquals(expected, reduce(state, StoredPartial.ExportProgressed(later)), "$state")
        }
    }

    /** Clearing notices leaves the export and everything else alone; an unknown id clears nothing. */
    @Test
    fun clearingNoticesLeavesTheExportAlone() {
        val second = NoticeEntry<StoredNotice>(1, StoredNotice.RefreshFailed)
        for (state in states) {
            val shown = state.copy(notices = listOf(notice, second), noticeCount = 2)
            assertEquals(shown.copy(notices = listOf(second)), reduce(shown, StoredPartial.NoticeCleared(0)), "$state")
            assertEquals(shown, reduce(shown, StoredPartial.NoticeCleared(7)), "$state")
            val cleared = reduce(shown, StoredPartial.RefreshNoticesCleared)
            assertEquals(shown.copy(notices = emptyList()), cleared, "$state")
        }
    }
}
