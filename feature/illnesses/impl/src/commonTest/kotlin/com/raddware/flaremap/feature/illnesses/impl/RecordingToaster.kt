package com.raddware.flaremap.feature.illnesses.impl

import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastEnd
import com.raddware.flaremap.core.toast.ToastHandle
import com.raddware.flaremap.core.toast.ToastStatus
import com.raddware.flaremap.core.toast.Toaster
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

/** Records every toast sent and which of them were dismissed; a dismissed toast ends as [ToastEnd.Dismissed]. */
internal class RecordingToaster : Toaster {
    private val sent = mutableListOf<Toast>()
    private val gone = MutableStateFlow(emptyList<Toast>())

    val shown: List<Toast> get() = sent.toList()

    val dismissed: List<Toast> get() = gone.value

    override fun show(toast: Toast): ToastHandle {
        sent += toast
        return object : ToastHandle {
            override val status: ToastStatus get() = if (toast in gone.value) ToastStatus.Ended else ToastStatus.Showing

            override fun dismiss() {
                gone.update { it + toast }
            }

            override suspend fun awaitEnded(): ToastEnd {
                gone.first { toast in it }
                return ToastEnd.Dismissed
            }
        }
    }
}
