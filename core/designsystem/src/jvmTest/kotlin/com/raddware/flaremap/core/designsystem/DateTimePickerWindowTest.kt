package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.raddware.flaremap.core.localization.AppLanguage
import java.util.Locale
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val DAY = 18_594L
private val VALUE = AppDateTime(DAY, minuteOfDay = 20 * 60 + 5)
private val OPTIONS = AppDateTimePickerOptions("Entry time", selectableDays = DAY - 30..DAY, offersNow = true)

/** The date-and-time picker in windows of a phone's and a desktop's size, by keyboard, and on an Arabic device. */
@OptIn(ExperimentalTestApi::class)
class DateTimePickerWindowTest {
    private val events = mutableListOf<AppDateTimeEvent>()

    @Test
    fun onAPhoneAndADesktopWindowEverythingFitsWithoutScrolling() {
        for ((width, height) in listOf(412 to 915, 1280 to 800)) {
            runDesktopComposeUiTest(width, height) {
                setContent { Themed { AppDateTimePicker(VALUE, OPTIONS, events::add) } }
                for (tab in listOf("Date" to DATE_PICKER_TAG, "Time" to TIME_PICKER_TAG)) {
                    onNodeWithText(tab.first).performClick()
                    waitForIdle()
                    val picker = onNodeWithTag(tab.second).getBoundsInRoot()
                    val apply = onNodeWithText("Apply").getBoundsInRoot()
                    assertTrue(picker.bottom <= apply.top, "${tab.first} ends above the buttons at $width x $height")
                    assertTrue(apply.bottom <= height.dp, "The buttons are in the $width x $height window")
                    assertTrue(picker.left >= 0.dp && picker.right <= width.dp, "${tab.first} is within its sides")
                }
            }
        }
    }

    /** `DESIGN_SYSTEM.md`'s smallest desktop window, and a phone on its side: the buttons stay, the picker scrolls. */
    @Test
    fun inALowWindowTheButtonsStayAndTheClockScrolls() {
        for ((width, height) in listOf(400 to 600, 800 to 400)) {
            runDesktopComposeUiTest(width, height) {
                setContent { Themed { AppDateTimePicker(VALUE, OPTIONS, events::add) } }
                onNodeWithText("Time").performClick()
                waitForIdle()
                assertTrue(onNodeWithText("Apply").getBoundsInRoot().bottom <= height.dp, "Apply at $width x $height")
                onNodeWithText("AM").performScrollTo().performClick()
                waitForIdle()
                assertEquals(AppDateTimeEvent.TimeChosen(8 * 60 + 5), events.last())
            }
        }
    }

    /** S1231: seven 48dp targets do not fit, so each day keeps the 40dp of its circle and none is squeezed. */
    @Test
    fun inAWindowNarrowerThanTheDialogTheDaysKeepTheirCircle() = runDesktopComposeUiTest(320, 700) {
        setContent { Themed { AppDateTimePicker(VALUE, OPTIONS, events::add) } }

        // A Sunday to Saturday week in the test's locale: the first and the last column.
        for (name in listOf("Sunday, 22 November 2020", "Saturday, 28 November 2020")) {
            val bounds = onNodeWithText(name).getBoundsInRoot()
            assertEquals(40.dp, bounds.width, name)
            assertEquals(40.dp, bounds.height, name)
        }
    }

