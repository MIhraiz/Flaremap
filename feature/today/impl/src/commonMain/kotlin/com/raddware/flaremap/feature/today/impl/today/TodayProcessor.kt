package com.raddware.flaremap.feature.today.impl.today

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.mvi.IntentPolicy
import com.raddware.flaremap.core.mvi.Output
import com.raddware.flaremap.core.mvi.Processor
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.feature.today.api.TodayNavigation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

private const val LOAD_KEY = "load"
private const val NAVIGATE_KEY = "navigate"
private const val DISMISS_KEY = "dismiss"

/** How long Today waits before it reads the active person again after a failed read, as the app's root does (S797). */
internal val ActivePersonReadPause: Duration = 5.seconds

/**
 * Observes the active person and goes where the user asks through [navigation] (NAV-03); it never writes State
 * (MVI-07). `Load` and `Retry` collect the person until a newer one replaces them, so switching, changing or deleting
 * the person elsewhere shows without a reload. A failed read ends [ActivePerson]'s stream, so it is read again after
 * [ActivePersonReadPause], for as long as it fails: the avatar never stays on a person who was switched away from. Who
 * the active person is, a hidden one included, is [ActivePerson]'s answer alone: Today shows whoever it gives, as every
 * other screen does.
 */
internal class TodayProcessor(private val activePerson: ActivePerson, private val navigation: TodayNavigation) :
    Processor<TodayIntent, TodayState, TodayPartial, Nothing> {
    override fun process(intent: TodayIntent, state: () -> TodayState): Flow<Output<TodayPartial, Nothing>> = flow {
        when (intent) {
            TodayIntent.Load, TodayIntent.Retry -> {
                // `Retry` is the notice's action too, so it clears the notice first; the start `Load` has none.
                if (intent == TodayIntent.Retry) emit(Output.Partial(TodayPartial.NoticeCleared))
                emit(Output.Partial(TodayPartial.Loading))
                activePerson.readings().collect { result ->
                    when (result) {
                        is Outcome.Success -> {
                            // A notice not sent yet is no longer true (S972).
                            emit(Output.Partial(TodayPartial.NoticeCleared))
                            emit(Output.Partial(TodayPartial.Loaded(result.value?.toTodayPerson())))
                        }

                        is Outcome.Failure -> emit(Output.Partial(TodayPartial.Failed(result.error.toTodayFailure())))
                    }
                }
            }

            TodayIntent.OpenPersonSwitcher -> navigation.openPersonSwitcher()

            TodayIntent.OpenSettings -> navigation.openSettings()

            TodayIntent.DismissNotice -> emit(Output.Partial(TodayPartial.NoticeCleared))
        }
    }

    override fun failureOutput(intent: TodayIntent, failure: Throwable): Output<TodayPartial, Nothing>? =
        when (intent) {
            TodayIntent.Load, TodayIntent.Retry -> Output.Partial(TodayPartial.Failed(ScreenError.Unexpected))
            TodayIntent.OpenPersonSwitcher, TodayIntent.OpenSettings, TodayIntent.DismissNotice -> null
        }
}

/**
 * The active person, read again [ActivePersonReadPause] after each failed read, without end. Only the first failure
 * since the last good read is given, so a notice the user closed does not come back with each new try.
 */
private fun ActivePerson.readings(): Flow<Outcome<Person?>> = flow {
    while (true) {
        emitAll(observe())
        delay(ActivePersonReadPause)
    }
}.distinctUntilChanged { before, now -> before is Outcome.Failure && now is Outcome.Failure }

/** The person as the bar shows them. */
private fun Person.toTodayPerson(): TodayPerson = TodayPerson(name = name, accent = accent, shape = shape)

/** Every data error means the person did not load; a new error kind must be placed here (UI-16). */
private fun AppError.toTodayFailure(): TodayFailure = when (this) {
    AppError.NotFound, AppError.Invalid, AppError.Storage, AppError.NotAvailable, AppError.Unexpected ->
        TodayFailure.DidNotLoad
}

/**
 * How each of Today's intents runs (MVI-12): a new load ends the running one's subscription and takes its place. The
 * avatar and Settings share one key, so taps on both in the same event open one of them.
 */
internal fun todayPolicy(intent: TodayIntent): IntentPolicy = when (intent) {
    TodayIntent.Load, TodayIntent.Retry -> IntentPolicy.Latest(LOAD_KEY)
    TodayIntent.OpenPersonSwitcher, TodayIntent.OpenSettings -> IntentPolicy.Once(NAVIGATE_KEY)
    TodayIntent.DismissNotice -> IntentPolicy.Once(DISMISS_KEY)
}
