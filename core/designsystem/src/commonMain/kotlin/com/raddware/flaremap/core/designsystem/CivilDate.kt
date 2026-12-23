package com.raddware.flaremap.core.designsystem

/** The days Monday to Sunday, in the order the language objects name them. */
internal const val DAYS_PER_WEEK = 7

/** 1970-01-01 was a Thursday, the fourth day of the week. */
private const val EPOCH_WEEKDAY = 3

private const val DAYS_FROM_0000_TO_EPOCH = 719_468L
private const val DAYS_PER_ERA = 146_097L
private const val YEARS_PER_ERA = 400L
private const val DAYS_PER_4_YEARS = 1_460L
private const val DAYS_PER_100_YEARS = 36_524L
private const val DAYS_PER_YEAR = 365L
private const val DAYS_PER_5_MONTHS = 153L
private const val MONTHS_MARCH_TO_DECEMBER = 10L

/** A day of the Gregorian calendar: [month] 1 to 12, [weekday] 1 for Monday to 7 for Sunday. */
internal data class CivilDate(val year: Int, val month: Int, val day: Int, val weekday: Int)

/**
 * The calendar day [epochDay] days after 1970-01-01, for the texts of the date picker (Howard Hinnant's
 * `civil_from_days`, as `core:analysis` has it; this module has no date library either, S1230).
 */
internal fun civilDate(epochDay: Long): CivilDate {
    val shifted = epochDay + DAYS_FROM_0000_TO_EPOCH
    val era = shifted.floorDiv(DAYS_PER_ERA)
    val dayOfEra = shifted.mod(DAYS_PER_ERA)
    val yearOfEra = (
        dayOfEra - dayOfEra / DAYS_PER_4_YEARS + dayOfEra / DAYS_PER_100_YEARS - dayOfEra / (DAYS_PER_ERA - 1)
        ) / DAYS_PER_YEAR
    // Years that start on the first of March, so that a leap day is the last day of its year.
    val dayOfYear = dayOfEra - (DAYS_PER_YEAR * yearOfEra + yearOfEra / 4 - yearOfEra / 100)
    val fromMarch = (5 * dayOfYear + 2) / DAYS_PER_5_MONTHS
    val month = if (fromMarch < MONTHS_MARCH_TO_DECEMBER) fromMarch + 3 else fromMarch - 9
    val year = yearOfEra + era * YEARS_PER_ERA + if (month <= 2) 1 else 0
    return CivilDate(
        year = year.toInt(),
        month = month.toInt(),
        day = (dayOfYear - (DAYS_PER_5_MONTHS * fromMarch + 2) / 5 + 1).toInt(),
        weekday = (epochDay + EPOCH_WEEKDAY).mod(DAYS_PER_WEEK) + 1,
    )
}
