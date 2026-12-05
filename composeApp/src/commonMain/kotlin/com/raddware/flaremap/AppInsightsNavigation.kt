package com.raddware.flaremap

import com.raddware.flaremap.feature.insights.api.InsightsNavigation
import org.koin.core.annotation.Single

/** Where this feature's wishes lead; Koin binds it to [InsightsNavigation] (NAV-02, ADR 0005). */
@Single
internal class AppInsightsNavigation : InsightsNavigation
