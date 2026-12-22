package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastAction
import com.raddware.flaremap.core.toast.ToastEnd
import com.raddware.flaremap.core.toast.ToastHandle
import com.raddware.flaremap.core.toast.ToastStatus
import com.raddware.flaremap.core.toast.Toaster
import com.raddware.flaremap.feature.onboarding.api.OnboardingNavigation
import kotlinx.coroutines.CompletableDeferred

/** Records each `finish`, with the illness it was given. */
internal class FakeOnboardingNavigation : OnboardingNavigation {
    val finished = mutableListOf<String?>()

    override fun finish(otherIllnessId: String?) {
        finished += otherIllnessId
    }
}

/** Records every toast sent and which were dismissed; a toast ends only when dismissed. */
internal class RecordingToaster : Toaster {
    private val sent = mutableListOf<Toast>()
    private val gone = mutableListOf<Toast>()

    val shown: List<Toast> get() = sent.toList()

    val dismissed: List<Toast> get() = gone.toList()

    /** The action of the [nth] toast sent, if it is an Error toast that has one. */
    fun action(nth: Int = 0): ToastAction? = (sent[nth] as? Toast.Error)?.action

    override fun show(toast: Toast): ToastHandle {
        sent += toast
        val end = CompletableDeferred<ToastEnd>()
        return object : ToastHandle {
            override val status: ToastStatus
                get() = if (end.isCompleted) ToastStatus.Ended else ToastStatus.Showing

            override fun dismiss() {
                if (!end.isCompleted) gone += toast
                end.complete(ToastEnd.Dismissed)
            }

            override suspend fun awaitEnded(): ToastEnd = end.await()
        }
    }
}
