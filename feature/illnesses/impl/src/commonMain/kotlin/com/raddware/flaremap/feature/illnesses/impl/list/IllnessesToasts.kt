package com.raddware.flaremap.feature.illnesses.impl.list

import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastHandle
import com.raddware.flaremap.core.toast.Toaster

/**
 * The toasts the Illnesses list has sent, kept by its ViewModel for as long as the list's entry is on the back stack.
 * Closing it, which the ViewModel does when the entry leaves the back stack, dismisses every one still showing or
 * waiting, so no action is left that would send `Retry` to a Store that has ended (MVI-10, NAV-05).
 */
internal class IllnessesToasts(private val toaster: Toaster) : AutoCloseable {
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
