package com.raddware.flaremap.feature.treatments.impl

import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastEnd
import com.raddware.flaremap.core.toast.ToastHandle
import com.raddware.flaremap.core.toast.ToastStatus
import com.raddware.flaremap.core.toast.Toaster

/** Records every toast sent. */
internal class RecordingToaster : Toaster {
    private val sent = mutableListOf<Toast>()

    val shown: List<Toast> get() = sent.toList()

    override fun show(toast: Toast): ToastHandle {
        sent += toast
        return object : ToastHandle {
            override val status: ToastStatus = ToastStatus.Showing

            override fun dismiss() = Unit

            override suspend fun awaitEnded(): ToastEnd = ToastEnd.Dismissed
        }
    }
}
