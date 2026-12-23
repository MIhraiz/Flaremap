package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.Immutable

private const val MAX_HOURS = 23
private const val MAX_MINUTES = 59

/** The digits a field keeps of what is typed in it (S1037). */
internal const val DURATION_MAX_DIGITS = 2

/**
 * The whole state of a duration metric's input (S532, S1037, S1047), kept by the form as one value (MVI-01): the form
 * applies each event the input reports with [after], and sets [None] for the metric header's "Clear" (S1034, S1048).
 * [AppDurationChips] draws it. The error under the fields, a Save that waits ([canSave]), what Save stores
 * ([savedMinutes]), the header's "Clear" ([canClear]) and the minutes on the "Other" chip ([otherMinutes]) are all read
 * from it, so they never disagree, and restoring the value after a recreation or a process end restores them together.
 */
@Immutable
public sealed interface AppDurationValue {
    /** No value (S49): what the metric header's "Clear" gives (S1034). The fields are closed. */
    public data object None : AppDurationValue

    /** A duration in whole minutes, a preset or one entered in the fields. The fields are closed. */
    public data class Chosen(val minutes: Int) : AppDurationValue

    /**
     * The hours and minutes fields open under "Other": [hours] and [minutes] in Western digits, at most two each once
     * typed in (a stored value opens as it is, so 100 hours or more opens with three digits); [openedOver], the minutes
     * held when they opened (null with no value); and whether what they hold is [checked]: from the first text typed,
     * or from the opening when the value they open over has more hours than they accept (24 hours or more; S1037).
     * Unchecked, they are never wrong and close back to [openedOver].
     */
    public data class Entering(val hours: String, val minutes: String, val openedOver: Int?, val checked: Boolean) :
        AppDurationValue

    public companion object {
        /** The value of a stored duration: [None] for null, else [Chosen]. */
        public fun of(minutes: Int?): AppDurationValue = minutes?.let(::Chosen) ?: None
    }
}

/** What the user does to the duration input, reported by [AppDurationChips]; the form applies it with [after]. */
public sealed interface AppDurationEvent {
    /** A preset chip: the value becomes its minutes, and open fields close whatever they hold. */
    public data class PresetChosen(val minutes: Int) : AppDurationEvent

    /** The "Other" chip: it opens the fields; on open fields it changes nothing. */
    public data object OtherChosen : AppDurationEvent

    /** The hours field's text as the field holds it; only its digits count, as Western ones, at most two. */
    public data class HoursTyped(val text: String) : AppDurationEvent

    /** The minutes field's text as the field holds it; only its digits count, as Western ones, at most two. */
    public data class MinutesTyped(val text: String) : AppDurationEvent

    /** Focus left both fields, or the keyboard's Done (Enter on desktop): they close unless what is typed is wrong. */
    public data object FieldsLeft : AppDurationEvent
}

/** What is wrong with a typed duration, each with its own message under the fields (handoff F7; UI-16). */
public enum class AppDurationError {
    /** "Hours go from 0 to 23". */
    HoursOutOfRange,

    /** "Minutes go from 0 to 59". */
    MinutesOutOfRange,

    /** Empty or zero: "Enter 1 minute or more". */
    TooShort,
}

/** Two texts read as a duration: whole minutes, or what is wrong. */
public sealed interface AppDurationParse {
    /** At least one minute, hours 0 to 23 and minutes 0 to 59. */
    public data class Valid(val minutes: Int) : AppDurationParse

    /** Not a duration, for the reason [error]. */
    public data class Invalid(val error: AppDurationError) : AppDurationParse
}

/**
 * Reads [hours] and [minutes] as a duration (S532): hours 0 to 23, minutes 0 to 59, at least one minute in all. Only
 * digits count, Arabic-Indic ones as their Western values, and an empty text is 0. Hours out of range are named before
 * minutes out of range.
 */
public fun parseDuration(hours: String, minutes: String): AppDurationParse {
    val hoursValue = hours.number()
    val minutesValue = minutes.number()
    return when {
        hoursValue > MAX_HOURS -> AppDurationParse.Invalid(AppDurationError.HoursOutOfRange)
        minutesValue > MAX_MINUTES -> AppDurationParse.Invalid(AppDurationError.MinutesOutOfRange)
        hoursValue * MINUTES_PER_HOUR + minutesValue < 1 -> AppDurationParse.Invalid(AppDurationError.TooShort)
        else -> AppDurationParse.Valid(hoursValue * MINUTES_PER_HOUR + minutesValue)
    }
}

/**
 * This value after [event]. A text typed into a field keeps only its digits, as Western ones, at most two; a text that
 * filters to what the field shows already, a letter for one, changes nothing and does not count as typing. Opening
 * the fields over a stored value shows it in them, unless it is a preset; a value of 24 hours or more, which the data
 * can hold but the fields do not accept, opens as it is and checked, so its error shows until it is changed. The
 * fields close on [AppDurationEvent.FieldsLeft] unchecked, back to the value they were opened over, or with a valid
 * entry, its minutes; with a wrong one they stay open. Events for fields that are closed change nothing.
 */
