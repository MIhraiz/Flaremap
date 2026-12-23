package com.raddware.flaremap

import com.raddware.flaremap.core.data.opening.StorageCause
import com.raddware.flaremap.core.logging.ProblemReport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The buttons for each cause, and every partial in each State the start error has (MVI-06; ADR 0015, decision 3). */
class StartErrorReducerTest {
    private val copySaved = StartErrorNotice.CopySaved("flaremap-data-2026-01-02.zip")
    private val hidden = StartErrorState()
    private val shown = StartErrorState(cause = StorageCause.NotKnown)
    private val asked = shown.copy(question = StartFreshQuestion())
    private val ticked = shown.copy(question = StartFreshQuestion(isUnderstood = true))
    private val saving = shown.copy(work = StartErrorWork.Saving)
    private val savingAsked = ticked.copy(work = StartErrorWork.Saving)
    private val deleting = ticked.copy(work = StartErrorWork.Deleting)
    private val every = listOf(shown, asked, ticked, saving, savingAsked, deleting)

    private val notices = listOf(
        copySaved,
        StartErrorNotice.CopyNotWritten,
        StartErrorNotice.CopyNotRead,
        StartErrorNotice.UnlockNotConfirmed,
        StartErrorNotice.UpdateNotBuilt,
        StartErrorNotice.NothingDeleted,
        StartErrorNotice.DeleteBroke,
        StartErrorNotice.DeleteUnfinished,
    )

    /** The delete runs and the cause that came meanwhile does not offer it. */
    private val deletingHeld = deleting.copy(cause = StorageCause.InUse)
    private val columns = listOf(shown, asked, ticked, saving, savingAsked, deleting, deletingHeld)

    private val email = ProblemReport("to", "subject", "body", attachment = null)

    /** Every partial after the first cause, with the State it gives from each of [columns], in their order. */
    private val table: Map<StartErrorPartial, List<StartErrorState>> = mapOf(
        StartErrorPartial.CauseShown(StorageCause.NotKnown) to columns.dropLast(1) + deleting,
        StartErrorPartial.CauseShown(StorageCause.InUse) to
            listOf(held, held, held, heldSaving, heldSaving, deletingHeld, deletingHeld),
        StartErrorPartial.Left to columns.map { hidden },
        StartErrorPartial.RetryStarted to columns.map { it.copy(isRetrying = true) },
        StartErrorPartial.RetryEnded to columns,
        StartErrorPartial.SavingStarted to
            listOf(saving, asked.copy(work = StartErrorWork.Saving), savingAsked) + columns.drop(3),
        StartErrorPartial.SavingEnded(null) to listOf(shown, asked, ticked, shown, ticked, deleting, deletingHeld),
        StartErrorPartial.SavingEnded(copySaved) to
            listOf(savedOnScreen, asked.saved(), ticked.saved(), savedOnScreen, ticked.saved()) + columns.drop(5),
        StartErrorPartial.SavingEnded(notWritten) to listOf(shown, asked, ticked, shown, ticked)
            .map { it.telling(notWritten) } + columns.drop(5),
        StartErrorPartial.DeletingNotConfirmed to
            listOf(shown, asked, ticked.telling(StartErrorNotice.UnlockNotConfirmed)) + columns.drop(3),
        StartErrorPartial.DeletingStarted to listOf(shown, asked, deleting) + columns.drop(3),
        StartErrorPartial.DeletingEnded(null) to columns.take(5) + listOf(shown, held),
        StartErrorPartial.DeletingEnded(StartErrorNotice.NothingDeleted) to
            columns.take(5) + deleteEnded(StartErrorNotice.NothingDeleted),
        StartErrorPartial.DeletingEnded(StartErrorNotice.DeleteUnfinished) to
            columns.take(5) + deleteEnded(StartErrorNotice.DeleteUnfinished),
        StartErrorPartial.DeletingFailed to
            columns.take(5).map { it.telling(StartErrorNotice.NothingDeleted) } +
            deleteEnded(StartErrorNotice.DeleteBroke),
        StartErrorPartial.Noticed(notWritten) to columns.map { it.telling(notWritten) },
        StartErrorPartial.NoticeDismissed to columns,
        StartErrorPartial.QuestionOpened to listOf(asked) + columns.drop(1),
        StartErrorPartial.QuestionClosed to listOf(shown, shown, shown, saving, saving, deleting, deletingHeld),
        StartErrorPartial.UnderstoodSet(true) to listOf(shown, ticked) + columns.drop(2),
        StartErrorPartial.UnderstoodSet(false) to
            listOf(shown, asked, asked, saving, asked.copy(work = StartErrorWork.Saving), deleting, deletingHeld),
        StartErrorPartial.ReportOpened(email) to
            columns.map { if (it.question == null) it.copy(report = StartErrorReport(email)) else it },
        StartErrorPartial.ReportClosed to columns,
        StartErrorPartial.MailNotOpened to columns,
        StartErrorPartial.ReportCopyShown(ReportCopy.Copied) to columns,
    )

