package com.raddware.flaremap

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import com.raddware.flaremap.core.data.opening.StorageCause
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSize
import com.raddware.flaremap.core.designsystem.AppWindowSizeProvider
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.logging.ProblemReport
import com.raddware.flaremap.core.ui.LoadingIndicatorDelay
import kotlin.test.Test
import kotlin.test.assertEquals

/** The start error's screen draws each frame of its draft (2026-12-22) and sends its intents. */
@OptIn(ExperimentalTestApi::class)
class StartErrorScreenTest {
    private val intents = mutableListOf<StartErrorIntent>()
    private val texts = EnglishStartError
    private val fresh = EnglishStartFresh
    private val email = EnglishProblemEmail
    private val retry = EnglishAppStrings.ui.retry
    private val main = StartErrorState(StorageCause.NotKnown)
    private val asked = main.copy(question = StartFreshQuestion())
    private val ticked = main.copy(question = StartFreshQuestion(isUnderstood = true))
    private val report = StartErrorReport(ProblemReport("someone@example.org", "A subject", "A body", null))

    private var state by mutableStateOf(main)

    /** The draft's section 3: each cause's words, and its buttons from the top. */
    @Test
    fun eachCauseSaysWhyAndOffersItsButtons() = runComposeUiTest {
        show()
        val buttons = mapOf(
            StorageCause.NotKnown to listOf(retry, email.title, texts.saveCopy, texts.startFreshLabel),
            StorageCause.Damaged to listOf(texts.saveCopy, email.title, texts.startFreshLabel),
            StorageCause.NewerVersion to listOf(texts.updateApp, texts.saveCopy, email.title),
            StorageCause.NoSpace to listOf(retry, email.title, texts.saveCopy),
            StorageCause.InUse to listOf(retry, email.title),
            StorageCause.LibraryNotLoaded to listOf(retry, email.title, texts.saveCopy),
            StorageCause.ResetPending to listOf(retry, email.title, texts.startFreshLabel),
        )
        for (cause in StorageCause.entries) {
            now(StartErrorState(cause))
            val words = texts.words(cause)
            for (text in listOf(words.title, words.what, words.advice)) onNodeWithText(text).assertExists()
            assertEquals(buttons[cause], labels(), "$cause")
            onAllNodesWithText(texts.startFreshHint).assertCountEquals(if (cause.offersStartFresh) 1 else 0)
        }
    }

    @Test
    fun eachButtonSendsItsIntent() = runComposeUiTest {
        show()
        for (label in listOf(retry, email.title, texts.saveCopy, texts.startFreshLabel)) press(label)
        now(StartErrorState(StorageCause.NewerVersion))
        press(texts.updateApp)

        val expected = listOf(
            StartErrorIntent.TryAgain,
            StartErrorIntent.OpenReport,
            StartErrorIntent.SaveCopy,
            StartErrorIntent.OpenQuestion,
            StartErrorIntent.UpdateApp,
        )
        assertEquals(expected, intents)
    }

    /** UI-06: something fast does not flash a busy button. */
    @Test
    fun whatRunsShowsAsBusyAfterAShortDelay() = runComposeUiTest {
        show()
        mainClock.autoAdvance = false
        val rows = listOf(
            Triple(main.copy(isRetrying = true), retry, texts.tryingAgain),
            Triple(main.copy(work = StartErrorWork.Saving), texts.saveCopy, texts.saving),
            Triple(asked.copy(work = StartErrorWork.Deleting), fresh.deleteEverything, fresh.deleting),
        )
        for ((running, label, busy) in rows) {
            state = main
            mainClock.advanceTimeBy(FRAMES)
            state = running
            mainClock.advanceTimeBy(LoadingIndicatorDelay.inWholeMilliseconds - FRAMES)
            onNodeWithText(label).assertExists()
            onNodeWithText(busy).assertDoesNotExist()

            mainClock.advanceTimeBy(FRAMES * 2)
            onNodeWithText(label).assertDoesNotExist()
            onNodeWithText(busy).assertIsNotEnabled()
        }
    }

    @Test
    fun whileACopyIsMadeStartFreshIsOff() = runComposeUiTest {
        show(main.copy(work = StartErrorWork.Saving))

        onNodeWithText(texts.startFreshLabel).assertIsNotEnabled()
        onNodeWithText(retry).assertIsEnabled()
    }

