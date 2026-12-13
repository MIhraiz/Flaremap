package com.raddware.flaremap.feature.settings.impl

import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastHandle
import com.raddware.flaremap.core.toast.ToastStatus
import com.raddware.flaremap.core.toast.Toaster
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * The toasts a Settings screen has sent, kept by its ViewModel for as long as the screen's entry is on the back stack.
 * Closing it, which the ViewModel does when the entry leaves the back stack, dismisses every one still showing or
 * waiting, so no "Try again" is left that would send an intent to a Store that has ended (MVI-10, NAV-05).
 */
internal open class SettingsToasts<I>(private val toaster: Toaster) : AutoCloseable {
    private val handles = mutableListOf<ToastHandle>()

    private val retried = Channel<I>(Channel.UNLIMITED)

    /**
     * What the toasts' "Try again" asked for, in order. The ViewModel dispatches each to its Store. A retry made before
     * the ViewModel starts collecting waits in the channel, so none is lost.
     */
    val retries: Flow<I> = retried.receiveAsFlow()

    /** A toast's "Try again": [intent] goes to the Store through [retries]. */
    fun tryAgain(intent: I) {
        retried.trySend(intent)
    }

    /** How many of the toasts sent have not ended; an ended handle is dropped when the next toast is sent. */
    val kept: Int get() = handles.size

    /** Sends [toast], keeps its handle and returns it, for the Processor to await its end (ADR 0011, S520). */
    fun show(toast: Toast): ToastHandle = toaster.show(toast).also(::keep)

    private fun keep(handle: ToastHandle) {
        handles.removeAll { it.status == ToastStatus.Ended }
        handles += handle
    }

    override fun close() {
        handles.forEach(ToastHandle::dismiss)
        handles.clear()
        retried.close()
    }
}
