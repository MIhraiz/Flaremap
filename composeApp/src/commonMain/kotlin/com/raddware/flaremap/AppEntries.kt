package com.raddware.flaremap

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.feature.checkin.impl.checkInEntries
import com.raddware.flaremap.feature.demo.impl.demoEntries
import com.raddware.flaremap.feature.demodetail.impl.demoDetailEntries
import com.raddware.flaremap.feature.flare.impl.flareEntries
import com.raddware.flaremap.feature.illnessdetail.impl.illnessDetailEntries
import com.raddware.flaremap.feature.illnesses.impl.illnessesEntries
import com.raddware.flaremap.feature.insights.impl.insightsEntries
import com.raddware.flaremap.feature.lock.impl.lockEntries
import com.raddware.flaremap.feature.meals.impl.mealsEntries
import com.raddware.flaremap.feature.onboarding.impl.onboardingEntries
import com.raddware.flaremap.feature.people.impl.peopleEntries
import com.raddware.flaremap.feature.reminders.impl.remindersEntries
import com.raddware.flaremap.feature.settings.impl.settingsEntries
import com.raddware.flaremap.feature.sleep.impl.sleepEntries
import com.raddware.flaremap.feature.today.impl.todayEntries
import com.raddware.flaremap.feature.treatments.impl.treatmentsEntries

/** Every feature's entries, which the host shows (ADR 0004). Each new feature adds its entries function here. */
internal val appEntries: EntryProviderScope<NavKey>.() -> Unit = {
    demoEntries()
    demoDetailEntries()
    todayEntries()
    peopleEntries()
    onboardingEntries()
    illnessesEntries()
    illnessDetailEntries()
    checkInEntries()
    mealsEntries()
    sleepEntries()
    treatmentsEntries()
    flareEntries()
    insightsEntries()
    remindersEntries()
    settingsEntries()
    lockEntries()
}
