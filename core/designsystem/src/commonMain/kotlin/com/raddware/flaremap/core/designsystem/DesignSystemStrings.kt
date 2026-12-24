package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.pick

/**
 * The texts of `core:designsystem`: the bottom sheet's spoken name and the sample text of its previews (ADR 0012,
 * L10N-02). A component takes its text from its caller; these are the design system's own.
 */
public interface DesignSystemStrings {
    /** A button's label. */
    public val sampleAction: String

    /** A field's label. */
    public val sampleField: String

    /** A field's value; also a name for an avatar. */
    public val sampleValue: String

    /** A switch's label. */
    public val sampleSwitch: String

    /** A progress indicator's spoken name. */
    public val sampleLoading: String

    /** A top bar's title. */
    public val sampleTitle: String

    /** The back button's spoken name. */
    public val sampleBack: String

    /** A row's or card's title. */
    public val sampleRowTitle: String

    /** A second row's title. */
    public val sampleRowTitleSecond: String

    /** A row's second line. */
    public val sampleRowLine: String

    /** A card's body text, long enough to wrap. */
    public val sampleCardText: String

    /** The updating pill's label. */
    public val sampleUpdating: String

    /** A banner's or toast's message. */
    public val sampleBannerTitle: String

    /** A banner's or code block's line of text; a technical text, the same in both languages. */
    public val sampleBannerLine: String

    /** The dismiss button's spoken name. */
    public val sampleBannerDismiss: String

    /** An action's label. */
    public val sampleDetails: String

    /** A sheet's, dialog's, form's or menu's title. */
    public val sampleSheetTitle: String

    /** The close button's spoken name. */
    public val sampleClose: String

    /** Spoken name of the bottom sheet's drag handle. */
    public val dragHandle: String

    /** The spoken action that moves a reorderable row one place up (`AppMetricRow`). */
    public val moveUp: String

    /** The spoken action that moves a reorderable row one place down (`AppMetricRow`). */
    public val moveDown: String

    /** A code block's spoken name. */
    public val sampleTrace: String

    /** The copy button's label. */
    public val sampleCopy: String

    /** The copy button's label after a copy. */
    public val sampleCopied: String

    /** The copy button's label after a failed copy. */
    public val sampleCopyFailed: String

    /** A navigation item's or tab's label. */
    public val sampleNavToday: String

    /** A second navigation item's or tab's label. */
    public val sampleNavIllnesses: String

    /** A third navigation item's or tab's label. */
    public val sampleNavInsights: String

    /** The quick-log button's spoken name. */
    public val sampleQuickLog: String

    /** The quick-log button's short label. */
    public val sampleLog: String

    /** The onboarding progress' label. */
    public val sampleProgress: String

    /** The onboarding progress' spoken name. */
    public val sampleProgressSpoken: String

    /** The avatar button's spoken name. */
    public val samplePeople: String

    /** A sample person's status in the person switcher's row: logged today. */
    public val sampleLoggedToday: String

    /** A sample person's status in the person switcher's row: not yet today. */
    public val sampleNotYetToday: String

    /** A metric's name in a sample metric input (a symptom). */
    public val sampleMetric: String

    /** The "Yes" choice of a yes/no input. */
    public val sampleYes: String

    /** The "No" choice of a yes/no input. */
    public val sampleNo: String

    /** The last duration chip's label when no value of its own is shown. */
    public val sampleOther: String

    /** A sample duration of [minutes], whole minutes, as a duration chip reads it ("15 min", "1 h"). */
    public fun sampleDuration(minutes: Int): String

    /** The name of the button that lowers a count by one. */
    public val sampleFewer: String

    /** The name of the button that raises a count by one. */
    public val sampleMore: String

    /** What is read for a field that has no value. */
    public val sampleNoValue: String

    /** The unit shown under a sample count. */
    public val sampleUnit: String

    /** A sample count read aloud with its unit ("3 glasses"). */
    public fun sampleCountValue(count: Int): String

    /** A sample Bristol type read aloud ("Bristol type 4"). */
    public fun sampleBristolType(type: Int): String

    /** The sample "None" chip of the severity input. */
    public val sampleNone: String

    /** A sample severity read aloud ("Severity 7 of 10"). */
    public fun sampleSeverityValue(value: Int): String

    /** A sample severity band read aloud ("Severity 7 to 8"). */
    public fun sampleSeverityBand(lower: Int, upper: Int): String

    /** The name of a tracker with a sample level scale. */
    public val sampleLevelName: String

