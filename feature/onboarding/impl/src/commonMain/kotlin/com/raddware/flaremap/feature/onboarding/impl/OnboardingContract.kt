package com.raddware.flaremap.feature.onboarding.impl

import androidx.compose.runtime.Immutable
import com.raddware.flaremap.core.data.illnesses.Illness
import com.raddware.flaremap.core.data.illnesses.IllnessRules
import com.raddware.flaremap.core.data.illnesses.IllnessTemplate
import com.raddware.flaremap.core.data.illnesses.Metric
import com.raddware.flaremap.core.data.onboarding.OnboardingStep
import com.raddware.flaremap.core.data.people.PersonRules
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.data.sleep.Weekday
import com.raddware.flaremap.core.data.trackers.TrackerKey
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * Onboarding (SPEC A3; ADR 0014, decision 3; onboarding drafts): one Store for the six steps, [step] the one shown. A
 * step change is a field change, never a reload (MVI-01, MVI-02). [showsMetrics] says whether the metrics step is one
 * of the steps: it is when a stored illness of the person being set up has a metric (S927), read by Load and again
 * when the illnesses step is left. [isMoving] while "Next" or "Skip" stores the step's answer and the step after it;
 * [isLeaving] once onboarding is finished and only the leave is left, after which no step changes. [answers] holds one
 * value per step: what is stored, read by Load, as the person changes it on screen (ADR 0014, decision 3).
 */
internal data class OnboardingState(
    val phase: ScreenPhase = ScreenPhase.Loading,
    val step: OnboardingStep = OnboardingStep.Name,
    val showsMetrics: Boolean = true,
    val isMoving: Boolean = false,
    val isLeaving: Boolean = false,
    val answers: OnboardingAnswers = OnboardingAnswers(),
) {
    /**
     * Whether "Next" can be tapped on the step shown: the name step needs a name (S912), and a ticked "Other" needs
     * its name (S931).
     */
    val canGoNext: Boolean
        get() = when (step) {
            OnboardingStep.Name -> answers.name.isValid
            OnboardingStep.Illnesses -> answers.illnesses.isValid
            else -> true
        }
}

/** One answer per step, each as stored until the person changes it on screen. */
@Immutable
internal data class OnboardingAnswers(
    val name: NameAnswer = NameAnswer(),
    val illnesses: IllnessesAnswer = IllnessesAnswer(),
    val metrics: MetricsAnswer = MetricsAnswer(),
    val trackers: TrackersAnswer = TrackersAnswer(),
    val workDays: WorkDaysAnswer = WorkDaysAnswer(),
    val reminder: ReminderAnswer = ReminderAnswer(),
)

/**
 * The illnesses step: the [offered] templates in the app's language, the keys of those [ticked], and "Other" with its
 * name. [otherId] is the stored "Other" illness, which the end of onboarding opens in its editor (S907, S925).
 */
@Immutable
internal data class IllnessesAnswer(
    val offered: List<IllnessTemplate> = emptyList(),
    val ticked: Set<String> = emptySet(),
    val otherTicked: Boolean = false,
    val otherName: String = "",
    val otherId: String? = null,
) {
    val isValid: Boolean get() = !otherTicked || IllnessRules.validName(otherName) != null
}

/**
 * The metrics step: each stored illness that has metrics, with its metrics as the step shows them, the "Required"
 * switches as the person set them. Read when Load runs and again when the illnesses step is left.
 */
@Immutable
internal data class MetricsAnswer(val groups: List<MetricGroup> = emptyList()) {
    /** Whether the metrics step is one of the steps (S927). */
    val hasAny: Boolean get() = groups.isNotEmpty()
}

/** The trackers step: the [offered] trackers in the definition file's order, and those [ticked] (S914). */
@Immutable
internal data class TrackersAnswer(
    val offered: List<TrackerKey> = emptyList(),
    val ticked: Set<TrackerKey> = emptySet(),
)

/**
 * The work or school days step: the week in the device region's [order] (ADR 0012), and the [chosen] days; none
 * chosen means every day is free (S902).
 */
@Immutable
internal data class WorkDaysAnswer(val order: List<Weekday> = Weekday.entries, val chosen: Set<Weekday> = emptySet())

/** 8:00 PM, the evening shown while no time is stored (onboarding drafts; S1018). */
internal const val DEFAULT_EVENING: Int = 20 * 60

/** The reminder step: the evening time in minutes after local midnight (S924). */
@Immutable
internal data class ReminderAnswer(val minuteOfDay: Int = DEFAULT_EVENING)

/** One illness on the metrics step with its active [metrics]. */
@Immutable
internal data class MetricGroup(val illness: Illness, val metrics: List<Metric>)

