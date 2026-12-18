package com.raddware.flaremap.feature.settings.impl.privacy

import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.platform.LockAvailability
import com.raddware.flaremap.core.platform.MaskingCoverage
import com.raddware.flaremap.core.toast.ToastHandle
import com.raddware.flaremap.feature.settings.impl.NoticeEntry
import com.raddware.flaremap.feature.settings.impl.appearance.UnsentToast

/**
 * Privacy and lock (SPEC I1; settings design, `privacy-off`, `-on`, `-unavailable`; follow-ups F3): the App lock switch
 * with the timeout's chips while it is on, the masking switch where the device can mask, and one switch per person to
 * hide them while the lock is on. Each control saves at once and there is no Save button.
 *
 * [lock] is what the device's lock offers, read with each value the screen loads and again each time the screen
 * starts after a stop, so a screen lock set meanwhile in the system's settings clears the note (S796): a switch where
 * it is available, else a note (S763). [masking] is what masking covers on this platform: its row is worded by it and
 * hidden where nothing can be masked (owner, 16-b6). [lockOn], [timeout] and [masked] are the stored settings and
 * [people] everyone, in order. The chips and the people follow the stored [lockOn], not a kept choice (S792).
 *
 * Turning the lock on or off first asks for the device's unlock (S528, S761); turning it off with someone hidden asks
 * [lockOffQuestion] before that (F3, S530). [kept] holds, for each control whose save failed, the change and its
 * toast: while that Error toast is open the control keeps the user's choice, and when it closes it shows the stored
 * value again (owner, 2026-12-13, S520). The failure's toast is sent by the Processor (ADR 0011, decision 8).
 * [notices] are messages shown while the screen stays, cleared only by an intent (ADR 0010, decision 2; MVI-10).
 */
internal data class PrivacyState(
    val phase: ScreenPhase = ScreenPhase.Loading,
    val lock: LockAvailability = LockAvailability.NotAvailable,
    val masking: MaskingCoverage = MaskingCoverage.NotAvailable,
    val lockOn: Boolean = false,
    val timeout: LockTimeout = LockTimeout.OneMinute,
    val masked: Boolean = false,
    val people: List<PrivacyPerson> = emptyList(),
    val lockOffQuestion: LockOffQuestion? = null,
    val kept: Map<PrivacySlot, KeptPrivacy> = emptyMap(),
    val notices: List<NoticeEntry<PrivacyNotice>> = emptyList(),
    val noticeCount: Int = 0,
) {
    /** The lock's position shown: the kept one of a failed change, else the stored one. */
    val shownLockOn: Boolean get() = (kept[PrivacySlot.Lock]?.change as? PrivacyChange.Lock)?.on ?: lockOn

    /** The timeout shown: the kept one of a failed save, else the stored one. */
    val shownTimeout: LockTimeout get() = (kept[PrivacySlot.Timeout]?.change as? PrivacyChange.Timeout)?.timeout
        ?: timeout

    /** The masking switch's position shown: the kept one of a failed save, else the stored one. */
    val shownMasked: Boolean get() = (kept[PrivacySlot.Mask]?.change as? PrivacyChange.Mask)?.on ?: masked

    /** Whether [person]'s switch shows them hidden: the kept position of a failed save, else the stored one. */
    fun isShownHidden(person: PrivacyPerson): Boolean =
        (kept[PrivacySlot.Person(person.id)]?.change as? PrivacyChange.Hide)?.hidden ?: person.hidden

    /** The people hidden now, in order: whom turning the lock off shows again. */
    val hiddenPeople: List<PrivacyPerson> get() = people.filter { it.hidden }
}

/** A person as Privacy shows them: their mark, whether they are "Me" (never hidden, S762) and whether hidden. */
internal data class PrivacyPerson(
    val id: String,
    val name: String,
    val accent: Accent,
    val shape: IdentityShape,
    val isMe: Boolean,
    val hidden: Boolean,
)

/** The question before the lock turns off: [names] are the hidden people it will show again, as they were asked. */
internal data class LockOffQuestion(val names: List<String>)

/** A control of this screen: what a kept choice and its failure belong to. */
internal sealed interface PrivacySlot {
    data object Lock : PrivacySlot

    data object Timeout : PrivacySlot

    data object Mask : PrivacySlot

    data class Person(val personId: String) : PrivacySlot
}

/**
 * One change the user makes: the unit of a save, of its failure toast ("App lock did not turn on") and of its "Try
 * again" (S520). A data class per control, so equal changes are equal.
 */
internal sealed interface PrivacyChange {
    val slot: PrivacySlot

    /** The lock turned [on] or off, after the device's unlock; turning it off shows everyone again first (S767). */
    data class Lock(val on: Boolean) : PrivacyChange {
        override val slot: PrivacySlot = PrivacySlot.Lock
    }

    data class Timeout(val timeout: LockTimeout) : PrivacyChange {
        override val slot: PrivacySlot = PrivacySlot.Timeout
    }