    private val unfinished = ticked.telling(StartErrorNotice.DeleteUnfinished)
    private val deletingAgain =
        deleting.copy(question = StartFreshQuestion(isUnderstood = true, notice = null, isUnfinished = true))

    /** What changes a question whose delete did not finish, at rest and while it is tried again. */
    private val unfinishedTable: Map<StartErrorPartial, Pair<StartErrorState, StartErrorState>> = mapOf(
        StartErrorPartial.CauseShown(StorageCause.InUse) to
            Pair(held, deletingAgain.copy(cause = StorageCause.InUse)),
        StartErrorPartial.Left to Pair(hidden, hidden),
        StartErrorPartial.RetryStarted to
            Pair(unfinished.copy(isRetrying = true), deletingAgain.copy(isRetrying = true)),
        StartErrorPartial.SavingStarted to
            Pair(deletingAgain.copy(work = StartErrorWork.Saving), deletingAgain),
        StartErrorPartial.SavingEnded(copySaved) to Pair(unfinished.saved(), deletingAgain),
        StartErrorPartial.SavingEnded(notWritten) to Pair(unfinished.unfinishedTelling(notWritten), deletingAgain),
        StartErrorPartial.DeletingNotConfirmed to
            Pair(unfinished.unfinishedTelling(StartErrorNotice.UnlockNotConfirmed), deletingAgain),
        StartErrorPartial.DeletingStarted to Pair(deletingAgain, deletingAgain),
        StartErrorPartial.DeletingEnded(null) to Pair(unfinished, shown),
        StartErrorPartial.DeletingEnded(StartErrorNotice.NothingDeleted) to Pair(unfinished, unfinished),
        StartErrorPartial.DeletingEnded(StartErrorNotice.DeleteUnfinished) to Pair(unfinished, unfinished),
        StartErrorPartial.DeletingFailed to Pair(unfinished, unfinished),
        StartErrorPartial.Noticed(notWritten) to
            Pair(unfinished.unfinishedTelling(notWritten), deletingAgain.unfinishedTelling(notWritten)),
        StartErrorPartial.QuestionClosed to Pair(shown, deletingAgain),
        StartErrorPartial.UnderstoodSet(false) to
            Pair(
                shown.copy(question = StartFreshQuestion(false, StartErrorNotice.DeleteUnfinished, true)),
                deletingAgain,
            ),
    )

    private fun StartErrorState.unfinishedTelling(notice: StartErrorNotice): StartErrorState =
        copy(question = StartFreshQuestion(isUnderstood = true, notice = notice, isUnfinished = true))

    private val held get() = StartErrorState(cause = StorageCause.InUse)
    private val heldSaving get() = held.copy(work = StartErrorWork.Saving)
    private val notWritten get() = StartErrorNotice.CopyNotWritten
    private val savedOnScreen get() = shown.copy(isCopySaved = true, notice = copySaved)

