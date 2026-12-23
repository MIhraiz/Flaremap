package com.raddware.flaremap.core.designsystem

import com.raddware.flaremap.core.localization.AppLanguage

internal const val MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR
private const val HOURS_PER_HALF_DAY = 12
private const val TWO_DIGITS = 2

/**
 * [minuteOfDay], in minutes after local midnight, as the app shows a time of day (UI-03; `SPEC.md` J4): "20:05" on
 * the 24 hour clock, "8:05 PM" on the 12 hour one, with the day's half in the app's [language]. Which clock is the
 * device's choice, so the caller says it with [is24Hour] ([deviceUses24HourClock]). Digits are Western in every
 * language, so it needs no formatter of the platform. A minute outside one day is read as the time of day it falls
 * on. The text is not wrapped in bidirectional isolates: a sentence that holds it does that.
 */
public fun timeOfDay(minuteOfDay: Int, is24Hour: Boolean, language: AppLanguage): String {
    val minutes = minuteOfDay.mod(MINUTES_PER_DAY)
    val hour = minutes / MINUTES_PER_HOUR
    val minute = minutes % MINUTES_PER_HOUR
    if (is24Hour) return "${hour.twoDigits()}:${minute.twoDigits()}"
    val onClock = (hour % HOURS_PER_HALF_DAY).takeIf { it != 0 } ?: HOURS_PER_HALF_DAY
    return designSystemStrings(language).twelveHourTime(onClock, minute, isPm = hour >= HOURS_PER_HALF_DAY)
}

private fun Int.twoDigits(): String = toString().padStart(TWO_DIGITS, '0')