/**
 * The name step: who the person is for and their [name]. A new person is "Me" until the person chooses (onboarding
 * drafts, S1013).
 */
@Immutable
internal data class NameAnswer(val name: String = "", val relation: Relation = Relation.Me) {
    val isValid: Boolean get() = PersonRules.validName(name) != null
}

/** Onboarding's own failures (UI-16), each worded by its error slot. */
internal sealed interface OnboardingFailure : ScreenError.Specific {
    /** Where onboarding is, or what its step shows, did not load: nothing is shown ("Couldn't load your setup"). */
    data object DidNotLoad : OnboardingFailure
}

internal sealed interface OnboardingIntent {
    /** A start intent: reads once where onboarding is (ADR 0014, decision 3). */
    data object Load : OnboardingIntent

    /** "Try again" on the load failure. */
    data object Retry : OnboardingIntent

    /** "Next" on [from], also the failure toast's "Try again"; nothing once another step is shown. */
    data class Next(val from: OnboardingStep) : OnboardingIntent

    /** "Skip" on [from], also the failure toast's "Try again"; nothing once another step is shown. */
    data class Skip(val from: OnboardingStep) : OnboardingIntent

    /** Back on [from]: the button, or the system's Back through the step's interceptor. */
    data class Back(val from: OnboardingStep) : OnboardingIntent

    /** The name step's field, after the typing pause. */
    data class NameChanged(val name: String) : OnboardingInput

    /** "Me" or "Someone I care for" on the name step. */
    data class RelationChosen(val relation: Relation) : OnboardingInput

    /** A template's row on the illnesses step, [ticked] or not. */
    data class IllnessTicked(val key: String, val ticked: Boolean) : OnboardingInput

    /** "Other" on the illnesses step. */
    data class OtherTicked(val ticked: Boolean) : OnboardingInput

    /** The "Other" illness's name, after the typing pause. */
    data class OtherNameChanged(val name: String) : OnboardingInput

    /** A metric's "Required" switch on the metrics step. */
    data class RequiredChanged(val metricId: String, val required: Boolean) : OnboardingInput

    /** A tracker's row on the trackers step. */
    data class TrackerTicked(val key: TrackerKey, val ticked: Boolean) : OnboardingInput

    /** A day's row on the work or school days step. */
    data class DayTicked(val day: Weekday, val ticked: Boolean) : OnboardingInput

    /** The time typed on the reminder step, in minutes after local midnight. */
    data class ReminderTimeChanged(val minuteOfDay: Int) : OnboardingInput
}

/** What the person changes on a step: applied at once, none waiting for another (MVI-12). */
internal sealed interface OnboardingInput : OnboardingIntent

internal sealed interface OnboardingPartial {
    data object Loading : OnboardingPartial

    /** Load read where onboarding is: the stored [step], with [showsMetrics] and the stored [answers]. */
    data class Loaded(val step: OnboardingStep, val showsMetrics: Boolean, val answers: OnboardingAnswers) :
        OnboardingPartial

    data class Failed(val error: ScreenError) : OnboardingPartial

    /** "Next" or "Skip" began storing. */
    data object Moving : OnboardingPartial

    /** "Next" or "Skip" did not store: the step and its input stay. */
    data object MoveFailed : OnboardingPartial

    /** "Next" on the illnesses step was refused: these stored [illnesses], which records name, are ticked again. */
    data class IllnessesKept(val illnesses: List<Illness>) : OnboardingPartial

    /**
     * [step] is shown, with [showsMetrics]: after "Next", "Skip" or Back. [answers] replaces the answers when the
     * step that was left read them again, as the illnesses step does; `null` keeps them.
     */
    data class Shown(val step: OnboardingStep, val showsMetrics: Boolean, val answers: OnboardingAnswers? = null) :
        OnboardingPartial

    /** Onboarding is finished, or already was: only the leave is left. */
    data object Leaving : OnboardingPartial

    data class NameChanged(val name: String) : OnboardingPartial

    data class RelationChosen(val relation: Relation) : OnboardingPartial

    data class IllnessTicked(val key: String, val ticked: Boolean) : OnboardingPartial

    data class OtherTicked(val ticked: Boolean) : OnboardingPartial

    data class OtherNameChanged(val name: String) : OnboardingPartial

    data class RequiredChanged(val metricId: String, val required: Boolean) : OnboardingPartial

    data class TrackerTicked(val key: TrackerKey, val ticked: Boolean) : OnboardingPartial

    data class DayTicked(val day: Weekday, val ticked: Boolean) : OnboardingPartial

    data class ReminderTimeChanged(val minuteOfDay: Int) : OnboardingPartial
}