    private fun StartErrorState.saved() = copy(isCopySaved = true)

    /** The card is in the question while that is open, and on the screen otherwise. */
    private fun StartErrorState.telling(notice: StartErrorNotice): StartErrorState = when (val open = question) {
        null -> copy(notice = notice)
        else -> copy(question = StartFreshQuestion(open.isUnderstood, notice))
    }

    private fun deleteEnded(notice: StartErrorNotice): List<StartErrorState> =
        listOf(deleting, deletingHeld).map { it.copy(work = null).telling(notice) }

    /** Which partial it is; a new one does not compile until it is counted here and has its rows in [table]. */
    private fun kindOf(partial: StartErrorPartial): Int = when (partial) {
        is StartErrorPartial.CauseShown -> 0
        StartErrorPartial.Left -> 1
        StartErrorPartial.RetryStarted -> 2
        StartErrorPartial.RetryEnded -> 3
        StartErrorPartial.SavingStarted -> 4
        is StartErrorPartial.SavingEnded -> 5
        StartErrorPartial.DeletingNotConfirmed -> 6
        StartErrorPartial.DeletingStarted -> 7
        is StartErrorPartial.DeletingEnded -> 8
        StartErrorPartial.DeletingFailed -> 9
        is StartErrorPartial.Noticed -> 10
        StartErrorPartial.NoticeDismissed -> 11
        StartErrorPartial.QuestionOpened -> 12
        StartErrorPartial.QuestionClosed -> 13
        is StartErrorPartial.UnderstoodSet -> 14
        is StartErrorPartial.ReportOpened -> 15
        StartErrorPartial.ReportClosed -> 16
        StartErrorPartial.MailNotOpened -> 17
        is StartErrorPartial.ReportCopyShown -> 18
    }

    private fun StartErrorState.after(vararg partials: StartErrorPartial): StartErrorState =
        partials.fold(this, StartErrorReducer::reduce)

    /** MVI-06: every partial in every State, those that change nothing included. */
    @Test
    fun everyPartialInEveryState() {
        assertEquals((0..18).toSet(), table.keys.map(::kindOf).toSet())
        for ((partial, expected) in table) {
            assertEquals(columns.size, expected.size, "$partial")
            columns.forEachIndexed { index, state ->
                assertEquals(expected[index], state.after(partial), "$partial in $state")
            }
        }
    }

    /** S1190: it stays unfinished until the question closes, also while it is tried again and whatever that says. */
    @Test
    fun everyPartialOnceADeleteDidNotFinish() {
        assertEquals(emptySet(), unfinishedTable.keys - table.keys)
        for (partial in table.keys) {
            val (atRest, again) = unfinishedTable[partial] ?: Pair(unfinished, deletingAgain)
            assertEquals(atRest, unfinished.after(partial), "$partial")
            assertEquals(again, deletingAgain.after(partial), "$partial while it is tried again")
        }
    }

    private val pending = StartErrorState(StorageCause.ResetPending)
    private val reopened = pending.copy(question = StartFreshQuestion(isUnfinished = true))
    private val finishing = reopened.copy(work = StartErrorWork.Deleting)

    /** The delete ended elsewhere while it was tried again, so the cause is another one; and what a failure leaves. */
    private val overtaken = finishing.copy(cause = StorageCause.NotKnown)
    private val leftOver = shown.copy(question = StartFreshQuestion(notice = StartErrorNotice.DeleteUnfinished))
    private val pendingColumns = listOf(pending, reopened, finishing, overtaken, leftOver)

