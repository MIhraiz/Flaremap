package com.raddware.flaremap

import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.toast.PlainToastTimeout
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastEnd
import com.raddware.flaremap.core.toast.ToastHandle
import com.raddware.flaremap.core.toast.ToastStatus
import com.raddware.flaremap.core.toast.Toaster
import kotlinx.coroutines.awaitCancellation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

internal class RecordingToaster : Toaster {
    val shown = mutableListOf<Toast>()

    override fun show(toast: Toast): ToastHandle {
        shown += toast
        return object : ToastHandle {
            override val status: ToastStatus = ToastStatus.Showing

            override fun dismiss() = Unit

            /** The toast never ends here: it is always showing. */
            override suspend fun awaitEnded(): ToastEnd = awaitCancellation()
        }
    }
}

/** The shell's messages are toasts (S15); the exit window and the toast last the same time. */
class ToastShellMessagesTest {
    @Test
    fun pressBackAgainToExitIsAnInfoToastWithTheExitHint() {
        val toaster = RecordingToaster()

        ToastShellMessages(toaster).show(ShellMessage.PressBackAgainToExit)

        assertEquals(listOf<Toast>(Toast.Info(ShellMessage.PressBackAgainToExit)), toaster.shown)
    }

    /** A crash record that could not be deleted is an Error toast; it is offered again, so it has no action. */
    @Test
    fun aCrashRecordNotDeletedIsAnErrorToast() {
        val toaster = RecordingToaster()

        ToastShellMessages(toaster).show(ShellMessage.CrashRecordNotDeleted)

        assertEquals(listOf<Toast>(Toast.Error(ShellMessage.CrashRecordNotDeleted)), toaster.shown)
    }

    /** The toast carries the message, not its text: the host reads it in the language it draws in (ADR 0011). */
    @Test
    fun theExitHintReadsInEachLanguageFromTheShellStrings() {
        assertEquals(EnglishShellStrings.exitHint, ShellMessage.PressBackAgainToExit.resolve(AppLanguage.English))
        assertEquals(ArabicShellStrings.exitHint, ShellMessage.PressBackAgainToExit.resolve(AppLanguage.Arabic))
    }

    @Test
    fun theExitWindowIsTheToastsOwnTimeAndIsFourSeconds() {
        assertEquals(PlainToastTimeout, ExitConfirmationWindow)
        assertEquals(4.seconds, ExitConfirmationWindow)
    }
}
