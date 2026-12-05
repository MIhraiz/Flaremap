package com.raddware.flaremap

import com.raddware.flaremap.feature.today.api.TodayNavigation
import org.koin.core.annotation.Single

/** Where this feature's wishes lead; Koin binds it to [TodayNavigation] (NAV-02, ADR 0005). */
@Single
internal class AppTodayNavigation : TodayNavigation