    /**
     * What changes while a delete is pending: on the screen, in its question, and while it is tried again. Then the
     * same once it is not pending any more: while it is tried again, and after that attempt failed.
     */
    private val pendingTable: Map<StartErrorPartial, List<StartErrorState>> = mapOf(
        StartErrorPartial.CauseShown(StorageCause.NotKnown) to
            listOf(shown, shown, overtaken, overtaken, leftOver),
        StartErrorPartial.CauseShown(StorageCause.InUse) to
            finishing.copy(cause = StorageCause.InUse).let { listOf(held, held, it, it, held) },
        StartErrorPartial.Left to pendingColumns.map { hidden },
        StartErrorPartial.RetryStarted to pendingColumns.map { it.copy(isRetrying = true) },
        StartErrorPartial.SavingStarted to
            listOf(pending, reopened, finishing, overtaken, overtaken.copy(work = StartErrorWork.Saving)),
        StartErrorPartial.SavingEnded(copySaved) to listOf(
            pending.copy(isCopySaved = true, notice = copySaved),
            reopened.saved(),
            finishing,
            overtaken,
            leftOver.saved(),
        ),
        StartErrorPartial.SavingEnded(notWritten) to listOf(
            pending.copy(notice = notWritten),
            reopened.pendingTelling(notWritten),
            finishing,
            overtaken,
            leftOver.pendingTelling(notWritten),
        ),
        StartErrorPartial.DeletingNotConfirmed to listOf(
            pending,
            reopened.pendingTelling(StartErrorNotice.UnlockNotConfirmed),
            finishing,
            overtaken,
            leftOver,
        ),
        StartErrorPartial.DeletingStarted to listOf(pending, finishing, finishing, overtaken, leftOver),
        StartErrorPartial.DeletingEnded(null) to listOf(pending, reopened, pending, shown, leftOver),
        StartErrorPartial.DeletingEnded(StartErrorNotice.NothingDeleted) to
            listOf(pending, reopened, unfinishedAgain, leftOver, leftOver),
        StartErrorPartial.DeletingEnded(StartErrorNotice.DeleteUnfinished) to
            listOf(pending, reopened, unfinishedAgain, leftOver, leftOver),
        StartErrorPartial.DeletingFailed to listOf(pending, unfinishedAgain, unfinishedAgain, leftOver, leftOver),
        StartErrorPartial.Noticed(notWritten) to listOf(
            pending.copy(notice = notWritten),
            reopened.pendingTelling(notWritten),
            finishing.pendingTelling(notWritten),
            overtaken.pendingTelling(notWritten),
            leftOver.pendingTelling(notWritten),
        ),
        StartErrorPartial.QuestionOpened to listOf(reopened, reopened, finishing, overtaken, leftOver),
        StartErrorPartial.QuestionClosed to listOf(pending, pending, finishing, overtaken, shown),
        StartErrorPartial.UnderstoodSet(true) to listOf(
            pending,
            reopened.copy(question = StartFreshQuestion(true, isUnfinished = true)),
            finishing,
            overtaken,
            shown.copy(question = StartFreshQuestion(true, StartErrorNotice.DeleteUnfinished)),
        ),
        StartErrorPartial.ReportOpened(email) to
            listOf(pending.copy(report = StartErrorReport(email)), reopened, finishing, overtaken, leftOver),
    )

    private val unfinishedAgain get() = reopened.pendingTelling(StartErrorNotice.DeleteUnfinished)

    private fun StartErrorState.pendingTelling(notice: StartErrorNotice): StartErrorState =
        copy(question = StartFreshQuestion(isUnderstood = false, notice = notice, isUnfinished = true))

    /** S1193: the question opens unfinished, can be tried again, and nothing says that "Nothing was deleted". */
    @Test
    fun everyPartialWhileADeleteIsPending() {
        assertEquals(emptySet(), pendingTable.keys - table.keys)
        for (partial in table.keys) {
            val expected = pendingTable[partial] ?: pendingColumns
            pendingColumns.forEachIndexed { index, state ->
                assertEquals(expected[index], state.after(partial), "$partial in $state")
            }
        }
    }

