package com.raddware.flaremap.core.data.onboarding

import com.raddware.flaremap.core.data.SettingKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OnboardingRulesTest {
    /** ADR 0014, decision 1: every row of the rule's table but the failed read, which never reaches the rule. */
    @Test
    fun theStartFollowsWhoExistsAndTheMarker() {
        val nobody = StartPoint.Onboarding(OnboardingStep.Name, nobody = true)
        val rows = buildList {
            for (marker in listOf(null, "", "done", *MARKERS.values.toTypedArray())) add(Row(false, marker, nobody))
            for ((step, marker) in MARKERS) add(Row(true, marker, StartPoint.Onboarding(step, nobody = false)))
            for (marker in listOf("", "done", "Name", "workDays")) {
                add(Row(true, marker, StartPoint.Onboarding(OnboardingStep.Name, nobody = false)))
            }
            add(Row(true, null, StartPoint.App))
        }

        for (row in rows) assertEquals(row.start, OnboardingRules.start(row.anyone, row.marker), "$row")
    }

    /** The stored texts are on devices, so they never change. */
    @Test
    fun theMarkersAndTheirKeyAreStable() {
        assertEquals(MARKERS, OnboardingStep.entries.associateWith { OnboardingRules.markerOf(it) })
        assertEquals("onboarding_step", SettingKey.OnboardingStep.storedName)
    }

    @Test
    fun onlyAnIllnessOfThePersonBeingSetUpWithNoRecordsIsRemovableWhileOnboarding() {
        assertTrue(OnboardingRules.canRemove(onboarding = true, ownerId = "p1", personId = "p1", hasRecords = false))

        assertFalse(OnboardingRules.canRemove(onboarding = false, ownerId = "p1", personId = "p1", hasRecords = false))
        assertFalse(OnboardingRules.canRemove(onboarding = true, ownerId = "p2", personId = "p1", hasRecords = false))
        assertFalse(OnboardingRules.canRemove(onboarding = true, ownerId = "p1", personId = "p1", hasRecords = true))
        assertFalse(OnboardingRules.canRemove(onboarding = true, ownerId = null, personId = null, hasRecords = false))
    }

    private data class Row(val anyone: Boolean, val marker: String?, val start: StartPoint)

    private companion object {
        val MARKERS = mapOf(
            OnboardingStep.Name to "name",
            OnboardingStep.Illnesses to "illnesses",
            OnboardingStep.Metrics to "metrics",
            OnboardingStep.Trackers to "trackers",
            OnboardingStep.WorkDays to "work_days",
            OnboardingStep.Reminder to "reminder",
        )
    }
}
