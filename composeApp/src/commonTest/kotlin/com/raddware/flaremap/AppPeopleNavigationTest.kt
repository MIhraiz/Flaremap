package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import com.raddware.flaremap.feature.people.api.PeopleRoute
import com.raddware.flaremap.feature.people.api.PersonEditorRoute
import com.raddware.flaremap.feature.people.api.PersonSwitcherRoute
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The people feature's wishes on the real navigator, with no Compose host (NAV-02, NAV-04, NAV-06). */
class AppPeopleNavigationTest {
    private fun TestScope.navigator() = AppNavigator(TestAppDispatchers(testScheduler)).apply {
        navigate(PeopleRoute)
        testScheduler.runCurrent()
    }

    @Test
    fun openPersonOpensThatPersonsEditorAboveTheList() = runTest {
        val navigator = navigator()

        AppPeopleNavigation(navigator).openPerson("p2")
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, PeopleRoute, PersonEditorRoute(personId = "p2")), navigator.backStack)
    }

    @Test
    fun addPersonOpensTheEditorWithNoPerson() = runTest {
        val navigator = navigator()

        AppPeopleNavigation(navigator).addPerson()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, PeopleRoute, PersonEditorRoute(personId = null)), navigator.backStack)
    }

    /**
     * Saved or deleted beside the check-in pane, the person editor leaves once the check-in closes instead of staying
     * on "Saving" (S1043); a new person saved there is not in the saved stacks, so it cannot be saved twice after the
     * process ends (ADR 0004, addendum of 2026-12-22).
     */
    @Test
    fun aPersonEditorThatLeavesUnderTheCheckInLeavesOnceTheCheckInClosesAndIsNotSaved() = runTest {
        val navigator = navigator()
        val people = AppPeopleNavigation(navigator)
        people.addPerson()
        navigator.openCheckIn()
        testScheduler.runCurrent()
        val covered = navigator.backStack.toList()

        people.closeEditor(navigator.personEditor().opening)
        testScheduler.runCurrent()
        assertEquals(covered, navigator.backStack)
        assertTrue(navigator.snapshot().stacks.flatten().none { it is PersonEditorRoute })

        navigator.goBackFrom { it is CheckInRoute }
        testScheduler.runCurrent()
        assertEquals(listOf(StartRoute, PeopleRoute), navigator.backStack)
    }

    /**
     * Each person editor has its own number, also two new persons': a new-person editor opened while a saved one waits
     * under the check-in is another screen, so it stays, and the waiting one still leaves (S1045).
     */
    @Test
    fun aNewPersonEditorOpenedWhileASavedOneWaitsStaysOpen() = runTest {
        val navigator = navigator()
        val people = AppPeopleNavigation(navigator)
        people.addPerson()
        navigator.openCheckIn()
        testScheduler.runCurrent()
        val saved = navigator.personEditor()
        people.closeEditor(saved.opening)
        testScheduler.runCurrent()

        people.addPerson()
        testScheduler.runCurrent()
        val added = navigator.personEditor()
        assertEquals(PersonEditorRoute(opening = saved.opening + 1), added)

        people.closeEditor(added.opening)
        testScheduler.runCurrent()
        navigator.goBackFrom { it is CheckInRoute }
        testScheduler.runCurrent()
        assertEquals(listOf(StartRoute, PeopleRoute), navigator.backStack)
    }

    /** The editor names its own number: another editor does not leave in its place. */
    @Test
    fun onlyTheEditorThatAsksLeaves() = runTest {
        val navigator = navigator()
        val people = AppPeopleNavigation(navigator)
        people.openPerson("p2")
        testScheduler.runCurrent()

        people.closeEditor(opening = 7)
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, PeopleRoute, PersonEditorRoute("p2")), navigator.backStack)
    }

    @Test
    fun backLeavesTheList() = runTest {
        val navigator = navigator()

        AppPeopleNavigation(navigator).back()
        testScheduler.runCurrent()

        assertEquals(listOf<NavKey>(StartRoute), navigator.backStack)
    }

    /** Save, Delete and Discard in the editor end in `closeEditor()`: the list is what is left, not a second one. */
    @Test
    fun closingTheEditorLeavesTheListItWasOpenedAbove() = runTest {
        val navigator = navigator()
        val people = AppPeopleNavigation(navigator)
        people.openPerson("p2")
        testScheduler.runCurrent()

        people.closeEditor(navigator.personEditor().opening)
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, PeopleRoute), navigator.backStack)
    }

    @Test
    fun addingThenClosingThenAddingAgainOpensAFreshEditor() = runTest {
        val navigator = navigator()
        val people = AppPeopleNavigation(navigator)

        people.addPerson()
        testScheduler.runCurrent()
        people.closeEditor(navigator.personEditor().opening)
        testScheduler.runCurrent()
        people.addPerson()
        testScheduler.runCurrent()

        // A new number: another screen, with its own state, not the one that just left (S1045).
        assertEquals(
            listOf(StartRoute, PeopleRoute, PersonEditorRoute(personId = null, opening = 1)),
            navigator.backStack,
        )
    }

    /** Owner, 2026-12-14: a second "Add person" while an editor is on top is ignored, even queued with the first. */
    @Test
    fun aSecondAddPersonWhileAnEditorIsOnTopIsIgnored() = runTest {
        val navigator = navigator()
        val people = AppPeopleNavigation(navigator)

        people.addPerson()
        people.addPerson()
        testScheduler.runCurrent()
        people.addPerson()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, PeopleRoute, PersonEditorRoute(personId = null)), navigator.backStack)
    }

    @Test
    fun addPersonOverAnOpenPersonsEditorIsIgnoredToo() = runTest {
        val navigator = navigator()
        val people = AppPeopleNavigation(navigator)
        people.openPerson("p1")
        testScheduler.runCurrent()

        people.addPerson()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, PeopleRoute, PersonEditorRoute(personId = "p1")), navigator.backStack)
    }

    /** S641, extending S632: a second tap on a person while an editor is on top is ignored, even queued with it. */
    @Test
    fun aSecondOpenPersonWhileAnEditorIsOnTopIsIgnored() = runTest {
        val navigator = navigator()
        val people = AppPeopleNavigation(navigator)

        people.openPerson("p1")
        people.openPerson("p1")
        testScheduler.runCurrent()
        people.openPerson("p2")
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, PeopleRoute, PersonEditorRoute(personId = "p1")), navigator.backStack)
    }

    @Test
    fun openPersonOverAnAddedPersonsEditorIsIgnoredToo() = runTest {
        val navigator = navigator()
        val people = AppPeopleNavigation(navigator)
        people.addPerson()
        testScheduler.runCurrent()

        people.openPerson("p1")
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, PeopleRoute, PersonEditorRoute(personId = null)), navigator.backStack)
    }

    /** NAV-06: two closes queued before the main dispatcher runs close the editor only, never the list under it. */
    @Test
    fun twoClosesOfTheEditorQueuedTogetherLeaveTheList() = runTest {
        val navigator = navigator()
        val people = AppPeopleNavigation(navigator)
        people.addPerson()
        testScheduler.runCurrent()

        people.closeEditor(navigator.personEditor().opening)
        people.closeEditor(navigator.personEditor().opening)
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, PeopleRoute), navigator.backStack)
    }

    /** NAV-06: the list's back is the list's alone, so it never closes an editor above it. */
    @Test
    fun theListsBackNeverClosesAnEditorAbove() = runTest {
        val navigator = navigator()
        val people = AppPeopleNavigation(navigator)
        people.addPerson()
        testScheduler.runCurrent()

        people.back()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, PeopleRoute, PersonEditorRoute(personId = null)), navigator.backStack)
    }

    /** A navigator showing the start screen with the person switcher open over it (C3). */
    private fun TestScope.switcherOpen() = AppNavigator(TestAppDispatchers(testScheduler)).apply {
        openPersonSwitcher()
        testScheduler.runCurrent()
    }

    @Test
    fun openPersonSwitcherOpensItOverTheShownScreen() = runTest {
        val navigator = switcherOpen()

        assertEquals(listOf(StartRoute, PersonSwitcherRoute), navigator.backStack)
    }

    /** A second tap on the opener, even queued with the first, opens no second switcher. */
    @Test
    fun aSecondOpenWhileTheSwitcherIsOnTopIsIgnored() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))

        navigator.openPersonSwitcher()
        navigator.openPersonSwitcher()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, PersonSwitcherRoute), navigator.backStack)
    }

    @Test
    fun closeSwitcherLeavesTheScreenItWasOpenedOver() = runTest {
        val navigator = switcherOpen()

        AppPeopleNavigation(navigator).closeSwitcher()
        testScheduler.runCurrent()

        assertEquals(listOf<NavKey>(StartRoute), navigator.backStack)
    }

    /** NAV-06: two closes queued together, a tap and a back, close the switcher only, never the screen under it. */
    @Test
    fun twoClosesOfTheSwitcherQueuedTogetherLeaveTheScreenBelow() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        navigator.navigate(PeopleRoute)
        navigator.openPersonSwitcher()
        testScheduler.runCurrent()
        val people = AppPeopleNavigation(navigator)

        people.closeSwitcher()
        people.closeSwitcher()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, PeopleRoute), navigator.backStack)
    }

    /** NAV-06: the switcher's close is the switcher's alone, so it never closes another screen. */
    @Test
    fun closeSwitcherWithAnotherScreenOnTopPopsNothing() = runTest {
        val navigator = navigator()

        AppPeopleNavigation(navigator).closeSwitcher()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, PeopleRoute), navigator.backStack)
    }

    /** Owner, 2026-12-17: the switcher closes and the new person's editor takes its place, so Back returns below. */
    @Test
    fun addPersonFromTheSwitcherPutsTheEditorInItsPlace() = runTest {
        val navigator = switcherOpen()
        val people = AppPeopleNavigation(navigator)

        people.addPersonFromSwitcher()
        testScheduler.runCurrent()
        assertEquals(listOf(StartRoute, PersonEditorRoute(personId = null)), navigator.backStack)

        people.closeEditor(navigator.personEditor().opening)
        testScheduler.runCurrent()
        assertEquals(listOf<NavKey>(StartRoute), navigator.backStack)
    }

    /** Owner, 2026-12-14 (S632), for the switcher too: a second "Add person" queued with the first opens one editor. */
    @Test
    fun aSecondAddPersonFromTheSwitcherQueuedWithTheFirstOpensOneEditor() = runTest {
        val navigator = switcherOpen()
        val people = AppPeopleNavigation(navigator)

        people.addPersonFromSwitcher()
        people.addPersonFromSwitcher()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, PersonEditorRoute(personId = null)), navigator.backStack)
    }
}

/** The last person editor in the stacks, as the editor names its own route when it leaves. */
private fun AppNavigator.personEditor(): PersonEditorRoute = backStack.filterIsInstance<PersonEditorRoute>().last()
