package com.raddware.flaremap

import com.raddware.flaremap.feature.checkin.api.CheckInNavigation
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import com.raddware.flaremap.feature.illnesses.api.AddIllnessRoute
import org.koin.core.annotation.Single

/** Where this feature's wishes lead; Koin binds it to [CheckInNavigation] (NAV-02, ADR 0005). */
@Single
internal class AppCheckInNavigation(private val navigator: AppNavigator) : CheckInNavigation {
    override fun addIllness() {
        navigator.navigateUnlessOnTop(AddIllnessRoute) { it is AddIllnessRoute }
    }

    /** Covered, or in a destination that is not shown, it leaves once it is on top of its stack (ADR 0004, S1042). */
    override fun closeCheckIn(opening: Int) {
        navigator.goBackFrom(
            leaving = { it is CheckInRoute && it.opening == opening },
            alsoLeaving = { false },
            waitsIfCovered = true,
        )
    }
}