    /** S1193: closing the question does not forget that the data is not kept; only the end of the delete does. */
    @Test
    fun aQuestionClosedAfterAnUnfinishedDeleteOpensUnfinishedAgain() {
        val told = StartErrorPartial.CauseShown(StorageCause.ResetPending)
        val ended = StartErrorPartial.DeletingEnded(StartErrorNotice.DeleteUnfinished)
        // The cause comes from the follower, before or after the end of the delete.
        for (inOrder in listOf(arrayOf(told, ended), arrayOf(ended, told))) {
            val after = deleting.after(*inOrder)
            assertEquals(StartFreshQuestion(true, StartErrorNotice.DeleteUnfinished), after.question)

            val again = after.after(StartErrorPartial.QuestionClosed, StartErrorPartial.QuestionOpened)
            assertEquals(reopened, again)
            assertTrue(again.canDelete)
            assertFalse(again.canSaveCopy)
        }
        val finished = StartErrorPartial.CauseShown(StorageCause.Damaged)
        assertEquals(
            StartFreshQuestion(),
            reopened.after(finished, StartErrorPartial.QuestionOpened).question,
        )
    }

    /** Without a ticked box the question deletes only what is pending: not once the cause is another one. */
    @Test
    fun anUnfinishedQuestionWithNoBoxDeletesOnlyWhileTheDeleteIsPending() {
        for (cause in StorageCause.entries) {
            val after = finishing.after(StartErrorPartial.CauseShown(cause), StartErrorPartial.DeletingFailed)
            val isPending = cause == StorageCause.ResetPending

            assertEquals(unfinishedAgain.copy(cause = cause), after, "$cause")
            assertEquals(isPending, after.canDelete, "$cause")
            val started = after.after(StartErrorPartial.DeletingStarted)
            assertEquals(if (isPending) finishing else after, started, "$cause")
            assertEquals(isPending, started.isDeleteBegun, "$cause")
        }
    }

    /** What was said before the delete was known to be pending is not true any more. */
    @Test
    fun aPendingDeleteTakesBackThatNothingWasDeleted() {
        val told = StartErrorPartial.CauseShown(StorageCause.ResetPending)

        assertEquals(pending, shown.copy(notice = StartErrorNotice.NothingDeleted).after(told))
        val broke = ticked.copy(question = StartFreshQuestion(true, StartErrorNotice.DeleteBroke)).after(told)
        assertEquals(StartFreshQuestion(true, StartErrorNotice.DeleteUnfinished), broke.question)
    }

    /** MVI-06: with the report open every partial does what it does without it, but for those named here. */
    @Test
    fun everyPartialWithTheReportOpen() {
        val report = StartErrorReport(email.copy(body = "an earlier body"))
        val reporting = shown.copy(report = report)
        val own = mapOf(
            StartErrorPartial.Left to hidden,
            StartErrorPartial.QuestionOpened to reporting,
            StartErrorPartial.ReportOpened(email) to reporting,
            StartErrorPartial.ReportClosed to shown,
            StartErrorPartial.MailNotOpened to shown.copy(report = report.copy(hasNoMailApp = true)),
            StartErrorPartial.ReportCopyShown(ReportCopy.Copied) to
                shown.copy(report = report.copy(copy = ReportCopy.Copied)),
        )
        for (partial in table.keys) {
            val expected = own[partial] ?: shown.after(partial).copy(report = report)
            assertEquals(expected, reporting.after(partial), "$partial")
        }
    }

    /** The draft's section 3, with the row for a library that does not load as proposed (S1113). */
    @Test
    fun eachCauseHasItsButtonsTheFilledOneFirst() {
        val expected = mapOf(
            StorageCause.NotKnown to "TryAgain Report SaveCopy fresh",
            StorageCause.Damaged to "SaveCopy Report fresh",
            StorageCause.NewerVersion to "UpdateApp SaveCopy Report",
            StorageCause.NoSpace to "TryAgain Report SaveCopy",
            StorageCause.InUse to "TryAgain Report",
            StorageCause.LibraryNotLoaded to "TryAgain Report SaveCopy",
            StorageCause.ResetPending to "TryAgain Report fresh",
        )

        assertEquals(expected, StorageCause.entries.associateWith { StartErrorState(cause = it).offered() })
    }

