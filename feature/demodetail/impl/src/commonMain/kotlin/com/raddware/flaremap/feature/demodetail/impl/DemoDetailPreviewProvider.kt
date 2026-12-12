package com.raddware.flaremap.feature.demodetail.impl

import com.raddware.flaremap.core.designsystem.ThemedPreviewParameterProvider
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * The detail's frames (UI-07): content first, then loading, empty (an item with no text), its own failures (E2, E3),
 * the unknown failure (E6) and refreshing.
 */
internal class DemoDetailPreviewProvider : ThemedPreviewParameterProvider<DemoDetailState>() {
    override fun parameters(language: AppLanguage): Set<DemoDetailState> {
        val samples = sampleDemoDetails(language)
        val detail = samples.first().copy(note = demoDetailStrings(language).samples.previewNote)
        return setOf(
            DemoDetailState(itemId = "1", phase = ScreenPhase.Content(), detail = detail),
            DemoDetailState(itemId = "1", phase = ScreenPhase.Loading),
            DemoDetailState(itemId = "4", phase = ScreenPhase.Empty, detail = samples[DUNE_INDEX]),
            DemoDetailState(itemId = "1", phase = ScreenPhase.Error(DemoDetailFailure.DidNotLoad)),
            DemoDetailState(itemId = "1", phase = ScreenPhase.Error(DemoDetailFailure.Removed)),
            DemoDetailState(itemId = "1", phase = ScreenPhase.Error(ScreenError.Unexpected)),
            DemoDetailState(itemId = "1", phase = ScreenPhase.Content(isRefreshing = true), detail = detail),
        )
    }
}

/** Dune sample, the item with no text, in the sample list. */
private const val DUNE_INDEX = 3
