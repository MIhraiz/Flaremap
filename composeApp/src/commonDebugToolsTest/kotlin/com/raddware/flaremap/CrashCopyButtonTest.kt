package com.raddware.flaremap

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSize
import com.raddware.flaremap.core.logging.LogTag
import com.raddware.flaremap.core.testing.RecordingLogger
import flaremap.composeapp.generated.resources.Res
import flaremap.composeapp.generated.resources.crash_record_copied
import flaremap.composeapp.generated.resources.crash_record_copy
import flaremap.composeapp.generated.resources.crash_record_copy_failed
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** A little less or more than the 2 seconds, in milliseconds. */
private const val MARGIN_MS = 100L

/** A clipboard that keeps what it is given, or throws [failure]. */
private class FakeClipboard(var failure: Throwable? = null) : ClipboardManager {
    var text: String? = null

    override fun setText(annotatedString: AnnotatedString) {
        failure?.let { throw it }
        text = annotatedString.text
    }

    override fun getText(): AnnotatedString? = text?.let(::AnnotatedString)
}

/**
 * The record's "Copy" (B3; plan step 33): the copied text goes to the clipboard and the button reads "Copied"; a
 * clipboard that refuses reads "Couldn't copy" for 2 seconds, then "Copy" again (owner, 2026-12-05).
 */
class CrashCopyButtonTest {
    private val clipboard = FakeClipboard()
    private val logger = RecordingLogger()
    private val records = listOf(sampleRecord(), olderSampleRecord())

    @Test
    fun copyPutsTheCopiedTextOnTheClipboardAndReadsCopied() = runComposeUiTest {
        show()

        onNodeWithText(getString(Res.string.crash_record_copy)).performClick()
        waitForIdle()

        assertEquals(crashCopyText(records), clipboard.text)
        assertEquals(emptyList(), logger.entries)
        onNodeWithText(getString(Res.string.crash_record_copied)).assertExists()
    }

    @Test
    fun copiedGoesBackToCopyAfterTwoSeconds() = runComposeUiTest {
        show()
        mainClock.autoAdvance = false

        onNodeWithText(getString(Res.string.crash_record_copy)).performClick()
        mainClock.advanceTimeBy(COPY_RESULT_SHOWN.inWholeMilliseconds - MARGIN_MS)
        assertEquals(1, onAllNodesWithTextCount(getString(Res.string.crash_record_copied)))
        mainClock.advanceTimeBy(2 * MARGIN_MS)
        mainClock.autoAdvance = true
        waitForIdle()

        onNodeWithText(getString(Res.string.crash_record_copy)).assertExists()
    }

    @Test
    fun aRefusedCopyReadsCouldntCopyAndIsLogged() = runComposeUiTest {
        clipboard.failure = IllegalStateException("busy")
        show()

        onNodeWithText(getString(Res.string.crash_record_copy)).performClick()
        waitForIdle()

        assertEquals(null, clipboard.text)
        assertEquals(1, onAllNodesWithTextCount(getString(Res.string.crash_record_copy_failed)))
        assertEquals(
            listOf(RecordingLogger.Entry(RecordingLogger.Level.Warn, LogTag.App, CrashCopyEvent.ClipboardRefused)),
            logger.entries.map { it.copy(cause = null) },
        )
    }

    @Test
    fun anUnsupportedClipboardIsLoggedAsSuch() = runComposeUiTest {
        clipboard.failure = UnsupportedOperationException("none")
        show()

        onNodeWithText(getString(Res.string.crash_record_copy)).performClick()
        waitForIdle()

        assertEquals(1, onAllNodesWithTextCount(getString(Res.string.crash_record_copy_failed)))
        assertEquals(listOf(CrashCopyEvent.ClipboardUnsupported), logger.entries.map { it.event })
    }

    @Test
    fun aFailureOnlyThePlatformKnowsIsNotCaught() {
        clipboard.failure = ArithmeticException("a platform type stands in")

        assertFailsWith<ArithmeticException> { clipboard.putText("text", logger) }
        assertEquals(emptyList(), logger.entries)
    }

    @Test
    fun aFailedCopyReadsCopyAgainAfterTwoSeconds() = runComposeUiTest {
        clipboard.failure = IllegalStateException("busy")
        show()
        mainClock.autoAdvance = false

        onNodeWithText(getString(Res.string.crash_record_copy)).performClick()
        mainClock.advanceTimeBy(COPY_RESULT_SHOWN.inWholeMilliseconds + 2 * MARGIN_MS)
        mainClock.autoAdvance = true
        waitForIdle()

        assertEquals(0, onAllNodesWithTextCount(getString(Res.string.crash_record_copy_failed)))
        clipboard.failure = null
        onNodeWithText(getString(Res.string.crash_record_copy)).performClick()
        waitForIdle()
        assertEquals(crashCopyText(records), clipboard.text)
    }

    @Test
    fun theOpenRecordShowsCopy() = runComposeUiTest {
        showOverlay(
            CrashBannerState(records = records, isRecordOpen = true),
            AppWindowSize.Expanded,
            logger = logger,
        )
        onNodeWithText(getString(Res.string.crash_record_copy)).assertExists()
    }

    private fun ComposeUiTest.show() {
        setContent {
            CompositionLocalProvider(LocalClipboardManager provides clipboard) {
                AppTheme(darkTheme = false) {
                    CrashCopyButton(records, logger)
                }
            }
        }
    }

    private fun ComposeUiTest.onAllNodesWithTextCount(text: String): Int =
        onAllNodes(hasText(text)).fetchSemanticsNodes().size
}
