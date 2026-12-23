package com.raddware.flaremap.core.designsystem

import androidx.compose.material3.CalendarLocale
import androidx.compose.material3.DatePickerFormatter
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.TimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.intl.Locale

private const val MILLIS_PER_DAY = 86_400_000L

/**
 * Material's calendar state with the caller's [epochDay] as its chosen day: a day tapped goes to [onChoose] and shows
 * once the caller answers with it. The months are those of the years of [days] and of the chosen day; the state keeps
 * only the month shown, which moves to a day the caller sets. Its locale is [calendarLanguageTag]'s, so the weekday
 * letters are the app's; Material's own `rememberDatePickerState` always takes the device's.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun rememberCalendarState(epochDay: Long, days: LongRange, onChoose: (Long) -> Unit): DatePickerState {
    val day by rememberUpdatedState(epochDay)
    val choose by rememberUpdatedState(onChoose)
    val year = civilDate(epochDay).year
    val years = minOf(civilDate(days.first).year, year)..maxOf(civilDate(days.last).year, year)
    val languageTag = calendarLanguageTag(LocalAppLanguage.current, Locale.current)
    return key(years) {
        val shownMonth = rememberSaveable { mutableLongStateOf(epochDay * MILLIS_PER_DAY) }
        val calendar = remember(languageTag, days) {
            val month = DatePickerState(
                locale = calendarLocale(languageTag),
                initialSelectedDateMillis = epochDay * MILLIS_PER_DAY,
                initialDisplayedMonthMillis = shownMonth.longValue,
                yearRange = years,
                selectableDates = SelectableDays(days),
            )
            ChosenDay(month, shownMonth, { day }, { choose(it) })
        }
        var followed by rememberSaveable { mutableLongStateOf(epochDay) }
        SideEffect(epochDay) {
            // Not after a recreation, which restores the month the user had moved to.
            if (followed != epochDay) calendar.displayedMonthMillis = epochDay * MILLIS_PER_DAY
            followed = epochDay
        }
        calendar
    }
}

/**
 * Material's state for everything but the chosen day, which is the caller's. Each month shown is written to
 * [shownMonth], which outlives this state: a new language makes another, and a recreated screen restores it.
 */
@OptIn(ExperimentalMaterial3Api::class)
private class ChosenDay(
    private val month: DatePickerState,
    private val shownMonth: MutableLongState,
    private val day: () -> Long,
    private val onChoose: (Long) -> Unit,
) : DatePickerState by month {
    override var displayedMonthMillis: Long
        get() = month.displayedMonthMillis
        set(value) {
            month.displayedMonthMillis = value
            shownMonth.longValue = month.displayedMonthMillis
        }

    override var selectedDateMillis: Long?
        get() = day() * MILLIS_PER_DAY
        set(value) {
            if (value != null) onChoose(value.floorDiv(MILLIS_PER_DAY))
        }
}

@OptIn(ExperimentalMaterial3Api::class)
private class SelectableDays(private val days: LongRange) : SelectableDates {
    private val years = civilDate(days.first).year..civilDate(days.last).year

    override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis.floorDiv(MILLIS_PER_DAY) in days

    override fun isSelectableYear(year: Int): Boolean = year in years
}

/** The calendar's month label and spoken days in the app's language, with Western digits (UI-03, `SPEC.md` J4). */
@OptIn(ExperimentalMaterial3Api::class)
internal class AppDateFormatter(private val strings: DesignSystemStrings.DateTime) : DatePickerFormatter {
    override fun formatMonthYear(monthMillis: Long?, locale: CalendarLocale): String? =
        monthMillis?.toDate()?.let { strings.monthAndYear(it.month, it.year) }

    override fun formatDate(dateMillis: Long?, locale: CalendarLocale, forContentDescription: Boolean): String? =
        dateMillis?.toDate()?.let { strings.wholeDay(it.weekday, it.day, it.month, it.year) }

    private fun Long.toDate(): CivilDate = civilDate(floorDiv(MILLIS_PER_DAY))
}

/**
 * Material's clock state started from the caller's [minuteOfDay]. Each time the user makes goes to [onChoose] at once;
 * a time the caller answers with leaves the clock as it is, even a late one, and any other time it sets moves the
 * clock there. A minute outside one day is the time of day it falls on, as [timeOfDay] reads it; Material would throw.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun rememberClockState(minuteOfDay: Int, is24Hour: Boolean, onChoose: (Int) -> Unit): TimePickerState {
    val choose by rememberUpdatedState(onChoose)
    val clock = remember(is24Hour) { OwnClock(minuteOfDay.mod(MINUTES_PER_DAY), is24Hour) { choose(it) } }
    SideEffect(clock, minuteOfDay) { clock.callerSays(minuteOfDay.mod(MINUTES_PER_DAY)) }
    return clock.state
}

/** The clock's own time and the times it reported that the caller has not answered yet. */
@OptIn(ExperimentalMaterial3Api::class)
private class OwnClock(minuteOfDay: Int, private val is24Hour: Boolean, private val onChoose: (Int) -> Unit) {
    private val waiting = ArrayDeque<Int>()

    /** Replaced, not changed, when the caller sets a time: Material's hand can miss a change of its state. */
    var state: TimePickerState by mutableStateOf(clockAt(minuteOfDay))
        private set

    fun callerSays(minuteOfDay: Int) {
        val answered = waiting.indexOf(minuteOfDay)
        if (answered >= 0) {
            repeat(answered + 1) { waiting.removeFirst() }
        } else {
            waiting.clear()
            if (state.minuteOfDay != minuteOfDay) state = clockAt(minuteOfDay)
        }
    }

    private fun clockAt(minuteOfDay: Int): TimePickerState = ReportingClock(
        TimePickerState(minuteOfDay / MINUTES_PER_HOUR, minuteOfDay % MINUTES_PER_HOUR, is24Hour),
    ) {
        waiting.addLast(it)
        onChoose(it)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
private val TimePickerState.minuteOfDay: Int get() = hour * MINUTES_PER_HOUR + minute

/** [clock] with each change of its time reported in the event that makes it, and only a change. */
@OptIn(ExperimentalMaterial3Api::class)
private class ReportingClock(private val clock: TimePickerState, private val report: (Int) -> Unit) :
    TimePickerState by clock {
    override var hour: Int
        get() = clock.hour
        set(value) = change { clock.hour = value }

    override var minute: Int
        get() = clock.minute
        set(value) = change { clock.minute = value }

    // Material's dial writes these two, which would reach `clock` itself through the delegation.
    override var hourInput: Int
        get() = clock.hourInput
        set(value) = change { clock.hourInput = value }

    override var minuteInput: Int
        get() = clock.minuteInput
        set(value) = change { clock.minuteInput = value }

    private fun change(write: () -> Unit) {
        val before = clock.minuteOfDay
        write()
        if (clock.minuteOfDay != before) report(clock.minuteOfDay)
    }
}
