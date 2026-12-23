package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LocalizedText
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastHandle
import com.raddware.flaremap.core.toast.ToastStatus
import com.raddware.flaremap.core.toast.Toaster
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import org.koin.core.annotation.Factory

/**
 * The toasts onboarding has sent, kept by its ViewModel while the entry is on the back stack. Closing it, which the
 * ViewModel does when the entry leaves, dismisses every one still showing or waiting, so no "Try again" is left that
 * would send an intent to a Store that has ended (MVI-10, NAV-05). One for each ViewModel, so Koin gives the same one
 * to the ViewModel and its Processor.
 */
@Factory
internal class OnboardingToasts(private val toaster: Toaster) : AutoCloseable {
    private val handles = mutableListOf<ToastHandle>()

    private val retried = Channel<OnboardingIntent>(Channel.UNLIMITED)

    /** What the toasts' "Try again" asked for, in order; the ViewModel dispatches each, and none is lost before. */
    val retries: Flow<OnboardingIntent> = retried.receiveAsFlow()

    /** A toast's "Try again": [intent] goes to the Store through [retries]. */
    fun tryAgain(intent: OnboardingIntent) {
        retried.trySend(intent)
    }

    /** Sends [toast] and keeps its handle; an ended handle is dropped when the next toast is sent. */
    fun show(toast: Toast) {
        handles.removeAll { it.status == ToastStatus.Ended }
        handles += toaster.show(toast)
    }

    override fun close() {
        handles.forEach(ToastHandle::dismiss)
        handles.clear()
        retried.close()
    }
}

/** The illnesses "Next" kept because records name them, by their [names] (S982, S1091). */
internal data class IllnessesKeptMessage(val names: List<String>) : LocalizedText {
    override fun resolve(language: AppLanguage): String = onboardingStrings(language).illnessesKept(names)
}

/** The texts of onboarding's toasts, resolved when drawn (ADR 0011 amendment, L10N-05). */
internal enum class OnboardingMessage : LocalizedText {
    DidNotSave,
    TryAgain,
    ;

    override fun resolve(language: AppLanguage): String = when (this) {
        DidNotSave -> onboardingStrings(language).didNotSave
        TryAgain -> onboardingStrings(language).tryAgain
    }
}
