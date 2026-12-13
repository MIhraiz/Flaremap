package com.raddware.flaremap.feature.settings.impl

import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastEnd
import kotlin.test.Test
import kotlin.test.assertEquals

/** The toasts a screen keeps are the ones that have not ended. */
class SettingsToastsTest {
    private val first = Toast.Error(SettingsMessage.DidNotUpdate)
    private val second = Toast.Error(SettingsMessage.TryAgain)

    @Test
    fun anEndedToastIsDroppedWhenTheNextOneIsSent() {
        val toaster = RecordingToaster()
        val toasts = SettingsToasts<Unit>(toaster)

        toasts.show(first)
        assertEquals(1, toasts.kept)
        toaster.end(ToastEnd.Closed)
        toasts.show(second)

        assertEquals(1, toasts.kept)
    }

    @Test
    fun closingDismissesOnlyWhatWasKept() {
        val toaster = RecordingToaster()
        val toasts = SettingsToasts<Unit>(toaster)
        toasts.show(first)
        toasts.show(second)

        toasts.close()

        assertEquals(listOf<Toast>(first, second), toaster.dismissed)
        assertEquals(0, toasts.kept)
    }
}
