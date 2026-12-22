package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.data.onboarding.OnboardingStep
import com.raddware.flaremap.core.data.onboarding.OnboardingStep.Illnesses
import com.raddware.flaremap.core.data.onboarding.OnboardingStep.Metrics
import com.raddware.flaremap.core.data.onboarding.OnboardingStep.Name
import com.raddware.flaremap.core.data.onboarding.OnboardingStep.Reminder
import com.raddware.flaremap.core.data.onboarding.OnboardingStep.Trackers
import com.raddware.flaremap.core.data.onboarding.OnboardingStep.WorkDays
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * MVI-06, ADR 0014's Reducer table: next, Skip and Back for each step, with no stored illness or only "Other" (no
 * metric to confirm) and with a template's illness (a metric to confirm), and the count (S927, S928).
 */
class OnboardingStepsTest {
    /** The step, then without and with a metric to confirm: after, before, "Skip", and the count "N of M". */
    private val rows = listOf(
        Row(Name, Way(Illnesses, null, false, "1 of 6"), Way(Illnesses, null, false, "1 of 6")),
        Row(Illnesses, Way(Trackers, Name, true, "2 of 6"), Way(Metrics, Name, true, "2 of 6")),
        // A stored metrics step with nothing to confirm is shown as the trackers step.
        Row(Metrics, Way(WorkDays, Illnesses, true, "3 of 5"), Way(Trackers, Illnesses, true, "3 of 6")),
        Row(Trackers, Way(WorkDays, Illnesses, true, "3 of 5"), Way(WorkDays, Metrics, true, "4 of 6")),
        Row(WorkDays, Way(Reminder, Trackers, false, "4 of 5"), Way(Reminder, Trackers, false, "5 of 6")),
        Row(Reminder, Way(null, WorkDays, true, "5 of 5"), Way(null, WorkDays, true, "6 of 6")),
    )

    @Test
    fun everyStepWithAndWithoutAMetricToConfirm() {
        assertEquals(OnboardingStep.entries, rows.map { it.step }, "every step has a row")
        for (row in rows) {
            for ((showsMetrics, way) in listOf(false to row.without, true to row.with)) {
                val label = "${row.step}, metrics shown: $showsMetrics"
                assertEquals(way.after, OnboardingSteps.after(row.step, showsMetrics), "$label: after")
                assertEquals(way.before, OnboardingSteps.before(row.step, showsMetrics), "$label: before")
                assertEquals(way.hasSkip, OnboardingSteps.hasSkip(row.step), "$label: Skip")
                val position = OnboardingSteps.position(row.step, showsMetrics)
                assertEquals(way.count, "${position.index + 1} of ${position.count}", "$label: count")
            }
        }
    }

    @Test
    fun onlyAStoredMetricsStepWithNothingToConfirmIsShownAsAnotherStep() {
        for (step in OnboardingStep.entries) {
            assertEquals(step, OnboardingSteps.shown(step, showsMetrics = true))
            val expected = if (step == Metrics) Trackers else step
            assertEquals(expected, OnboardingSteps.shown(step, showsMetrics = false))
        }
    }

    private data class Row(val step: OnboardingStep, val without: Way, val with: Way)

    private data class Way(
        val after: OnboardingStep?,
        val before: OnboardingStep?,
        val hasSkip: Boolean,
        val count: String,
    )
}
