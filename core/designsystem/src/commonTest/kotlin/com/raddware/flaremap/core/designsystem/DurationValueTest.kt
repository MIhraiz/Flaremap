package com.raddware.flaremap.core.designsystem

import com.raddware.flaremap.core.designsystem.AppDurationError.HoursOutOfRange
import com.raddware.flaremap.core.designsystem.AppDurationError.MinutesOutOfRange
import com.raddware.flaremap.core.designsystem.AppDurationError.TooShort
import com.raddware.flaremap.core.designsystem.AppDurationValue.Chosen
import com.raddware.flaremap.core.designsystem.AppDurationValue.Entering
import com.raddware.flaremap.core.designsystem.AppDurationValue.None
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val Open = AppDurationEvent.OtherChosen
private val Leave = AppDurationEvent.FieldsLeft

private fun hours(text: String) = AppDurationEvent.HoursTyped(text)

private fun minutes(text: String) = AppDurationEvent.MinutesTyped(text)

private fun AppDurationValue.then(vararg events: AppDurationEvent) =
    events.fold(this) { value, event -> value.after(event) }

/** Save waits, nothing is stored, the error is [error], and "Clear" shows. */
private fun assertWrong(value: AppDurationValue, error: AppDurationError) {
    assertEquals(error, value.error, "$value")
    assertFalse(value.canSave, "Save waits: $value")
    assertNull(value.savedMinutes, "$value")
    assertTrue(value.canClear, "Clear is the way out: $value")
}

/** The duration input's one value and what the form reads from it (S532, S1037, S1047; MVI-01). */
class DurationValueTest {
    @Test
    fun twoTextsAreReadAsMinutesOrAsWhatIsWrong() {
        assertEquals(AppDurationParse.Valid(80), parseDuration("1", "20"))
        assertEquals(AppDurationParse.Valid(23 * 60 + 59), parseDuration("23", "59"))
        assertEquals(AppDurationParse.Valid(1), parseDuration("", "1"))
        assertEquals(AppDurationParse.Valid(60), parseDuration("1", ""))
        assertEquals(AppDurationParse.Invalid(HoursOutOfRange), parseDuration("24", "0"))
        assertEquals(AppDurationParse.Invalid(HoursOutOfRange), parseDuration("24", "75"), "Hours are named first")
        assertEquals(AppDurationParse.Invalid(MinutesOutOfRange), parseDuration("0", "60"))
        assertEquals(AppDurationParse.Invalid(TooShort), parseDuration("", ""))
        assertEquals(AppDurationParse.Invalid(TooShort), parseDuration("0", "0"))
        assertEquals(AppDurationParse.Valid(80), parseDuration("\u0661", "\u0662\u0660"), "Arabic-Indic digits")
        assertEquals(AppDurationParse.Invalid(HoursOutOfRange), parseDuration("99999999999", ""))
    }

    @Test
    fun aStoredDurationIsChosenOrNone() {
        assertEquals(None, AppDurationValue.of(null))
        assertEquals(Chosen(0), AppDurationValue.of(0))
        assertEquals(Chosen(45), AppDurationValue.of(45))
    }

    @Test
    fun otherOpensTheFieldsWithAValueOfTheirOwnAndEmptyOverAPresetOrNone() {
        assertEquals(Entering("1", "20", openedOver = 80, checked = false), Chosen(80).after(Open))
        assertEquals(Entering("", "", openedOver = 30, checked = false), Chosen(30).after(Open))
        assertEquals(Entering("", "", openedOver = null, checked = false), None.after(Open))
    }

    @Test
    fun otherOnOpenFieldsChangesNothing() {
        val untouched = Chosen(80).after(Open)
        val valid = None.then(Open, hours("1"))
        val wrong = None.then(Open, minutes("75"))

        assertEquals(untouched, untouched.after(Open))
        assertEquals(valid, valid.after(Open))
        assertEquals(wrong, wrong.after(Open))
    }

    @Test
    fun aPresetIsChosenFromNoneFromAValueAndFromUntouchedFields() {
        val preset = AppDurationEvent.PresetChosen(30)

        assertEquals(Chosen(30), None.after(preset))
        assertEquals(Chosen(30), Chosen(80).after(preset))
        assertEquals(Chosen(30), Chosen(80).then(Open, preset))
        assertEquals(Chosen(30), None.then(Open, preset))
    }

    /**
     * The data can hold 24 hours or more, which the fields do not accept: they open showing it as it is, with the hours
     * error, and stay so until it is changed (S1037).
     */
    @Test
    fun aStoredValueOverTheLimitOpensAsItIsWithItsError() {
        val day = Chosen(24 * 60 + 5).after(Open)
        val long = Chosen(100 * 60).after(Open)

        assertEquals(Entering("24", "5", openedOver = 24 * 60 + 5, checked = true), day)
        assertEquals(Entering("100", "0", openedOver = 100 * 60, checked = true), long)
        assertWrong(day, HoursOutOfRange)
        assertEquals(day, day.after(Leave), "It stays open")
        assertEquals(Chosen(5), day.after(hours("")).after(Leave), "Changed, it closes")
        val edge = Chosen(23 * 60 + 59).after(Open)
        assertEquals(Entering("23", "59", openedOver = 23 * 60 + 59, checked = false), edge)
    }

