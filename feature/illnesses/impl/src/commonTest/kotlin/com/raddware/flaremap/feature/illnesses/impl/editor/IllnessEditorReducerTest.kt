package com.raddware.flaremap.feature.illnesses.impl.editor

import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import kotlin.test.Test
import kotlin.test.assertEquals

private val ITCH = MetricDetails(MetricType.Scale, "Itch", required = true, MetricDirection.Lower, unit = null)
private val SLEEP = MetricDetails(MetricType.Duration, "Sleep", required = false, MetricDirection.Higher, unit = null)
private val PHOTO = MetricDetails(MetricType.Photo, "Photo", required = false, MetricDirection.None, unit = null)

/** Every partial in each phase the editor uses (MVI-06), with and without work, an error, a question or an archive. */
class IllnessEditorReducerTest {
    private val itch = DraftMetric("m1", "m1", ITCH)
    private val sleep = DraftMetric("m2", "m2", SLEEP)
    private val photo = DraftMetric("m3", "m3", PHOTO)
    private val storedForm = IllnessForm("Eczema", Accent.Blue, IdentityShape.Arch, listOf(itch, sleep, photo))
    private val typedForm = storedForm.copy(name = "Eczema, hands")

    private val loading = IllnessEditorState(illnessId = "i1")
    private val didNotLoad = loading.copy(phase = ScreenPhase.Error(IllnessEditorFailure.DidNotLoad))
    private val removed = loading.copy(phase = ScreenPhase.Error(IllnessEditorFailure.Removed))
    private val shown = loading.copy(phase = ScreenPhase.Content(), form = typedForm, loaded = storedForm)
    private val archived = shown.copy(form = storedForm, archived = true)
    private val nothingShown = listOf(loading, didNotLoad, removed)
    private val notEditable = listOf(
        loading,
        didNotLoad,
        archived,
        shown.copy(work = IllnessEditorWork.Saving),
        shown.copy(work = IllnessEditorWork.Archiving),
        archived.copy(work = IllnessEditorWork.Restoring),
    )
    private val errors = listOf(
        null,
        IllnessEditorError.SaveFailed,
        IllnessEditorError.NameMissing,
        IllnessEditorError.ArchiveFailed,
        IllnessEditorError.RestoreFailed,
        IllnessEditorError.RefreshFailed,
    )
    private val questions = listOf(
        null,
        IllnessEditorConfirm.Archive("Eczema"),
        IllnessEditorConfirm.Discard(),
        IllnessEditorConfirm.Discard(thenArchive = true),
    )

    private fun reduce(state: IllnessEditorState, partial: IllnessEditorPartial) =
        IllnessEditorReducer.reduce(state, partial)

    @Test
    fun loadingWithNothingShownIsLoadingAndWithTheFormShownChangesNothing() {
        for (state in nothingShown) assertEquals(loading, reduce(state, IllnessEditorPartial.Loading))
        assertEquals(shown, reduce(shown, IllnessEditorPartial.Loading))
    }

    @Test
    fun theFirstLoadFillsTheFormAndWhatItWasFilledWith() {
        for (state in nothingShown) {
            assertEquals(
                loading.copy(phase = ScreenPhase.Content(), form = storedForm, loaded = storedForm, archived = true),
                reduce(state, IllnessEditorPartial.Loaded(storedForm, archived = true)),
            )
        }
    }

    @Test
    fun aNewIllnessStartsWithNoNameTheFirstAccentTheFirstShapeAndNoMetrics() {
        val filled = reduce(IllnessEditorState(), IllnessEditorPartial.Loaded(IllnessForm()))

        assertEquals(IllnessForm("", Accent.Terracotta, IdentityShape.Square, emptyList()), filled.form)
        assertEquals(false, filled.isChanged)
    }

    @Test
    fun aLaterLoadKeepsTheDraftUpdatesTheArchiveAndEndsOnlyTheRefreshError() {
        val other = IllnessForm("Other", Accent.Rose, IdentityShape.Pill, emptyList())
        for (error in errors) {
            val state = shown.copy(error = error)
            val expectedError = error.takeUnless { it == IllnessEditorError.RefreshFailed }

            assertEquals(
                state.copy(archived = true, error = expectedError),
                reduce(state, IllnessEditorPartial.Loaded(other, archived = true)),
            )
        }
    }

    @Test
    fun aLaterLoadDuringAnArchiveOrARestoreLeavesTheArchiveToItsOwnEnd() {
        val archiving = shown.copy(form = storedForm, work = IllnessEditorWork.Archiving)
        val restoring = archived.copy(work = IllnessEditorWork.Restoring)

        assertEquals(archiving, reduce(archiving, IllnessEditorPartial.Loaded(storedForm, archived = true)))
        assertEquals(restoring, reduce(restoring, IllnessEditorPartial.Loaded(storedForm, archived = false)))
    }

