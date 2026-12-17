package com.raddware.flaremap.feature.people.impl.switcher

import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.people.impl.NoticeEntry

/**
 * The person switcher (SPEC A1, C3; design 03, `switcher-content`, `-one`, `-loading`, `-error`): the people the user
 * may see, each with today's status, the active one marked, and "Add person" last (owner, 2026-12-17). A tap on a
 * person makes them active and closes the switcher, so switching takes two taps with the opener (A1 done-when). Hidden
 * people are not in [people] and leave no hint (03-b13). [notices] are messages shown while the switcher stays, each
 * numbered by the Reducer and removed by naming that number, because two can arrive together (MVI-10).
 */
internal data class PersonSwitcherState(
    val phase: ScreenPhase = ScreenPhase.Loading,
    val people: List<SwitcherRow> = emptyList(),
    val notices: List<NoticeEntry<PersonSwitcherNotice>> = emptyList(),
    val noticeCount: Int = 0,
)

/**
 * One person as the switcher shows them: the avatar from [name], [accent] and [shape], the name, [today]'s status
 * and, for the [active] person, the ring and the check (03-a1, A11Y-04).
 */
internal data class SwitcherRow(
    val id: String,
    val name: String,
    val accent: Accent,
    val shape: IdentityShape,
    val active: Boolean,
    val today: TodayStatus,
)

/**
 * Today's status dot of a person (03-b6): "Logged today" with at least one check-in dated today for them, "Not yet
 * today" otherwise; no severity or flare. [Unknown] when their check-ins did not load: no dot is drawn (owner,
 * 2026-12-17), so a failure never reads as "Not yet today".
 */
internal enum class TodayStatus { Logged, NotYet, Unknown }

/** What the switcher tells the user while it stays. It is State, not an Effect (MVI-10). */
internal sealed interface PersonSwitcherNotice {
    /** The people stopped loading while they are shown, and they stay (MVI-02). */
    data object RefreshFailed : PersonSwitcherNotice

    /** Today's check-ins did not load: the people show without dots (owner, 2026-12-17). */
    data object TodayDidNotLoad : PersonSwitcherNotice

    /** Making [personId] the active person failed; the switcher stays and nobody changed. */
    data class SwitchFailed(val personId: String) : PersonSwitcherNotice
}

/**
 * The switcher's own failures (UI-16), each worded by its error slot. A failure the code has no kind for stays
 * `ScreenError.Unexpected`.
 */
internal sealed interface PersonSwitcherFailure : ScreenError.Specific {
    /** The people did not load and nothing is shown ("Couldn't load people", "Try again"; S675). */
    data object DidNotLoad : PersonSwitcherFailure
}

internal sealed interface PersonSwitcherIntent {
    /** A start intent: observes the people, the active person and today's check-ins. */
    data object Load : PersonSwitcherIntent

    /** Observes everything again: "Try again" of the error and of the notices that load. */
    data object Retry : PersonSwitcherIntent

    /** A tap on the person with [id]: makes them active, then closes the switcher. */
    data class Switch(val id: String) : PersonSwitcherIntent

    /** "Add person": the switcher closes and the editor for a new person takes its place (owner, 2026-12-17). */
    data object AddPerson : PersonSwitcherIntent

    /** Any back: the system Back, Escape, a scrim tap, a drag or a tap outside the menu. */
    data object Close : PersonSwitcherIntent

    /** Removes the notice numbered [id], one the screen has sent: the other notices stay. */
    data class DismissNotice(val id: Int) : PersonSwitcherIntent
}

internal sealed interface PersonSwitcherPartial {
    data object Loading : PersonSwitcherPartial

    data class Loaded(val people: List<SwitcherRow>) : PersonSwitcherPartial

    /** The people did not load; with people shown the Reducer makes it the refresh notice instead (MVI-02). */
    data class Failed(val error: ScreenError) : PersonSwitcherPartial

    /** Today's check-ins stopped loading; told once each time they go from loaded to failed. */
    data object TodayFailed : PersonSwitcherPartial

    /** Making [personId] the active person failed. */
    data class SwitchFailed(val personId: String) : PersonSwitcherPartial

    data class NoticeCleared(val id: Int) : PersonSwitcherPartial
}
