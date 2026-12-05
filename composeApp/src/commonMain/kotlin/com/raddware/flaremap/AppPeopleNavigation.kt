package com.raddware.flaremap

import com.raddware.flaremap.feature.people.api.PeopleNavigation
import org.koin.core.annotation.Single

/** Where this feature's wishes lead; Koin binds it to [PeopleNavigation] (NAV-02, ADR 0005). */
@Single
internal class AppPeopleNavigation : PeopleNavigation
