package com.raddware.flaremap.feature.demodetail.impl

import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase

/** The proof slice's detail screen of the sample item [itemId] (plan, C34). */
internal data class DemoDetailState(
    val itemId: String,
    val phase: ScreenPhase = ScreenPhase.Loading,
    val detail: DemoDetail? = null,
)

/** One sample item, as its detail shows it. */
internal data class DemoDetail(val id: String, val title: String, val note: String)

/**
 * The detail's own failures (ADR 0010, decision 2; UI-16), each worded by the detail's error slot. A failure the code
 * has no kind for stays `ScreenError.Unexpected` (E6).
 */
internal sealed interface DemoDetailFailure : ScreenError.Specific {
    /** The detail did not load and nothing is shown (E2, "Item did not load", "Try again"). */
    data object DidNotLoad : DemoDetailFailure

    /** There is no item with the State's id (E3, "This item was removed", "Back"). */
    data object Removed : DemoDetailFailure
}

internal sealed interface DemoDetailIntent {
    /** The start intent: loads the detail of the State's item. */
    data object Load : DemoDetailIntent

    /** Loads it again after a failure. */
    data object Retry : DemoDetailIntent

    /** Leaves the detail. */
    data object Back : DemoDetailIntent
}

internal sealed interface DemoDetailPartial {
    data object Loading : DemoDetailPartial

    /** The item was found; with a blank note it has no text, which is the empty state (L2). */
    data class Loaded(val detail: DemoDetail) : DemoDetailPartial

    data class Failed(val error: ScreenError) : DemoDetailPartial
}

internal sealed interface DemoDetailEffect {
    /** Loading again failed while the detail was shown, which stays; safe to lose (MVI-02, MVI-10). */
    data object LoadFailed : DemoDetailEffect
}
