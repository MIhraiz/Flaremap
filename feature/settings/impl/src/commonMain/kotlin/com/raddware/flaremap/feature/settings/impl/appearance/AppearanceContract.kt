package com.raddware.flaremap.feature.settings.impl.appearance

import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.toast.ToastEnd
import com.raddware.flaremap.core.toast.ToastHandle
import com.raddware.flaremap.core.toast.ToastStatus
import com.raddware.flaremap.feature.settings.impl.NoticeEntry
import com.raddware.flaremap.feature.settings.impl.choice.DisplaySizeChoice
import com.raddware.flaremap.feature.settings.impl.choice.LanguageChoice
import com.raddware.flaremap.feature.settings.impl.choice.MotionChoice
import com.raddware.flaremap.feature.settings.impl.choice.SettingChange
import com.raddware.flaremap.feature.settings.impl.choice.ThemeChoice

/**
 * Appearance (SPEC H4; design 16, `appearance-*`, and follow-ups F1): the theme, the language, the Display size and the
 * motion, each chosen with one tap that saves at once. The four choices are the stored ones.
 *
 * [kept] holds, for each setting whose save failed, the change and the number of that failure: while its Error toast is
 * open the control keeps the user's choice, and when the toast closes it shows the stored value again (owner,
 * 2026-12-13, S520). One setting's failure never ends another's keeping. Each kept choice carries the toast of its
 * failure, so the end of an earlier failure's toast cannot release the choice of a later one. The failure's toast is
 * sent by the Processor, not shown from State (ADR 0011, decision 8). [notices] are messages shown while the screen
 * stays, cleared only by an intent (ADR 0010, decision 2; MVI-10). [languageSheetOpen] is the language
 * sheet.
 */
internal data class AppearanceState(
    val phase: ScreenPhase = ScreenPhase.Loading,
    val theme: ThemeChoice = ThemeChoice.System,
    val language: LanguageChoice = LanguageChoice.System,
    val displaySize: DisplaySizeChoice = DisplaySizeChoice.Automatic,
    val motion: MotionChoice = MotionChoice.System,
    val languageSheetOpen: Boolean = false,
    val kept: Map<SettingKey, KeptChoice> = emptyMap(),
    val notices: List<NoticeEntry<AppearanceNotice>> = emptyList(),
    val noticeCount: Int = 0,
) {
    /** The theme the control shows: the kept choice of a failed save, else the stored one. */
    val shownTheme: ThemeChoice get() = (keptChange(SettingKey.ThemeMode) as? SettingChange.Theme)?.choice ?: theme

    /** The language the control shows: the kept choice of a failed save, else the stored one. */
    val shownLanguage: LanguageChoice get() = (keptChange(SettingKey.Language) as? SettingChange.Language)?.choice
        ?: language

    /** The Display size the control shows: the kept choice of a failed save, else the stored one. */
    val shownDisplaySize: DisplaySizeChoice
        get() = (keptChange(SettingKey.DisplaySize) as? SettingChange.DisplaySize)?.choice ?: displaySize

    /** The motion the control shows: the kept choice of a failed save, else the stored one. */
    val shownMotion: MotionChoice get() = (keptChange(SettingKey.MotionMode) as? SettingChange.Motion)?.choice ?: motion

    /** The change kept for [key] after a failed save, if any. */
    fun keptChange(key: SettingKey): SettingChange? = kept[key]?.change
}

/** A failed change kept while its [toast] is open: only the end of that toast releases it. */
internal data class KeptChoice(val change: SettingChange, val toast: ToastHandle)

/** The [kept] map of one failed [change] with its [toast]. */
internal fun keptOf(change: SettingChange, toast: ToastHandle = UnsentToast): Map<SettingKey, KeptChoice> =
    mapOf(change.key to KeptChoice(change, toast))

/** The four stored choices, as they were read. */
internal data class AppearanceValues(
    val theme: ThemeChoice,
    val language: LanguageChoice,
    val displaySize: DisplaySizeChoice,
    val motion: MotionChoice,
)

/**
 * What Appearance tells the user while it stays. A failed save has its toast sent by the Processor (ADR 0011, decision
 * 8, MVI-10); a save that threw has no Processor to send it, so it is a notice.
 */
internal sealed interface AppearanceNotice {
    /** The settings stopped loading while they are shown, and they stay (MVI-02). */
    data object RefreshFailed : AppearanceNotice

    /** Saving [change] threw: the Error toast names it and offers "Try again". Nothing is kept for it. */
    data class DidNotSave(val change: SettingChange) : AppearanceNotice
}

/**
 * Appearance's own failures (UI-16), each worded by its error slot. A failure the code has no kind for stays
 * `ScreenError.Unexpected`.
 */
internal sealed interface AppearanceFailure : ScreenError.Specific {
    /** The settings did not load and nothing is shown ("Couldn't load settings", "Try again"). */
    data object DidNotLoad : AppearanceFailure
}

internal sealed interface AppearanceIntent {
    /** A start intent: observes the stored choices. */
    data object Load : AppearanceIntent

    /** Clears the notice, then observes the choices again: "Try again" on the load failure. */
    data object Retry : AppearanceIntent

    /**
     * Saves [change]; also the failure toast's "Try again", which sends the same change again. A failed save sends
     * its toast and waits for its end on the Store's scope (ADR 0011, decision 8, S520).
     */
    data class Choose(val change: SettingChange) : AppearanceIntent

    /** Opens the language sheet. */
    data object OpenLanguageSheet : AppearanceIntent

    /** Closes the language sheet. */
    data object CloseLanguageSheet : AppearanceIntent

    /** Removes the notice numbered [id], one the screen has sent: the other notices stay. */
    data class DismissNotice(val id: Int) : AppearanceIntent

    /** The top bar's Back. */
    data object Back : AppearanceIntent
}

internal sealed interface AppearancePartial {
    data object Loading : AppearancePartial

    data class Loaded(val values: AppearanceValues) : AppearancePartial

    /** The choices did not load; with them shown the Reducer makes it the refresh notice instead (MVI-02). */
    data class Failed(val error: ScreenError) : AppearancePartial

    /** [change] was stored: its control no longer keeps a failed choice of that setting. */
    data class Saved(val change: SettingChange) : AppearancePartial

    /** [change] was not stored; its failure sent [toast], and the control keeps the choice while it is open. */
    data class SaveFailed(val change: SettingChange, val toast: ToastHandle) : AppearancePartial

    /** [change] threw while it was saved: nothing is kept for its setting, and the notice names it. */
    data class SaveThrew(val change: SettingChange) : AppearancePartial

    /** The [toast] of [change]'s failure has ended, unless "Try again" ended it: the control shows the stored value. */
    data class KeptReleased(val change: SettingChange, val toast: ToastHandle) : AppearancePartial

    data object LanguageSheetOpened : AppearancePartial

    data object LanguageSheetClosed : AppearancePartial

    data class NoticeCleared(val id: Int) : AppearancePartial

    /** Removes every refresh notice: "Try again" on the load failure makes them stale. */
    data object RefreshNoticesCleared : AppearancePartial
}

/** The toast of a state no toast was sent for (a preview, a test): already ended, so nothing waits for it. */
internal object UnsentToast : ToastHandle {
    override val status: ToastStatus = ToastStatus.Ended

    override fun dismiss() = Unit

    override suspend fun awaitEnded(): ToastEnd = ToastEnd.Removed
}
