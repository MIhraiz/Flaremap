package com.raddware.flaremap.feature.checkin.impl.form

import com.raddware.flaremap.core.data.checkin.ReadingValue
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import kotlin.test.Test
import kotlin.test.assertEquals

/** The check-in's State changes, each from one partial, in every phase and step (MVI-05, MVI-06). */
class CheckInReducerTest {
    private val loaded = CheckInPartial.Loaded(SAM, listOf(ECZEMA, IBS))
    private val shown = reduce(CheckInState(), loaded)
    private val noForm = listOf(
        CheckInState(),
        CheckInState(phase = ScreenPhase.Empty, person = SAM),
        CheckInState(phase = ScreenPhase.Error(CheckInFailure.DidNotLoad)),
    )
    private val notEditable = noForm + listOf(
        shown.copy(step = CheckInStep.Saving),
        shown.copy(step = CheckInStep.Left),
    )

    // Loading

    /** 06-b10: the first illness is selected; it is filled from its last entry, and nothing has changed yet. */
    @Test
    fun theFirstLoadSelectsTheFirstIllnessAndFillsTheLastValues() {
        assertEquals(
            CheckInState(
                phase = ScreenPhase.Content(),
                person = SAM,
                illnesses = listOf(ECZEMA, IBS),
                form = OPENED,
                loaded = OPENED,
            ),
            shown,
        )
    }

    @Test
    fun noIllnessIsEmptyAndTheFirstOneAddedIsSelected() {
        val empty = reduce(CheckInState(), CheckInPartial.Loaded(SAM, emptyList()))

        assertEquals(CheckInState(phase = ScreenPhase.Empty, person = SAM), empty)
        val added = reduce(empty, CheckInPartial.Loaded(SAM, listOf(IBS)))
        assertEquals(ScreenPhase.Content(), added.phase)
        assertEquals(listOf(IBS), added.selected)
        assertEquals(false, added.isChanged)
    }

    /** UI-12: the pane is beside screens that change illnesses and metrics while the form is open. */
    @Test
    fun aLaterLoadKeepsWhatWasEnteredAndFillsOnlyWhatIsNew() {
        val entered = reduce(
            shown,
            CheckInPartial.ValueChanged("itch", null),
            CheckInPartial.ValueChanged("sleep", answerValue(true)),
        )
        val dry = CheckInMetric("dry", "Dryness", MetricType.Scale, unit = null)
        val renamed = ECZEMA.copy(
            name = "Skin",
            metrics = ECZEMA.metrics + dry,
            last = mapOf("itch" to numberValue(9)),
        )
        val spots = dry.copy(id = "spots", name = "Spots")
        val acne = IBS.copy(id = "acne", metrics = listOf(spots), last = mapOf("spots" to numberValue(4)))

        val later = reduce(entered, CheckInPartial.Loaded(SAM, listOf(renamed, acne)))

        assertEquals("Skin", later.selected.single().name)
        assertEquals(ECZEMA.last, later.illnesses.first().last, "What the user was shown as the last entry stays")
        assertEquals(mapOf("sleep" to answerValue(true), "spots" to numberValue(4)), later.form.values)
        assertEquals(mapOf("itch" to numberValue(6), "spots" to numberValue(4)), later.loaded.values)
    }

    /** A metric made required beside the open sheet is filled as one that was there from the start. */
    @Test
    fun aMetricAskedForLaterIsFilledFromTheLastEntry() {
        val eczema = ECZEMA.copy(last = ECZEMA.last + ("dry" to numberValue(2)))
        val opened = reduce(CheckInState(), CheckInPartial.Loaded(SAM, listOf(eczema)))
        assertEquals(OPENED, opened.form)
        val asked = eczema.copy(metrics = eczema.metrics + CheckInMetric("dry", "Dryness", MetricType.Scale, null))

        val later = reduce(opened, CheckInPartial.Loaded(SAM, listOf(asked)))

        assertEquals(numberValue(2), later.form.values["dry"])
        assertEquals(false, later.isChanged)
    }

    @Test
    fun aSelectedIllnessThatGoesLeavesTheSelectionToTheUser() {
        val later = reduce(shown, CheckInPartial.Loaded(SAM, listOf(IBS)))

        assertEquals(emptyList(), later.selected)
        assertEquals(false, later.canSave)
    }

