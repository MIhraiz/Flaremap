package com.raddware.flaremap

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.Padding
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** "3 Dec 2026, 00:12:05", as the frames draw it. */
private val CrashTimeFormat = LocalDateTime.Format {
    day(padding = Padding.NONE)
    char(' ')
    monthName(MonthNames.ENGLISH_ABBREVIATED)
    char(' ')
    year()
    chars(", ")
    hour()
    char(':')
    minute()
    char(':')
    second()
}

/**
 * A crash record's time in [zone], the device's on screen: English month names and Western digits in every locale
 * (owner, 2026-12-05), because the record is a debug tool's, like the copied text.
 */
internal fun crashTimeText(time: Instant, zone: TimeZone): String = time.toLocalDateTime(zone).format(CrashTimeFormat)
