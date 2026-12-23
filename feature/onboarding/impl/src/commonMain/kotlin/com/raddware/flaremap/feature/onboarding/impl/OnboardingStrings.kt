package com.raddware.flaremap.feature.onboarding.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.data.sleep.Weekday
import com.raddware.flaremap.core.designsystem.LocalAppLanguage
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.pick

/** The texts of `feature:onboarding` (ADR 0012, L10N-02; onboarding drafts). */
public interface OnboardingStrings {
    /** Back on every step after the first, spoken. */
    public val back: String

    /** The main button on every step but the last. */
    public val next: String

    /** The quieter button above it, on the steps that have one (S920, S921). */
    public val skip: String

    /** The main button on the last step. */
    public val start: String

    /** The failure's action; also the toast's. */
    public val tryAgain: String

    /** The failure when where onboarding is could not be read: nothing is shown. */
    public val didNotLoad: String

    /** The toast when a step's answer or the step after it was not stored. */
    public val didNotSave: String

    /** Each step's title, and the line under it where it has one. */
    public val nameTitle: String
    public val illnessesTitle: String
    public val illnessesLine: String
    public val metricsTitle: String
    public val trackersTitle: String
    public val workDaysTitle: String
    public val workDaysLine: String
    public val reminderTitle: String
    public val reminderLine: String

    /** The name step's choice: "Me". */
    public val me: String

    /** The name step's choice: "Someone I care for". */
    public val someoneICareFor: String

    /** The name step's field. */
    public val nameLabel: String

    /** The illnesses step's last row. */
    public val other: String

    /** The field under "Other" for its name. */
    public val illnessNameLabel: String

    /** Above the switches of the metrics step. */
    public val required: String

    /** A metric switch's state when it is off, read by screen readers where "Required" is read when it is on. */
    public val notRequired: String

    /** A metric's line on the metrics step: its type, and which way is better ("Scale 0 to 10 · lower is better"). */
    public fun metricLine(type: MetricType, direction: MetricDirection, unit: String?): String

    /** A day's row on the work or school days step. */
    public fun weekday(day: Weekday): String

    /**
     * Why "Next" kept the illnesses named [names], which records name (S982, S1091): "Migraine already has records, so
     * it stays."; several are joined with "and".
     */
    public fun illnessesKept(names: List<String>): String

    /** The count beside Back: "2 of 6". */
    public fun count(step: Int, of: Int): String

    /** The count as it is read: "Step 2 of 6". */
    public fun spokenCount(step: Int, of: Int): String
}

/** This module's texts in [language]. */
public fun onboardingStrings(language: AppLanguage): OnboardingStrings =
    language.pick(english = EnglishOnboardingStrings, arabic = ArabicOnboardingStrings)

/** This module's texts in the language the theme provides. */
@Composable
@ReadOnlyComposable
internal fun currentOnboardingStrings(): OnboardingStrings = onboardingStrings(LocalAppLanguage.current)
