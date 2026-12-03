package com.raddware.flaremap.feature.demodetail.impl

import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * The proof slice's detail screen of the sample item [itemId] (plan, C34). [notice] is a message shown while the
 * detail stays, cleared only by an intent (ADR 0010, decision 2; MVI-10).
 */
internal data class DemoDetailState(
    val itemId: String,
    val phase: ScreenPhase = ScreenPhase.Loading,
    val detail: DemoDetail? = null,
    val notice: DemoDetailNotice? = null,
)

/**
 * What the detail tells the user while it stays. It carries an action, so it is State, not an Effect (MVI-10); the
 * toast library draws it once it exists.
 */
internal sealed interface DemoDetailNotice {
    /** Loading again failed while the detail is shown, which stays (E5, "Item did not update", "Try again"; MVI-02). */
    data object RefreshFailed : DemoDetailNotice
}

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

    /** Clears the notice, then loads it again: "Try again" and the notice's action. */
    data object Retry : DemoDetailIntent

    /** Leaves the detail. */
    data object Back : DemoDetailIntent

    /** Closes the notice. */
    data object DismissNotice : DemoDetailIntent
}

internal sealed interface DemoDetailPartial {
    data object Loading : DemoDetailPartial

    /** The item was found; with a blank note it has no text, which is the empty state (L2). */
    data class Loaded(val detail: DemoDetail) : DemoDetailPartial

    /** The load failed; with the detail shown the Reducer makes it the refresh notice instead (E5), unless removed. */
    data class Failed(val error: ScreenError) : DemoDetailPartial

    data object NoticeCleared : DemoDetailPartial
}