public fun AppDurationValue.after(event: AppDurationEvent): AppDurationValue = when (event) {
    is AppDurationEvent.PresetChosen -> AppDurationValue.Chosen(event.minutes)
    AppDurationEvent.OtherChosen -> this as? AppDurationValue.Entering ?: opened()
    is AppDurationEvent.HoursTyped -> ifEntering { typed(hours = event.text.digits(), minutes = minutes) }
    is AppDurationEvent.MinutesTyped -> ifEntering { typed(hours = hours, minutes = event.text.digits()) }
    AppDurationEvent.FieldsLeft -> ifEntering { left() }
}

/** What is wrong with what the open fields hold once checked; null while closed or unchecked. */
public val AppDurationValue.error: AppDurationError?
    get() = when {
        this !is AppDurationValue.Entering || !checked -> null
        else -> (parsed() as? AppDurationParse.Invalid)?.error
    }

/** Whether Save may store this value: not while the open fields hold a wrong entry once checked (S1047). */
public val AppDurationValue.canSave: Boolean get() = error == null

/**
 * The minutes Save stores, null being no value (S1047): a chosen value; with the fields open, the valid entry they
 * hold once checked, or unchecked the value they were opened over. Null too while [canSave] is false, when Save waits.
 */
public val AppDurationValue.savedMinutes: Int?
    get() = when (this) {
        AppDurationValue.None -> null
        is AppDurationValue.Chosen -> minutes
        is AppDurationValue.Entering -> if (checked) (parsed() as? AppDurationParse.Valid)?.minutes else openedOver
    }

/** Whether the metric header's "Clear" shows: there is a value, or the fields are open (S1048). */
public val AppDurationValue.canClear: Boolean get() = this != AppDurationValue.None

/**
 * The minutes the "Other" chip shows, for the caller to write into [AppDurationTexts.other] (S1023, S1049); null
 * when it shows its own word. It is a chosen value that is no preset, and while the fields are open the value they
 * were opened over when that is no preset: it does not follow what is typed and changes only when the fields close,
 * as the F7 frames draw it.
 */
public val AppDurationValue.otherMinutes: Int?
    get() = when (this) {
        AppDurationValue.None -> null
        is AppDurationValue.Chosen -> minutes.takeIf { it !in DurationPresetMinutes }
        is AppDurationValue.Entering -> openedOver?.takeIf { it !in DurationPresetMinutes }
    }

/** Whether the hours field is marked wrong: over 23, or the whole under a minute (UI-16). */
internal val AppDurationValue.Entering.hoursWrong: Boolean
    get() = checked && (hours.number() > MAX_HOURS || error == AppDurationError.TooShort)

/** Whether the minutes field is marked wrong: over 59, or the whole under a minute (UI-16). */
internal val AppDurationValue.Entering.minutesWrong: Boolean
    get() = checked && (minutes.number() > MAX_MINUTES || error == AppDurationError.TooShort)

private fun AppDurationValue.ifEntering(change: AppDurationValue.Entering.() -> AppDurationValue): AppDurationValue =
    (this as? AppDurationValue.Entering)?.change() ?: this

/**
 * The fields opened over this value: a value of their own shown in them as it is, checked when its hours are over
 * the limit, and a preset or none leaving them empty.
 */
private fun AppDurationValue.opened(): AppDurationValue.Entering {
    val held = (this as? AppDurationValue.Chosen)?.minutes
    val shown = held?.takeIf { it !in DurationPresetMinutes }
    val hours = shown?.let { (it / MINUTES_PER_HOUR).toString() }.orEmpty()
    val minutes = shown?.let { (it % MINUTES_PER_HOUR).toString() }.orEmpty()
    val overLimit = shown != null && shown / MINUTES_PER_HOUR > MAX_HOURS
    return AppDurationValue.Entering(hours = hours, minutes = minutes, openedOver = held, checked = overLimit)
}

private fun AppDurationValue.Entering.typed(hours: String, minutes: String): AppDurationValue.Entering =
    if (hours == this.hours && minutes == this.minutes) this else copy(hours = hours, minutes = minutes, checked = true)

private fun AppDurationValue.Entering.left(): AppDurationValue = when {
    !checked -> AppDurationValue.of(openedOver)
    else -> (parsed() as? AppDurationParse.Valid)?.let { AppDurationValue.Chosen(it.minutes) } ?: this
}

private fun AppDurationValue.Entering.parsed(): AppDurationParse = parseDuration(hours, minutes)

/** The digits of this text as Western ones, at most [DURATION_MAX_DIGITS] (UI-03). */
private fun String.digits(): String = western().take(DURATION_MAX_DIGITS)

private fun String.western(): String = filter(Char::isDigit).map { it.digitToInt().digitToChar() }.joinToString("")

/** The number the digits of this text make, 0 for none, and past every limit when too long for an Int. */
private fun String.number(): Int = western().let { if (it.isEmpty()) 0 else it.toIntOrNull() ?: Int.MAX_VALUE }
