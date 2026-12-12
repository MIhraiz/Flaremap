package com.raddware.flaremap.feature.people.impl.list

import com.raddware.flaremap.core.designsystem.ThemedPreviewParameterProvider
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.people.impl.peopleStrings

/**
 * The list's frames (UI-07): several people first (the primary state), then one person, loading, its own failure, the
 * unknown failure and nobody (the default empty slot).
 */
internal class PeopleListPreviewProvider : ThemedPreviewParameterProvider<PeopleListState>() {
    override fun parameters(language: AppLanguage): Set<PeopleListState> {
        val samples = peopleStrings(language).samples
        val people = listOf(
            PersonRow("p1", samples.firstName, Accent.Blue, IdentityShape.Square),
            PersonRow("p2", samples.secondName, Accent.Rose, IdentityShape.Arch),
            PersonRow("p3", samples.thirdName, Accent.Olive, IdentityShape.Pill),
        )
        return setOf(
            PeopleListState(phase = ScreenPhase.Content(), people = people),
            PeopleListState(phase = ScreenPhase.Content(), people = people.take(1)),
            PeopleListState(phase = ScreenPhase.Loading),
            PeopleListState(phase = ScreenPhase.Error(PeopleListFailure.DidNotLoad)),
            PeopleListState(phase = ScreenPhase.Error(ScreenError.Unexpected)),
            PeopleListState(phase = ScreenPhase.Empty),
        )
    }
}
