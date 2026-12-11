package com.raddware.flaremap.core.localization

import kotlin.math.abs

private const val HUNDRED = 100
private const val FEW_FIRST = 3
private const val FEW_LAST = 10
private const val MANY_FIRST = 11
private const val MANY_LAST = 99

/**
 * The English form for [count], by the CLDR cardinal rule: one for 1, other for every other count. A negative count
 * takes the form of its absolute value.
 */
public fun pluralEnglish(count: Int, one: String, other: String): String = if (absoluteValue(count) == 1L) {
    one
} else {
    other
}

/**
 * The six Arabic forms of one text, each required (L10N-04). [forCount] picks one by the CLDR cardinal rule: zero
 * for 0, one for 1, two for 2, few when the count modulo 100 is 3 to 10, many when it is 11 to 99, and other for the
 * rest (100, 101, 102, 200). A negative count takes the form of its absolute value.
 */
public data class ArabicPlural(
    public val zero: String,
    public val one: String,
    public val two: String,
    public val few: String,
    public val many: String,
    public val other: String,
) {
    public fun forCount(count: Int): String {
        val absolute = absoluteValue(count)
        return when {
            absolute == 0L -> zero
            absolute == 1L -> one
            absolute == 2L -> two
            absolute % HUNDRED in FEW_FIRST..FEW_LAST -> few
            absolute % HUNDRED in MANY_FIRST..MANY_LAST -> many
            else -> other
        }
    }
}

// Widened to Long, because the absolute value of Int.MIN_VALUE does not fit in an Int.
private fun absoluteValue(count: Int): Long = abs(count.toLong())