    /** ARCH-02: where no file can be saved "Save a copy" is not offered, and the next button leads. */
    @Test
    fun withNoWayToSaveAFileThereIsNoSaveACopy() {
        val expected = mapOf(
            StorageCause.NotKnown to "TryAgain Report fresh",
            StorageCause.Damaged to "Report fresh",
            StorageCause.NewerVersion to "UpdateApp Report",
            StorageCause.NoSpace to "TryAgain Report",
            StorageCause.InUse to "TryAgain Report",
            StorageCause.LibraryNotLoaded to "TryAgain Report",
            StorageCause.ResetPending to "TryAgain Report fresh",
        )

        val offered = StorageCause.entries.associateWith { StartErrorState(it, canSave = false).offered() }
        assertEquals(expected, offered)
        assertFalse(shown.copy(canSave = false).canSaveCopy)
    }

    private fun StartErrorState.offered(): String =
        (buttons.map { it.name } + listOfNotNull("fresh".takeIf { offersStartFresh })).joinToString(" ")

    /** Before the error is shown and after it is left: a result that comes late changes nothing. */
    @Test
    fun onlyACauseChangesAnythingWhileTheErrorIsNotShown() {
        for (partial in table.keys.filter { it !is StartErrorPartial.CauseShown }) {
            assertEquals(hidden, hidden.after(partial), partial.toString())
        }

        assertEquals(emptyList(), hidden.buttons)
        assertEquals(shown, hidden.after(StartErrorPartial.CauseShown(StorageCause.NotKnown)))
    }

    /** Owner, answer 5: every dialog closes. What the platform can do stays known. */
    @Test
    fun leavingGivesBackTheFirstState() {
        for (state in every) {
            val full = state.copy(isRetrying = true, isCopySaved = true, notice = copySaved, canSave = false)

            assertEquals(StartErrorState(canSave = false), full.after(StartErrorPartial.Left))
        }
    }

    @Test
    fun theSameCauseAgainChangesNothing() {
        for (state in every) {
            for (notice in notices + null) {
                val before = state.copy(notice = notice.takeUnless { it == StartErrorNotice.UpdateNotBuilt })

                assertEquals(before, before.after(StartErrorPartial.CauseShown(StorageCause.NotKnown)))
            }
        }
    }

    /** A cause that does not offer "Start fresh" closes its question, unless everything is being deleted right now. */
    @Test
    fun aNewCauseClosesAQuestionItDoesNotOffer() {
        for (cause in StorageCause.entries) {
            val next = StartErrorPartial.CauseShown(cause)

            // A pending delete makes it the unfinished one, also one whose turn has not come.
            val isPending = cause == StorageCause.ResetPending
            val kept = StartFreshQuestion(isUnderstood = true, isUnfinished = isPending)
            assertEquals(kept.takeIf { cause.offersStartFresh }, ticked.after(next).question, "$cause")
            assertEquals(deleting.copy(cause = cause, question = kept), deleting.after(next), "$cause")
        }
    }

    /** A card with "Try again" for a copy goes with the button; a copy that was saved, or could not be read, stays. */
    @Test
    fun aNewCauseTakesTheCardOfAButtonItDoesNotOffer() {
        val stays = notices.filter { notice ->
            shown.copy(notice = notice).after(StartErrorPartial.CauseShown(StorageCause.InUse)).notice == notice
        }
        assertEquals(notices - copyCards - StartErrorNotice.UpdateNotBuilt, stays)

        val newer = StartErrorState(StorageCause.NewerVersion, notice = StartErrorNotice.UpdateNotBuilt)
        assertNull(newer.after(StartErrorPartial.CauseShown(StorageCause.NotKnown)).notice)
        assertEquals(newer, newer.after(StartErrorPartial.CauseShown(StorageCause.NewerVersion)))
    }

