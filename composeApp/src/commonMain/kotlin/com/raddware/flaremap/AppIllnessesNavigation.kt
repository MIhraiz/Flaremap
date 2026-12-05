package com.raddware.flaremap

import com.raddware.flaremap.feature.illnesses.api.IllnessesNavigation
import org.koin.core.annotation.Single

/** Where this feature's wishes lead; Koin binds it to [IllnessesNavigation] (NAV-02, ADR 0005). */
@Single
internal class AppIllnessesNavigation : IllnessesNavigation
