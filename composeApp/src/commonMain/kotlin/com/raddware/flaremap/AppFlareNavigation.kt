package com.raddware.flaremap

import com.raddware.flaremap.feature.flare.api.FlareNavigation
import org.koin.core.annotation.Single

/** Where this feature's wishes lead; Koin binds it to [FlareNavigation] (NAV-02, ADR 0005). */
@Single
internal class AppFlareNavigation : FlareNavigation
