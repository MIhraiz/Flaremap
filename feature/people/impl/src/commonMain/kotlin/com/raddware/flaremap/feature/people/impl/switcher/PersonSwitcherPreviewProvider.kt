package com.raddware.flaremap.feature.people.impl.switcher

import com.raddware.flaremap.core.designsystem.ThemedPreviewParameterProvider
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.people.impl.peopleStrings

/**
 * The switcher's frames (UI-07), as the sheet, the way a preview shows an entry alone: several people first (the
 * primary state: the active one logged today, one not yet, one whose day did not load), then one person, loading, its
 * own failure, the unknown failure and nobody (the default empty slot, as the people list has; "Me" is never hidden, so
 * it shows only if the people were deleted under it).
 */
internal class PersonSwitcherPreviewProvider : ThemedPreviewParameterProvider<PersonSwitcherState>() {
    override fun parameters(language: AppLanguage): Set<PersonSwitcherState> {
        val samples = peopleStrings(language).samples
        val people = listOf(
            SwitcherRow("p1", samples.firstName, Accent.Blue, IdentityShape.Diamond, true, TodayStatus.Logged),
            SwitcherRow("p2", samples.secondName, Accent.Rose, IdentityShape.Arch, false, TodayStatus.NotYet),
            SwitcherRow("p3", samples.thirdName, Accent.Olive, IdentityShape.Pill, false, TodayStatus.Unknown),
        )
        return setOf(
            PersonSwitcherState(phase = ScreenPhase.Content(), people = people),
            PersonSwitcherState(phase = ScreenPhase.Content(), people = people.take(1)),
            PersonSwitcherState(phase = ScreenPhase.Loading),
            PersonSwitcherState(phase = ScreenPhase.Error(PersonSwitcherFailure.DidNotLoad)),
            PersonSwitcherState(phase = ScreenPhase.Error(ScreenError.Unexpected)),
            PersonSwitcherState(phase = ScreenPhase.Empty),
        )
    }
}
