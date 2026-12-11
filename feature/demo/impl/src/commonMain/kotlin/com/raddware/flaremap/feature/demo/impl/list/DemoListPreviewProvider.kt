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
    override fun parameters(language: AppLanguage): Set<DemoListState> = setOf(
        DemoListState(phase = ScreenPhase.Content(), items = PREVIEW_ITEMS),
        DemoListState(phase = ScreenPhase.Loading),
        DemoListState(phase = ScreenPhase.Empty),
        DemoListState(phase = ScreenPhase.Error(DemoListFailure.DidNotLoad)),
        DemoListState(phase = ScreenPhase.Error(ScreenError.Unexpected)),
        DemoListState(phase = ScreenPhase.Content(isRefreshing = true), items = PREVIEW_ITEMS),
    )
}

/** Sample names are data, not strings (proof slice review d7); one item has no line. */
private val PREVIEW_ITEMS = listOf(
    DemoItem(id = "1", title = "Amber sample", line = "A short line of sample text"),
    DemoItem(id = "2", title = "Birch sample", line = "Bark peels in thin white sheets"),
    DemoItem(id = "3", title = "Cedar sample", line = "A sharp, dry scent of wood"),
    DemoItem(id = "4", title = "Dune sample", line = null),
)