    @Test
    fun aFailureWithNothingShownIsTheErrorAndWithTheFormShownIsTheRefreshError() {
        for (state in nothingShown) {
            assertEquals(
                state.copy(phase = ScreenPhase.Error(ScreenError.Unexpected)),
                reduce(state, IllnessEditorPartial.Failed(ScreenError.Unexpected)),
            )
        }
        assertEquals(
            shown.copy(error = IllnessEditorError.RefreshFailed),
            reduce(shown, IllnessEditorPartial.Failed(IllnessEditorFailure.DidNotLoad)),
        )
    }

    @Test
    fun aRemovedIllnessReplacesTheFormInEveryPhase() {
        for (state in nothingShown + shown + archived + shown.copy(work = IllnessEditorWork.Saving)) {
            assertEquals(removed, reduce(state, IllnessEditorPartial.Removed))
        }
    }

    @Test
    fun theFieldsChangeTheDraftOnlyWhileTheFormIsEditable() {
        assertEquals(
            shown.copy(form = typedForm.copy(name = "Hives")),
            reduce(shown, IllnessEditorPartial.NameChanged("Hives")),
        )
        assertEquals(
            shown.copy(form = typedForm.copy(accent = Accent.Olive)),
            reduce(shown, IllnessEditorPartial.AccentChosen(Accent.Olive)),
        )
        assertEquals(
            shown.copy(form = typedForm.copy(shape = IdentityShape.Diamond)),
            reduce(shown, IllnessEditorPartial.ShapeChosen(IdentityShape.Diamond)),
        )
        val putBack = shown.copy(revision = 1)
        assertEquals(putBack, reduce(putBack, IllnessEditorPartial.NameChanged("Hives", revision = 0)), "typed before")
        for (state in notEditable) {
            assertEquals(state, reduce(state, IllnessEditorPartial.NameChanged("Hives")))
            assertEquals(state, reduce(state, IllnessEditorPartial.AccentChosen(Accent.Olive)))
            assertEquals(state, reduce(state, IllnessEditorPartial.ShapeChosen(IdentityShape.Diamond)))
        }
    }

    @Test
    fun aMoveTakesTheNamedMetricOnePlaceAndNotPastEitherEnd() {
        fun moved(key: String, move: MetricMove) = reduce(shown, IllnessEditorPartial.MetricMoved(key, move))

        assertEquals(listOf("m2", "m1", "m3"), moved("m1", MetricMove.Down).form.metrics.map { it.key })
        assertEquals(listOf("m1", "m3", "m2"), moved("m3", MetricMove.Up).form.metrics.map { it.key })
        assertEquals(shown, moved("m1", MetricMove.Up))
        assertEquals(shown, moved("m3", MetricMove.Down))
        assertEquals(shown, moved("gone", MetricMove.Down))
    }

    @Test
    fun twoMovesOfOneMetricSentBeforeTheScreenRedrawsMoveItTwice() {
        val once = reduce(shown, IllnessEditorPartial.MetricMoved("m1", MetricMove.Down))
        val twice = reduce(once, IllnessEditorPartial.MetricMoved("m1", MetricMove.Down))

        assertEquals(listOf("m2", "m3", "m1"), twice.form.metrics.map { it.key })
    }

    @Test
    fun theRequiredSwitchChangesOnlyItsMetric() {
        val changed = reduce(shown, IllnessEditorPartial.RequiredChanged("m2", required = true))

        assertEquals(
            listOf(itch, sleep.copy(details = SLEEP.copy(required = true)), photo),
            changed.form.metrics,
        )
        assertEquals(shown, reduce(shown, IllnessEditorPartial.RequiredChanged("gone", required = true)))
    }

    /** Owner, 2026-12-19 (S851): the metric leaves the draft; what was loaded stays, so the form is changed. */
    @Test
    fun aRemovedMetricLeavesTheDraftAndNoOtherDoes() {
        val removed = reduce(shown, IllnessEditorPartial.MetricRemoved("m1"))

        assertEquals(shown.form.metrics.filterNot { it.key == "m1" }, removed.form.metrics)
        assertEquals(shown.form.metrics.size - 1, removed.form.metrics.size)
        assertEquals(shown.loaded, removed.loaded)
        assertEquals(removed, reduce(removed, IllnessEditorPartial.MetricRemoved("m1")))
        assertEquals(shown, reduce(shown, IllnessEditorPartial.MetricRemoved("unknown")))
    }

