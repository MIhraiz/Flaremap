package com.raddware.flaremap.feature.settings.impl.trackers

import com.raddware.flaremap.core.data.trackers.TrackerKey
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameterProvider
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * Trackers' frames (UI-07): the five trackers with Stress and Water on first (the primary state, `trackers-content`),
 * then a switch kept after a failed save, all off, loading, its own failure (`trackers-error`) and the unknown
 * failure. The person's name is one the user wrote, so [language] changes nothing here.
 */
internal class TrackersPreviewProvider : ThemedPreviewParameterProvider<TrackersState>() {
    override fun parameters(language: AppLanguage): Set<TrackersState> {
        val sam = TrackersPerson("sam", "Sam")
        val content = TrackersState(
            phase = ScreenPhase.Content(),
            person = sam,
            trackers = TrackerKey.entries,
            enabled = setOf(TrackerKey.Stress, TrackerKey.Water),
        )
        return setOf(
            content,
            content.copy(enabled = emptySet()),
            content.copy(kept = keptOf(TrackerChange(sam.id, TrackerKey.Exercise, on = true))),
            TrackersState(phase = ScreenPhase.Loading),
            TrackersState(phase = ScreenPhase.Error(TrackersFailure.DidNotLoad)),
            TrackersState(phase = ScreenPhase.Error(ScreenError.Unexpected)),
        )
    }
}
