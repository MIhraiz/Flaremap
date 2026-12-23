package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppDirectories
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.mvi.StateStore
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.navigation.Navigator
import com.raddware.flaremap.core.platform.DataLocation
import com.raddware.flaremap.core.platform.FileExport
import com.raddware.flaremap.core.toast.ToastCenter
import com.raddware.flaremap.core.toast.Toaster
import com.raddware.flaremap.feature.checkin.api.CheckInNavigation
import com.raddware.flaremap.feature.flare.api.FlareNavigation
import com.raddware.flaremap.feature.illnessdetail.api.IllnessDetailNavigation
import com.raddware.flaremap.feature.illnesses.api.IllnessesNavigation
import com.raddware.flaremap.feature.insights.api.InsightsNavigation
import com.raddware.flaremap.feature.lock.api.LockNavigation
import com.raddware.flaremap.feature.meals.api.MealsNavigation
import com.raddware.flaremap.feature.onboarding.api.OnboardingNavigation
import com.raddware.flaremap.feature.people.api.PeopleNavigation
import com.raddware.flaremap.feature.reminders.api.RemindersNavigation
import com.raddware.flaremap.feature.settings.api.SettingsNavigation
import com.raddware.flaremap.feature.sleep.api.SleepNavigation
import com.raddware.flaremap.feature.today.api.TodayNavigation
import com.raddware.flaremap.feature.treatments.api.TreatmentsNavigation
import org.koin.core.Koin
import org.koin.plugin.module.dsl.koinApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * The application's graph in an isolated Koin application, so nothing global is started, over test directories so
 * nothing touches the user's app directory.
 */
class AppKoinTest {
    private val koin: Koin = koinApplication<TestFlaremapKoinApplication>().koin

    @Test
    fun theNavigatorIsOneAppNavigator() {
        val navigator = koin.get<Navigator>()

        assertIs<AppNavigator>(navigator)
        assertSame(navigator, koin.get<Navigator>())
    }

    @Test
    fun theFeatureNavigationIsImplementedHereAsOneInstance() {
        val navigation = koin.get<TodayNavigation>()

        assertIs<AppTodayNavigation>(navigation)
        assertSame(navigation, koin.get<TodayNavigation>())
    }

    @Test
    fun theCoreModulesAreListed() {
        assertSame(koin.get<AppDispatchers>(), koin.get<AppDispatchers>())
    }

    @Test
    fun theLoggingSwitchResolvesOverTheStorageAndLoggingModules() {
        assertIs<TestDirectories>(koin.get<AppDirectories>())
        assertSame(koin.get<LoggingSwitch>(), koin.get<LoggingSwitch>())
    }

    @Test
    fun theP1FeaturesNavigationsAreImplementedHere() {
        assertIs<AppTodayNavigation>(koin.get<TodayNavigation>())
        assertIs<AppPeopleNavigation>(koin.get<PeopleNavigation>())
        assertIs<AppOnboardingNavigation>(koin.get<OnboardingNavigation>())
        assertIs<AppIllnessesNavigation>(koin.get<IllnessesNavigation>())
        assertIs<AppIllnessDetailNavigation>(koin.get<IllnessDetailNavigation>())
        assertIs<AppCheckInNavigation>(koin.get<CheckInNavigation>())
        assertIs<AppMealsNavigation>(koin.get<MealsNavigation>())
        assertIs<AppSleepNavigation>(koin.get<SleepNavigation>())
        assertIs<AppTreatmentsNavigation>(koin.get<TreatmentsNavigation>())
        assertIs<AppFlareNavigation>(koin.get<FlareNavigation>())
        assertIs<AppInsightsNavigation>(koin.get<InsightsNavigation>())
        assertIs<AppRemindersNavigation>(koin.get<RemindersNavigation>())
        assertIs<AppSettingsNavigation>(koin.get<SettingsNavigation>())
        assertIs<AppLockNavigation>(koin.get<LockNavigation>())
    }

    /** Its state outlives the root, so a root that starts again does not decide the start again (ADR 0014). */
    @Test
    fun theStartFollowerIsOne() {
        assertSame(koin.get<StartFollower>(), koin.get<StartFollower>())
    }

    /** Each platform has one, found by scanning (KMP-02). */
    @Test
    fun theFileExportAndTheDataLocationAreOneEach() {
        assertSame(koin.get<FileExport>(), koin.get<FileExport>())
        assertSame(koin.get<DataLocation>(), koin.get<DataLocation>())
    }

    @Test
    fun theShellsMessagesAreShownAsToastsOnTheOneToastCenter() {
        assertIs<ToastShellMessages>(koin.get<ShellMessages>())
        assertSame(koin.get<ToastCenter>(), koin.get<Toaster>())
    }

    @Test
    fun theAppsStoreConfigIsOneAndNeverFailsFast() {
        val config = koin.get<StoreConfig>()

        assertFalse(config.failFast)
        assertSame(config, koin.get<StoreConfig>())
    }

    /**
     * The Store follows the navigator on the real main thread, so the destination may be there already or not yet;
     * everything else is as it started.
     */
    @Test
    fun theShellStoreIsOneAndShowsTheShellUntilSomethingHidesIt() {
        val store = koin.get<ShellStore>()

        assertSame(store, koin.get<ShellStore>())
        val state = store.state.value
        assertTrue(state.isShown)
        assertEquals(ShellState(state.destination, state.above), state)
    }

    /** ADR 0015, decision 3: one for the process, so a rotation keeps the ticked box and what runs. */
    @Test
    fun theStartErrorsStoreIsOneAndHasNoCauseBeforeOneIsKnown() {
        val store = koin.get<StartErrorStore>()

        assertSame(store, koin.get<StartErrorStore>())
        assertEquals(StartErrorState(canSave = koin.get<FileExport>().isAvailable), store.state.value)
    }

    /** A Store is found by its own class only: the shared interface would be one erased key for every Store (DI-03). */
    @Test
    fun noStoreIsBoundToTheSharedStoreInterface() {
        assertEquals(emptyList(), koin.getAll<StateStore<*, *, *>>())
    }
}
