package com.raddware.flaremap

import com.raddware.flaremap.feature.checkin.api.CheckInNavigation
import org.koin.core.annotation.Single

/** Where this feature's wishes lead; Koin binds it to [CheckInNavigation] (NAV-02, ADR 0005). */
@Single
internal class AppCheckInNavigation : CheckInNavigation
