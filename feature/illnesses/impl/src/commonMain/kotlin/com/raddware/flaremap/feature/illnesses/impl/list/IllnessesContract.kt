package com.raddware.flaremap.feature.illnesses.impl.list

import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * The Illnesses list (SPEC A2; illness profiles design, `HANDOFF.md` section 2): the active person's illnesses in
 * their order, each with today's value, then the archived ones under their own heading (04-b4). [notice] is a message
 * the entry sends as a toast and then clears with an intent (ADR 0010, decision 2; MVI-10). [openIllnessId] is the
 * illness whose detail is open above the list, observed from navigation; the screen highlights it only beside the
 * detail (ADR 0010, decision 1; UI-09). [day] is the local day the rows are for; [dayChanged] is raised when the rows
 * move to another day while the list stays, and shows the day-changed dialog until it is closed (owner, 2026-12-13).
 */
internal data class IllnessesState(
    val phase: ScreenPhase = ScreenPhase.Loading,
    val active: List<IllnessRow> = emptyList(),
    val archived: List<IllnessRow> = emptyList(),
    val notice: IllnessesNotice? = null,
    val openIllnessId: String? = null,
    val day: Long? = null,
    val dayChanged: Boolean = false,
)

/** One illness as the list shows it: its name, accent and identity shape as the user made them, and [today]. */
internal data class IllnessRow(
    val id: String,
    val name: String,
    val accent: Accent,
    val shape: IdentityShape,
    val today: TodayValue,
)

/**
 * Today's value of an illness: the reading of its first required scale metric that is not retired in today's entry,
 * as Illness detail's header shows it (owner, 2026-12-12, "Same as detail").
 */
internal sealed interface TodayValue {
    /** No entry today: "No entry yet" and a dash. */
    data object NoEntry : TodayValue

    /** An entry today without a value of that metric, or an illness without such a metric: "Today" and a dash. */
    data object NoValue : TodayValue

    /** A value 0 to 10: "Today" and the number. */
    data class Level(val value: Int) : TodayValue

    /** A band entry (11-b1), stored as its lower value: "Today" and the band, such as "7–8". */
    data class Band(val lower: Int) : TodayValue {
        val upper: Int get() = lower + 1
    }
}

/**
 * What the list tells the user while it stays; a newer notice replaces an older one. Each carries an action, so it is
 * State, not an Effect (MVI-10); the entry sends it as a toast, then clears it (owner, 2026-12-13).
 */
internal sealed interface IllnessesNotice {
    /** A tapped illness is no longer in the list ("This illness was removed", "Reload", which is `Retry`). */
    data object IllnessGone : IllnessesNotice

    /** Loading again failed while illnesses are shown, which stay ("Illnesses did not update", "Try again"; MVI-02). */
    data object RefreshFailed : IllnessesNotice
}

/**
 * The list's own failures (ADR 0010, decision 2; UI-16), each worded by the list's error slot. A failure the code has
 * no kind for stays `ScreenError.Unexpected`.
 */
internal sealed interface IllnessesFailure : ScreenError.Specific {
    /** The illnesses did not load and nothing is shown ("Illnesses did not load", "Try again"). */
    data object DidNotLoad : IllnessesFailure
}

internal sealed interface IllnessesIntent {
    /** A start intent: loads the illnesses and today's values. */
    data object Load : IllnessesIntent

    /** A start intent: follows which illness's detail is open. */
    data object ObserveOpenIllness : IllnessesIntent

    /** Clears the notice, then loads again: "Try again", and the notices' actions. */
    data object Retry : IllnessesIntent

    /** Opens the illness with [id]: its detail when active, the read-only editor when archived. */
    data class Open(val id: String) : IllnessesIntent

    /** "Add illness". */
    data object Add : IllnessesIntent

    /** Clears the notice once its toast is sent. */
    data object DismissNotice : IllnessesIntent

    /** Closes the day-changed dialog. */
    data object CloseDayChanged : IllnessesIntent
}

internal sealed interface IllnessesPartial {
    data object Loading : IllnessesPartial

    /** The rows for local [day]. */
    data class Loaded(val active: List<IllnessRow>, val archived: List<IllnessRow>, val day: Long) : IllnessesPartial

    /** The load failed; with illnesses shown the Reducer makes it the refresh notice instead (MVI-02). */
    data class Failed(val error: ScreenError) : IllnessesPartial

    /** An illness that is no longer in the list was opened. */
    data object IllnessGone : IllnessesPartial

    data object NoticeCleared : IllnessesPartial

    data class OpenIllnessChanged(val id: String?) : IllnessesPartial

    data object DayChangedClosed : IllnessesPartial
}
