package com.raddware.flaremap

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.designsystem.AppWindowSize
import flaremap.composeapp.generated.resources.Res
import flaremap.composeapp.generated.resources.crash_banner_title
import flaremap.composeapp.generated.resources.crash_record_close
import flaremap.composeapp.generated.resources.crash_record_repeated
import flaremap.composeapp.generated.resources.crash_record_title
import flaremap.composeapp.generated.resources.crash_record_title_several
import flaremap.composeapp.generated.resources.crash_record_trace
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Material's own name for the sheet's drag handle; the dialog has none. */
private const val HANDLE = "Drag handle"

private const val REPEATS = 3

/**
 * The debug crash record (ADR 0010, decision 3; plan step 32): a sheet on a compact window and a dialog on wider ones
 * (`HANDOFF-21.md` section 3.5), the newest record with its trace and the older ones without (owner, 2026-12-05).
 */
class CrashOverlayRecordTest {
    private val intents = mutableListOf<CrashBannerIntent>()

    @Test
    fun onACompactWindowTheRecordIsASheet() = runComposeUiTest {
        showOverlay(CrashBannerState(records = listOf(sampleRecord()), isShown = true, isRecordOpen = true))

        assertRecordShown()
        onNodeWithContentDescription(HANDLE).assertExists()
    }

    @Test
    fun onAWiderWindowTheRecordIsADialog() = runComposeUiTest {
        showOverlay(
            CrashBannerState(records = listOf(sampleRecord()), isShown = true, isRecordOpen = true),
            AppWindowSize.Medium,
        )

        assertRecordShown()
        onNodeWithContentDescription(HANDLE).assertDoesNotExist()
    }

    @Test
    fun aDismissedBannerKeepsItsOpenRecord() = runComposeUiTest {
        showOverlay(
            CrashBannerState(records = listOf(sampleRecord()), isShown = false, isRecordOpen = true),
            AppWindowSize.Expanded,
        )

        assertRecordShown()
        onNodeWithText(getString(Res.string.crash_banner_title), substring = true).assertDoesNotExist()
    }

    @Test
    fun closeClosesTheDialog() = runComposeUiTest {
        showOverlay(
            CrashBannerState(records = listOf(sampleRecord()), isRecordOpen = true),
            AppWindowSize.Expanded,
            onIntent = { intents += it },
        )

        onNodeWithContentDescription(getString(Res.string.crash_record_close)).performClick()
        waitForIdle()

        assertEquals(listOf<CrashBannerIntent>(CrashBannerIntent.CloseRecord), intents)
    }

    @Test
    fun closeClosesTheSheet() = runComposeUiTest {
        showOverlay(
            CrashBannerState(records = listOf(sampleRecord()), isRecordOpen = true),
            onIntent = { intents += it },
        )

        onNodeWithContentDescription(getString(Res.string.crash_record_close)).performClick()
        waitForIdle()

        assertEquals(listOf<CrashBannerIntent>(CrashBannerIntent.CloseRecord), intents)
    }

    /** As drawn: the newest is open with its trace; the older ones show time, type and message only (owner, Q2). */
    @Test
    fun severalRecordsShowOnlyTheNewestTrace() = runComposeUiTest {
        showOverlay(
            CrashBannerState(records = listOf(sampleRecord(), olderSampleRecord()), isRecordOpen = true),
            AppWindowSize.Expanded,
        )

        onNodeWithText(getString(Res.string.crash_record_title_several)).assertIsDisplayed()
        onNodeWithText(getString(Res.string.crash_record_title)).assertDoesNotExist()
        onNodeWithText("IllegalArgumentException").assertExists()
        onNodeWithText("sample input").assertExists()
        onNodeWithText("3 Dec 2026, 00:09:41").assertExists()
        onAllNodes(hasContentDescription(getString(Res.string.crash_record_trace))).assertCountEquals(1)
        onAllNodes(hasText(NEWEST_FRAME, substring = true)).assertCountEquals(1)
        onAllNodes(hasText(OLDER_FRAME, substring = true)).assertCountEquals(0)
    }

    /** `AppDivider` between each pair of records, as the frame draws it; a line, so it has height. */
    @Test
    fun aLineDividesEachPairOfRecords() = runComposeUiTest {
        val records = listOf(sampleRecord(), olderSampleRecord(), olderSampleRecord())
        showOverlay(CrashBannerState(records = records, isRecordOpen = true), AppWindowSize.Expanded)

        val dividers = onAllNodes(hasTestTag(CRASH_RECORD_DIVIDER_TAG)).assertCountEquals(2).fetchSemanticsNodes()
        dividers.forEach { assertTrue(it.boundsInRoot.height > 0f, "A divider is drawn, not a gap") }
    }

    @Test
    fun oneRecordHasNoDivider() = runComposeUiTest {
        showOverlay(CrashBannerState(records = listOf(sampleRecord()), isRecordOpen = true))

        onAllNodes(hasTestTag(CRASH_RECORD_DIVIDER_TAG)).assertCountEquals(0)
    }

    /** A record seen more than once says how often, in Copy's words (owner, 2026-12-05: "Records + repeat line"). */
    @Test
    fun aRepeatedRecordSaysHowOftenAndASingleOneDoesNot() = runComposeUiTest {
        val records = listOf(sampleRecord(count = REPEATS), olderSampleRecord())
        showOverlay(CrashBannerState(records = records, isRecordOpen = true))

        onNodeWithText(getPluralString(Res.plurals.crash_record_repeated, REPEATS, REPEATS)).assertExists()
        onAllNodes(hasText("Repeated", substring = true)).assertCountEquals(1)
    }

    private suspend fun ComposeUiTest.assertRecordShown() {
        onNodeWithText(getString(Res.string.crash_record_title)).assertIsDisplayed()
        onNodeWithText(NEWEST_TIME).assertIsDisplayed()
        onNodeWithText("IllegalStateException").assertIsDisplayed()
        onNodeWithText("sample failure").assertIsDisplayed()
        onNodeWithContentDescription(getString(Res.string.crash_record_trace)).assertExists()
        onNodeWithText(NEWEST_FRAME, substring = true).assertExists()
    }
}
