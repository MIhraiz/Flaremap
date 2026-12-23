package com.raddware.flaremap.feature.settings.impl.list

import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.toast.ToastHandle
import com.raddware.flaremap.feature.settings.api.SettingsSectionId
import com.raddware.flaremap.feature.settings.impl.NoticeEntry
import com.raddware.flaremap.feature.settings.impl.choice.SettingChange
import com.raddware.flaremap.feature.settings.impl.choice.ThemeChoice

/**
 * The Settings list (SPEC H4; design 16, `settings-content`): the rows of the screens that are built, Appearance with
 * the theme as its value, the Haptics switch where the device has haptics, Trackers, Privacy and lock with the lock's
 * position as its value, What is stored, Logs and reports with "On" or "Off", and About. Each
 * later screen adds its own row when it lands (owner, 2026-12-13).
 *
 * [hapticsAvailable] is whether the device can play haptics, fixed for the process, so the switch is hidden where it
 * cannot (ARCH-02). [keptHaptics] is the switch position of a failed save, kept while its Error toast is open
 * (owner, 2026-12-13, S520); [keptToast] is the toast of that failure, so the end of an earlier failure's toast cannot
 * release the position of a later one. The failure's toast is sent by the Processor (ADR 0011, decision 8).
 * [logOn] is whether the log is kept, `null` while its stored text cannot be read.
 * [openSection] is the section open beside the list on a wide window, from the back stack.
 */
internal data class SettingsListState(
    val phase: ScreenPhase = ScreenPhase.Loading,
    val theme: ThemeChoice = ThemeChoice.System,
    val haptics: Boolean = true,
    val lockOn: Boolean = false,
    val logOn: Boolean? = null,
    val hapticsAvailable: Boolean = false,
    val openSection: SettingsSectionId? = null,
    val keptHaptics: Boolean? = null,
    val keptToast: ToastHandle? = null,
    val notices: List<NoticeEntry<SettingsListNotice>> = emptyList(),
    val noticeCount: Int = 0,
) {
    /** The switch position shown: the kept one of a failed save, else the stored one. */
    val shownHaptics: Boolean get() = keptHaptics ?: haptics
}

/**
 * What the list tells the user while it stays. A failed save has its toast sent by the Processor (ADR 0011, decision
 * 8, MVI-10); a save that threw has no Processor to send it, so it is a notice.
 */
internal sealed interface SettingsListNotice {
    /** The settings stopped loading while they are shown, and they stay (MVI-02). */
    data object RefreshFailed : SettingsListNotice

    /** Saving [change] threw: the Error toast names it and offers "Try again". Nothing is kept for it. */
    data class DidNotSave(val change: SettingChange.Haptics) : SettingsListNotice
}

/** The list's own failures (UI-16), each worded by the list's error slot. */
internal sealed interface SettingsListFailure : ScreenError.Specific {
    /** The settings did not load and nothing is shown ("Couldn't load settings", "Try again"). */
    data object DidNotLoad : SettingsListFailure
}

internal sealed interface SettingsListIntent {
    /** A start intent: observes the stored theme, haptics, lock and logging. */
    data object Load : SettingsListIntent

    /** A start intent: follows the section open beside the list, from the navigation's open flags. */
    data object WatchSection : SettingsListIntent

    /** Clears the notice, then observes the settings again: "Try again" on the load failure. */
    data object Retry : SettingsListIntent

    data object OpenAppearance : SettingsListIntent

    data object OpenTrackers : SettingsListIntent

    data object OpenPrivacy : SettingsListIntent

    data object OpenStored : SettingsListIntent

    data object OpenLogs : SettingsListIntent

    data object OpenAbout : SettingsListIntent

    /**
     * Saves the Haptics choice; also the failure toast's "Try again", which sends the same change again. A failed
     * save sends its toast and waits for its end on the Store's scope (ADR 0011, decision 8, S520).
     */
    data class SetHaptics(val on: Boolean) : SettingsListIntent

    /** Removes the notice numbered [id], one the screen has sent: the other notices stay. */
    data class DismissNotice(val id: Int) : SettingsListIntent

    /** The top bar's Back. */
    data object Back : SettingsListIntent
}

internal sealed interface SettingsListPartial {
    data object Loading : SettingsListPartial

    data class Loaded(val theme: ThemeChoice, val haptics: Boolean, val lockOn: Boolean, val logOn: Boolean?) :
        SettingsListPartial

    /** The settings did not load; with them shown the Reducer makes it the refresh notice instead (MVI-02). */
    data class Failed(val error: ScreenError) : SettingsListPartial

    data class SectionChanged(val section: SettingsSectionId?) : SettingsListPartial

    /** The Haptics choice was stored: the switch no longer keeps a failed position. */
    data object HapticsSaved : SettingsListPartial

    /** The Haptics choice [on] was not stored; its failure sent [toast], and the switch keeps it while it is open. */
    data class HapticsSaveFailed(val on: Boolean, val toast: ToastHandle) : SettingsListPartial

    /** The Haptics choice [on] threw while it was saved: nothing is kept, and the notice names it. */
    data class HapticsSaveThrew(val on: Boolean) : SettingsListPartial

    /** The [toast] of the failure of position [on] has ended, unless "Try again" ended it: the stored one shows. */
    data class KeptReleased(val on: Boolean, val toast: ToastHandle) : SettingsListPartial

    data class NoticeCleared(val id: Int) : SettingsListPartial

    /** Removes every refresh notice: "Try again" on the load failure makes them stale. */
    data object RefreshNoticesCleared : SettingsListPartial
}
