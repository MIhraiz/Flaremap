package com.raddware.flaremap.core.toast

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** Characters of a message that add no time (17-b4; owner, 2026-12-07). */
private const val FREE_CHARACTERS = 40

/** Each started block of this many characters past [FREE_CHARACTERS] adds one second. */
private const val CHARACTERS_PER_SECOND = 40

/** The time a longer message adds: a second for each started 40 characters past the first 40. */
internal fun textGrowth(length: Int): Duration {
    val extra = (length - FREE_CHARACTERS).coerceAtLeast(0)
    return ((extra + CHARACTERS_PER_SECOND - 1) / CHARACTERS_PER_SECOND).seconds
}

/**
 * How long a toast stays on screen: the longer of its [base] time and the [platform]'s recommended time, plus
 * [textGrowth]; null when it stays until closed ([base] null).
 */
internal fun toastTimeout(base: Duration?, platform: Duration, textLength: Int): Duration? =
    base?.let { maxOf(it, platform) + textGrowth(textLength) }
