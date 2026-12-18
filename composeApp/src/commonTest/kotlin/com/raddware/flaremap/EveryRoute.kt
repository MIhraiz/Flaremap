package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import com.raddware.flaremap.feature.demo.api.DemoListRoute
import com.raddware.flaremap.feature.demodetail.api.DemoDetailRoute
import com.raddware.flaremap.feature.flare.api.EpisodeRoute
import com.raddware.flaremap.feature.flare.api.FlareRoute
import com.raddware.flaremap.feature.illnessdetail.api.IllnessDetailRoute
import com.raddware.flaremap.feature.illnessdetail.api.PhotoRoute
import com.raddware.flaremap.feature.illnesses.api.AddIllnessRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.illnesses.api.MetricEditorRoute
import com.raddware.flaremap.feature.illnesses.api.ThresholdRoute
import com.raddware.flaremap.feature.insights.api.ChartRoute
import com.raddware.flaremap.feature.insights.api.InsightsRoute
import com.raddware.flaremap.feature.lock.api.LockRoute
import com.raddware.flaremap.feature.meals.api.MealRoute
import com.raddware.flaremap.feature.meals.api.MealTagsRoute
import com.raddware.flaremap.feature.onboarding.api.OnboardingRoute
import com.raddware.flaremap.feature.people.api.PeopleRoute
import com.raddware.flaremap.feature.people.api.PersonEditorRoute
import com.raddware.flaremap.feature.people.api.PersonSwitcherRoute
import com.raddware.flaremap.feature.reminders.api.RemindersRoute
import com.raddware.flaremap.feature.settings.api.AboutRoute
import com.raddware.flaremap.feature.settings.api.AppearanceRoute
import com.raddware.flaremap.feature.settings.api.DataRoute
import com.raddware.flaremap.feature.settings.api.LicencesRoute
import com.raddware.flaremap.feature.settings.api.LogsRoute
import com.raddware.flaremap.feature.settings.api.PrivacyRoute
import com.raddware.flaremap.feature.settings.api.SettingsRoute
import com.raddware.flaremap.feature.settings.api.TrackersRoute
import com.raddware.flaremap.feature.sleep.api.NapRoute
import com.raddware.flaremap.feature.sleep.api.NightRoute
import com.raddware.flaremap.feature.today.api.DayRoute
import com.raddware.flaremap.feature.today.api.EditTodayRoute
import com.raddware.flaremap.feature.today.api.EvidenceRoute
import com.raddware.flaremap.feature.today.api.TodayRoute
import com.raddware.flaremap.feature.treatments.api.AsNeededRoute
import com.raddware.flaremap.feature.treatments.api.TreatmentEditorRoute
import com.raddware.flaremap.feature.treatments.api.TreatmentsRoute

/**
 * One value of every route of every feature, for the tests of the saved back stack and of the host's entries. A
 * feature adds its routes here when it registers them.
 */
internal val everyRoute: List<NavKey> = listOf(
    DemoListRoute,
    DemoDetailRoute(itemId = "1"),
    TodayRoute,
    DayRoute(epochDay = 20_000L),
    EditTodayRoute,
    EvidenceRoute(suspectKey = "s1"),
    PeopleRoute,
    PersonEditorRoute(personId = "p1"),
    PersonSwitcherRoute,
    OnboardingRoute,
    IllnessesRoute,
    AddIllnessRoute,
    IllnessEditorRoute(illnessId = "i1", templateKey = "t1"),
    MetricEditorRoute(requestKey = "r1"),
    ThresholdRoute(illnessId = "i1"),
    IllnessDetailRoute(illnessId = "i1"),
    PhotoRoute(photoId = "ph1"),
    CheckInRoute(checkInId = "c1", epochDay = 20_000L, opening = 2),
    MealRoute(mealId = "me1"),
    MealTagsRoute,
    NightRoute(wakeEpochDay = 20_000L),
    NapRoute(napId = "n1"),
    TreatmentsRoute,
    TreatmentEditorRoute(treatmentId = "tr1"),
    AsNeededRoute(treatmentId = "tr1"),
    FlareRoute,
    EpisodeRoute(episodeId = "e1"),
    InsightsRoute,
    ChartRoute(chartKey = "k1"),
    RemindersRoute,
    SettingsRoute,
    AppearanceRoute,
    TrackersRoute,
    PrivacyRoute,
    DataRoute,
    LogsRoute,
    AboutRoute,
    LicencesRoute,
    LockRoute,
)