    /** MVI-06: the last illness goes and comes back; what was entered is still there. */
    @Test
    fun theLastIllnessGoingIsEmptyAndItsReturnFindsTheValues() {
        val entered = reduce(
            shown,
            CheckInPartial.ValueChanged("itch", numberValue(8)),
            CheckInPartial.Asked(CheckInQuestion.Discard),
        )

        val empty = reduce(entered, CheckInPartial.Loaded(SAM, emptyList()))
        assertEquals(ScreenPhase.Empty, empty.phase)
        assertEquals(null, empty.question)

        val back = reduce(empty, loaded)
        assertEquals(listOf(ECZEMA), back.selected)
        assertEquals(numberValue(8), back.form.values["itch"])
    }

    @Test
    fun loadingShowsOnlyWhereNoFormIs() {
        for (state in noForm) assertEquals(ScreenPhase.Loading, reduce(state, CheckInPartial.Loading).phase)
        assertEquals(shown, reduce(shown, CheckInPartial.Loading))
    }

    @Test
    fun aFailedLoadIsTheErrorPhaseAndWithTheFormShownABannerUntilALoadWorks() {
        for (state in noForm) {
            for (error in listOf(CheckInFailure.DidNotLoad, ScreenError.Unexpected)) {
                assertEquals(
                    state.copy(phase = ScreenPhase.Error(error)),
                    reduce(state, CheckInPartial.Failed(error)),
                )
            }
        }
        val refresh = reduce(shown, CheckInPartial.Failed(CheckInFailure.DidNotLoad))
        assertEquals(shown.copy(error = CheckInError.RefreshFailed), refresh)
        assertEquals(shown, reduce(refresh, loaded))
        val failed = shown.copy(error = CheckInError.SaveFailed)
        assertEquals(failed, reduce(failed, loaded), "A load does not answer for the save")
    }

    // Entering

    @Test
    fun aChipSelectsAndDeselectsItsIllnessAndKeepsItsValues() {
        val both = reduce(shown, CheckInPartial.IllnessToggled("ibs"))
        assertEquals(listOf(ECZEMA, IBS), both.selected)

        val changed = reduce(
            both,
            CheckInPartial.ValueChanged("itch", numberValue(8)),
            CheckInPartial.IllnessToggled("eczema"),
        )
        assertEquals(listOf(IBS), changed.selected)
        assertEquals(numberValue(8), reduce(changed, CheckInPartial.IllnessToggled("eczema")).form.values["itch"])
    }

    @Test
    fun aValueIsSetClearedAndNeverMistakenForZero() {
        val zero = reduce(shown, CheckInPartial.ValueChanged("itch", numberValue(0)))
        assertEquals(mapOf("itch" to numberValue(0)), zero.form.values)
        assertEquals(emptyMap(), reduce(zero, CheckInPartial.ValueChanged("itch", null)).form.values)
    }

    /** UI-12: the text is kept as typed; a field emptied again is no value, so nothing has changed. */
    @Test
    fun aNoteIsKeptAsTypedAndEmptiedIsNoValue() {
        val typed = reduce(shown, CheckInPartial.ValueChanged("notes", ReadingValue.Text(" dry ")))
        assertEquals(ReadingValue.Text(" dry "), typed.form.values["notes"])

        assertEquals(shown, reduce(typed, CheckInPartial.ValueChanged("notes", ReadingValue.Text(""))))
    }

    /** UI-12: a note's typing counts only from the field that is shown; "Clear" replaces that field (S1136). */
    @Test
    fun clearingANoteFillsItsFieldAgainAndDropsTypingFromBefore() {
        val typed = reduce(shown, CheckInPartial.NoteChanged("notes", "dry", revision = 0))
        assertEquals(ReadingValue.Text("dry"), typed.form.values["notes"])
        assertEquals(0, typed.noteRevision("notes"))

        val cleared = reduce(typed, CheckInPartial.ValueChanged("notes", null))
        assertEquals(1, cleared.noteRevision("notes"))
        assertEquals(cleared, reduce(cleared, CheckInPartial.NoteChanged("notes", "dry skin", revision = 0)))
        val again = reduce(cleared, CheckInPartial.NoteChanged("notes", "wet", revision = 1))
        assertEquals(ReadingValue.Text("wet"), again.form.values["notes"])
        assertEquals(cleared, reduce(again, CheckInPartial.NoteChanged("notes", "", revision = 1)))
    }

