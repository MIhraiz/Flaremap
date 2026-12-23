package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.Immutable

/**
 * A local day and time of day, as the records store them: [epochDay], days since 1970-01-01, and [minuteOfDay],
 * minutes after local midnight, 0 to 1439. The caller works both out from an instant in its own time zone (KT-07).
 */
@Immutable
public data class AppDateTime(val epochDay: Long, val minuteOfDay: Int)

/** What the user does in [AppDateTimePicker]. The caller holds the value and answers the first three with a new one. */
public sealed interface AppDateTimeEvent {
    /** A day of the calendar was chosen, always one of [AppDateTimePickerOptions.selectableDays]. */
    public data class DayChosen(val epochDay: Long) : AppDateTimeEvent

    /** The clock was moved to [minuteOfDay]; a drag around the dial sends each minute or hour it passes. */
    public data class TimeChosen(val minuteOfDay: Int) : AppDateTimeEvent

    /** "Now" was pressed ([AppDateTimePickerOptions.offersNow]): the caller, which has the clock, sets the value. */
    public data object NowChosen : AppDateTimeEvent

    /** "Apply" was pressed: the caller takes the value it holds and removes the picker. */
    public data object Applied : AppDateTimeEvent

    /** "Cancel", Escape, Back or a tap outside: the caller drops the value and removes the picker. */
    public data object Dismissed : AppDateTimeEvent
}

/**
 * What an [AppDateTimePicker] is for. [title] names it, such as "Entry time". The days outside [selectableDays], in
 * days since 1970-01-01 with both ends included, are disabled. [offersNow] adds the "Now" button. [canApply] disables
 * "Apply" while false, for a rule the calendar cannot show, such as a time later today.
 */
@Immutable
public data class AppDateTimePickerOptions(
    val title: String,
    val selectableDays: LongRange,
    val offersNow: Boolean = false,
    val canApply: Boolean = true,
)
