package com.raddware.flaremap.core.ui

/** The first of the Eastern Arabic (Arabic-Indic) digits, U+0660 to U+0669. */
private const val ARABIC_INDIC_ZERO = '\u0660'

/** The first of the extended Arabic-Indic (Persian and Urdu) digits, U+06F0 to U+06F9. */
private const val EXTENDED_ARABIC_INDIC_ZERO = '\u06F0'

private const val DIGIT_COUNT = 10

/** The Arabic percent sign, decimal separator and thousands separator, and their Western forms. */
private const val ARABIC_PERCENT = '\u066A'
private const val ARABIC_DECIMAL_SEPARATOR = '\u066B'
private const val ARABIC_THOUSANDS_SEPARATOR = '\u066C'

/**
 * This text with Western numbers: every Eastern Arabic digit becomes its Western digit, 0 to 9, and the Arabic
 * decimal separator (U+066B), thousands separator (U+066C) and percent sign (U+066A) become ".", "," and "%". The app
 * always shows Western numbers, in Arabic too (owner, 2026-11-30; `DESIGN_SYSTEM.md` section 4.2). Kotlin's own
 * `toString` already writes them; a number or date that a platform's locale formatter wrote passes through this
 * before it is shown, because some Arabic locales format with Eastern digits and separators. Nothing else in the text
 * changes.
 */
public fun String.withWesternDigits(): String = buildString(length) {
    for (char in this@withWesternDigits) {
        append(
            when (char) {
                in ARABIC_INDIC_ZERO..<ARABIC_INDIC_ZERO + DIGIT_COUNT -> '0' + (char - ARABIC_INDIC_ZERO)

                in EXTENDED_ARABIC_INDIC_ZERO..<EXTENDED_ARABIC_INDIC_ZERO + DIGIT_COUNT ->
                    '0' + (char - EXTENDED_ARABIC_INDIC_ZERO)

                ARABIC_DECIMAL_SEPARATOR -> '.'

                ARABIC_THOUSANDS_SEPARATOR -> ','

                ARABIC_PERCENT -> '%'

                else -> char
            },
        )
    }
}
