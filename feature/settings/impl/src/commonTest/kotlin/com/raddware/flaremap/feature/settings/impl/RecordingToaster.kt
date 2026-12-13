package com.raddware.flaremap.feature.settings.impl

import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastAction
import com.raddware.flaremap.core.toast.ToastEnd
import com.raddware.flaremap.core.toast.ToastHandle
import com.raddware.flaremap.core.toast.ToastStatus
import com.raddware.flaremap.core.toast.Toaster
import kotlinx.coroutines.CompletableDeferred

/**
 * Records every toast sent and which of them were dismissed. [end] ends one with the reason the real toasts give
 * ([ToastEnd]); its handle's `awaitEnded` returns that reason and is counted in [waiting] while it is suspended.
 */
internal class RecordingToaster : Toaster {
    private val sent = mutableListOf<Toast>()
    private val gone = mutableListOf<Toast>()
    private val ends = mutableListOf<CompletableDeferred<ToastEnd>>()

    /** How many `awaitEnded` calls are suspended now, to prove a cleared ViewModel leaves none. */
    var waiting: Int = 0
        private set

    /** Runs each time a toast is sent, once it is recorded: a failure that arrives while a toast is being sent. */
    var onShow: (Toast) -> Unit = {}

    val shown: List<Toast> get() = sent.toList()

    /** The action of the [nth] toast sent, if it is an Error toast that has one. */
    fun action(nth: Int = 0): ToastAction? = (sent[nth] as? Toast.Error)?.action

    val dismissed: List<Toast> get() = gone.toList()

    /** Ends the [nth] toast sent (the first by default) for [reason], as the library would. The first end stands. */
    fun end(reason: ToastEnd, nth: Int = 0) {
        ends[nth].complete(reason)
    }

    override fun show(toast: Toast): ToastHandle {
        sent += toast
        val end = CompletableDeferred<ToastEnd>().also { ends += it }
        val handle = object : ToastHandle {
            override val status: ToastStatus
                get() = if (end.isCompleted) ToastStatus.Ended else ToastStatus.Showing

            override fun dismiss() {
                if (!end.isCompleted) gone += toast
                end.complete(ToastEnd.Dismissed)
            }

            override suspend fun awaitEnded(): ToastEnd {
                waiting++
                try {
                    return end.await()
                } finally {
                    waiting--
                }
            }
        }
        onShow(toast)
        return handle
    }
}
