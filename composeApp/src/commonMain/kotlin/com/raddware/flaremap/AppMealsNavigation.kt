package com.raddware.flaremap

import com.raddware.flaremap.feature.meals.api.MealsNavigation
import org.koin.core.annotation.Single

/** Where this feature's wishes lead; Koin binds it to [MealsNavigation] (NAV-02, ADR 0005). */
@Single
internal class AppMealsNavigation : MealsNavigation
