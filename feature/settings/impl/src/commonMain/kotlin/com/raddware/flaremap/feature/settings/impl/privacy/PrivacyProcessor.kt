package com.raddware.flaremap.feature.settings.impl.privacy

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.localization.LanguageSource
import com.raddware.flaremap.core.mvi.IntentPolicy
import com.raddware.flaremap.core.mvi.Output
import com.raddware.flaremap.core.mvi.Processor
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.platform.DeviceLock
import com.raddware.flaremap.core.platform.UnlockResult
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastEnd
import com.raddware.flaremap.core.toast.ToastHandle
import com.raddware.flaremap.feature.settings.api.SettingsNavigation
import com.raddware.flaremap.feature.settings.impl.SettingsToasts
import com.raddware.flaremap.feature.settings.impl.settingsStrings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val LOAD_KEY = "load"
private const val LOCK_KEY = "lock"
private const val NAVIGATE_KEY = "navigate"

private typealias PrivacyOutput = FlowCollector<Output<PrivacyPartial, Nothing>>

/**
 * Observes what Privacy shows, stores what the user changes and goes where the user asks through [navigation]
 * (NAV-03); it never writes State (MVI-07). A save that fails is a partial that names the change (S520), never a
 * throw. Turning the lock on or off asks for the device's own unlock first, with the reason in the app's language
 * (S528, S761); a cancelled unlock changes nothing, and a device with no screen lock, or no lock the app can use, has
 * its own Error toast and the lock stays as it was (owner, 2026-12-18, S766).
 */
