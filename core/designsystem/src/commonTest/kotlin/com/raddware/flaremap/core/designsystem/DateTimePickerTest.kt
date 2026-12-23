package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.test.Test
import kotlin.test.assertEquals

/** Saturday 28 November 2020, 8:05 PM, in a year that is not the present one, whose day Material marks. */
private const val DAY = 18_594L
private const val EVENING = 20 * 60 + 5
private const val EVENING_TEXT = "28 Nov, \u20688:05 PM\u2069"

private val VALUE = AppDateTime(DAY, EVENING)
private val OPTIONS = AppDateTimePickerOptions("Entry time", selectableDays = DAY - 30..DAY, offersNow = true)

private const val PREVIOUS = "Change to previous month"
private const val NEXT = "Change to next month"

/**
 * The date-and-time picker (DS7; `DESIGN_SYSTEM.md` section 11; check-in `HANDOFF.md`, "Backfill picker"), in English
 * at the 12 hour clock, which the desktop test locale uses.
 */
class DateTimePickerTest {
    private val events = mutableListOf<AppDateTimeEvent>()

    @Test
    fun theTitleIsAHeadingOverTheChosenDayAndTimeReadAsItChanges() = runComposeUiTest {
        var value by mutableStateOf(VALUE)
        setContent { Themed { AppDateTimePicker(value, OPTIONS, events::add) } }

        onNodeWithText("Entry time").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        shown().assertTextEquals(EVENING_TEXT)
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))

        value = AppDateTime(DAY - 30, 5)
        waitForIdle()
        shown().assertTextEquals("29 Oct, \u206812:05 AM\u2069")
    }

    @Test
    fun theYearShowsOnlyWhenTheDaysToChooseFromCrossOne() = runComposeUiTest {
        // 14 January 2021, back to 15 December 2020.
        val days = DAY + 17..DAY + 47
        setContent { Themed { AppDateTimePicker(VALUE.copy(epochDay = DAY + 47), daysOf(days), events::add) } }

        shown().assertTextEquals("14 Jan 2021, \u20688:05 PM\u2069")
    }

    @Test
    fun aDayTappedIsReportedAndShowsOnceTheCallerAnswers() = runComposeUiTest {
        var value by mutableStateOf(VALUE)
        setContent { Themed { AppDateTimePicker(value, OPTIONS, events::add) } }
        day("Saturday, 28 November 2020").assertIsSelected()

        day("Tuesday, 10 November 2020").performClick()
        waitForIdle()
        assertEquals(listOf<AppDateTimeEvent>(AppDateTimeEvent.DayChosen(DAY - 18)), events)
        day("Saturday, 28 November 2020").assertIsSelected()

        value = value.copy(epochDay = DAY - 18)
        waitForIdle()
        day("Tuesday, 10 November 2020").assertIsSelected()
        day("Saturday, 28 November 2020").assertIsNotSelected()
        shown().assertTextEquals("10 Nov, \u20688:05 PM\u2069")
    }

    @Test
    fun theDaysOutsideTheRangeAreDisabled() = runComposeUiTest {
        setContent { Themed { AppDateTimePicker(VALUE, OPTIONS, events::add) } }

        day("Saturday, 28 November 2020").assertIsEnabled()
        day("Sunday, 29 November 2020").assertIsNotEnabled()

        onNodeWithContentDescription(PREVIOUS).performClick()
        waitForIdle()
        onNodeWithText("October 2020").assertExists()
        day("Thursday, 29 October 2020").assertIsEnabled()
        day("Wednesday, 28 October 2020").assertIsNotEnabled()
        assertEquals(emptyList(), events, "Moving between months chooses nothing")
    }

    @Test
    fun theMonthButtonsAreDisabledAtTheRangesFirstJanuaryAndLastDecember() = runComposeUiTest {
        // 1 January to 31 December 2020.
        var value by mutableStateOf(VALUE.copy(epochDay = 18_262))
        setContent { Themed { AppDateTimePicker(value, daysOf(18_262L..18_627L), events::add) } }
        onNodeWithContentDescription(PREVIOUS).assertIsNotEnabled()
        onNodeWithContentDescription(NEXT).assertIsEnabled()

        value = value.copy(epochDay = 18_627)
        waitForIdle()
        onNodeWithText("December 2020").assertExists("The calendar follows a day the caller sets")
        onNodeWithContentDescription(PREVIOUS).assertIsEnabled()
        onNodeWithContentDescription(NEXT).assertIsNotEnabled()
    }

    /**
     * The gap of UI-17 (`UNVERIFIED.md`): the check-in design disables the previous month at the 30 day limit, and
     * Material limits its months by whole years only. This fails once Material can do it.
     */
    @Test
    fun atALimitInsideAYearMaterialKeepsTheMonthButtonsEnabled() = runComposeUiTest {
        setContent { Themed { AppDateTimePicker(VALUE.copy(epochDay = DAY - 30), OPTIONS, events::add) } }

        onNodeWithText("October 2020").assertExists()
        onNodeWithContentDescription(PREVIOUS).assertIsEnabled().performClick()
        waitForIdle()
        onNodeWithText("September 2020").assertExists()
        day("Wednesday, 30 September 2020").assertIsNotEnabled()
    }

    @Test
    fun theTabsSwitchBetweenTheCalendarAndTheClock() = runComposeUiTest {
        setContent { Themed { AppDateTimePicker(VALUE, OPTIONS, events::add) } }
        onNodeWithText("Date").assertIsSelected()
        onNodeWithTag(DATE_PICKER_TAG).assertExists()
        onNodeWithTag(TIME_PICKER_TAG).assertDoesNotExist()

        onNodeWithText("Time").performClick()
        waitForIdle()
        onNodeWithText("Time").assertIsSelected()
        onNodeWithTag(DATE_PICKER_TAG).assertDoesNotExist()
        onNodeWithTag(TIME_PICKER_TAG).assertExists()
        assertEquals(emptyList(), events, "The tab is the picker's own")

        onNodeWithText("Date").performClick()
        waitForIdle()
        onNodeWithTag(DATE_PICKER_TAG).assertExists()
    }

    @Test
    fun theClockReportsAnHourAndTheHalfOfTheDay() = runComposeUiTest {
        var value by mutableStateOf(VALUE)
        setContent {
            Themed {
                AppDateTimePicker(
                    value = value,
                    options = OPTIONS,
                    onEvent = {
                        events += it
                        if (it is AppDateTimeEvent.TimeChosen) value = value.copy(minuteOfDay = it.minuteOfDay)
                    },
                )
            }
        }
        onNodeWithText("Time").performClick()
        waitForIdle()

        // Three o'clock is at the dial's right edge.
        tapDial(x = 0.89f, y = 0.5f)
        waitForIdle()
        onNodeWithText("AM").performClick()
        waitForIdle()

        assertEquals(listOf(15 * 60 + 5, 3 * 60 + 5), times())
        shown().assertTextEquals("28 Nov, \u20683:05 AM\u2069")
    }

    @Test
    fun aTimeTheCallerSetsMovesTheClockAndIsNotReported() = runComposeUiTest {
        var value by mutableStateOf(VALUE)
        setContent { Themed { AppDateTimePicker(value, OPTIONS, events::add) } }
        onNodeWithText("Time").performClick()
        waitForIdle()
        dialHour("8 o'clock").assertExists()

        // A tap on the hour that is set already changes nothing, and Material would then miss the next change.
        tapDial(x = 0.16f, y = 0.695f)
        waitForIdle()
        value = value.copy(minuteOfDay = 9 * 60 + 41)
        waitForIdle()

        dialHour("9 o'clock").assertExists()
        shown().assertTextEquals("28 Nov, \u20689:41 AM\u2069")
        assertEquals(emptyList(), times())
    }

    /** Material's state throws for an hour outside 0 to 23; the header and the clock read such a time alike. */
    @Test
    fun aMinuteOutsideOneDayIsTheTimeItFallsOn() = runComposeUiTest {
        var value by mutableStateOf(VALUE.copy(minuteOfDay = 24 * 60 + EVENING))
        setContent { Themed { AppDateTimePicker(value, OPTIONS, events::add) } }
        onNodeWithText("Time").performClick()
        waitForIdle()
        dialHour("8 o'clock").assertExists()
        shown().assertTextEquals(EVENING_TEXT)

        value = value.copy(minuteOfDay = -60)
        waitForIdle()
        dialHour("11 o'clock").assertExists()
        shown().assertTextEquals("28 Nov, \u206811:00 PM\u2069")
    }

    @Test
    fun aLateAnswerLeavesTheClockWhereTheUserPutIt() = runComposeUiTest {
        var value by mutableStateOf(VALUE)
        setContent { Themed { AppDateTimePicker(value, OPTIONS, events::add) } }
        onNodeWithText("Time").performClick()
        waitForIdle()
        onNodeWithText("AM").performClick()
        waitForIdle()
        onNodeWithText("PM").performClick()
        waitForIdle()
        onNodeWithText("AM").performClick()
        waitForIdle()
        assertEquals(listOf(8 * 60 + 5, EVENING, 8 * 60 + 5), times())

        value = value.copy(minuteOfDay = 8 * 60 + 5)
        waitForIdle()
        value = value.copy(minuteOfDay = EVENING)
        waitForIdle()
        onNodeWithText("AM").assertIsSelected()
    }

    @Test
    fun theButtonsReportNowCancelAndApply() = runComposeUiTest {
        setContent { Themed { AppDateTimePicker(VALUE, OPTIONS, events::add) } }

        for (label in listOf("Now", "Cancel", "Apply")) onNodeWithText(label).performClick()

        val expected = listOf(AppDateTimeEvent.NowChosen, AppDateTimeEvent.Dismissed, AppDateTimeEvent.Applied)
        assertEquals(expected, events)
    }

    @Test
    fun nowIsThereOnlyWhenOfferedAndApplyOnlyWhenTheCallerAllowsIt() = runComposeUiTest {
        val options = OPTIONS.copy(offersNow = false, canApply = false)
        setContent { Themed { AppDateTimePicker(VALUE, options, events::add) } }

        onNodeWithText("Now").assertDoesNotExist()
        onNodeWithText("Apply").assertIsNotEnabled()
        onNodeWithText("Cancel").assertIsEnabled()
    }

    @Test
    fun backDismissesIt() = runComposeUiTest {
        val back = DirectNavigationEventInput()
        setContent {
            val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
            DisposableEffect(dispatcher) {
                dispatcher?.addInput(back)
                onDispose { dispatcher?.removeInput(back) }
            }
            Themed { AppDateTimePicker(VALUE, OPTIONS, events::add) }
        }

        runOnIdle { back.backCompleted() }
        assertEquals(listOf<AppDateTimeEvent>(AppDateTimeEvent.Dismissed), events)
    }

    /** S1231: 360dp holds seven 48dp targets at Default; Compact's 40dp targets fit the drawn 328dp. */
    @Test
    fun theDialogAndTheDaysHaveTheirSizesAtEachDensity() = runComposeUiTest {
        var density by mutableStateOf(AppDensity.Default)
        setContent { Themed(appDensity = density) { AppDateTimePicker(VALUE, OPTIONS, events::add) } }

        for ((width, target) in listOf(360.dp to 48.dp, 328.dp to 40.dp)) {
            waitForIdle()
            assertEquals(width, onNode(IsDialogSurface).getBoundsInRoot().width, "The dialog at $density")
            assertEquals(width, onNodeWithTag(DATE_PICKER_TAG).getBoundsInRoot().width, "The calendar at $density")
            // The next day starts one target and one gap on; the gap is what seven targets leave of the width.
            val step = day("Friday, 27 November 2020").getBoundsInRoot().left -
                day("Thursday, 26 November 2020").getBoundsInRoot().left
            assertEquals(
                target.value + (width.value - 24 - 7 * target.value) / 8,
                step.value,
                1f,
                "The step at $density",
            )
            density = AppDensity.Compact
        }
    }

    @Test
    fun theDialIs256AndTheClockFitsTheDialog() = runComposeUiTest {
        setContent { Themed(appDensity = AppDensity.Compact) { AppDateTimePicker(VALUE, OPTIONS, events::add) } }
        onNodeWithText("Time").performClick()
        waitForIdle()

        val clock = onNodeWithTag(TIME_PICKER_TAG).getBoundsInRoot()
        // Material's upright layout: the 80dp time, 36dp, the dial, 24dp.
        assertEquals(80.dp + 36.dp + 256.dp + 24.dp, clock.height, "The clock's height")
        val dialog = onNode(IsDialogSurface).getBoundsInRoot()
        assertEquals((dialog.left + dialog.right) / 2, (clock.left + clock.right) / 2, "Centred")
    }

    @Test
    fun inArabicTheCalendarRunsFromTheRightWithTheAppsWords() = runComposeUiTest {
        setContent {
            Themed(language = AppLanguage.Arabic) { AppDateTimePicker(VALUE, OPTIONS, events::add) }
        }

        shown().assertTextEquals("28 نوفمبر، \u20688:05 م\u2069")
        onNodeWithText("نوفمبر 2020").assertExists()
        for (label in listOf("التاريخ", "الوقت", "الآن", "إلغاء", "تطبيق")) onNodeWithText(label).assertExists()
        val earlier = day("الخميس، 26 نوفمبر 2020").getBoundsInRoot()
        val later = day("الجمعة، 27 نوفمبر 2020").getBoundsInRoot()
        assertEquals(true, later.right <= earlier.left, "The days run to the left")
        val previous = onNodeWithContentDescription(PREVIOUS).getBoundsInRoot()
        val next = onNodeWithContentDescription(NEXT).getBoundsInRoot()
        assertEquals(true, next.right <= previous.left, "The next month is at the left")
        onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)).assertCountEquals(2)
    }

    private fun daysOf(days: LongRange) = OPTIONS.copy(selectableDays = days)

    private fun times(): List<Int> = events.filterIsInstance<AppDateTimeEvent.TimeChosen>().map { it.minuteOfDay }

    private fun ComposeUiTest.shown(): SemanticsNodeInteraction = onNodeWithTag(DATE_TIME_VALUE_TAG)

    /** A day of the calendar, by what a screen reader reads for it. */
    private fun ComposeUiTest.day(name: String): SemanticsNodeInteraction = onNodeWithText(name)

    /** The hour the dial's hand is on; the hour above the dial is a radio button. */
    private fun ComposeUiTest.dialHour(name: String): SemanticsNodeInteraction = onNode(
        isSelected() and hasContentDescription(name) and SemanticsMatcher.keyNotDefined(SemanticsProperties.Role),
    )

    /** A tap at [x] and [y], as shares of the dial's width from its left and top. */
    private fun ComposeUiTest.tapDial(x: Float, y: Float) {
        onNodeWithTag(TIME_PICKER_TAG).performTouchInput {
            val dial = 256.dp.toPx()
            val left = (width - dial) / 2
            val top = height - 24.dp.toPx() - dial
            click(Offset(left + dial * x, top + dial * y))
        }
    }
}

/** Material's dialog box, which carries the pane title. */
private val IsDialogSurface = SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle)
