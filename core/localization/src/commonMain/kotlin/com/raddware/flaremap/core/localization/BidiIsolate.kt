package com.raddware.flaremap.core.localization

/** FIRST STRONG ISOLATE: the value takes the direction of its own first strong character. */
internal const val FIRST_STRONG_ISOLATE: Char = '\u2068'

/** POP DIRECTIONAL ISOLATE: ends the isolate. */
internal const val POP_DIRECTIONAL_ISOLATE: Char = '\u2069'

/**
 * [value] wrapped in bidirectional isolates, so a value the app did not write (a name, a time, a unit) keeps its own
 * direction inside a sentence of the other direction without moving the punctuation and numbers around it. Called
 * inside a language object, never by the caller (L10N-04).
 */
public fun isolate(value: String): String = "$FIRST_STRONG_ISOLATE$value$POP_DIRECTIONAL_ISOLATE"