    @Test
    fun otherShowsAValueThatIsNoPresetAndKeepsItWhileTheFieldsAreOpen() {
        assertNull(None.otherMinutes)
        assertNull(Chosen(30).otherMinutes)
        assertEquals(80, Chosen(80).otherMinutes)
        assertNull(None.after(Open).otherMinutes)
        assertNull(Chosen(30).after(Open).otherMinutes)
        assertEquals(80, Chosen(80).then(Open, minutes("2")).otherMinutes, "Not what is typed")
        assertEquals(80, Chosen(80).then(Open, minutes("75")).otherMinutes)
        assertNull(None.then(Open, hours("1"), minutes("2")).otherMinutes)
        assertEquals(62, None.then(Open, hours("1"), minutes("2"), Leave).otherMinutes, "Closed, it shows the value")
    }

    @Test
    fun fieldsOpenedAndLeftCloseBackToWhatTheyWereOpenedOver() {
        for (start in listOf(None, Chosen(0), Chosen(30), Chosen(80))) {
            val opened = start.after(Open)

            assertNull(opened.error, "$start")
            assertTrue(opened.canSave, "$start")
            assertEquals(start.savedMinutes, opened.savedMinutes, "Save takes what they were opened over: $start")
            assertTrue(opened.canClear, "Clear shows with the fields open: $start")
            assertEquals(start, opened.after(Leave), "$start")
        }
    }

    @Test
    fun typingThenEmptyingWithNoValueIsTooShortUntilClearOrAPreset() {
        val emptied = None.then(Open, hours("5"), hours(""))

        assertWrong(emptied, TooShort)
        assertEquals(emptied, emptied.after(Leave), "Leaving keeps the fields open")
        assertEquals(Chosen(30), emptied.after(AppDurationEvent.PresetChosen(30)))
    }

    @Test
    fun typingThenEmptyingOverAValueIsTooShortAndStoresNothing() {
        val emptied = Chosen(80).then(Open, hours(""), minutes(""))

        assertEquals(Entering("", "", openedOver = 80, checked = true), emptied)
        assertWrong(emptied, TooShort)
        assertEquals(emptied, emptied.after(Leave))
    }

    @Test
    fun aWrongEntryEmptiedIsStillWrong() {
        val wrong = None.then(Open, minutes("75"))
        assertWrong(wrong, MinutesOutOfRange)

        assertWrong(wrong.after(minutes("")), TooShort)
    }

    @Test
    fun aPresetEndsAWrongEntry() {
        val chosen = None.then(Open, minutes("75"), AppDurationEvent.PresetChosen(30))

        assertEquals(Chosen(30), chosen)
        assertNull(chosen.error)
        assertTrue(chosen.canSave)
        assertEquals(30, chosen.savedMinutes)
    }

    @Test
    fun clearIsNoneWhereNothingIsWrongAndEventsForClosedFieldsChangeNothing() {
        assertNull(None.error)
        assertTrue(None.canSave)
        assertNull(None.savedMinutes)
        assertFalse(None.canClear)
        assertEquals(None, None.then(hours("1"), minutes("2"), Leave))
        assertEquals(Chosen(45), Chosen(45).then(hours("1"), minutes("2"), Leave))
    }

    @Test
    fun aValidEntryIsWhatSaveStoresAndClosesOnLeave() {
        val entry = None.then(Open, hours("1"), minutes("20"))

        assertNull(entry.error)
        assertTrue(entry.canSave)
        assertEquals(80, entry.savedMinutes)
        assertEquals(Chosen(80), entry.after(Leave))
    }

    @Test
    fun aWrongEntryStaysOpenOnLeave() {
        val wrong = None.then(Open, hours("24"))

        assertWrong(wrong, HoursOutOfRange)
        assertEquals(wrong, wrong.after(Leave))
    }

    @Test
    fun aKeyThatIsFilteredOutIsNoTyping() {
        val opened = None.after(Open)

        assertEquals(opened, opened.after(hours("a")))
        assertEquals(None, opened.then(hours("a"), minutes("-"), Leave), "Closes quietly")
        val one = opened.after(hours("1"))
        assertEquals(one, one.after(hours("1a")))
    }

    @Test
    fun onlyDigitsAreKeptAsWesternOnesAtMostTwo() {
        assertEquals(Entering("12", "", openedOver = null, checked = true), None.then(Open, hours("1\u0662")))
        assertEquals("12", (None.then(Open, hours("123")) as Entering).hours)
        assertEquals("5", (None.then(Open, minutes("a5b")) as Entering).minutes)
    }

    @Test
    fun onlyTheWrongFieldIsMarkedAndBothWhenTheWholeIsTooShort() {
        val opened = None.after(Open) as Entering
        val minutesWrong = opened.after(minutes("75")) as Entering
        val hoursWrong = opened.after(hours("24")) as Entering
        val bothOut = opened.then(hours("24"), minutes("75")) as Entering
        val tooShort = opened.after(hours("0")) as Entering

        assertEquals(false to true, minutesWrong.hoursWrong to minutesWrong.minutesWrong)
        assertEquals(true to false, hoursWrong.hoursWrong to hoursWrong.minutesWrong)
        assertEquals(true to true, bothOut.hoursWrong to bothOut.minutesWrong)
        assertEquals(true to true, tooShort.hoursWrong to tooShort.minutesWrong)
        assertEquals(false to false, opened.hoursWrong to opened.minutesWrong)
    }
}
