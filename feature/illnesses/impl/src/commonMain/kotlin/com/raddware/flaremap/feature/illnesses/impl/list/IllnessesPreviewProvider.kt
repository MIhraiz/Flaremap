package com.raddware.flaremap.feature.illnesses.impl.list

import com.raddware.flaremap.core.designsystem.ThemedPreviewParameterProvider
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.illnesses.impl.illnessesStrings

/**
 * The list's frames (UI-07): content with an archived illness first, then loading, empty, its own failure, the unknown
 * failure, refreshing and the day-changed dialog. The selected card cannot show here, because a preview is not beside
 * a detail (ADR 0010, decision 1).
 */
internal class IllnessesPreviewProvider : ThemedPreviewParameterProvider<IllnessesState>() {
    override fun parameters(language: AppLanguage): Set<IllnessesState> {
        val samples = illnessesStrings(language).samples
        val active = listOf(
            IllnessRow("1", samples.eczema, Accent.Olive, IdentityShape.Arch, TodayValue.Level(PREVIEW_LEVEL)),
            IllnessRow("2", samples.migraine, Accent.Violet, IdentityShape.Pill, TodayValue.Band(PREVIEW_BAND)),
            IllnessRow("3", samples.asthma, Accent.Blue, IdentityShape.Square, TodayValue.NoEntry),
        )
        val archived = listOf(
            IllnessRow("4", samples.asthma, Accent.Rose, IdentityShape.Square, TodayValue.NoEntry),
        )
        val content = IllnessesState(phase = ScreenPhase.Content(), active = active, archived = archived)
        return setOf(
            content,
            IllnessesState(phase = ScreenPhase.Loading),
            IllnessesState(phase = ScreenPhase.Empty),
            IllnessesState(phase = ScreenPhase.Error(IllnessesFailure.DidNotLoad)),
            IllnessesState(phase = ScreenPhase.Error(ScreenError.Unexpected)),
            content.copy(phase = ScreenPhase.Content(isRefreshing = true)),
            content.copy(dayChanged = true),
        )
    }
}

private const val PREVIEW_LEVEL = 3
private const val PREVIEW_BAND = 7