    private val copyCards = setOf(StartErrorNotice.CopyNotWritten, StartErrorNotice.UnlockNotConfirmed)

    @Test
    fun aRetryIsOnlyItsOwnBusyMark() {
        for (state in every) {
            val retrying = state.after(StartErrorPartial.RetryStarted)

            assertEquals(state.copy(isRetrying = true), retrying)
            assertEquals(state, retrying.after(StartErrorPartial.RetryEnded))
        }
    }

    /** While a copy is made it cannot be made again, and nothing can be deleted under it. */
    @Test
    fun aCopyTakesTheEarlierCardsAwayAndTurnsTheDeleteOff() {
        val before = ticked.copy(
            notice = StartErrorNotice.CopyNotRead,
            question = StartFreshQuestion(isUnderstood = true, StartErrorNotice.CopyNotWritten),
        )
        assertTrue(before.canSaveCopy && before.canDelete && before.canStartFresh)

        val after = before.after(StartErrorPartial.SavingStarted)

        assertEquals(savingAsked, after)
        assertFalse(after.canSaveCopy || after.canDelete || after.canStartFresh)
    }

    /** The result is told where the user is: on the screen, or in the question, which covers it. */
    @Test
    fun theEndOfACopyIsToldWhereTheUserIs() {
        val failed = StartErrorNotice.CopyNotWritten
        val inQuestion = StartFreshQuestion(isUnderstood = true, notice = failed)
        val rows = listOf(
            Triple(saving, null, shown),
            Triple(saving, failed, shown.copy(notice = failed)),
            Triple(saving, copySaved, shown.copy(notice = copySaved, isCopySaved = true)),
            Triple(savingAsked, null, ticked),
            Triple(savingAsked, failed, ticked.copy(question = inQuestion)),
            Triple(savingAsked, copySaved, ticked.copy(isCopySaved = true)),
        )
        for ((state, notice, expected) in rows) {
            assertEquals(expected, state.after(StartErrorPartial.SavingEnded(notice)), "$notice")
        }
    }

    /** A copy that was saved once stays the question's line, whatever a later one does. */
    @Test
    fun aSavedCopyIsRememberedForTheQuestion() {
        val saved = saving.after(StartErrorPartial.SavingEnded(copySaved), StartErrorPartial.NoticeDismissed)
        val later = saved.after(
            StartErrorPartial.SavingStarted,
            StartErrorPartial.SavingEnded(StartErrorNotice.CopyNotWritten),
            StartErrorPartial.QuestionOpened,
        )

        assertTrue(later.isCopySaved)
    }

    @Test
    fun aNoticeIsInTheQuestionWhileThatIsOpen() {
        for (state in every) {
            for (notice in notices) {
                val after = state.after(StartErrorPartial.Noticed(notice))

                assertEquals(notice, if (state.question == null) after.notice else after.question?.notice)
                assertEquals(state.notice, if (state.question == null) null else after.notice)
                assertEquals(state.question?.isUnderstood, after.question?.isUnderstood)
            }
        }
    }

    @Test
    fun dismissingTakesTheScreensCardOnly() {
        val both = shown.copy(notice = copySaved, question = StartFreshQuestion(notice = copySaved))

        assertEquals(both.copy(notice = null), both.after(StartErrorPartial.NoticeDismissed))
    }

    /** The box is clear each time, so nothing an earlier look at the question left deletes anything. */
    @Test
    fun theQuestionOpensOnceWithAClearBoxWhereItIsOffered() {
        assertEquals(asked, shown.after(StartErrorPartial.QuestionOpened))
        assertEquals(asked, ticked.after(StartErrorPartial.QuestionClosed, StartErrorPartial.QuestionOpened))
        for (state in listOf(asked, ticked, saving, savingAsked, deleting)) {
            assertEquals(state, state.after(StartErrorPartial.QuestionOpened))
        }
        for (cause in StorageCause.entries.filterNot { it.offersStartFresh }) {
            assertNull(StartErrorState(cause).after(StartErrorPartial.QuestionOpened).question, "$cause")
        }
    }

