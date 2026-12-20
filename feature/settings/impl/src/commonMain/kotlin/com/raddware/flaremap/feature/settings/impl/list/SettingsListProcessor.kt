package com.raddware.flaremap.feature.settings.impl.list

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.mvi.IntentPolicy
import com.raddware.flaremap.core.mvi.Output
import com.raddware.flaremap.core.mvi.Processor
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.toast.ToastEnd
import com.raddware.flaremap.feature.settings.api.SettingsNavigation
import com.raddware.flaremap.feature.settings.api.SettingsSectionId
import com.raddware.flaremap.feature.settings.impl.SettingsToasts
import com.raddware.flaremap.feature.settings.impl.choice.SettingChange
import com.raddware.flaremap.feature.settings.impl.choice.failureOf
import com.raddware.flaremap.feature.settings.impl.choice.hapticsOn
import com.raddware.flaremap.feature.settings.impl.choice.save
import com.raddware.flaremap.feature.settings.impl.choice.text
import com.raddware.flaremap.feature.settings.impl.choice.texts
import com.raddware.flaremap.feature.settings.impl.choice.themeChoiceOf
import com.raddware.flaremap.feature.settings.impl.privacy.privacyOn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.transformWhile
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val LOAD_KEY = "load"
private const val WATCH_KEY = "watch"
private const val NAVIGATE_KEY = "navigate"

/**
 * Observes the stored theme and Haptics and the section open beside the list, saves the Haptics switch and goes where
 * the user asks through [navigation] (NAV-03); it never writes State (MVI-07). A save that fails is a partial that
 * names the position (S520), never a throw.
 */