    /** UI-16: each result has its own words; "Try again" makes the copy again, only where that can help. */
    @Test
    fun eachResultIsACardThatCanBeDismissed() = runComposeUiTest {
        show()
        val name = "flaremap-data-2026-01-02.zip"
        val rows = listOf(
            Card(StartErrorNotice.CopySaved(name), texts.copySaved, texts.copySavedLine(name)),
            Card(StartErrorNotice.CopyNotWritten, texts.copyNotWritten, texts.copyNotWrittenLine, isRetried = true),
            Card(StartErrorNotice.CopyNotRead, texts.copyNotRead, texts.copyNotReadLine),
            Card(
                StartErrorNotice.UnlockNotConfirmed,
                texts.unlockNotConfirmed,
                texts.unlockNotConfirmedLine,
                isRetried = true,
            ),
            Card(StartErrorNotice.UpdateNotBuilt, texts.updateNotBuilt, texts.updateNotBuiltLine),
            Card(StartErrorNotice.NothingDeleted, fresh.nothingDeleted, fresh.nothingDeletedLine),
        )
        for (row in rows) {
            // A damaged file has no "Try again" of its own, so the only one is the card's.
            now(StartErrorState(StorageCause.Damaged, notice = row.notice))
            onNodeWithText(row.title).assertIsDisplayed()
            onNodeWithText(row.line).assertIsDisplayed()
            intents.clear()
            if (row.isRetried) press(retry) else onNodeWithText(retry).assertDoesNotExist()
            onNodeWithContentDescription(texts.dismiss).performClick()

            val again = listOf(StartErrorIntent.SaveCopy).filter { row.isRetried }
            assertEquals(again + StartErrorIntent.DismissNotice, intents.toList(), row.title)
        }

        now(StartErrorState(StorageCause.Damaged, work = StartErrorWork.Saving, notice = rows[1].notice))
        onNodeWithText(retry).assertDoesNotExist()
    }

    private data class Card(
        val notice: StartErrorNotice,
        val title: String,
        val line: String,
        val isRetried: Boolean = false,
    )

    /** Owner, answers 3 and 7: the delete is off until the box is ticked, and a copy is suggested, never asked for. */
    @Test
    fun theQuestionTurnsTheDeleteOnWithItsBox() = runComposeUiTest {
        show(asked)
        for (text in listOf(fresh.title, fresh.text, fresh.saveCopyFirst)) onNodeWithText(text).assertExists()
        onNodeWithText(fresh.deleteEverything).assertIsNotEnabled()
        onNode(isToggleable()).assertIsOff().performClick()

        now(ticked)
        onNode(isToggleable()).assertIsOn().performClick()
        onNodeWithText(fresh.deleteEverything).assertIsEnabled().performClick()
        onAllNodes(hasText(texts.saveCopy) and hasClickAction()).onLast().performClick()
        press(fresh.cancel)
        onNodeWithContentDescription(fresh.close).performClick()

        val expected = listOf(
            StartErrorIntent.SetUnderstood(true),
            StartErrorIntent.SetUnderstood(false),
            StartErrorIntent.DeleteEverything(),
            StartErrorIntent.SaveCopy,
            StartErrorIntent.CloseQuestion,
            StartErrorIntent.CloseQuestion,
        )
        assertEquals(expected, intents)
    }

    /** S1117: a saved copy takes the suggestion's place; where nothing can be saved there is none (ARCH-02). */
    @Test
    fun theQuestionSuggestsACopyOnlyWhereItHelps() = runComposeUiTest {
        show(asked.copy(isCopySaved = true))
        onNodeWithText(fresh.copyWasSaved).assertExists()
        onNodeWithText(fresh.saveCopyFirst).assertDoesNotExist()

        now(asked.copy(canSave = false))
        onNodeWithText(fresh.copyWasSaved).assertDoesNotExist()
        onNodeWithText(fresh.saveCopyFirst).assertDoesNotExist()
        onNodeWithText(texts.saveCopy).assertDoesNotExist()
    }

    /** ADR 0015, decision 4 and its amendment: what went wrong, and the buttons that are left. */
    @Test
    fun theQuestionSaysWhatWentWrong() = runComposeUiTest {
        show()
        val rows = listOf(
            Failed(
                StartErrorNotice.NothingDeleted,
                fresh.nothingDeleted,
                fresh.nothingDeletedLine,
                fresh.cancel,
                retry,
            ),
            Failed(StartErrorNotice.DeleteBroke, fresh.deleteBroke, fresh.deleteBrokeLine, fresh.cancel, retry),
            Failed(StartErrorNotice.DeleteUnfinished, fresh.unfinishedTitle, fresh.unfinishedText, fresh.close, retry),
            Failed(
                StartErrorNotice.UnlockNotConfirmed,
                texts.unlockNotConfirmed,
                texts.unlockNotConfirmedLine,
                fresh.cancel,
                fresh.deleteEverything,
            ),
        )
        for (row in rows) {
            // No "Try again" on the screen under it.
            now(StartErrorState(StorageCause.Damaged, question = StartFreshQuestion(true, row.notice)))
            onNodeWithText(row.title).assertExists()
            onNodeWithText(row.line).assertExists()
            val isAsked = row.notice != StartErrorNotice.DeleteUnfinished
            onAllNodesWithText(fresh.title).assertCountEquals(if (isAsked) 1 else 0)
            onAllNodes(isToggleable()).assertCountEquals(if (isAsked) 1 else 0)
            intents.clear()
            press(row.delete)
            press(row.close)

            val expected = listOf(StartErrorIntent.DeleteEverything(), StartErrorIntent.CloseQuestion)
            assertEquals<List<StartErrorIntent>>(expected, intents.toList(), row.title)
        }
    }

