package com.raddware.flaremap

import com.raddware.flaremap.feature.sleep.api.SleepNavigation
import org.koin.core.annotation.Single

/** Where this feature's wishes lead; Koin binds it to [SleepNavigation] (NAV-02, ADR 0005). */
@Single
internal class AppSleepNavigation : SleepNavigation