    @Test
    fun onlyTheNotesPutBackAreFilledAgain() {
        val diary = CheckInMetric("diary", "Diary", MetricType.Note, unit = null)
        val both = shown.copy(illnesses = listOf(ECZEMA, IBS.copy(metrics = listOf(diary))))

        assertEquals(mapOf("notes" to 1), reduce(both, CheckInPartial.LastRepeated("eczema")).noteRevisions)
        assertEquals(mapOf("diary" to 1), reduce(both, CheckInPartial.ValueChanged("diary", null)).noteRevisions)
        assertEquals(emptyMap(), reduce(both, CheckInPartial.ValueChanged("itch", null)).noteRevisions)
        val saving = both.copy(step = CheckInStep.Saving)
        assertEquals(saving, reduce(saving, CheckInPartial.LastRepeated("eczema")))
    }

    /** A duration's fields that hold no duration keep Save off until they do, or the value is set another way. */
    @Test
    fun anInvalidDurationHoldsSaveUntilItIsPutRightOrReplaced() {
        val invalid = reduce(shown, CheckInPartial.InputInvalid("itch", isInvalid = true))
        assertEquals(shown.copy(invalidMetrics = setOf("itch")), invalid)
        assertEquals(false, invalid.canSave)
        assertEquals(CheckInBack.Ask, invalid.backAction(pendingInput = invalid.hasPendingInput))

        val ends = listOf(
            CheckInPartial.InputInvalid("itch", isInvalid = false),
            CheckInPartial.ValueChanged("itch", numberValue(30)),
            CheckInPartial.ValueChanged("itch", null),
            CheckInPartial.LastRepeated("eczema"),
        )
        for (end in ends) {
            assertEquals(emptySet(), reduce(invalid, end).invalidMetrics, "$end")
            assertEquals(true, reduce(invalid, end).canSave, "$end")
        }
        assertEquals(true, reduce(invalid, CheckInPartial.IllnessToggled("ibs"), toggled("eczema")).canSave)
    }

    private fun toggled(illnessId: String) = CheckInPartial.IllnessToggled(illnessId)

    /** The last entry of one illness comes back whole, what it did not have included; the others stay. */
    @Test
    fun sameAsLastTimePutsOneIllnessBackAsItWas() {
        val entered = reduce(
            shown,
            CheckInPartial.IllnessToggled("ibs"),
            CheckInPartial.ValueChanged("itch", numberValue(8)),
            CheckInPartial.ValueChanged("sleep", answerValue(true)),
            CheckInPartial.ValueChanged("stool", numberValue(4)),
        )

        val repeated = reduce(entered, CheckInPartial.LastRepeated("eczema"))

        assertEquals(mapOf("itch" to numberValue(6), "stool" to numberValue(4)), repeated.form.values)
        assertEquals(entered, reduce(entered, CheckInPartial.LastRepeated("unknown")))
    }

    @Test
    fun nothingIsEnteredWhereNoFormIsOrOnceItIsSentOrLeft() {
        val changes = listOf(
            CheckInPartial.IllnessToggled("ibs"),
            CheckInPartial.ValueChanged("sleep", answerValue(true)),
            CheckInPartial.ValueChanged("itch", null),
            CheckInPartial.LastRepeated("eczema"),
            CheckInPartial.Asked(CheckInQuestion.Discard),
        )
        val states = notEditable.map { it.copy(form = CheckInForm(setOf("eczema"), mapOf("itch" to numberValue(8)))) }
        for (state in states) {
            for (change in changes) {
                assertEquals(state, reduce(state, change), "$change on ${state.phase} ${state.step}")
            }
        }
    }

    /** MVI-06: a field's report, in every phase and step, changes that alone, one field at a time. */
    @Test
    fun pendingTypingIsRecordedPerFieldAndChangesNothingElse() {
        for (state in notEditable + shown) {
            val pending = reduce(
                state,
                CheckInPartial.InputPending("notes", isPending = true),
                CheckInPartial.InputPending("other", isPending = true),
            )
            assertEquals(state.copy(pendingMetrics = setOf("notes", "other")), pending)
            assertEquals(
                state.copy(pendingMetrics = setOf("other")),
                reduce(pending, CheckInPartial.InputPending("notes", isPending = false)),
            )
        }
    }

    // Every phase and step (MVI-06)

