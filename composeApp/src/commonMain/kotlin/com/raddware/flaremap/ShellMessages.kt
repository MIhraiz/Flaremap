package com.raddware.flaremap

import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.Toaster
import flaremap.composeapp.generated.resources.Res
import flaremap.composeapp.generated.resources.shell_exit_hint
import org.koin.core.annotation.Single

/** A message the shell shows the user as a toast. */
internal enum class ShellMessage {
    /** "Press Back again to exit" (S15, draft wording), an Info toast (owner, 2026-12-05). */
    PressBackAgainToExit,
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
    ShellMessage.PressBackAgainToExit -> Toast.Info(Res.string.shell_exit_hint)
}
