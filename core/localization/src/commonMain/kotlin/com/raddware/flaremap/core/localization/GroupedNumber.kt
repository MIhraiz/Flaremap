package com.raddware.flaremap.core.localization

/** How many digits stand together between two separators. */
private const val GROUP_SIZE = 3

/**
 * [value] as the app shows a count, with Western digits and a comma between the thousands: "2,100". It is the same in
 * each of the app's languages, because Arabic text has Western digits and separators too (owner, 2026-11-30;
 * `DESIGN_SYSTEM.md` section 4.2), so it needs no formatter of the platform.
 */
public fun groupedNumber(value: Int): String {
    val digits = value.toString().removePrefix("-")
    val grouped = digits.reversed().chunked(GROUP_SIZE).joinToString(",").reversed()
    return if (value < 0) "-$grouped" else grouped
}
