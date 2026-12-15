package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.people.api.PeopleRoute
import com.raddware.flaremap.feature.people.api.PersonEditorRoute
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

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

        people.closeEditor()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, PeopleRoute), navigator.backStack)
    }

    @Test
    fun addingThenClosingThenAddingAgainOpensAFreshEditor() = runTest {
        val navigator = navigator()
        val people = AppPeopleNavigation(navigator)

        people.addPerson()
        testScheduler.runCurrent()
        people.closeEditor()
        testScheduler.runCurrent()
        people.addPerson()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, PeopleRoute, PersonEditorRoute(personId = null)), navigator.backStack)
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

        people.closeEditor()
        people.closeEditor()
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
}