    /** A sample level read aloud with its tracker ("Stress, level 3 of 5"). */
    public fun sampleLevel(level: Int): String

    /** The words under the lowest and the highest level of a sample scale. */
    public val sampleLowestLevel: String

    public val sampleHighestLevel: String

    /** A sample counted tracker's name, its two buttons' names, and the name with its count read as one text. */
    public val sampleCounterName: String

    public val sampleCounterFewer: String

    public val sampleCounterMore: String

    public fun sampleCounter(count: Int): String

    /** The label of the hours field that "Other" opens under the duration chips. */
    public val sampleHours: String

    /** The label of the minutes field that "Other" opens under the duration chips. */
    public val sampleMinutes: String

    /** The error under the duration fields for hours over 23. */
    public val sampleHoursError: String

    /** The error under the duration fields for minutes over 59. */
    public val sampleMinutesError: String

    /** The error under the duration fields for a duration under one minute. */
    public val sampleTooShortError: String

    /** What the empty duration fields show in grey, "0" (the F7 frames). */
    public val sampleDurationPlaceholder: String

    /** The visible label of a metric header's "Clear" button. */
    public val sampleClear: String

    /** What a screen reader reads for the "Clear" button of the metric [name] ("Clear Itch"). */
    public fun sampleClearMetric(name: String): String

    /** A metric header's helper line when the value comes from the last entry. */
    public val sampleFromLastEntry: String

    /** A note field's label. */
    public val sampleNote: String

    /**
     * A time on the 12 hour clock ([timeOfDay]): [hour] 1 to 12, [minute] 0 to 59, in the evening's half of the day
     * when [isPm].
     */
    public fun twelveHourTime(hour: Int, minute: Int, isPm: Boolean): String

    /** A sample treatment's name, schedule line, two statuses and the line for no linked illness. */
    public val sampleTreatmentName: String

    public val sampleTreatmentLine: String

    public val sampleAsNeededLine: String

    public val sampleActive: String

    public val sampleStopped: String

    public val sampleNotLinked: String

    /** A sample Today ring read aloud ("3 of 4 check-ins done"). */
    public val sampleRingSpoken: String

    /** A sample sparkline's summary. */
    public val sampleSparklineSummary: String

    /** The word beside a confidence bar ("Medium"). */
    public fun confidenceWord(confidence: AppConfidence): String

    /** A confidence bar read aloud ("Confidence medium"). */
    public fun confidenceSpoken(confidence: AppConfidence): String

    /** A sample evidence bar's summary. */
    public val sampleEvidenceSummary: String

    /** The sample title of a date-and-time picker ("Entry time"). */
    public val sampleEntryTime: String

    /** The words of the date-and-time picker ([AppDateTimePicker]). */
    public val dateTime: DateTime

    /** The words of [AppDateTimePicker] and the dates it shows; a month is 1 to 12, a weekday 1 (Monday) to 7. */
    public interface DateTime {
        /** The label of the tab with the calendar. */
        public val dateTab: String

        /** The label of the tab with the clock. */
        public val timeTab: String

        /** The button that asks for the present day and time. */
        public val now: String

        /** The button that leaves without a choice. */
        public val cancel: String

        /** The button that takes the choice. */
        public val apply: String

        /** The month the calendar shows ("November 2026"). */
        public fun monthAndYear(month: Int, year: Int): String

        /** A day read aloud ("Saturday, 28 November 2026"). */
        public fun wholeDay(weekday: Int, day: Int, month: Int, year: Int): String

        /** The chosen day and [time] ("28 Nov, 8:05 PM"), with the year when it is given ("28 Nov 2026, 8:05 PM"). */
        public fun dayAndTime(day: Int, month: Int, year: Int?, time: String): String
    }

    /** A sample Today ring's label. */
    public val sampleRingLabel: String

    /** The logo's spoken name: the app's name, in Latin script in both languages (owner, Q8). */
    public val appLogo: String
}

/** This module's texts in [language]. */
public fun designSystemStrings(language: AppLanguage): DesignSystemStrings =
    language.pick(english = EnglishDesignSystemStrings, arabic = ArabicDesignSystemStrings)

/** This module's texts in the language the theme provides. */
@Composable
@ReadOnlyComposable
internal fun currentDesignSystemStrings(): DesignSystemStrings = designSystemStrings(LocalAppLanguage.current)

/** Minutes in an hour, for the sample durations. */
internal const val MINUTES_PER_HOUR = 60
