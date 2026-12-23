package com.raddware.flaremap.feature.settings.impl.logs

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSize
import com.raddware.flaremap.core.designsystem.AppWindowSizeProvider
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.settings.impl.EnglishSettingsStrings
import kotlin.test.Test
import kotlin.test.assertEquals

private class RecordingClipboard(private val refuses: Boolean = false) : ClipboardManager {
    var copied: String? = null

    override fun setText(annotatedString: AnnotatedString) {
        check(!refuses)
        copied = annotatedString.text
    }

    override fun getText(): AnnotatedString? = copied?.let(::AnnotatedString)
}

/** Logs and reports draws each state of the follow-ups design and sends its intents; English texts. */
class LogsScreenTest {
    private val strings = EnglishSettingsStrings
    private val logs = strings.logs
    private val content = LogsState(canShare = true, phase = ScreenPhase.Content())
    private val report = reportOf("line one")
    private val ready = content.copy(preview = LogPreview.Ready(report))
    private val intents = mutableListOf<LogsIntent>()

    @Test
    fun theRowsSendTheirIntents() = runComposeUiTest {
        show(content)

        onNodeWithText(logs.keepLogOn).assertExists()
        onNodeWithText(logs.footer).assertExists()
        onNodeWithText(logs.keepLog).performClick()
        onNodeWithText(logs.reportProblem).performClick()
        onNodeWithText(logs.deleteLog).performClick()
        onNodeWithContentDescription(strings.back).performClick()

        assertEquals(
            listOf(LogsIntent.SetLogging(on = false), LogsIntent.OpenReport, LogsIntent.AskDelete, LogsIntent.Back),
            intents.toList(),
        )
    }

    @Test
    fun theLineFollowsTheSwitchAsShown() = runComposeUiTest {
        show(content.copy(kept = false))

        onNodeWithText(logs.keepLogOff).assertExists()
        onNode(isToggleable()).assertIsOff()
    }

    @Test
    fun theDeleteDialogCancelsOrDeletes() = runComposeUiTest {
        show(content.copy(deleteAsked = true))

        onNodeWithText(logs.deleteTitle).assertExists()
        onNodeWithText(logs.deleteBody).assertExists()
        onNodeWithText(logs.cancel).performClick()
        // The row behind the dialog has the same words; the dialog's button is the last.
        onAllNodesWithText(logs.deleteLog)[1].performClick()

        assertEquals(listOf(LogsIntent.DismissDelete, LogsIntent.ConfirmDelete), intents.toList())
    }

    @Test
    fun thePreviewShowsEverythingThatIsSent() = runComposeUiTest {
        show(ready)

        for (text in listOf(logs.previewLine, report.to, report.subject, report.body, "report.txt", "line one")) {
            onNodeWithText(text).assertExists()
        }
        onNodeWithText(logs.opensMail).assertExists()
        onNodeWithText(logs.openEmail).performScrollTo().assertIsEnabled().performClick()
        onNodeWithText(logs.cancel).performScrollTo().performClick()

        assertEquals(listOf(LogsIntent.OpenEmail, LogsIntent.CloseReport), intents.toList())
    }

    @Test
    fun theDesktopSaysItSavesFirstAndAWideWindowShowsADialog() = runComposeUiTest {
        show(ready.copy(canShare = false), AppWindowSize.Expanded)

        onNodeWithText(logs.savesThenMail).assertExists()
        onNodeWithContentDescription(strings.close).performClick()

        assertEquals(listOf<LogsIntent>(LogsIntent.CloseReport), intents.toList())
    }

    @Test
    fun openEmailWaitsWhileTheLogIsRead() = runComposeUiTest {
        show(content.copy(preview = LogPreview.Loading))

        onNodeWithText(logs.openEmail).assertIsNotEnabled()
    }

    @Test
    fun anEmptyPreviewOnlyCloses() = runComposeUiTest {
        show(content.copy(preview = LogPreview.Empty))

        onNodeWithText(logs.openEmail).assertDoesNotExist()
        onNodeWithText(strings.close).performScrollTo().performClick()

        onNodeWithText(logs.empty).assertExists()
        assertEquals(listOf<LogsIntent>(LogsIntent.CloseReport), intents.toList())
    }

    @Test
    fun anUnreadableLogOffersTryAgainAndCancel() = runComposeUiTest {
        show(content.copy(preview = LogPreview.Unreadable))

        onNodeWithText(logs.unreadable).assertExists()
        onNodeWithText(strings.tryAgain).performScrollTo().performClick()
        onNodeWithText(logs.cancel).performScrollTo().performClick()

        assertEquals(listOf(LogsIntent.OpenReport, LogsIntent.CloseReport), intents.toList())
    }

    @Test
    fun aReportNotSavedOffersTheSameActionAgain() = runComposeUiTest {
        show(content.copy(preview = LogPreview.Ready(report, ReportBanner.NotSaved(sharing = true))))

        onNodeWithText(logs.reportNotSaved).assertExists()
        onNodeWithText(strings.tryAgain).performScrollTo().performClick()

        assertEquals(listOf<LogsIntent>(LogsIntent.ShareReport), intents.toList())
    }

    @Test
    fun withoutAMailAppAPhoneCopiesOrShares() = runComposeUiTest {
        val clipboard = RecordingClipboard()
        show(content.copy(preview = LogPreview.Ready(report, ReportBanner.NoMailApp)), clipboard = clipboard)

        onNodeWithText(logs.noMailApp, substring = true).assertExists()
        onNodeWithText(logs.copyAddress).performScrollTo().performClick()
        onNodeWithText(logs.shareReport).performScrollTo().performClick()

        assertEquals(report.to, clipboard.copied)
        assertEquals(listOf(LogsIntent.AddressCopied(copied = true), LogsIntent.ShareReport), intents.toList())
    }

    @Test
    fun theDesktopBannerOnlyCopiesAndSaysARefusedCopy() = runComposeUiTest {
        val state = content.copy(canShare = false, preview = LogPreview.Ready(report, ReportBanner.NoMailApp))
        show(state, clipboard = RecordingClipboard(refuses = true))

        onNodeWithText(logs.shareReport).assertDoesNotExist()
        onNodeWithText(logs.copyAddress).performScrollTo().performClick()

        assertEquals(listOf<LogsIntent>(LogsIntent.AddressCopied(copied = false)), intents.toList())
    }

    private fun ComposeUiTest.show(
        state: LogsState,
        size: AppWindowSize = AppWindowSize.Compact,
        clipboard: ClipboardManager = RecordingClipboard(),
    ) {
        setContent {
            CompositionLocalProvider(LocalClipboardManager provides clipboard) {
                AppTheme(darkTheme = false) {
                    AppWindowSizeProvider(size) { LogsScreen(state, onIntent = { intents += it }) }
                }
            }
        }
        waitForIdle()
    }
}
