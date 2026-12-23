package com.raddware.flaremap.feature.checkin.impl.form

import com.raddware.flaremap.core.data.checkin.ReadingValue
import com.raddware.flaremap.core.data.illnesses.MetricType

private const val YES = 1.0
private const val NO = 0.0

/*
 * A metric's value between its input, which holds an Int, a Boolean or a text, and the form, which holds the data
 * layer's ReadingValue. No value is null on both sides and is never 0 or "No" (S49).
 */

/** What the severity, count, duration and Bristol inputs show; a band is shown as its lower value. */
internal val ReadingValue?.asNumber: Int? get() = (this as? ReadingValue.Number)?.value?.toInt()

/** What the yes/no chips show. */
internal val ReadingValue?.asAnswer: Boolean? get() = (this as? ReadingValue.Number)?.let { it.value != NO }

/** What a note's field shows. */
internal val ReadingValue?.asText: String get() = (this as? ReadingValue.Text)?.text.orEmpty()

internal fun numberValue(number: Int): ReadingValue = ReadingValue.Number(number.toDouble())

internal fun answerValue(answer: Boolean): ReadingValue = ReadingValue.Number(if (answer) YES else NO)

/** Whether there is nothing to save in this value: a note with no text but spaces. */
internal val ReadingValue.isBlank: Boolean get() = this is ReadingValue.Text && text.isBlank()

/**
 * Whether the check-in can show and change this type. Body areas and photos come with row 4 of the plan; until then
 * they are left out of the sheet, so a value the user cannot see is never prefilled and saved.
 */
internal val MetricType.hasInput: Boolean
    get() = when (this) {
        MetricType.Scale,
        MetricType.YesNo,
        MetricType.Count,
        MetricType.Duration,
        MetricType.Bristol,
        MetricType.Note,
        -> true

        MetricType.BodyArea, MetricType.Photo -> false
    }