internal class SettingsListProcessor(
    private val settings: SettingsStore,
    private val navigation: SettingsNavigation,
    private val toasts: SettingsToasts<SettingsListIntent>,
) : Processor<SettingsListIntent, SettingsListState, SettingsListPartial, Nothing> {
    /** Held while a save and its result are handed on, so saves are applied in the order they were made (MVI-12). */
    private val saves = Mutex()

    override fun process(
        intent: SettingsListIntent,
        state: () -> SettingsListState,
    ): Flow<Output<SettingsListPartial, Nothing>> = flow {
        when (intent) {
            SettingsListIntent.Load, SettingsListIntent.Retry -> {
                // `Retry` is the notice's action too, so it clears the notice first; the start `Load` has none.
                if (intent == SettingsListIntent.Retry) emit(Output.Partial(SettingsListPartial.RefreshNoticesCleared))
                emit(Output.Partial(SettingsListPartial.Loading))
                values().collect { emit(Output.Partial(it)) }
            }

            SettingsListIntent.WatchSection -> sections().collect { emit(Output.Partial(it)) }

            SettingsListIntent.OpenAppearance -> navigation.open(SettingsSectionId.Appearance)

            SettingsListIntent.OpenTrackers -> navigation.open(SettingsSectionId.Trackers)

            SettingsListIntent.OpenPrivacy -> navigation.open(SettingsSectionId.Privacy)

            SettingsListIntent.OpenStored -> navigation.open(SettingsSectionId.Stored)

            SettingsListIntent.OpenAbout -> navigation.open(SettingsSectionId.About)

            is SettingsListIntent.SetHaptics -> saveHaptics(intent.on)

            is SettingsListIntent.DismissNotice -> emit(
                Output.Partial(SettingsListPartial.NoticeCleared(intent.id)),
            )

            SettingsListIntent.Back -> navigation.leaveList()
        }
    }

    override fun failureOutput(intent: SettingsListIntent, failure: Throwable): Output<SettingsListPartial, Nothing>? =
        when (intent) {
            SettingsListIntent.Load, SettingsListIntent.Retry ->
                Output.Partial(SettingsListPartial.Failed(ScreenError.Unexpected))

            // A save that threw did not happen and is reported: the switch keeps nothing and the notice names it.
            is SettingsListIntent.SetHaptics -> Output.Partial(SettingsListPartial.HapticsSaveThrew(intent.on))

            SettingsListIntent.WatchSection,
            SettingsListIntent.OpenAppearance,
            SettingsListIntent.OpenTrackers,
            SettingsListIntent.OpenPrivacy,
            SettingsListIntent.OpenStored,
            SettingsListIntent.OpenAbout,
            is SettingsListIntent.DismissNotice,
            SettingsListIntent.Back,
            -> null
        }

    /**
     * Saves the Haptics position [on]. A failed save keeps it, sends its Error toast and waits for the toast's end on
     * the Store's scope (ADR 0011, decision 8): "Try again" (`Acted`) changes nothing, since its save reports its own
     * result; every other end shows the stored position again (S520).
     */
    private suspend fun FlowCollector<Output<SettingsListPartial, Nothing>>.saveHaptics(on: Boolean) {
        val change = SettingChange.Haptics(on)
        val failed = saves.withLock {
            when (settings.save(change)) {
                is Outcome.Success -> {
                    emit(Output.Partial(SettingsListPartial.HapticsSaved))
                    null
                }

                is Outcome.Failure -> {
                    val toast = toasts.show(didNotSaveToast(change, toasts))
                    emit(Output.Partial(SettingsListPartial.HapticsSaveFailed(on, toast)))
                    toast
                }
            }
        }
        if (failed != null && failed.awaitEnded() != ToastEnd.Acted) {
            emit(Output.Partial(SettingsListPartial.KeptReleased(on, failed)))
        }
    }

    /** The stored theme, Haptics and lock together; a failed read ends the stream with its failure. */
    private fun values(): Flow<SettingsListPartial> = combine(
        settings.texts(SettingKey.ThemeMode),
        settings.texts(SettingKey.Haptics),
        settings.texts(SettingKey.LockOn),
    ) { theme, haptics, lock ->
        failureOf(theme, haptics, lock) ?: Outcome.Success(
            SettingsListPartial.Loaded(themeChoiceOf(theme.text()), hapticsOn(haptics.text()), privacyOn(lock.text())),
        )
    }.transformWhile { outcome ->
        when (outcome) {
            is Outcome.Success -> emit(outcome.value)
            is Outcome.Failure -> emit(SettingsListPartial.Failed(outcome.error.toFailure()))
        }
        outcome is Outcome.Success
    }

    /** The section open beside the list, from the navigation's open flags. */
    private fun sections(): Flow<SettingsListPartial> = combine(
        navigation.appearanceIsOpen,
        navigation.trackersIsOpen,
        navigation.privacyIsOpen,
        navigation.storedIsOpen,
        navigation.aboutIsOpen,
    ) { appearance, trackers, privacy, stored, about ->
        val section = when {
            appearance -> SettingsSectionId.Appearance
            trackers -> SettingsSectionId.Trackers
            privacy -> SettingsSectionId.Privacy
            stored -> SettingsSectionId.Stored
            about -> SettingsSectionId.About
            else -> null
        }
        SettingsListPartial.SectionChanged(section)
    }
}

/** Every store error means the settings did not load; a new error kind must be placed here (UI-16). */
private fun AppError.toFailure(): SettingsListFailure = when (this) {
    AppError.NotFound, AppError.Invalid, AppError.Storage, AppError.NotAvailable, AppError.Unexpected ->
        SettingsListFailure.DidNotLoad
}

/**
 * How each list intent runs (MVI-12): a new load ends the running one's subscription and takes its place; the section
 * is followed by one subscription; Haptics saves are applied in order; taps in the same event navigate once.
 */
internal fun settingsListPolicy(intent: SettingsListIntent): IntentPolicy = when (intent) {
    SettingsListIntent.Load, SettingsListIntent.Retry -> IntentPolicy.Latest(LOAD_KEY)

    SettingsListIntent.WatchSection -> IntentPolicy.Once(WATCH_KEY)

    // Concurrent, because a failed save waits for its toast and must not hold back later saves; `saves` keeps their
    // results in the order they were made.
    is SettingsListIntent.SetHaptics -> IntentPolicy.Concurrent

    SettingsListIntent.OpenAppearance,
    SettingsListIntent.OpenTrackers,
    SettingsListIntent.OpenPrivacy,
    SettingsListIntent.OpenStored,
    SettingsListIntent.OpenAbout,
    SettingsListIntent.Back,
    -> IntentPolicy.Once(NAVIGATE_KEY)

    // Concurrent: two dismissals in one frame are two removals, and none may be dropped.
    is SettingsListIntent.DismissNotice -> IntentPolicy.Concurrent
}
