package com.raddware.flaremap.core.designsystem

import androidx.compose.material3.CalendarLocale
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.Dp
import com.raddware.flaremap.core.localization.AppLanguage
import java.text.NumberFormat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import java.util.Locale as DeviceLocale

private const val DAY = 18_594L
private val VALUE = AppDateTime(DAY, minuteOfDay = 20 * 60 + 5)
private val OPTIONS = AppDateTimePickerOptions("Entry time", selectableDays = DAY - 30..DAY)

/** The calendar in the app's language with the device's first day of the week and Western digits (`SPEC.md` J4). */
@OptIn(ExperimentalTestApi::class)
class CalendarLocaleTest {
    @Test
    fun theTagIsTheAppsLanguageTheDevicesRegionAndFirstDayAndWesternDigits() {
        fun tag(language: AppLanguage, device: String) = calendarLanguageTag(language, Locale(device))

        assertEquals("ar-US-u-nu-latn", tag(AppLanguage.Arabic, "en-US"))
        assertEquals("en-EG-u-nu-latn", tag(AppLanguage.English, "ar-EG-u-nu-arab"))
        assertEquals("ar-GB-u-fw-sat-nu-latn", tag(AppLanguage.Arabic, "en-GB-u-ca-gregory-fw-sat"))
        assertEquals("en-u-nu-latn", tag(AppLanguage.English, "ar"))
    }

    @Test
    fun inArabicOnAnEnglishDeviceTheWeekdaysAreArabicFromTheDevicesFirstDay() = onDevice("en-US") {
        setContent { Themed(language = AppLanguage.Arabic) { AppDateTimePicker(VALUE, OPTIONS, onEvent = {}) } }

        // Right to left, so the week starts at the right.
        assertTrue(left("الأحد") > left("الاثنين"), "Sunday comes first in the United States")
        assertTrue(left("الأحد") > left("السبت"), "Saturday comes last")
    }

    @Test
    fun inEnglishOnAnArabicDeviceTheWeekdaysAreEnglishFromTheDevicesFirstDay() = onDevice("ar-EG") {
        setContent { Themed { AppDateTimePicker(VALUE, OPTIONS, onEvent = {}) } }

        assertTrue(left("Saturday") < left("Sunday"), "Saturday comes first in Egypt")
        assertTrue(left("Saturday") < left("Friday"), "Friday comes last")
    }

    /** Material hides the days' digits behind their spoken names, so they are read as Material writes them. */
    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun onAnArabicDeviceTheCalendarsDigitsAreWestern() {
        for (language in AppLanguage.entries) {
            onDevice("ar-EG") {
                lateinit var locale: CalendarLocale
                setContent {
                    Themed(language = language) {
                        locale = rememberCalendarState(DAY, OPTIONS.selectableDays, onChoose = {}).locale
                    }
                }
                waitForIdle()
                assertEquals("28", NumberFormat.getIntegerInstance(locale).format(28), "$language")
                assertEquals("٢٨", NumberFormat.getIntegerInstance().format(28), "The device's own digits")
            }
        }
    }

    @Test
    fun theMonthShownSurvivesARestoreAndAChangeOfLanguage() {
        val registry = SaveableStateRegistry(restoredValues = null) { true }
        var saved = emptyMap<String, List<Any?>>()
        onDevice("en-US") {
            show(registry) { AppLanguage.English }
            onNodeWithContentDescription("Change to previous month").performClick()
            waitForIdle()
            onNodeWithText("October 2020").assertExists()
            saved = registry.performSave()
        }
        val restored = SaveableStateRegistry(saved) { true }
        onDevice("en-US") {
            var language by mutableStateOf(AppLanguage.English)
            show(restored) { language }
            onNodeWithText("October 2020").assertExists()

            language = AppLanguage.Arabic
            waitForIdle()
            onNodeWithText("أكتوبر 2020").assertExists()
            onNodeWithContentDescription("الأحد").assertExists("The weekdays follow the language at once")
        }
    }

    /** One place for both, because saved state is found again by its place in the composition. */
    private fun ComposeUiTest.show(registry: SaveableStateRegistry, language: () -> AppLanguage) = setContent {
        CompositionLocalProvider(LocalSaveableStateRegistry provides registry) {
            Themed(language = language()) { AppDateTimePicker(VALUE, OPTIONS, onEvent = {}) }
        }
    }

    private fun ComposeUiTest.left(weekday: String): Dp = onNodeWithContentDescription(weekday).getBoundsInRoot().left

    private fun onDevice(languageTag: String, test: suspend ComposeUiTest.() -> Unit) {
        val before = DeviceLocale.getDefault()
        try {
            DeviceLocale.setDefault(DeviceLocale.forLanguageTag(languageTag))
            runDesktopComposeUiTest(1280, 800) { test() }
        } finally {
            DeviceLocale.setDefault(before)
        }
    }
}