    @Test
    fun aMetricHandedBackReplacesItsMetricInPlaceOrIsAddedAtTheEndOnce() {
        val renamed = ITCH.copy(name = "Itching")
        val replaced = reduce(shown, IllnessEditorPartial.MetricHandedBack("m1", renamed))
        val added = reduce(shown, IllnessEditorPartial.MetricHandedBack("r1", PHOTO))

        assertEquals(listOf(itch.copy(details = renamed), sleep, photo), replaced.form.metrics)
        assertEquals(listOf(itch, sleep, photo, DraftMetric("r1", null, PHOTO)), added.form.metrics)
        assertEquals(added, reduce(added, IllnessEditorPartial.MetricHandedBack("r1", PHOTO)))
    }

    @Test
    fun theMetricsDoNotChangeWhileTheFormIsNotEditable() {
        for (state in notEditable) {
            assertEquals(state, reduce(state, IllnessEditorPartial.MetricMoved("m1", MetricMove.Down)))
            assertEquals(state, reduce(state, IllnessEditorPartial.RequiredChanged("m2", required = true)))
            assertEquals(state, reduce(state, IllnessEditorPartial.MetricHandedBack("r1", PHOTO)))
        }
    }

    @Test
    fun aWriteStartsByClearingTheErrorAndTheQuestionAndAFailureKeepsTheDraft() {
        for (error in errors) {
            for (question in questions) {
                val state = shown.copy(error = error, confirm = question)
                for (work in IllnessEditorWork.entries) {
                    assertEquals(
                        shown.copy(work = work),
                        reduce(state, IllnessEditorPartial.Working(work)),
                    )
                }
            }
        }
        val saving = shown.copy(work = IllnessEditorWork.Saving)
        assertEquals(
            shown.copy(error = IllnessEditorError.SaveFailed),
            reduce(saving, IllnessEditorPartial.Rejected(IllnessEditorError.SaveFailed)),
        )
    }

    @Test
    fun anArchiveOrARestoreEndsInPlace() {
        val archiving = shown.copy(form = storedForm, work = IllnessEditorWork.Archiving)
        val restoring = archived.copy(work = IllnessEditorWork.Restoring)

        assertEquals(archived, reduce(archiving, IllnessEditorPartial.ArchivedChanged(archived = true)))
        assertEquals(archived.copy(archived = false), reduce(restoring, IllnessEditorPartial.ArchivedChanged(false)))
    }

    @Test
    fun aQuestionIsAskedUnlessAWriteRunsAndIsClosedByItsAnswers() {
        for (question in questions.filterNotNull()) {
            assertEquals(shown.copy(confirm = question), reduce(shown, IllnessEditorPartial.Asked(question)))
            val busy = shown.copy(work = IllnessEditorWork.Saving)
            assertEquals(busy, reduce(busy, IllnessEditorPartial.Asked(question)))
            assertEquals(shown, reduce(shown.copy(confirm = question), IllnessEditorPartial.ConfirmDismissed))
        }
    }

    @Test
    fun discardingBeforeTheArchiveQuestionPutsTheFormBackAsItWasFilledAndCountsIt() {
        val asked = shown.copy(confirm = IllnessEditorConfirm.Discard(thenArchive = true), revision = 2)

        assertEquals(
            shown.copy(form = storedForm, revision = 3),
            reduce(asked, IllnessEditorPartial.Reverted),
        )
    }

    /** MVI-06: typing not yet in the form is recorded in every phase, and changes nothing else. */
    @Test
    fun pendingTypingIsRecordedInEveryPhaseAndChangesNothingElse() {
        for (state in nothingShown + notEditable + listOf(shown, shown.copy(hasLeft = true))) {
            for (pending in listOf(true, false)) {
                val before = state.copy(hasPendingInput = !pending)
                assertEquals(
                    before.copy(hasPendingInput = pending),
                    reduce(before, IllnessEditorPartial.InputPending(pending)),
                )
            }
        }
    }

    /**
     * Done, saved or discarded: in every phase the write and the question end, and nothing is editable or asked again
     * (ADR 0004, amendment of 2026-12-20).
     */
    @Test
    fun aDoneEditorEndsItsWriteAndItsQuestionInEveryPhaseAndAsksNothingMore() {
        for (state in nothingShown + notEditable + listOf(shown)) {
            for (question in questions) {
                val done = reduce(state.copy(confirm = question), IllnessEditorPartial.Left)
                assertEquals(state.copy(work = null, confirm = null, hasLeft = true), done)
                assertEquals(false, done.isEditable)
                assertEquals(done, reduce(done, IllnessEditorPartial.Asked(IllnessEditorConfirm.Discard())))
            }
        }
    }

    @Test
    fun dismissingTheBannerClearsOnlyTheError() {
        for (error in errors) {
            assertEquals(shown, reduce(shown.copy(error = error), IllnessEditorPartial.ErrorDismissed))
        }
    }
}