internal class PrivacyProcessor(
    private val settings: PrivacySettings,
    private val lock: DeviceLock,
    private val languages: LanguageSource,
    private val navigation: SettingsNavigation,
    private val toasts: SettingsToasts<PrivacyIntent>,
) : Processor<PrivacyIntent, PrivacyState, PrivacyPartial, Nothing> {
    /** Held while a save and its result are handed on, so saves are applied in the order they were made (MVI-12). */
    private val saves = Mutex()

    /** Held from a lock change's unlock to its stored result, so one unlock prompt shows at a time. */
    private val unlocks = Mutex()

    override fun process(intent: PrivacyIntent, state: () -> PrivacyState): Flow<Output<PrivacyPartial, Nothing>> =
        flow {
            when (intent) {
                PrivacyIntent.Load, PrivacyIntent.Retry -> {
                    // `Retry` is the notice's action too, so it clears the notice first; the start `Load` has none.
                    if (intent == PrivacyIntent.Retry) emit(Output.Partial(PrivacyPartial.RefreshNoticesCleared))
                    emit(Output.Partial(PrivacyPartial.Loading))
                    values().collect { emit(Output.Partial(it)) }
                }

                PrivacyIntent.StartedAgain -> emit(Output.Partial(PrivacyPartial.LockRead(settings.availability())))

                is PrivacyIntent.Change -> when (val change = intent.change) {
                    is PrivacyChange.Lock -> changeLock(change)
                    else -> release(change, saves.withLock { store(change) })
                }

                PrivacyIntent.AskLockOff -> {
                    val hidden = state().hiddenPeople
                    if (hidden.isEmpty()) {
                        changeLock(PrivacyChange.Lock(on = false))
                    } else {
                        emit(Output.Partial(PrivacyPartial.LockOffAsked(LockOffQuestion(hidden.map { it.name }))))
                    }
                }

                PrivacyIntent.ConfirmLockOff -> {
                    emit(Output.Partial(PrivacyPartial.LockOffClosed))
                    changeLock(PrivacyChange.Lock(on = false))
                }

                PrivacyIntent.KeepLockOn -> emit(Output.Partial(PrivacyPartial.LockOffClosed))

                is PrivacyIntent.DismissNotice -> emit(Output.Partial(PrivacyPartial.NoticeCleared(intent.id)))

                PrivacyIntent.Back -> navigation.leavePrivacy()
            }
        }

    override fun failureOutput(intent: PrivacyIntent, failure: Throwable): Output<PrivacyPartial, Nothing>? =
        when (intent) {
            PrivacyIntent.Load, PrivacyIntent.Retry -> Output.Partial(PrivacyPartial.Failed(ScreenError.Unexpected))

            // A change that threw did not happen and is reported: its control keeps nothing and the notice names it.
            is PrivacyIntent.Change -> Output.Partial(PrivacyPartial.SaveThrew(intent.change))

            PrivacyIntent.AskLockOff, PrivacyIntent.ConfirmLockOff ->
                Output.Partial(PrivacyPartial.SaveThrew(PrivacyChange.Lock(on = false)))

            // The lock read again failing keeps what was shown; the next start or load reads it again.
            PrivacyIntent.StartedAgain,
            PrivacyIntent.KeepLockOn,
            is PrivacyIntent.DismissNotice,
            PrivacyIntent.Back,
            -> null
        }

    /** Turns the lock as [change] says once the device is unlocked; the other answers leave the lock as it was. */
    private suspend fun PrivacyOutput.changeLock(change: PrivacyChange.Lock) {
        val failed = unlocks.withLock {
            val strings = settingsStrings(languages.language.value).privacy
            when (lock.unlock(if (change.on) strings.unlockToTurnOn else strings.unlockToTurnOff)) {
                UnlockResult.Unlocked -> saves.withLock { store(change) }

                UnlockResult.Cancelled -> null

                UnlockResult.NoCredential -> {
                    toasts.show(Toast.Error(PrivacyMessage.NoScreenLock))
                    null
                }

                UnlockResult.NotAvailable -> {
                    toasts.show(Toast.Error(PrivacyMessage.LockNotAvailable))
                    null
                }
            }
        }
        release(change, failed)
    }

    /**
     * Stores [change], and returns the Error toast of a failure, which keeps the choice: `null` when it was stored.
     * Call it holding [saves].
     */
    private suspend fun PrivacyOutput.store(change: PrivacyChange): ToastHandle? = when (settings.save(change)) {
        is Outcome.Success -> {
            emit(Output.Partial(PrivacyPartial.Saved(change)))
            null
        }

        is Outcome.Failure -> {
            val toast = toasts.show(didNotSaveToast(change, toasts))
            emit(Output.Partial(PrivacyPartial.SaveFailed(change, toast)))
            toast
        }
    }

    /**
     * Waits for the end of [failed], the toast of [change]'s failure, on the Store's scope (ADR 0011, decision 8):
     * "Try again" (`Acted`) changes nothing, since its change reports its own result; every other end shows the stored
     * value again (S520).
     */
    private suspend fun PrivacyOutput.release(change: PrivacyChange, failed: ToastHandle?) {
        if (failed != null && failed.awaitEnded() != ToastEnd.Acted) {
            emit(Output.Partial(PrivacyPartial.KeptReleased(change, failed)))
        }
    }

    /** The values as [settings] gives them: each is `Loaded`, a failure is `Failed`. */
    private fun values(): Flow<PrivacyPartial> = settings.observe().map { outcome ->
        when (outcome) {
            is Outcome.Success -> PrivacyPartial.Loaded(outcome.value)
            is Outcome.Failure -> PrivacyPartial.Failed(outcome.error.toFailure())
        }
    }
}

/** Every store error means the settings did not load; a new error kind must be placed here (UI-16). */
private fun AppError.toFailure(): PrivacyFailure = when (this) {
    AppError.NotFound, AppError.Invalid, AppError.Storage, AppError.NotAvailable, AppError.Unexpected ->
        PrivacyFailure.DidNotLoad
}

/**
 * How each Privacy intent runs (MVI-12): a new load ends the running one's subscription and takes its place; changes
 * run side by side, `saves` keeps their results in the order they were made and `unlocks` shows one prompt at a time;
 * a new read of the device's lock replaces a running one; taps in the same event navigate once.
 */
internal fun privacyPolicy(intent: PrivacyIntent): IntentPolicy = when (intent) {
    PrivacyIntent.Load, PrivacyIntent.Retry -> IntentPolicy.Latest(LOAD_KEY)

    PrivacyIntent.StartedAgain -> IntentPolicy.Latest(LOCK_KEY)

    // Concurrent, because a failed save waits for its toast and must not hold back later changes.
    is PrivacyIntent.Change,
    PrivacyIntent.AskLockOff,
    PrivacyIntent.ConfirmLockOff,
    PrivacyIntent.KeepLockOn,
    -> IntentPolicy.Concurrent

    // Concurrent: two dismissals in one frame are two removals, and none may be dropped.
    is PrivacyIntent.DismissNotice -> IntentPolicy.Concurrent

    PrivacyIntent.Back -> IntentPolicy.Once(NAVIGATE_KEY)
}
