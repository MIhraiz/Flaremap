package com.raddware.flaremap.feature.checkin.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.raddware.flaremap.core.designsystem.LocalAppLanguage
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.pick

/**
 * The texts of `feature:checkin` (ADR 0012, L10N-02): the form, in its [inputs] part what the metric inputs show and
 * say, and in its [samples] part the names its previews show as content (L10N-03, L10N-05).
 */
public interface CheckInStrings {
    /** The title until it is known whose check-in it is. */
    public val title: String

    /** The title for the person who is "Me". */
    public val howAreYou: String

    /** The title for anyone else. */
    public fun howIs(person: String): String

    /** Puts one illness's metrics back to its last entry (B1). */
    public val sameAsLastTime: String

    /** Under a metric whose value is the last entry's. */
    public val fromLastEntry: String

    public val save: String

    public val saving: String

    /** The empty state: the person has no illness. */
    public val empty: String

    public val addIllness: String

    /** The check-in's own failure: nothing could be shown. */
    public val didNotLoad: String

    public val tryAgain: String

    /** The check-in's own failure: its person was deleted while it was open. */
    public val personRemoved: String

    public val close: String

    /** The banner's button that only closes it. */
    public val dismiss: String

    /** The banner of a save that failed; the form keeps everything. */
    public val saveFailed: String

    /** The banner of a save refused because [illness] has an entry that day already; it has one a day. */
    public fun entryTaken(illness: String): String

    /** The banner of illnesses that stopped loading while the form is shown. */
    public val didNotUpdate: String

    public val discardTitle: String

    public val discardBody: String

    public val keepEditing: String

    public val discard: String

    /** The toast of a save that failed after its check-in was left. */
    public val lateNotSaved: String

    /** The toast of a save refused, after its check-in was left, for an illness that has an entry that day. */
    public val lateEntryTaken: String

    /** The toast of a save whose person was deleted, after its check-in was left. */
    public val latePersonGone: String

    public val inputs: Inputs

    public val samples: Samples

    /** What the metric inputs show and what screen readers say for them (A11Y-03). */
    public interface Inputs {
        public val clear: String

        /** What a screen reader says for the "Clear" of [metric]. */
        public fun clearMetric(metric: String): String

        /** What a screen reader says for an input with no value. */
        public val noValue: String

        /** Severity 0. */
        public val none: String

        public val lower: String

        public val higher: String

        public fun severity(value: Int): String

        public fun severityBand(lower: Int, upper: Int): String

        public val yes: String

        public val no: String

        public val otherDuration: String

        /** A duration on a chip: "30 min", "2 h", "1 h 15 min". */
        public fun duration(minutes: Int): String

        public val fewer: String

        public val more: String

        /** A count as it is read aloud, with the [unit] the user gave it, if any. */
        public fun count(count: Int, unit: String?): String

        public fun bristolType(type: Int): String

        /** The label inside a note's field. */
        public val note: String
    }

    public interface Samples {
        public val person: String

        public val eczema: String

        public val ibs: String

        public val itch: String

        public val sleptWell: String

        public val showers: String

        public val showersUnit: String

        public val scratching: String

        public val notes: String

        public val noteText: String

        public val stool: String
    }
}

/** This module's texts in [language]. */
public fun checkInStrings(language: AppLanguage): CheckInStrings =
    language.pick(english = EnglishCheckInStrings, arabic = ArabicCheckInStrings)

/** This module's texts in the language the theme provides. */
@Composable
@ReadOnlyComposable
internal fun currentCheckInStrings(): CheckInStrings = checkInStrings(LocalAppLanguage.current)
