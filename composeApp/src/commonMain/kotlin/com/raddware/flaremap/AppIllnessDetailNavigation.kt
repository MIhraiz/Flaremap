package com.raddware.flaremap

import com.raddware.flaremap.feature.illnessdetail.api.IllnessDetailNavigation
import org.koin.core.annotation.Single

/** Where this feature's wishes lead; Koin binds it to [IllnessDetailNavigation] (NAV-02, ADR 0005). */
@Single
internal class AppIllnessDetailNavigation : IllnessDetailNavigation
