package com.raddware.flaremap

import com.raddware.flaremap.core.logging.CrashReport
import com.raddware.flaremap.core.logging.ExceptionRecord
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** Every partial in each State the banner has (MVI-06; ADR 0010, decision 3; B2): what is shown, and what is open. */
class CrashBannerReducerTest {
    private val first = record("first")
    private val second = record("second")
    private val none = CrashBannerState()
    private val shown = CrashBannerState(records = listOf(first), isShown = true)
    private val hidden = shown.copy(isShown = false)
    private val openShown = shown.copy(isRecordOpen = true)
    private val openHidden = hidden.copy(isRecordOpen = true)
    private val withRecords = listOf(shown, hidden, openShown, openHidden)

    /** "A different crash shows the banner again" (ADR 0010), also while the record is open. */
    @Test
    fun aDifferentNewestCrashShowsTheBannerAndKeepsWhatIsOpen() {
        val records = listOf(second, first)
        for (state in withRecords + none) {
            assertEquals(
                state.copy(records = records, isShown = true),
                CrashBannerReducer.reduce(state, CrashBannerPartial.RecordsChanged(records)),
            )
        }
    }

    /** Owner, 2026-12-04: "A different crash only". A repeat raises the newest record's count and nothing more. */
    @Test
    fun aRepeatOfTheNewestCrashLeavesTheBannerAsItIs() {
        val repeat = listOf(first.copy(count = 2))
        for (state in withRecords) {
            assertEquals(
                state.copy(records = repeat),
                CrashBannerReducer.reduce(state, CrashBannerPartial.RecordsChanged(repeat)),
            )
        }
    }

    @Test
    fun aDismissedBannerStaysHiddenOnARepeatAndComesBackOnADifferentCrash() {
        val repeat = listOf(first.copy(count = 2))
        val different = listOf(second) + repeat

        val dismissed = CrashBannerReducer.reduce(shown, CrashBannerPartial.Dismissed)
        val repeated = CrashBannerReducer.reduce(dismissed, CrashBannerPartial.RecordsChanged(repeat))
        val later = CrashBannerReducer.reduce(repeated, CrashBannerPartial.RecordsChanged(different))

        assertEquals(CrashBannerState(records = repeat, isShown = false), repeated)
        assertEquals(CrashBannerState(records = different, isShown = true), later)
    }

    @Test
    fun noRecordsShowNothing() {
        assertEquals(none, CrashBannerReducer.reduce(none, CrashBannerPartial.RecordsChanged(emptyList())))
    }

    /** Dismissing only hides: an open record stays open, and a hidden banner stays as it is. */
    @Test
    fun dismissed() {
        for (state in withRecords + none) {
            assertEquals(state.copy(isShown = false), CrashBannerReducer.reduce(state, CrashBannerPartial.Dismissed))
        }
    }

    /** An open record stays open; there is no record to open without records. */
    @Test
    fun recordOpened() {
        for (state in withRecords) {
            assertEquals(
                state.copy(isRecordOpen = true),
                CrashBannerReducer.reduce(state, CrashBannerPartial.RecordOpened),
            )
        }
        assertEquals(none, CrashBannerReducer.reduce(none, CrashBannerPartial.RecordOpened))
    }

    @Test
    fun recordClosed() {
        for (state in withRecords + none) {
            assertEquals(
                state.copy(isRecordOpen = false),
                CrashBannerReducer.reduce(state, CrashBannerPartial.RecordClosed),
            )
        }
    }

    private fun record(message: String): CrashFeedRecord {
        val exceptions = listOf(ExceptionRecord("a.B", message, frames = emptyList()))
        return CrashFeedRecord(CrashReport(Instant.fromEpochMilliseconds(0), "1.0.0", "Test", exceptions))
    }
}
