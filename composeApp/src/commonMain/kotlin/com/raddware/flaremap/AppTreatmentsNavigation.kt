package com.raddware.flaremap

import com.raddware.flaremap.feature.treatments.api.TreatmentsNavigation
import org.koin.core.annotation.Single

/** Where this feature's wishes lead; Koin binds it to [TreatmentsNavigation] (NAV-02, ADR 0005). */
@Single
internal class AppTreatmentsNavigation : TreatmentsNavigation
