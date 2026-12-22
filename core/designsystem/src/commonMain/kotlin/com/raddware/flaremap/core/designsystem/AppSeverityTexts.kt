package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.Immutable

/**
 * What a severity input says: its [name] for screen readers, the spoken [decrease] and [increase] of the two steppers,
 * the [none] chip (value 0), the spoken [empty] state, and how a [value] and a band ([band], its lower and upper value)
 * are read aloud ("Severity 7 of 10", "Severity 7 to 8"). The numbers drawn on screen are the digits themselves.
 */
@Immutable
public data class AppSeverityTexts(
    val name: String,
    val none: String,
    val decrease: String,
    val increase: String,
    val empty: String,
    val value: (Int) -> String,
    val band: (Int, Int) -> String,
)
