package com.raddware.flaremap.feature.settings.impl.appearance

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
import com.raddware.flaremap.feature.settings.impl.SettingsToasts
import com.raddware.flaremap.feature.settings.impl.choice.SettingChange
import com.raddware.flaremap.feature.settings.impl.choice.displaySizeChoiceOf
import com.raddware.flaremap.feature.settings.impl.choice.failureOf
import com.raddware.flaremap.feature.settings.impl.choice.languageChoiceOf
import com.raddware.flaremap.feature.settings.impl.choice.motionChoiceOf
import com.raddware.flaremap.feature.settings.impl.choice.save
import com.raddware.flaremap.feature.settings.impl.choice.text
import com.raddware.flaremap.feature.settings.impl.choice.texts
import com.raddware.flaremap.feature.settings.impl.choice.themeChoiceOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.transformWhile
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val LOAD_KEY = "load"
private const val SHEET_KEY = "sheet"
private const val NAVIGATE_KEY = "navigate"

/**
 * Observes the four stored choices, saves the one the user taps and goes where the user asks through [navigation]
 * (NAV-03); it never writes State (MVI-07). A save that fails is a partial that names the change (S520), never a
 * throw. `Load` and `Retry` collect the store's streams until a newer one replaces them, so a change made elsewhere
 * shows without a reload.
 */
internal class AppearanceProcessor(
    private val settings: SettingsStore,
    private val navigation: SettingsNavigation,
    private val toasts: SettingsToasts<AppearanceIntent>,
) : Processor<AppearanceIntent, AppearanceState, AppearancePartial, Nothing> {
    /** Held while a save and its result are handed on, so saves are applied in the order they were made (MVI-12). */
    private val saves = Mutex()

    override fun process(
        intent: AppearanceIntent,
        state: () -> AppearanceState,
    ): Flow<Output<AppearancePartial, Nothing>> = flow {
        when (intent) {
            AppearanceIntent.Load, AppearanceIntent.Retry -> {
                // `Retry` is the notice's action too, so it clears the notice first; the start `Load` has none.
                if (intent == AppearanceIntent.Retry) emit(Output.Partial(AppearancePartial.RefreshNoticesCleared))
                emit(Output.Partial(AppearancePartial.Loading))
                values().collect { emit(Output.Partial(it)) }
            }

            is AppearanceIntent.Choose -> {
                // Choosing a language closes the sheet at once, whether or not the save works.
                if (intent.change is SettingChange.Language) emit(Output.Partial(AppearancePartial.LanguageSheetClosed))
                save(intent.change)
            }

            AppearanceIntent.OpenLanguageSheet -> emit(Output.Partial(AppearancePartial.LanguageSheetOpened))

            AppearanceIntent.CloseLanguageSheet -> emit(Output.Partial(AppearancePartial.LanguageSheetClosed))

            is AppearanceIntent.DismissNotice -> emit(Output.Partial(AppearancePartial.NoticeCleared(intent.id)))

            AppearanceIntent.Back -> navigation.leaveAppearance()
        }
    }

    override fun failureOutput(intent: AppearanceIntent, failure: Throwable): Output<AppearancePartial, Nothing>? =
        when (intent) {
            AppearanceIntent.Load, AppearanceIntent.Retry ->
                Output.Partial(AppearancePartial.Failed(ScreenError.Unexpected))

            // A save that threw did not happen and is reported: its setting keeps nothing and the notice names it.
            is AppearanceIntent.Choose -> Output.Partial(AppearancePartial.SaveThrew(intent.change))

            AppearanceIntent.OpenLanguageSheet,
            AppearanceIntent.CloseLanguageSheet,
            is AppearanceIntent.DismissNotice,
            AppearanceIntent.Back,
            -> null
        }

    /**
     * Saves [change]. A failed save keeps the choice, sends its Error toast and waits for the toast's end on the
     * Store's scope (ADR 0011, decision 8): "Try again" (`Acted`) changes nothing, since its save reports its own
     * result; every other end shows the stored value again (S520).
     */
    private suspend fun FlowCollector<Output<AppearancePartial, Nothing>>.save(change: SettingChange) {
        val failed = saves.withLock {
            when (settings.save(change)) {
                is Outcome.Success -> {
                    emit(Output.Partial(AppearancePartial.Saved(change)))
                    null
                }

                is Outcome.Failure -> {
                    val toast = toasts.show(didNotSaveToast(change, toasts))
                    emit(Output.Partial(AppearancePartial.SaveFailed(change, toast)))
                    toast
                }
            }
        }
        if (failed != null && failed.awaitEnded() != ToastEnd.Acted) {
            emit(Output.Partial(AppearancePartial.KeptReleased(change, failed)))
        }
    }

    /** The four stored choices together, each change as one partial; a failed read ends the stream with its failure. */
    private fun values(): Flow<AppearancePartial> = combine(
        settings.texts(SettingKey.ThemeMode),
        settings.texts(SettingKey.Language),
        settings.texts(SettingKey.DisplaySize),
        settings.texts(SettingKey.MotionMode),
    ) { theme, language, displaySize, motion ->
        failureOf(theme, language, displaySize, motion) ?: Outcome.Success(
            AppearanceValues(
                theme = themeChoiceOf(theme.text()),
                language = languageChoiceOf(language.text()),
                displaySize = displaySizeChoiceOf(displaySize.text()),
                motion = motionChoiceOf(motion.text()),
            ),
        )
    }.transformWhile { outcome ->
        when (outcome) {
            is Outcome.Success -> emit(AppearancePartial.Loaded(outcome.value))
            is Outcome.Failure -> emit(AppearancePartial.Failed(outcome.error.toFailure()))
        }
        outcome is Outcome.Success
    }
}

/** Every store error means the choices did not load; a new error kind must be placed here (UI-16). */
private fun AppError.toFailure(): AppearanceFailure = when (this) {
    AppError.NotFound, AppError.Invalid, AppError.Storage, AppError.NotAvailable, AppError.Unexpected ->
        AppearanceFailure.DidNotLoad
}

/**
 * How each Appearance intent runs (MVI-12): a new load ends the running one's subscription and takes its place; saves
 * of one setting are applied in the order they were made; opening and closing the sheet keep their order; taps in the
 * same event navigate once.
 */
internal fun appearancePolicy(intent: AppearanceIntent): IntentPolicy = when (intent) {
    AppearanceIntent.Load, AppearanceIntent.Retry -> IntentPolicy.Latest(LOAD_KEY)

    // Concurrent, because a failed save waits for its toast and must not hold back later saves; `saves` keeps their
    // results in the order they were made.
    is AppearanceIntent.Choose -> IntentPolicy.Concurrent

    AppearanceIntent.OpenLanguageSheet, AppearanceIntent.CloseLanguageSheet -> IntentPolicy.Ordered(SHEET_KEY)

    // Concurrent: two dismissals in one frame are two removals, and none may be dropped.
    is AppearanceIntent.DismissNotice -> IntentPolicy.Concurrent

    AppearanceIntent.Back -> IntentPolicy.Once(NAVIGATE_KEY)
}
