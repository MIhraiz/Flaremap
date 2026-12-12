package com.raddware.flaremap.feature.demo.impl.list

import com.raddware.flaremap.core.designsystem.ThemedPreviewParameterProvider
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * The list's frames (UI-07): content first, then loading, empty, its own failure (E1), the unknown failure (E6) and
 * refreshing. The selected row cannot show here, because a preview is not beside a detail (ADR 0010, decision 1).
 */
internal class DemoListPreviewProvider : ThemedPreviewParameterProvider<DemoListState>() {
    override fun parameters(language: AppLanguage): Set<DemoListState> {
        val items = sampleDemoItems(language).take(PREVIEW_ITEM_COUNT)
        return setOf(
            DemoListState(phase = ScreenPhase.Content(), items = items),
            DemoListState(phase = ScreenPhase.Loading),
            DemoListState(phase = ScreenPhase.Empty),
            DemoListState(phase = ScreenPhase.Error(DemoListFailure.DidNotLoad)),
            DemoListState(phase = ScreenPhase.Error(ScreenError.Unexpected)),
            DemoListState(phase = ScreenPhase.Content(isRefreshing = true), items = items),
        )
    }
}

/** The first four sample items; the fifth adds nothing to a frame. */
private const val PREVIEW_ITEM_COUNT = 4
