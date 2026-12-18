package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.settings.api.AboutRoute
import com.raddware.flaremap.feature.settings.api.AppearanceRoute
import com.raddware.flaremap.feature.settings.api.LicencesRoute
import com.raddware.flaremap.feature.settings.api.PrivacyRoute
import com.raddware.flaremap.feature.settings.api.SettingsRoute
import com.raddware.flaremap.feature.settings.api.TrackersRoute
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The settings feature's wishes on the real navigator, with no Compose host (NAV-02, NAV-04). */
class AppSettingsNavigationTest {
    private fun TestScope.navigator() = AppNavigator(TestAppDispatchers(testScheduler)).apply {
        navigate(SettingsRoute)
        testScheduler.runCurrent()
    }

    @Test
    fun appearanceOpensAboveTheList() = runTest {
        val navigator = navigator()

        AppSettingsNavigation(navigator).openAppearance()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, SettingsRoute, AppearanceRoute), navigator.backStack)
    }

    @Test
    fun aboutOpensAboveTheList() = runTest {
        val navigator = navigator()

        AppSettingsNavigation(navigator).openAbout()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, SettingsRoute, AboutRoute), navigator.backStack)
    }

    /** A second section takes the first one's place, so Back returns to the list, not to the first section. */
    @Test
    fun anotherSectionReplacesTheOpenOneAndItsLicences() = runTest {
        val navigator = navigator()
        val navigation = AppSettingsNavigation(navigator)
        navigation.openAppearance()
        navigation.openAbout()
        navigation.openLicences()
        testScheduler.runCurrent()
        assertEquals(listOf(StartRoute, SettingsRoute, AboutRoute, LicencesRoute), navigator.backStack)

        navigation.openAppearance()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, SettingsRoute, AppearanceRoute), navigator.backStack)
    }

    @Test
    fun licencesOpenAboveAboutAndBackReturnsToAbout() = runTest {
        val navigator = navigator()
        val navigation = AppSettingsNavigation(navigator)
        navigation.openAbout()

        navigation.openLicences()
        testScheduler.runCurrent()
        assertEquals(listOf(StartRoute, SettingsRoute, AboutRoute, LicencesRoute), navigator.backStack)

        navigation.leaveLicences()
        testScheduler.runCurrent()
        assertEquals(listOf(StartRoute, SettingsRoute, AboutRoute), navigator.backStack)
    }

    @Test
    fun backLeavesTheList() = runTest {
        val navigator = navigator()

        AppSettingsNavigation(navigator).leaveList()
        testScheduler.runCurrent()

        assertEquals(listOf<NavKey>(StartRoute), navigator.backStack)
    }

    /** NAV-06: two leaves of the list give one pop. */
    @Test
    fun twoLeavesOfTheListGiveOnePop() = runTest {
        val navigator = navigator()
        val navigation = AppSettingsNavigation(navigator)

        navigation.leaveList()
        navigation.leaveList()
        testScheduler.runCurrent()

        assertEquals(listOf<NavKey>(StartRoute), navigator.backStack)
    }

    /** NAV-06: a stale leave from one screen pops nothing while another Settings screen is on top. */
    @Test
    fun aStaleLeaveFromAnotherScreenPopsNothing() = runTest {
        val navigator = navigator()
        val navigation = AppSettingsNavigation(navigator)
        navigation.openAbout()
        testScheduler.runCurrent()
        val stack = listOf(StartRoute, SettingsRoute, AboutRoute)
        assertEquals(stack, navigator.backStack)

        navigation.leaveAppearance()
        navigation.leaveList()
        navigation.leaveLicences()
        testScheduler.runCurrent()

        assertEquals(stack, navigator.backStack)

        navigation.leaveAbout()
        testScheduler.runCurrent()
        assertEquals(listOf(StartRoute, SettingsRoute), navigator.backStack)
    }

    /** The open section is derived from the shown stack's top screen (ADR 0010, decision 1). */
    @Test
    fun theOpenSectionFollowsTheTopOfTheStack() = runTest {
        val navigator = navigator()
        val navigation = AppSettingsNavigation(navigator)
        assertEquals(listOf(false, false), listOf(navigation.appearanceIsOpen.first(), navigation.aboutIsOpen.first()))

        navigation.openAppearance()
        testScheduler.runCurrent()
        assertEquals(listOf(true, false), listOf(navigation.appearanceIsOpen.first(), navigation.aboutIsOpen.first()))

        navigation.openAbout()
        navigation.openLicences()
        testScheduler.runCurrent()
        assertEquals(listOf(false, true), listOf(navigation.appearanceIsOpen.first(), navigation.aboutIsOpen.first()))

        navigation.leaveLicences()
        navigation.leaveAbout()
        testScheduler.runCurrent()
        assertEquals(listOf(false, false), listOf(navigation.appearanceIsOpen.first(), navigation.aboutIsOpen.first()))
    }

    @Test
    fun trackersOpensAboveTheList() = runTest {
        val navigator = navigator()

        AppSettingsNavigation(navigator).openTrackers()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, SettingsRoute, TrackersRoute), navigator.backStack)
    }

    /** Trackers is a section like the others: opening another takes its place and Back returns to the list. */
    @Test
    fun trackersAndTheOtherSectionsReplaceEachOther() = runTest {
        val navigator = navigator()
        val navigation = AppSettingsNavigation(navigator)
        navigation.openAppearance()
        navigation.openTrackers()
        testScheduler.runCurrent()
        assertEquals(listOf(StartRoute, SettingsRoute, TrackersRoute), navigator.backStack)

        navigation.openAbout()
        navigation.openLicences()
        testScheduler.runCurrent()
        navigation.openTrackers()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, SettingsRoute, TrackersRoute), navigator.backStack)

        navigation.openAppearance()
        testScheduler.runCurrent()
        assertEquals(listOf(StartRoute, SettingsRoute, AppearanceRoute), navigator.backStack)
    }

    @Test
    fun backLeavesTrackersForTheList() = runTest {
        val navigator = navigator()
        val navigation = AppSettingsNavigation(navigator)
        navigation.openTrackers()

        navigation.leaveTrackers()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, SettingsRoute), navigator.backStack)
    }

    /** NAV-06: two leaves of Trackers give one pop, and a stale leave from another screen pops nothing. */
    @Test
    fun twoLeavesOfTrackersGiveOnePopAndAStaleLeaveFromAnotherScreenPopsNothing() = runTest {
        val navigator = navigator()
        val navigation = AppSettingsNavigation(navigator)
        navigation.openTrackers()
        testScheduler.runCurrent()

        navigation.leaveList()
        navigation.leaveAppearance()
        navigation.leaveAbout()
        navigation.leaveLicences()
        testScheduler.runCurrent()
        assertEquals(listOf(StartRoute, SettingsRoute, TrackersRoute), navigator.backStack)

        navigation.leaveTrackers()
        navigation.leaveTrackers()
        testScheduler.runCurrent()
        assertEquals(listOf(StartRoute, SettingsRoute), navigator.backStack)
    }

    /** The other screens' leaves do nothing while Trackers is open, and Trackers' leave does nothing elsewhere. */
    @Test
    fun theTrackersLeaveDoesNothingWhileAnotherScreenIsOnTop() = runTest {
        val navigator = navigator()
        val navigation = AppSettingsNavigation(navigator)
        navigation.openAppearance()
        testScheduler.runCurrent()

        navigation.leaveTrackers()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, SettingsRoute, AppearanceRoute), navigator.backStack)

        navigation.openAbout()
        testScheduler.runCurrent()
        navigation.leaveTrackers()
        testScheduler.runCurrent()
        assertEquals(listOf(StartRoute, SettingsRoute, AboutRoute), navigator.backStack)
    }

    @Test
    fun theOpenTrackersFlagFollowsTheTopOfTheStack() = runTest {
        val navigator = navigator()
        val navigation = AppSettingsNavigation(navigator)
        assertEquals(false, navigation.trackersIsOpen.first())

        navigation.openTrackers()
        testScheduler.runCurrent()
        assertEquals(true, navigation.trackersIsOpen.first())
        assertEquals(listOf(false, false), listOf(navigation.appearanceIsOpen.first(), navigation.aboutIsOpen.first()))

        navigation.openAbout()
        testScheduler.runCurrent()
        assertEquals(false, navigation.trackersIsOpen.first())

        navigation.leaveAbout()
        testScheduler.runCurrent()
        assertEquals(false, navigation.trackersIsOpen.first())
    }

    @Test
    fun privacyOpensAboveTheListAndReplacesAnotherSection() = runTest {
        val navigator = navigator()
        val navigation = AppSettingsNavigation(navigator)

        navigation.openPrivacy()
        testScheduler.runCurrent()
        assertEquals(listOf(StartRoute, SettingsRoute, PrivacyRoute), navigator.backStack)

        navigation.openAbout()
        navigation.openLicences()
        testScheduler.runCurrent()
        navigation.openPrivacy()
        testScheduler.runCurrent()
        assertEquals(listOf(StartRoute, SettingsRoute, PrivacyRoute), navigator.backStack)

        navigation.openTrackers()
        testScheduler.runCurrent()
        assertEquals(listOf(StartRoute, SettingsRoute, TrackersRoute), navigator.backStack)
    }

    /** NAV-06: two leaves of Privacy give one pop, and the other screens' leaves pop nothing while it is on top. */
    @Test
    fun twoLeavesOfPrivacyGiveOnePopAndAStaleLeaveFromAnotherScreenPopsNothing() = runTest {
        val navigator = navigator()
        val navigation = AppSettingsNavigation(navigator)
        navigation.openPrivacy()
        testScheduler.runCurrent()

        navigation.leaveList()
        navigation.leaveAppearance()
        navigation.leaveTrackers()
        navigation.leaveAbout()
        navigation.leaveLicences()
        testScheduler.runCurrent()
        assertEquals(listOf(StartRoute, SettingsRoute, PrivacyRoute), navigator.backStack)

        navigation.leavePrivacy()
        navigation.leavePrivacy()
        testScheduler.runCurrent()
        assertEquals(listOf(StartRoute, SettingsRoute), navigator.backStack)
    }

    @Test
    fun thePrivacyLeaveDoesNothingWhileAnotherScreenIsOnTop() = runTest {
        val navigator = navigator()
        val navigation = AppSettingsNavigation(navigator)
        navigation.openTrackers()
        testScheduler.runCurrent()

        navigation.leavePrivacy()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, SettingsRoute, TrackersRoute), navigator.backStack)
    }

    @Test
    fun theOpenPrivacyFlagFollowsTheTopOfTheStack() = runTest {
        val navigator = navigator()
        val navigation = AppSettingsNavigation(navigator)
        assertEquals(false, navigation.privacyIsOpen.first())

        navigation.openPrivacy()
        testScheduler.runCurrent()
        assertEquals(true, navigation.privacyIsOpen.first())
        assertEquals(false, navigation.trackersIsOpen.first())

        navigation.openAppearance()
        testScheduler.runCurrent()
        assertEquals(false, navigation.privacyIsOpen.first())
    }
}