    private data class Failed(
        val notice: StartErrorNotice,
        val title: String,
        val line: String,
        val close: String,
        val delete: String,
    )

    /** MVI-11: the delete cannot be stopped, so nothing in the question can be used. */
    @Test
    fun whileEverythingIsDeletedNothingInTheQuestionCanBeUsed() = runComposeUiTest {
        show(ticked.copy(work = StartErrorWork.Deleting))
        mainClock.advanceTimeBy(LoadingIndicatorDelay.inWholeMilliseconds * 2)

        onNode(isToggleable()).assertIsNotEnabled()
        onNodeWithText(fresh.cancel).assertIsNotEnabled()
        onNodeWithText(fresh.deleting).assertIsNotEnabled()
        onAllNodes(hasText(texts.saveCopy)).onLast().assertIsNotEnabled()
        onNodeWithContentDescription(fresh.close).assertIsNotEnabled()
    }

    /** ADR 0015, decision 4: the data is not kept any more, so trying again does not bring the question back. */
    @Test
    fun tryingAnUnfinishedDeleteAgainKeepsItsWords() = runComposeUiTest {
        val unfinished = StartFreshQuestion(isUnderstood = true, notice = StartErrorNotice.DeleteUnfinished)
        show(StartErrorState(StorageCause.Damaged, question = unfinished))
        now(state.copy(work = StartErrorWork.Deleting, question = unfinished.copy(notice = null)))
        onNodeWithText(retry).assertIsNotEnabled()
        mainClock.advanceTimeBy(LoadingIndicatorDelay.inWholeMilliseconds * 2)

        for (text in listOf(fresh.unfinishedTitle, fresh.unfinishedText)) onNodeWithText(text).assertExists()
        for (text in listOf(fresh.title, fresh.text, fresh.saveCopyFirst, fresh.cancel)) {
            onNodeWithText(text).assertDoesNotExist()
        }
        onAllNodes(isToggleable()).assertCountEquals(0)
        for (label in listOf(fresh.close, fresh.deleting)) onNodeWithText(label).assertIsNotEnabled()
        onNodeWithContentDescription(fresh.close).assertIsNotEnabled()

        now(state.copy(work = null, question = unfinished.copy(notice = StartErrorNotice.UnlockNotConfirmed)))
        for (text in listOf(texts.unlockNotConfirmed, fresh.unfinishedText)) onNodeWithText(text).assertExists()
        for (label in listOf(fresh.close, retry)) onNodeWithText(label).assertIsEnabled()
    }

    /** S1193: on the screen and in the question that opens over it, nothing says that the data could be kept. */
    @Test
    fun whileADeleteIsPendingNothingSuggestsThatTheDataIsKept() = runComposeUiTest {
        show(StartErrorState(StorageCause.ResetPending))
        for (text in listOf(fresh.unfinishedTitle, fresh.unfinishedText, fresh.deleteBrokeLine)) {
            onNodeWithText(text).assertIsDisplayed()
        }
        onNodeWithText(texts.saveCopy).assertDoesNotExist()
        press(texts.startFreshLabel)

        now(state.copy(question = StartFreshQuestion(isUnfinished = true)))
        val inQuestion = hasAnyAncestor(isDialog())
        for (text in listOf(fresh.unfinishedTitle, fresh.unfinishedText)) {
            onNode(hasText(text) and inQuestion).assertExists()
        }
        for (text in listOf(fresh.title, fresh.text, fresh.saveCopyFirst, texts.saveCopy, fresh.cancel)) {
            onNodeWithText(text).assertDoesNotExist()
        }
        onAllNodes(isToggleable()).assertCountEquals(0)
        onNode(hasText(retry) and inQuestion).assertIsEnabled().performClick()
        onNode(hasText(fresh.close) and inQuestion).performClick()

        val expected =
            listOf(StartErrorIntent.OpenQuestion, StartErrorIntent.DeleteEverything(), StartErrorIntent.CloseQuestion)
        assertEquals<List<StartErrorIntent>>(expected, intents.toList())
    }

