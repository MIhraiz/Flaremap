package com.raddware.flaremap.feature.illnesses.impl

import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastHandle
import com.raddware.flaremap.core.toast.ToastStatus
import com.raddware.flaremap.core.toast.Toaster

/** Records every toast sent and which of them were dismissed. */
internal class RecordingToaster : Toaster {
    private val sent = mutableListOf<Toast>()
    private val gone = mutableListOf<Toast>()

    val shown: List<Toast> get() = sent.toList()

    val dismissed: List<Toast> get() = gone.toList()

    override fun show(toast: Toast): ToastHandle {
        sent += toast
        return object : ToastHandle {
            override val status: ToastStatus get() = if (toast in gone) ToastStatus.Ended else ToastStatus.Showing

            override fun dismiss() {
                gone += toast
            }
        }
    }
}