    @Test
    fun aSaveStartsOnlyFromTheFormAndFailsOnlyWhileItRuns() {
        val rejected = CheckInPartial.Rejected(CheckInError.SaveFailed)
        for (state in notEditable) assertEquals(state, reduce(state, CheckInPartial.Saving), "$state")
        for (state in notEditable + shown) {
            val expected = if (state.step == CheckInStep.Saving) {
                state.copy(step = CheckInStep.Editing, error = CheckInError.SaveFailed)
            } else {
                state
            }
            assertEquals(expected, reduce(state, rejected), "$state")
        }
    }

    @Test
    fun leavingAndClosingAQuestionOrABannerKeepTheRestInEveryPhaseAndStep() {
        for (plain in notEditable + shown) {
            val state = plain.copy(question = CheckInQuestion.Discard, error = CheckInError.SaveFailed)
            assertEquals(state.copy(step = CheckInStep.Left, question = null), reduce(state, CheckInPartial.Left))
            assertEquals(state.copy(question = null), reduce(state, CheckInPartial.QuestionDismissed))
            assertEquals(state.copy(error = null), reduce(state, CheckInPartial.ErrorDismissed))
        }
    }

    @Test
    fun whoseItIsIsKeptWhateverComesAfter() {
        val mia = CheckInPerson("p2", "Mia", isMe = true)
        for (state in notEditable + shown) {
            assertEquals(state.copy(person = mia), reduce(state, CheckInPartial.PersonFound(mia)))
        }
        val failed = reduce(
            CheckInState(),
            CheckInPartial.PersonFound(SAM),
            CheckInPartial.Failed(CheckInFailure.DidNotLoad),
            CheckInPartial.Loading,
        )
        assertEquals(CheckInState(person = SAM), failed)
    }

    /** S1134: nothing of the first person's check-in stays; one that saves or has left stays as it is. */
    @Test
    fun goingOverToAnotherPersonStartsAnewUnlessItSavesOrHasLeft() {
        val mia = CheckInPerson("p2", "Mia", isMe = true)
        for (state in noForm + shown) {
            assertEquals(CheckInState(person = mia), reduce(state, CheckInPartial.PersonChanged(mia)), "$state")
        }
        for (step in listOf(CheckInStep.Saving, CheckInStep.Left)) {
            val state = shown.copy(step = step)
            assertEquals(state, reduce(state, CheckInPartial.PersonChanged(mia)), "$step")
        }
    }

    /** MVI-02's exception: the deleted person's form goes, also while it saves; one that has left stays as it is. */
    @Test
    fun aDeletedPersonReplacesTheFormUnlessItHasLeft() {
        val entered = reduce(
            shown,
            CheckInPartial.ValueChanged("itch", numberValue(8)),
            CheckInPartial.InputPending("notes", isPending = true),
            CheckInPartial.Asked(CheckInQuestion.Discard),
        )
        for (state in notEditable + shown + entered) {
            val expected = if (state.step == CheckInStep.Left) {
                state
            } else {
                CheckInState(phase = ScreenPhase.Error(CheckInFailure.PersonGone), person = state.person)
            }
            assertEquals(expected, reduce(state, CheckInPartial.PersonGone), "$state")
        }
    }

    // Saving and leaving

    /** MVI-02, 06-a5: a save that fails keeps every value, says why and can be tried again. */
    @Test
    fun aFailedSaveKeepsEveryValueWithItsOwnError() {
        val entered = reduce(shown, CheckInPartial.ValueChanged("itch", numberValue(8)))
        val saving = reduce(entered.copy(error = CheckInError.SaveFailed), CheckInPartial.Saving)
        assertEquals(entered.copy(step = CheckInStep.Saving), saving)

        for (error in listOf(CheckInError.SaveFailed, CheckInError.EntryTaken("Eczema"))) {
            val failed = reduce(saving, CheckInPartial.Rejected(error))
            assertEquals(entered.copy(error = error), failed)
            assertEquals(true, failed.canSave)
            assertEquals(entered, reduce(failed, CheckInPartial.ErrorDismissed))
        }
    }

    @Test
    fun aQuestionIsAskedAndDismissedAndGoesWithTheCheckIn() {
        val asked = reduce(shown, CheckInPartial.Asked(CheckInQuestion.Discard))

        assertEquals(shown.copy(question = CheckInQuestion.Discard), asked)
        assertEquals(shown, reduce(asked, CheckInPartial.QuestionDismissed))
        assertEquals(shown.copy(step = CheckInStep.Left), reduce(asked, CheckInPartial.Left))
        assertEquals(shown.copy(step = CheckInStep.Saving), reduce(asked, CheckInPartial.Saving))
    }
}
