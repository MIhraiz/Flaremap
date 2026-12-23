package com.raddware.flaremap.feature.checkin.impl.form

import com.raddware.flaremap.core.data.checkin.EntryDetails
import com.raddware.flaremap.core.data.checkin.EntrySource
import com.raddware.flaremap.core.data.checkin.MetricReading
import com.raddware.flaremap.core.data.checkin.ReadingValue
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.mvi.ScreenPhase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What the check-in works out from its State (MVI-01). */
class CheckInStateTest {
    private val shown = CheckInState(
        phase = ScreenPhase.Content(),
        person = SAM,
        illnesses = listOf(ECZEMA, IBS),
        form = OPENED,
        loaded = OPENED,
    )

    private fun shown(vararg values: Pair<String, ReadingValue>, illnessIds: Set<String> = setOf("eczema")) =
        shown.copy(form = CheckInForm(illnessIds, mapOf(*values)))

    // Values: nothing is never 0 or "No" (S49).

    @Test
    fun noValueIsNeitherZeroNorNo() {
        assertNull((null as ReadingValue?).asNumber)
        assertNull((null as ReadingValue?).asAnswer)
        assertEquals("", (null as ReadingValue?).asText)
        assertEquals(0, numberValue(0).asNumber)
        assertEquals(false, answerValue(false).asAnswer)
        assertEquals(true, answerValue(true).asAnswer)
        assertEquals("itchy ", ReadingValue.Text("itchy ").asText)
    }

    /** What an input gives is what the data layer takes: 1 for yes, 0 for no, and whole numbers. */
    @Test
    fun anInputsValueIsTheDataLayers() {
        assertEquals(ReadingValue.Number(1.0), answerValue(true))
        assertEquals(ReadingValue.Number(0.0), answerValue(false))
        assertEquals(ReadingValue.Number(7.0), numberValue(7))
    }

    @Test
    fun onlyBodyAreasAndPhotosHaveNoInputYet() {
        assertEquals(listOf(MetricType.BodyArea, MetricType.Photo), MetricType.entries.filterNot { it.hasInput })
    }

    // Save (owner, 2026-11-30, 06-b8)

    @Test
    fun saveNeedsAnIllnessAndNoValue() {
        assertTrue(shown().canSave)
        assertFalse(shown("itch" to numberValue(6), illnessIds = emptySet()).canSave)
        assertFalse(shown(illnessIds = setOf("archived meanwhile")).canSave)
    }

    @Test
    fun saveWaitsForAShownFieldsTypingOnly() {
        assertFalse(shown().copy(pendingMetrics = setOf("notes")).canSave)
        assertTrue(shown(illnessIds = setOf("ibs")).copy(pendingMetrics = setOf("notes")).canSave)
    }

    @Test
    fun saveIsOffUnlessTheFormIsShownAndBeingFilledIn() {
        for (phase in listOf(ScreenPhase.Loading, ScreenPhase.Empty, ScreenPhase.Error(CheckInFailure.DidNotLoad))) {
            assertFalse(shown.copy(phase = phase).canSave, "$phase")
        }
        assertFalse(shown.copy(step = CheckInStep.Saving).canSave)
        assertFalse(shown.copy(step = CheckInStep.Left).canSave)
    }

    @Test
    fun whatIsSavedIsEachSelectedIllnessWithItsValuesOnly() {
        val state = shown(
            "itch" to numberValue(0),
            "notes" to ReadingValue.Text("  "),
            "stool" to numberValue(4),
            "no longer asked for" to numberValue(3),
        )

        val eczema = EntryDetails("eczema", EntrySource.Sheet, listOf(MetricReading("itch", numberValue(0))))
        assertEquals(listOf(eczema), state.entries)
        val ibs = EntryDetails("ibs", EntrySource.Sheet, listOf(MetricReading("stool", numberValue(4))))
        val both = state.form.copy(illnessIds = setOf("ibs", "eczema"))
        assertEquals(listOf(eczema, ibs), state.copy(form = both).entries)
    }

    // The last entry (owner, 2026-11-30, 06-b1)

    @Test
    fun aFilledValueIsFromTheLastEntryUntilItChanges() {
        assertTrue(shown.isFromLastEntry(ECZEMA, "itch"))
        assertFalse(shown("itch" to numberValue(7)).isFromLastEntry(ECZEMA, "itch"))
        assertFalse(shown.isFromLastEntry(ECZEMA, "sleep"), "No value in either")
    }

    @Test
    fun sameAsLastTimeShowsOnlyOnceAValueDiffers() {
        assertFalse(shown.canRepeatLast(ECZEMA))
        assertTrue(shown("itch" to numberValue(7)).canRepeatLast(ECZEMA))
        assertTrue(shown().canRepeatLast(ECZEMA), "Cleared")
        assertTrue(
            shown("itch" to numberValue(6), "sleep" to answerValue(false)).canRepeatLast(ECZEMA),
            "The last entry had no answer",
        )
        assertFalse(shown("itch" to numberValue(6), "stool" to numberValue(4)).canRepeatLast(ECZEMA), "IBS's value")
    }

    @Test
    fun sameAsLastTimeNeverShowsWithNothingToGiveBack() {
        assertFalse(shown("stool" to numberValue(4)).canRepeatLast(IBS))
        val other = IBS.copy(last = mapOf("no longer asked for" to numberValue(3)))
        assertFalse(shown("stool" to numberValue(4)).canRepeatLast(other))
    }

    // Leaving

    @Test
    fun aBackAsksOnlyWhenSomethingWouldBeLostAndWaitsForASave() {
        val changed = shown("itch" to numberValue(7))

        assertEquals(CheckInBack.Leave, shown.backAction(pendingInput = false))
        assertEquals(CheckInBack.Ask, shown.backAction(pendingInput = true))
        assertEquals(CheckInBack.Ask, changed.backAction(pendingInput = false))
        assertEquals(CheckInBack.Leave, changed.copy(phase = ScreenPhase.Empty).backAction(pendingInput = false))
        assertEquals(CheckInBack.Wait, changed.copy(step = CheckInStep.Saving).backAction(pendingInput = false))
        assertEquals(CheckInBack.Leave, changed.copy(step = CheckInStep.Left).backAction(pendingInput = true))
    }
}
