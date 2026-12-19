package com.raddware.flaremap.feature.today.impl.today

import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastHandle
import com.raddware.flaremap.core.toast.Toaster

/**
 * The toasts Today has sent, kept by its ViewModel for as long as Today's entry is on the back stack. Closing it, which
 * the ViewModel does when the entry leaves the back stack, dismisses every one still showing or waiting, so no
 * "Try again" is left that would send `Retry` to a Store that has ended (MVI-10, NAV-05). Today is the start screen and
 * its entry stays as long as the app does, so a new toast dismisses the earlier one, which says the same.
 */
internal class TodayToasts(private val toaster: Toaster) : AutoCloseable {
    private var handle: ToastHandle? = null

    /** Sends [toast] in place of the one sent before it. */
    fun show(toast: Toast) {
        close()
        handle = toaster.show(toast)
    }

    override fun close() {
        handle?.dismiss()
        handle = null
    }
}
