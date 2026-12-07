package com.raddware.flaremap

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSize
import com.raddware.flaremap.core.designsystem.AppWindowSizeProvider
import com.raddware.flaremap.core.logging.CrashReportBuilder
import com.raddware.flaremap.core.testing.RecordingLogger
import flaremap.composeapp.generated.resources.Res
import flaremap.composeapp.generated.resources.crash_banner_details
import flaremap.composeapp.generated.resources.crash_banner_dismiss
import flaremap.composeapp.generated.resources.crash_banner_title
import flaremap.composeapp.generated.resources.crash_banner_title_count
import flaremap.composeapp.generated.resources.crash_record_title
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.koin.core.Koin
import org.koin.plugin.module.dsl.koinApplication
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

private const val EMAIL = "jane.doe@example.org"
private const val NUMBER = "8675309"
private const val LONG_TRACE_FRAMES = 2_000
private const val LONG_FRAME_NAME = 300
private const val LONG_MESSAGE = 5_000

/** The banner's line, the record's message and the trace each show the outer message. */
private const val OUTER_MESSAGE_PLACES = 3

/**
 * The debug crash overlay's banner (ADR 0010, decision 3; plan step 32): its words from the resources, its intents, and
 * any report drawn without failing (owner, 2026-12-05: no loop guard, the overlay is total), masked (SEC-01).
 */
class CrashOverlayBannerTest {
    private val intents = mutableListOf<CrashBannerIntent>()
    private val koin: Koin = koinApplication<TestFlaremapKoinApplication>().koin

    @AfterTest
    fun close() {
        koin.close()
    }

    @Test
    fun aHiddenBannerDrawsNothing() = runComposeUiTest {
        showOverlay(CrashBannerState(records = listOf(sampleRecord()), isShown = false))

        onNodeWithText(getString(Res.string.crash_banner_title), substring = true).assertDoesNotExist()
    }

    @Test
    fun oneRecordShowsItsTypeAndMessageUnderTheTitle() = runComposeUiTest {
        showOverlay(CrashBannerState(records = listOf(sampleRecord()), isShown = true))

        onNodeWithText(getString(Res.string.crash_banner_title), substring = true).assertIsDisplayed()
        onNodeWithText("IllegalStateException: sample failure", substring = true).assertIsDisplayed()
    }

    /** The title counts records, not repeats (owner, 2026-12-05: "Records + repeat line"). */
    @Test
    fun theTitleCountsRecordsAndTheLineIsTheNewest() = runComposeUiTest {
        showOverlay(CrashBannerState(records = listOf(sampleRecord(count = 3), olderSampleRecord()), isShown = true))

        onNodeWithText(getPluralString(Res.plurals.crash_banner_title_count, 2, 2), substring = true)
            .assertIsDisplayed()
        onNodeWithText("IllegalStateException: sample failure", substring = true).assertIsDisplayed()
        onNodeWithText(getString(Res.string.crash_banner_title), substring = true).assertDoesNotExist()
    }

    @Test
    fun aRepeatedSingleRecordIsStillOneCrash() = runComposeUiTest {
        showOverlay(CrashBannerState(records = listOf(sampleRecord(count = 5)), isShown = true))

        onNodeWithText(getString(Res.string.crash_banner_title), substring = true).assertIsDisplayed()
    }

    @Test
    fun detailsOpensTheRecordAndDismissHidesTheBanner() = runComposeUiTest {
        showOverlay(CrashBannerState(records = listOf(sampleRecord()), isShown = true), onIntent = { intents += it })

        onNodeWithText(getString(Res.string.crash_banner_details)).performClick()
        onNodeWithContentDescription(getString(Res.string.crash_banner_dismiss)).performClick()

        assertEquals(listOf(CrashBannerIntent.OpenRecord, CrashBannerIntent.Dismiss), intents)
    }

    /**
     * Owner, 2026-12-05: no guard against a crash in the overlay, which must instead draw any report. Each case is
     * shown as the banner and as the open record, as a sheet and as a dialog.
     */
    @Test
    fun theOverlayDrawsAnyReport() = runComposeUiTest {
        val longTrace = List(LONG_TRACE_FRAMES) { "example.long.Frame$it.call(${"x".repeat(LONG_FRAME_NAME)}.kt:$it)" }
        val cases = listOf(
            CrashFeedRecord(sampleReport(exceptions = emptyList())),
            sampleRecord(message = null),
            sampleRecord(frames = emptyList()),
            sampleRecord(frames = longTrace),
            sampleRecord(message = "m".repeat(LONG_MESSAGE)),
        )
        var state by mutableStateOf(CrashBannerState())
        var size by mutableStateOf(AppWindowSize.Compact)
        setContent {
            AppTheme(darkTheme = false) {
                AppWindowSizeProvider(size) {
                    CrashOverlayContent(state, onIntent = {}, logger = RecordingLogger(), timeZone = TimeZone.UTC)
                }
            }
        }

        for (case in cases) {
            for (windowSize in listOf(AppWindowSize.Compact, AppWindowSize.Expanded)) {
                state = CrashBannerState(records = listOf(case), isShown = true, isRecordOpen = true)
                size = windowSize
                waitForIdle()

                onNodeWithText(getString(Res.string.crash_banner_title), substring = true).assertExists()
                onNodeWithText(getString(Res.string.crash_record_title)).assertExists()
                onNodeWithText(NEWEST_TIME).assertExists()
            }
        }
    }

    /** SEC-01 through the overlay: a report built from a throwable with personal details shows them masked. */
    @Test
    fun aRealReportIsDrawnMasked() = runComposeUiTest {
        val failure = IllegalStateException("Mail $EMAIL about $NUMBER", IllegalArgumentException("Weight $NUMBER kg"))
        val report = koin.get<CrashReportBuilder>().reportOf(failure)
        showOverlay(CrashBannerState(records = listOf(CrashFeedRecord(report)), isShown = true, isRecordOpen = true))

        onAllNodes(hasText(EMAIL, substring = true), useUnmergedTree = true).assertCountEquals(0)
        onAllNodes(hasText(NUMBER, substring = true), useUnmergedTree = true).assertCountEquals(0)
        onAllNodes(hasText("Mail <email> about <number>", substring = true), useUnmergedTree = true)
            .assertCountEquals(OUTER_MESSAGE_PLACES)
        onAllNodes(hasText("Weight <number> kg", substring = true), useUnmergedTree = true).assertCountEquals(1)
    }
}
