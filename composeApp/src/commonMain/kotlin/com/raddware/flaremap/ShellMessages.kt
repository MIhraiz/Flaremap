package com.raddware.flaremap

import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LocalizedText
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.Toaster
import org.koin.core.annotation.Single

/**
 * A message the shell shows the user as a toast. Each is its own text, resolved from [ShellStrings] when the toast is
 * drawn, so a toast on screen follows a language change (ADR 0011 amendment, L10N-05).
 */
internal enum class ShellMessage : LocalizedText {
    /** "Press Back again to exit" (S15, draft wording), an Info toast (owner, 2026-12-05). */
    PressBackAgainToExit,
    ;

    override fun resolve(language: AppLanguage): String = when (this) {
        PressBackAgainToExit -> appStrings(language).shell.exitHint
    }
}

/** Where the shell sends its messages. [ToastShellMessages] shows them as toasts. */
internal fun interface ShellMessages {
    fun show(message: ShellMessage)
}

/** Shows each shell message as the toast it is (S15); the toast library queues it and times it. */
@Single
internal class ToastShellMessages(private val toaster: Toaster) : ShellMessages {
    override fun show(message: ShellMessage) {
        toaster.show(message.toast())
    }
}

private fun ShellMessage.toast(): Toast = when (this) {
    ShellMessage.PressBackAgainToExit -> Toast.Info(this)
}