    @Test
    fun theBoxTurnsTheDeleteOnAndOff() {
        assertFalse(asked.canDelete)
        assertEquals(ticked, asked.after(StartErrorPartial.UnderstoodSet(true)))
        assertTrue(ticked.canDelete)
        assertEquals(asked, ticked.after(StartErrorPartial.UnderstoodSet(false)))
        assertEquals(shown, shown.after(StartErrorPartial.UnderstoodSet(true)))
    }

    /** MVI-11: it cannot be stopped, so the question stays as it is until the delete ends. */
    @Test
    fun whileEverythingIsDeletedTheQuestionStaysAsItIs() {
        val before = ticked.copy(question = StartFreshQuestion(isUnderstood = true, StartErrorNotice.NothingDeleted))

        assertEquals(deleting, before.after(StartErrorPartial.DeletingStarted))
        assertFalse(deleting.canDelete || deleting.canSaveCopy || deleting.canStartFresh)
        assertEquals(
            deleting,
            deleting.after(StartErrorPartial.QuestionClosed, StartErrorPartial.UnderstoodSet(false)),
        )
        assertEquals(shown, ticked.after(StartErrorPartial.QuestionClosed), "it closes when nothing is deleted")
    }

    @Test
    fun theEndOfADeleteClosesTheQuestionOrSaysInItWhatWentWrong() {
        assertEquals(shown, deleting.after(StartErrorPartial.DeletingEnded(null)))
        for (notice in listOf(StartErrorNotice.NothingDeleted, StartErrorNotice.DeleteUnfinished)) {
            val after = deleting.after(StartErrorPartial.DeletingEnded(notice))

            assertEquals(ticked.copy(question = StartFreshQuestion(isUnderstood = true, notice)), after)
            assertTrue(after.canDelete, "it can be tried again")
        }
    }

    /** S1114, S1116: only a question that is open, ticked and offered lets the delete begin. */
    @Test
    fun aDeleteDoesNotBeginOnceTheQuestionIsGivenUp() {
        val givenUp = listOf(
            StartErrorPartial.QuestionClosed,
            StartErrorPartial.UnderstoodSet(false),
            StartErrorPartial.Left,
        ) + StorageCause.entries.filterNot { it.offersStartFresh }.map { StartErrorPartial.CauseShown(it) }
        for (partial in givenUp) {
            val before = ticked.after(partial)

            assertEquals(before, before.after(StartErrorPartial.DeletingStarted), "$partial")
            assertFalse(before.isDeleteBegun, "$partial")
        }
    }

    /** Work that was accepted may touch the files only while the cause offers it. */
    @Test
    fun acceptedWorkBeginsOnlyWhileTheCauseOffersIt() {
        for (cause in StorageCause.entries) {
            val offersCopy = StartErrorButton.SaveCopy in startErrorButtons(cause, canSave = true)

            assertEquals(cause.offersStartFresh, deleting.copy(cause = cause).isDeleteBegun, "$cause")
            assertEquals(offersCopy, saving.copy(cause = cause).isCopyBegun, "$cause")
        }
        for (state in columns) {
            assertEquals(state == deleting, state.isDeleteBegun, "$state")
            assertEquals(state == saving || state == savingAsked, state.isCopyBegun, "$state")
        }
    }

    /** "Nothing was deleted" is never said once the delete had begun. */
    @Test
    fun anUnforeseenFailureSaysHowFarTheDeleteHadCome() {
        val rows = mapOf(ticked to StartErrorNotice.NothingDeleted, deleting to StartErrorNotice.DeleteBroke)
        for ((state, notice) in rows) {
            val after = state.after(StartErrorPartial.DeletingFailed)

            assertEquals(ticked.copy(question = StartFreshQuestion(isUnderstood = true, notice)), after)
        }
    }
}
