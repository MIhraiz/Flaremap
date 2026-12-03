package com.raddware.flaremap.feature.demo.impl.list

import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase

/** The proof slice's list screen (plan, C34): sample items, each opening its detail. */
internal data class DemoListState(
    val phase: ScreenPhase = ScreenPhase.Loading,
    val items: List<DemoItem> = emptyList(),
)

/** One sample item, as the list shows it: its name, and its one [line] of text, or `null` when it has none. */
internal data class DemoItem(val id: String, val title: String, val line: String?)

/**
 * The list's own failures (ADR 0010, decision 2; UI-16), each worded by the list's error slot. A failure the code has
 * no kind for stays `ScreenError.Unexpected` (E6).
 */
internal sealed interface DemoListFailure : ScreenError.Specific {
    /** The items did not load and nothing is shown (E1, "Items did not load", "Try again"). */
    data object DidNotLoad : DemoListFailure
}

internal sealed interface DemoListIntent {
    /** The start intent: loads the items. */
    data object Load : DemoListIntent

    /** Loads the items again after a failure. */
    data object Retry : DemoListIntent

    /** Opens the detail of the item with [id]. */
    data class Open(val id: String) : DemoListIntent
}

internal sealed interface DemoListPartial {
    data object Loading : DemoListPartial

    data class Loaded(val items: List<DemoItem>) : DemoListPartial

    data class Failed(val error: ScreenError) : DemoListPartial
}

internal sealed interface DemoListEffect {
    /** An item that is no longer in the list was opened; safe to lose (MVI-10). */
    data object ItemGone : DemoListEffect

    /** Loading again failed while items were shown, which stay; safe to lose (MVI-02, MVI-10). */
    data object LoadFailed : DemoListEffect
}