    @Test
    fun atTwiceTheFontSizeNothingOfTheAppsOwnIsCut() = runDesktopComposeUiTest(412, 915) {
        setContent { Themed(fontScale = 2f) { AppDateTimePicker(VALUE, OPTIONS, events::add) } }

        val dialog = onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle)).getBoundsInRoot()
        for (text in listOf("Entry time", "Date", "Time", "Now", "Cancel", "Apply", "November 2020")) {
            // A one-line text is laid out at its own width, so only its height tells whether it is cut.
            val layout = layoutOf(text)
            assertFalse(layout.didOverflowHeight, "\"$text\" is whole")
            assertEquals(1, layout.lineCount, "\"$text\" stays on one line")
            val bounds = onNodeWithText(text, useUnmergedTree = true).getBoundsInRoot()
            assertTrue(bounds.left >= dialog.left && bounds.right <= dialog.right, "\"$text\" is inside the dialog")
            assertTrue(bounds.bottom <= dialog.bottom, "\"$text\" is above the dialog's end")
        }
    }

    @Test
    fun theKeyboardMovesBetweenTheDaysAndChoosesOne() = runDesktopComposeUiTest(1280, 800) {
        setContent { Themed { AppDateTimePicker(VALUE, OPTIONS, events::add) } }

        onNodeWithText("Tuesday, 10 November 2020").requestFocus().performKeyInput { pressKey(Key.DirectionRight) }
        waitForIdle()
        onNodeWithText("Wednesday, 11 November 2020").assertIsFocused().performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        assertEquals(listOf<AppDateTimeEvent>(AppDateTimeEvent.DayChosen(DAY - 17)), events)

        onNodeWithText("Time").requestFocus().performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        onNodeWithTag(TIME_PICKER_TAG).assertExists()
        onNodeWithText("Apply").requestFocus().performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        assertEquals(AppDateTimeEvent.Applied, events.last())
    }

    /**
     * Enter on the hour moves the focus to the dial, the arrows move along it and Enter chooses. The minute's dial has
     * twelve places, so the keyboard sets a minute in steps of five only (S1236, open for the owner).
     */
    @Test
    fun theKeyboardSetsAnHourAndAMinuteInStepsOfFive() = runDesktopComposeUiTest(1280, 800) {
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
        onNodeWithText("Time").requestFocus().performKeyInput { pressKey(Key.Enter) }
        waitForIdle()

        moveOneOnTheDial("Select hour")
        assertEquals(AppDateTimeEvent.TimeChosen(21 * 60 + 5), events.last())
        moveOneOnTheDial("Select minutes")
        assertEquals(AppDateTimeEvent.TimeChosen(21 * 60 + 10), events.last())
    }

    private fun ComposeUiTest.moveOneOnTheDial(box: String) {
        onNode(hasContentDescription(box, substring = true) and hasClickAction())
            .requestFocus().performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        onNode(isFocused()).performKeyInput { pressKey(Key.DirectionRight) }
        waitForIdle()
        onNode(isFocused()).performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
    }

    /** S1231: Material's width leaves no margin on a window of 360dp, a common phone's. */
    @Test
    fun inAWindowOf360ItReachesBothSidesAndKeepsTheTargets() = runDesktopComposeUiTest(360, 800) {
        setContent { Themed { AppDateTimePicker(VALUE, OPTIONS, events::add) } }

        val dialog = onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle)).getBoundsInRoot()
        assertEquals(0.dp to 360.dp, dialog.left to dialog.right)
        assertEquals(48.dp, onNodeWithText("Saturday, 28 November 2020").getBoundsInRoot().width)
    }

    /** S1239: Material's boxes for the hour, the minute and the half of the day have a fixed size. */
    @Test
    fun atTwiceTheFontSizeTheClocksTimeIsNotCut() {
        for (language in AppLanguage.entries) {
            for (density in AppDensity.entries) assertClockTextIsWhole(language, density)
        }
    }

    private fun assertClockTextIsWhole(language: AppLanguage, density: AppDensity) = runDesktopComposeUiTest(412, 915) {
        setContent {
            Themed(fontScale = 2f, language, appDensity = density) { AppDateTimePicker(VALUE, OPTIONS, events::add) }
        }
        onNodeWithText(designSystemStrings(language).dateTime.timeTab).performClick()
        waitForIdle()
        for (text in listOf("08", "05", "AM", "PM")) {
            val layout = layoutOf(text)
            assertFalse(layout.didOverflowHeight, "\"$text\" is whole in $language at $density")
            assertEquals(1, layout.lineCount, "\"$text\" stays on one line in $language at $density")
        }
    }

    /**
     * A11Y-01, as S922's `TimeInputTest` measures it: Material draws AM and PM 52 x 38dp, one over the other, and
     * Compose widens each touch area to 48dp high, centred on it, so the two overlap.
     */
    @Test
    fun amAndPmAre38HighWithTouchAreas48High() = runDesktopComposeUiTest(1280, 800) {
        setContent { Themed { AppDateTimePicker(VALUE, OPTIONS, events::add) } }
        onNodeWithText("Time").performClick()
        waitForIdle()

        val touches = listOf("AM", "PM").map { label ->
            val node = onNodeWithText(label).fetchSemanticsNode()
            val drawn = with(density) { node.boundsInRoot.height.toDp() }
            assertTrue(abs((drawn - 38.dp).value) < 1f, "$label is drawn $drawn high")
            with(density) {
                val touch = node.touchBoundsInRoot
                assertTrue(touch.height.toDp() >= 48.dp, "$label is touched over ${touch.height.toDp()}")
                assertTrue(touch.width.toDp() >= 48.dp, "$label's touch width is ${touch.width.toDp()}")
                touch.top.toDp()..touch.bottom.toDp()
            }
        }
        val overlap = touches.first().endInclusive - touches.last().start
        assertTrue(abs((overlap - 6.dp).value) < 1f, "The two touch areas overlap by $overlap")
    }

    /** The last selectable day's Tab leaves the calendar for the buttons, so the keyboard is not caught in it. */
    @Test
    fun tabLeavesTheCalendarForTheButtons() = runDesktopComposeUiTest(1280, 800) {
        setContent { Themed { AppDateTimePicker(VALUE, OPTIONS.copy(offersNow = false), events::add) } }

        onNodeWithText("Saturday, 28 November 2020").requestFocus().performKeyInput { pressKey(Key.Tab) }
        waitForIdle()
        val button = listOf("Cancel", "Apply").filter { isFocused(it) }
        assertEquals(1, button.size, "One of the buttons has the focus")
    }

    /**
     * ADR 0012's gap on a device set to Arabic with the app in English: the month and the spoken days are the app's,
     * and Material's own words and digits the device's.
     */
    @Test
    fun onAnArabicDeviceTheMonthIsStillTheApps() {
        val before = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("ar-EG"))
            runDesktopComposeUiTest(1280, 800) {
                setContent { Themed { AppDateTimePicker(VALUE, OPTIONS, events::add) } }
                onNodeWithText("November 2020").assertExists()
                onNodeWithText("Saturday, 28 November 2020").assertExists()
                assertEquals(false, exists("Change to previous month"), "Material's own words follow the device")

                onNodeWithText("Time").performClick()
                waitForIdle()
                onNodeWithTag(DATE_TIME_VALUE_TAG).assertTextEquals("28 Nov, \u20688:05 PM\u2069")
                onNodeWithText("٠٨", useUnmergedTree = true).assertExists("Material's digits follow the device")
            }
        } finally {
            Locale.setDefault(before)
        }
    }

    private fun ComposeUiTest.exists(description: String): Boolean = onAllNodes(
        SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf(description)),
    ).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.isFocused(text: String): Boolean =
        onNodeWithText(text).fetchSemanticsNode().config[SemanticsProperties.Focused]

    private fun ComposeUiTest.layoutOf(text: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        return results.first()
    }
}
