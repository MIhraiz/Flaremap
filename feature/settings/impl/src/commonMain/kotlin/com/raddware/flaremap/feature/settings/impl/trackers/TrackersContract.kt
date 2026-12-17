package com.raddware.flaremap.feature.settings.impl.trackers

import com.raddware.flaremap.core.data.trackers.TrackerKey
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.toast.ToastHandle
import com.raddware.flaremap.feature.settings.impl.NoticeEntry
import com.raddware.flaremap.feature.settings.impl.appearance.UnsentToast

/**
 * Trackers (SPEC B4; design 05, `trackers-content`, `-loading`, `-error`; 05-b5): one switch for each tracker the app
 * offers, for the active [person]. Each switch saves at once and there is no Save button. [trackers] are the offered
 * trackers in the order of the definition file and [enabled] those switched on for [person].
 *
 * [kept] holds, for each switch whose save failed, the change and its toast: while that Error toast is open the switch
 * keeps the position the user chose, and when it closes the switch shows the stored position again (owner,
 * 2026-12-13, S520). A kept choice belongs to one person's tracker ([TrackerSlot]), so a failure for one person is
 * never shown on another's switch, and one switch's failure never ends another's keeping. The failure's toast is sent
 * by the Processor, not shown from State (ADR 0011, decision 8). [notices] are messages shown while the screen stays,
 * cleared only by an intent (ADR 0010, decision 2; MVI-10).
 */
internal data class TrackersState(
    val phase: ScreenPhase = ScreenPhase.Loading,
    val person: TrackersPerson? = null,
    val trackers: List<TrackerKey> = emptyList(),
    val enabled: Set<TrackerKey> = emptySet(),
    val kept: Map<TrackerSlot, KeptSwitch> = emptyMap(),
    val notices: List<NoticeEntry<TrackersNotice>> = emptyList(),
    val noticeCount: Int = 0,
) {
    /** The position [key]'s switch shows: the kept position of a failed save for the shown person, else the stored. */
    fun isShownOn(key: TrackerKey): Boolean {
        val shown = person?.let { kept[TrackerSlot(it.id, key)] }
        return shown?.change?.on ?: (key in enabled)
    }
}

/** The person whose trackers are shown: [name] heads the screen. */
internal data class TrackersPerson(val id: String, val name: String)

/** One person's tracker: what a kept choice and its failure belong to. */
internal data class TrackerSlot(val personId: String, val key: TrackerKey)

/**
 * One switch the user flips: [key] of [personId] set to [on]. It is the unit of a save, of its failure toast ("Stress
 * did not turn on") and of its "Try again" (S520). It names the person, so "Try again" after the active person has
 * changed still writes to the person it was made for.
 */
internal data class TrackerChange(val personId: String, val key: TrackerKey, val on: Boolean) {
    val slot: TrackerSlot get() = TrackerSlot(personId, key)
}

/** A failed change kept while its [toast] is open: only the end of that toast releases it. */
internal data class KeptSwitch(val change: TrackerChange, val toast: ToastHandle)

/** The [TrackersState.kept] map of one failed [change] with its [toast]. */
internal fun keptOf(change: TrackerChange, toast: ToastHandle = UnsentToast): Map<TrackerSlot, KeptSwitch> =
    mapOf(change.slot to KeptSwitch(change, toast))

/** What the stored switches say, as read: the shown [person], the offered [trackers] and those [enabled]. */
internal data class TrackersValues(
    val person: TrackersPerson,
    val trackers: List<TrackerKey>,
    val enabled: Set<TrackerKey>,
)

/**
 * What Trackers tells the user while it stays. A failed save has its toast sent by the Processor (ADR 0011, decision
 * 8, MVI-10); a save that threw has no Processor to send it, so it is a notice.
 */
internal sealed interface TrackersNotice {
    /** The trackers stopped loading while they are shown, and they stay (MVI-02). */
    data object RefreshFailed : TrackersNotice

    /** Saving [change] threw: the Error toast names it and offers "Try again". Nothing is kept for it. */
    data class DidNotSave(val change: TrackerChange) : TrackersNotice
}

/**
 * Trackers' own failures (UI-16), each worded by its error slot. A failure the code has no kind for stays
 * `ScreenError.Unexpected`.
 */
internal sealed interface TrackersFailure : ScreenError.Specific {
    /** The trackers did not load, or there is nobody to show them for: nothing is shown ("Couldn't load trackers"). */
    data object DidNotLoad : TrackersFailure
}

internal sealed interface TrackersIntent {
    /** A start intent: observes the active person's switches. */
    data object Load : TrackersIntent

    /** Clears the refresh notice, then observes the switches again: "Try again" on the load failure. */
    data object Retry : TrackersIntent

    /**
     * Saves [change]; also the failure toast's "Try again", which sends the same change again. A failed save sends
     * its toast and waits for its end on the Store's scope (ADR 0011, decision 8, S520).
     */
    data class Switch(val change: TrackerChange) : TrackersIntent

    /** Removes the notice numbered [id], one the screen has sent: the other notices stay. */
    data class DismissNotice(val id: Int) : TrackersIntent

    /** The top bar's Back. */
    data object Back : TrackersIntent
}

internal sealed interface TrackersPartial {
    data object Loading : TrackersPartial

    data class Loaded(val values: TrackersValues) : TrackersPartial

    /** The switches did not load; with them shown the Reducer makes it the refresh notice instead (MVI-02). */
    data class Failed(val error: ScreenError) : TrackersPartial

    /** [change] was stored: its switch no longer keeps a failed position. */
    data class Saved(val change: TrackerChange) : TrackersPartial

    /** [change] was not stored; its failure sent [toast], and the switch keeps the position while it is open. */
    data class SaveFailed(val change: TrackerChange, val toast: ToastHandle) : TrackersPartial

    /** [change] threw while it was saved: nothing is kept for its switch, and the notice names it. */
    data class SaveThrew(val change: TrackerChange) : TrackersPartial

    /** The [toast] of [change]'s failure has ended, unless "Try again" ended it: the stored position shows. */
    data class KeptReleased(val change: TrackerChange, val toast: ToastHandle) : TrackersPartial

    data class NoticeCleared(val id: Int) : TrackersPartial

    /** Removes every refresh notice: "Try again" on the load failure makes them stale. */
    data object RefreshNoticesCleared : TrackersPartial
}
