package com.raddware.flaremap

import com.raddware.flaremap.feature.people.api.PeopleNavigation
import com.raddware.flaremap.feature.people.api.PersonEditorRoute
import org.koin.core.annotation.Single

/** Where this feature's wishes lead; Koin binds it to [PeopleNavigation] (NAV-02, ADR 0005). */
@Single
internal class AppPeopleNavigation(private val navigator: AppNavigator) : PeopleNavigation {
    override fun openPerson(personId: String) {
        navigator.navigate(PersonEditorRoute(personId))
    }

    override fun addPerson() {
        navigator.navigate(PersonEditorRoute())
    }

    override fun back() {
        navigator.goBack()
    }
}
