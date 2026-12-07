package com.raddware.flaremap

import com.raddware.flaremap.core.toast.PlainToastTimeout
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastHandle
import com.raddware.flaremap.core.toast.ToastStatus
import com.raddware.flaremap.core.toast.Toaster
import flaremap.composeapp.generated.resources.Res
import flaremap.composeapp.generated.resources.shell_exit_hint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

private class RecordingToaster : Toaster {
    val shown = mutableListOf<Toast>()

    override fun show(toast: Toast): ToastHandle {
        shown += toast
        return object : ToastHandle {
            override val status: ToastStatus = ToastStatus.Showing

            override fun dismiss() = Unit
        }
    }
}

/** The shell's messages are toasts (S15); the exit window and the toast last the same time. */
class ToastShellMessagesTest {
    @Test
    fun pressBackAgainToExitIsAnInfoToastWithTheExitHint() {
        val toaster = RecordingToaster()

        ToastShellMessages(toaster).show(ShellMessage.PressBackAgainToExit)

        assertEquals(listOf<Toast>(Toast.Info(Res.string.shell_exit_hint)), toaster.shown)
    }

    @Test
    fun theExitWindowIsTheToastsOwnTimeAndIsFourSeconds() {
        assertEquals(PlainToastTimeout, ExitConfirmationWindow)
        assertEquals(4.seconds, ExitConfirmationWindow)
    }
}
