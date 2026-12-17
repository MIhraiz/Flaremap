package com.raddware.flaremap.feature.people.impl.switcher

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LocalizedText
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastAction
import com.raddware.flaremap.core.toast.ToastActionIcon
import com.raddware.flaremap.core.toast.ToastHandle
import com.raddware.flaremap.core.toast.Toaster
import com.raddware.flaremap.feature.people.impl.NoticeEntry
import com.raddware.flaremap.feature.people.impl.peopleStrings
import com.raddware.flaremap.feature.people.impl.unsentNotices

/** The texts of the switcher's toasts, resolved when the toast is drawn (ADR 0011 amendment, L10N-05). */
internal enum class PersonSwitcherMessage : LocalizedText {
    DidNotUpdate,
    TodayDidNotLoad,
    SwitchFailed,
    TryAgain,
    ;

    override fun resolve(language: AppLanguage): String = when (this) {
        DidNotUpdate -> peopleStrings(language).didNotUpdate
        TodayDidNotLoad -> peopleStrings(language).todayDidNotLoad
        SwitchFailed -> peopleStrings(language).switchFailed
        TryAgain -> peopleStrings(language).tryAgain
    }
}

/**
 * The toast for this notice, an Error toast that stays until closed, with "Try again" and the Retry icon (S408):
 * "People did not update" (S675) and "Today's entries did not load" (S673, S682) read everything again; "Couldn't
 * switch person" switches to the same person again (owner, 2026-12-17, S679).
 */
internal fun PersonSwitcherNotice.toast(onIntent: (PersonSwitcherIntent) -> Unit): Toast {
    val (message, retry) = when (this) {
        PersonSwitcherNotice.RefreshFailed -> PersonSwitcherMessage.DidNotUpdate to PersonSwitcherIntent.Retry

        PersonSwitcherNotice.TodayDidNotLoad -> PersonSwitcherMessage.TodayDidNotLoad to PersonSwitcherIntent.Retry

        is PersonSwitcherNotice.SwitchFailed ->
            PersonSwitcherMessage.SwitchFailed to PersonSwitcherIntent.Switch(personId)
    }
    return Toast.Error(
        message = message,
        action = ToastAction(PersonSwitcherMessage.TryAgain, ToastActionIcon.Retry) { onIntent(retry) },
    )
}

/**
 * The toasts the switcher has sent, kept by its ViewModel for as long as the switcher's entry is on the back stack.
 * Closing it, which the ViewModel does when the entry leaves the back stack, dismisses every one still showing or
 * waiting, so no "Try again" is left that would send an intent to a Store that has ended (MVI-10, NAV-05).
 */
internal class PersonSwitcherToasts(private val toaster: Toaster) : AutoCloseable {
    private val handles = mutableListOf<ToastHandle>()

    /** Sends [toast] and keeps its handle. */
    fun show(toast: Toast) {
        handles += toaster.show(toast)
    }

    override fun close() {
        handles.forEach(ToastHandle::dismiss)
        handles.clear()
    }
}

/**
 * Sends each of [notices] through [toasts] once, then removes it with `DismissNotice(id)`, so a notice stays State
 * until the toast has it and one that arrives meanwhile is not lost (MVI-10). Drawn by the entry wrapper; it shows
 * nothing itself.
 */
@Composable
internal fun SendPersonSwitcherNotices(
    notices: List<NoticeEntry<PersonSwitcherNotice>>,
    toasts: PersonSwitcherToasts,
    onIntent: (PersonSwitcherIntent) -> Unit,
) {
    val currentToasts by rememberUpdatedState(toasts)
    val send by rememberUpdatedState(onIntent)
    val sent = remember { mutableSetOf<Int>() }
    SideEffect {
        for (entry in unsentNotices(notices, sent)) {
            currentToasts.show(entry.notice.toast(send))
            send(PersonSwitcherIntent.DismissNotice(entry.id))
        }
    }
}
