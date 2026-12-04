package com.raddware.flaremap.feature.demo.impl.list

import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * The proof slice's list screen (plan, C34): sample items, each opening its detail. [notice] is a message shown while
 * the list stays, cleared only by an intent (ADR 0010, decision 2; MVI-10). [openItemId] is the item whose detail is
 * open above the list, observed from navigation; the screen highlights it only beside the detail (ADR 0010, decision
 * 1; UI-09).
 */
internal data class DemoListState(
    val phase: ScreenPhase = ScreenPhase.Loading,
    val items: List<DemoItem> = emptyList(),
    val notice: DemoListNotice? = null,
    val openItemId: String? = null,
)

/**
 * What the list tells the user while it stays; a newer notice replaces an older one. Each carries an action, so it is
 * State, not an Effect (MVI-10); the toast library draws it once it exists.
 */
internal sealed interface DemoListNotice {
    /** A tapped row's item no longer exists (E4, "This item was removed", "Reload", which is `Retry`). */
    data object ItemGone : DemoListNotice

    /** Loading again failed while items are shown, which stay (E5, "Items did not update", "Try again"; MVI-02). */
    data object RefreshFailed : DemoListNotice
}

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
    /** A start intent: loads the items. */
    data object Load : DemoListIntent

    /** A start intent: follows which item's detail is open. */
    data object ObserveOpenItem : DemoListIntent

    /**
     * Clears the notice, then loads the items again: "Try again", the empty list's "Reload" (L3) and the notices'
     * actions.
     */
    data object Retry : DemoListIntent

    /** Opens the detail of the item with [id]. */
    data class Open(val id: String) : DemoListIntent

    /** Closes the notice. */
    data object DismissNotice : DemoListIntent
}

internal sealed interface DemoListPartial {
    data object Loading : DemoListPartial

    data class Loaded(val items: List<DemoItem>) : DemoListPartial

    /** The load failed; with items shown the Reducer makes it the refresh notice instead (E5). */
    data class Failed(val error: ScreenError) : DemoListPartial

    /** An item that is no longer in the list was opened (E4). */
    data object ItemGone : DemoListPartial

    data object NoticeCleared : DemoListPartial

    data class OpenItemChanged(val id: String?) : DemoListPartial
}