    data class Mask(val on: Boolean) : PrivacyChange {
        override val slot: PrivacySlot = PrivacySlot.Mask
    }

    /** [personId] hidden or shown; [name] names them in the failure toast, a name the user wrote. */
    data class Hide(val personId: String, val name: String, val hidden: Boolean) : PrivacyChange {
        override val slot: PrivacySlot = PrivacySlot.Person(personId)
    }
}

/** A failed change kept while its [toast] is open: only the end of that toast releases it. */
internal data class KeptPrivacy(val change: PrivacyChange, val toast: ToastHandle)

/** The [PrivacyState.kept] map of one failed [change] with its [toast]. */
internal fun keptOf(change: PrivacyChange, toast: ToastHandle = UnsentToast): Map<PrivacySlot, KeptPrivacy> =
    mapOf(change.slot to KeptPrivacy(change, toast))

/** What the screen shows, as read: the device's lock and masking, the stored settings and everyone. */
internal data class PrivacyValues(
    val lock: LockAvailability,
    val masking: MaskingCoverage,
    val lockOn: Boolean,
    val timeout: LockTimeout,
    val masked: Boolean,
    val people: List<PrivacyPerson>,
)

/**
 * What Privacy tells the user while it stays. A failed save has its toast sent by the Processor (ADR 0011, decision
 * 8, MVI-10); a save that threw has no Processor to send it, so it is a notice.
 */
internal sealed interface PrivacyNotice {
    /** The settings stopped loading while they are shown, and they stay (MVI-02). */
    data object RefreshFailed : PrivacyNotice

    /** Saving [change] threw: the Error toast names it and offers "Try again". Nothing is kept for it. */
    data class DidNotSave(val change: PrivacyChange) : PrivacyNotice
}

/** Privacy's own failures (UI-16), each worded by its error slot. A failure with no kind stays `Unexpected`. */
internal sealed interface PrivacyFailure : ScreenError.Specific {
    /** The settings or the people did not load: nothing is shown ("Couldn't load privacy settings"). */
    data object DidNotLoad : PrivacyFailure
}

internal sealed interface PrivacyIntent {
    /** A start intent: reads the device's lock and observes the settings and the people. */
    data object Load : PrivacyIntent

    /** Clears the refresh notice, then loads again: "Try again" on the load failure. */
    data object Retry : PrivacyIntent

    /** The screen started again after a stop: reads the device's lock again, and nothing else (S796). */
    data object StartedAgain : PrivacyIntent

    /**
     * Makes [change]; also the failure toast's "Try again", which sends the same change again. A lock change asks for
     * the device's unlock first. A failed save sends its toast and waits for its end on the Store's scope (ADR 0011,
     * decision 8, S520).
     */
    data class Change(val change: PrivacyChange) : PrivacyIntent

    /** The lock's switch turned off: asks first when someone is hidden (F3), else turns the lock off (S761). */
    data object AskLockOff : PrivacyIntent

    /** The question's "Turn off lock": closes it, then turns the lock off after the device's unlock (S528). */
    data object ConfirmLockOff : PrivacyIntent

    /** The question's "Keep lock on", its Close, Back or a tap outside: closes it and changes nothing. */
    data object KeepLockOn : PrivacyIntent

    /** Removes the notice numbered [id], one the screen has sent: the other notices stay. */
    data class DismissNotice(val id: Int) : PrivacyIntent

    /** The top bar's Back. */
    data object Back : PrivacyIntent
}

internal sealed interface PrivacyPartial {
    data object Loading : PrivacyPartial

    data class Loaded(val values: PrivacyValues) : PrivacyPartial

    /** The device's lock read again: what it offers now replaces what was shown (S796). */
    data class LockRead(val lock: LockAvailability) : PrivacyPartial

    /** The settings did not load; with them shown the Reducer makes it the refresh notice instead (MVI-02). */
    data class Failed(val error: ScreenError) : PrivacyPartial

    /** [change] was stored: its control no longer keeps a failed position. */
    data class Saved(val change: PrivacyChange) : PrivacyPartial

    /** [change] was not stored; its failure sent [toast], and the control keeps the choice while it is open. */
    data class SaveFailed(val change: PrivacyChange, val toast: ToastHandle) : PrivacyPartial

    /** [change] threw while it was made: nothing is kept for its control, and the notice names it. */
    data class SaveThrew(val change: PrivacyChange) : PrivacyPartial

    /** The [toast] of [change]'s failure has ended, unless "Try again" ended it: the stored value shows. */
    data class KeptReleased(val change: PrivacyChange, val toast: ToastHandle) : PrivacyPartial

    /** The question before the lock turns off is asked. */
    data class LockOffAsked(val question: LockOffQuestion) : PrivacyPartial

    /** The question is closed. */
    data object LockOffClosed : PrivacyPartial

    data class NoticeCleared(val id: Int) : PrivacyPartial

    /** Removes every refresh notice: "Try again" on the load failure makes them stale. */
    data object RefreshNoticesCleared : PrivacyPartial
}
