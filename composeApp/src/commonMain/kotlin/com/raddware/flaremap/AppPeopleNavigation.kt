package com.raddware.flaremap

import com.raddware.flaremap.feature.people.api.PeopleNavigation
import com.raddware.flaremap.feature.people.api.PeopleRoute
import com.raddware.flaremap.feature.people.api.PersonEditorRoute
import org.koin.core.annotation.Single

/**
 * Where this feature's wishes lead; Koin binds it to [PeopleNavigation] (NAV-02, ADR 0005). Each way out pops only its
 * own screen's route, so a second leave queued before the first ran pops nothing more (NAV-06).
 */
@Single
internal class AppPeopleNavigation(private val navigator: AppNavigator) : PeopleNavigation {
    /** A second tap while an editor is already on top does nothing, as [addPerson] does (S641, extending S632). */
    override fun openPerson(personId: String) {
        navigator.navigateUnlessOnTop(PersonEditorRoute(personId)) { it is PersonEditorRoute }
    }

    /** A second tap while an editor is already on top does nothing, as `openCheckIn` does (owner, 2026-12-14). */
    override fun addPerson() {
        navigator.navigateUnlessOnTop(PersonEditorRoute()) { it is PersonEditorRoute }
    }

    override fun closeEditor() {
        navigator.goBackFrom { it is PersonEditorRoute }
    }

    override fun back() {
        navigator.goBackFrom { it is PeopleRoute }
    }
}