    /** A11Y-03: these words take the place of the question while the user waits, so they are spoken. */
    @Test
    fun thatADeleteDidNotFinishIsSpoken() = runComposeUiTest {
        val unfinished = StartFreshQuestion(isUnderstood = true, notice = StartErrorNotice.DeleteUnfinished)
        show(ticked.copy(work = StartErrorWork.Deleting))
        now(main.copy(question = unfinished))

        onNodeWithText(fresh.unfinishedText)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    /** S1191: a running delete cannot be stopped, so nothing says that it can. */
    @Test
    fun whileEverythingIsDeletedASavedCopyPromisesNoCancel() = runComposeUiTest {
        show(ticked.copy(isCopySaved = true))
        onNodeWithText(fresh.copyWasSaved).assertExists()
        now(state.copy(work = StartErrorWork.Deleting))

        onNodeWithText(fresh.copyWasSaved).assertDoesNotExist()
        onNodeWithText(fresh.copyWasSavedBefore).assertExists()
    }

    /** A sheet on a phone and a dialog on a wider window hold the same email. */
    @Test
    fun theReportShowsTheEmailOnAPhone() = runComposeUiTest { showsTheEmail(AppWindowSize.Compact) }

    @Test
    fun theReportShowsTheEmailOnAWideWindow() = runComposeUiTest { showsTheEmail(AppWindowSize.Expanded) }

    private fun ComposeUiTest.showsTheEmail(size: AppWindowSize) {
        val clipboard = TestClipboard()
        show(main.copy(report = report), size, clipboard = clipboard)
        val shown = with(report.email) { listOf(to, subject, body) } + email.text + email.isMasked
        for (text in shown) onNodeWithText(text, substring = true).assertExists()
        press(email.openEmail)
        press(email.copy)
        assertEquals("A body", clipboard.text)
        clipboard.isRefusing = true
        press(email.copy)
        onNodeWithContentDescription(email.close).performClick()
        waitForIdle()

        val expected = listOf(
            StartErrorIntent.OpenEmail,
            StartErrorIntent.ReportCopied(isCopied = true),
            StartErrorIntent.ReportCopied(isCopied = false),
            StartErrorIntent.CloseReport,
        )
        assertEquals(expected, intents)
    }

    /** With no email app copying is what is left, and it says where to send the message. */
    @Test
    fun withNoEmailAppTheMessageCanBeCopied() = runComposeUiTest {
        show(main.copy(report = report.copy(hasNoMailApp = true)))
        onNodeWithText(email.noMailApp("someone@example.org")).assertExists()
        onNodeWithText(email.openEmail).assertDoesNotExist()
        press(email.copy)
        assertEquals(listOf<StartErrorIntent>(StartErrorIntent.ReportCopied(isCopied = true)), intents.toList())

        for ((copy, label) in listOf(ReportCopy.Copied to email.copied, ReportCopy.Failed to email.copyFailed)) {
            now(main.copy(report = report.copy(hasNoMailApp = true, copy = copy)))
            onNodeWithText(label).assertExists()
        }
    }

    @Test
    fun theScreenSpeaksArabic() = runComposeUiTest {
        show(StartErrorState(StorageCause.Damaged), language = AppLanguage.Arabic)
        onNodeWithText(ArabicStartError.words(StorageCause.Damaged).title).assertExists()
        now(asked)
        onNodeWithText(ArabicStartFresh.understood).assertExists()
        now(main.copy(report = report))
        onNodeWithText(ArabicProblemEmail.openEmail).assertExists()
    }

    private class TestClipboard : ClipboardManager {
        var text: String? = null
        var isRefusing = false

        override fun setText(annotatedString: AnnotatedString) {
            check(!isRefusing)
            text = annotatedString.text
        }

        override fun getText(): AnnotatedString? = text?.let(::AnnotatedString)
    }

    private fun ComposeUiTest.show(
        first: StartErrorState = main,
        size: AppWindowSize = AppWindowSize.Compact,
        language: AppLanguage = AppLanguage.English,
        clipboard: ClipboardManager = TestClipboard(),
    ) {
        state = first
        setContent {
            CompositionLocalProvider(LocalClipboardManager provides clipboard) {
                AppTheme(darkTheme = false, reducedMotion = true, language = language) {
                    ProvideAppStrings(language) {
                        AppWindowSizeProvider(size) { StartErrorScreen(state, onIntent = { intents += it }) }
                    }
                }
            }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.now(next: StartErrorState) {
        state = next
        waitForIdle()
    }

    private fun ComposeUiTest.press(label: String) {
        onNode(hasText(label) and hasClickAction()).performClick()
        waitForIdle()
    }

    /** What every button says, from the top. */
    private fun ComposeUiTest.labels(): List<String> = onAllNodes(hasClickAction()).fetchSemanticsNodes()
        .sortedBy { it.positionInRoot.y }
        .map { it.config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString() }

    private companion object {
        const val FRAMES = 100L
    }
}
