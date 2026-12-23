package com.raddware.flaremap

import com.raddware.flaremap.feature.people.api.PeopleNavigation
import com.raddware.flaremap.feature.people.api.PeopleRoute
import com.raddware.flaremap.feature.people.api.PersonEditorRoute
import com.raddware.flaremap.feature.people.api.PersonSwitcherRoute
import org.koin.core.annotation.Single

/**
 * Where this feature's wishes lead; Koin binds it to [PeopleNavigation] (NAV-02, ADR 0005). Each way out pops only its
 * own screen's route, so a second leave queued before the first ran pops nothing more (NAV-06).
 */
@Single
internal class AppPeopleNavigation(private val navigator: AppNavigator) : PeopleNavigation {
    private val openings = EditorOpenings(navigator) { (it as? PersonEditorRoute)?.opening }

    /** A second tap while an editor is already on top does nothing, as [addPerson] does (S641, extending S632). */
    override fun openPerson(personId: String) {
        navigator.navigateUnlessOnTop(PersonEditorRoute(personId, openings.next())) { it is PersonEditorRoute }
    }

    /** A second tap while an editor is already on top does nothing, as `openCheckIn` does (owner, 2026-12-14). */
    override fun addPerson() {
        navigator.navigateUnlessOnTop(PersonEditorRoute(opening = openings.next())) { it is PersonEditorRoute }
    }

    /**
     * Only the editor numbered [opening] leaves. Covered by the check-in pane, as after a save beside it, it leaves
     * once that closes, and it is not in the saved stacks meanwhile (ADR 0004, addendum of 2026-12-22; S1043).
     */
    override fun closeEditor(opening: Int) {
        navigator.goBackFrom(
            leaving = { it is PersonEditorRoute && it.opening == opening },
            alsoLeaving = { false },
            waitsIfCovered = true,
        )
    }

    override fun back() {
        navigator.goBackFrom { it is PeopleRoute }
    }

    /**
     * The editor replaces the switcher when it is on top; otherwise it is pushed, as [addPerson] does, and nothing
     * happens while an editor is already on top, so a second tap queued with the first opens one editor (S632, S681).
     */
    override fun addPersonFromSwitcher() {
        val route = PersonEditorRoute(opening = openings.next())
        navigator.navigateReplacing(route, unlessOnTop = { it is PersonEditorRoute }) {
            it is PersonSwitcherRoute
        }
    }

    override fun closeSwitcher() {
        navigator.goBackFrom { it is PersonSwitcherRoute }
    }
}

/**
 * Opens the person switcher (C3) over the shown screen; nothing when it, or Settings, is already on top, so a second
 * tap in Today's bar does nothing (S973). Its opener is the avatar in Today's top bar ([AppTodayNavigation], S676). An
 * extension, as `goBackFrom` is, because [AppNavigator] is at detekt's limit of 11 functions (S640).
 */
internal fun AppNavigator.openPersonSwitcher() {
    navigateUnlessOnTop(PersonSwitcherRoute, ::isOpenedFromTodaysBar)
}
