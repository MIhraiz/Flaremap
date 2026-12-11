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
    override fun parameters(language: AppLanguage): Set<DemoDetailState> = setOf(
        DemoDetailState(itemId = "1", phase = ScreenPhase.Content(), detail = PREVIEW_DETAIL),
        DemoDetailState(itemId = "1", phase = ScreenPhase.Loading),
        DemoDetailState(itemId = "4", phase = ScreenPhase.Empty, detail = PREVIEW_EMPTY),
        DemoDetailState(itemId = "1", phase = ScreenPhase.Error(DemoDetailFailure.DidNotLoad)),
        DemoDetailState(itemId = "1", phase = ScreenPhase.Error(DemoDetailFailure.Removed)),
        DemoDetailState(itemId = "1", phase = ScreenPhase.Error(ScreenError.Unexpected)),
        DemoDetailState(itemId = "1", phase = ScreenPhase.Content(isRefreshing = true), detail = PREVIEW_DETAIL),
    )
}

/** Sample names and text are data, not strings (proof slice review d7). */
private val PREVIEW_DETAIL = DemoDetail(
    id = "1",
    title = "Amber sample",
    note = "A short line of sample text, long enough here to wrap onto a second line inside the card.",
)

private val PREVIEW_EMPTY = DemoDetail(id = "4", title = "Dune sample", note = "")
