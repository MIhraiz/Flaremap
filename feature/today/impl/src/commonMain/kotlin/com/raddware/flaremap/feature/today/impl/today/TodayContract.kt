package com.raddware.flaremap.feature.today.impl.today

import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * Today with its top bar only; its cards come later (P1 plan, `today` row 0). [person] is the active person the bar's
 * avatar shows, `null` until they load and while nobody is in the app, which is `Content` too: the bar then has
 * Settings and no avatar (S930). [notice] is a message shown while Today stays, cleared by an intent, or when the
 * person loads again before it was sent (ADR 0010, decision 2; MVI-10; S972). [isOutOfDate] is true from a failed read
 * until the next good one while something is shown: what is shown may be old, and the notice's toast still holds.
 */
internal data class TodayState(
    val phase: ScreenPhase = ScreenPhase.Loading,
    val person: TodayPerson? = null,
    val notice: TodayNotice? = null,
    val isOutOfDate: Boolean = false,
)

/** The active person as the bar's avatar shows them. */
internal data class TodayPerson(val name: String, val accent: Accent, val shape: IdentityShape)

/** What Today tells the user while it stays. It is State, not an Effect (MVI-10). */
internal sealed interface TodayNotice {
    /** The active person stopped loading while Today is shown; what is shown stays (MVI-02). */
    data object RefreshFailed : TodayNotice
}

/** Today's own failures (UI-16). A failure the code has no kind for stays `ScreenError.Unexpected`. */
internal sealed interface TodayFailure : ScreenError.Specific {
    /** The active person did not load and nothing is shown yet. */
    data object DidNotLoad : TodayFailure
}

internal sealed interface TodayIntent {
    /** A start intent: observes the active person. */
    data object Load : TodayIntent

    /** Clears the notice, then observes the active person again: "Try again". */
    data object Retry : TodayIntent

    /** The avatar: opens the person switcher. */
    data object OpenPersonSwitcher : TodayIntent

    /** The Settings button. */
    data object OpenSettings : TodayIntent

    /** Closes the notice. */
    data object DismissNotice : TodayIntent
}

internal sealed interface TodayPartial {
    data object Loading : TodayPartial

    /** The active person, or nobody. */
    data class Loaded(val person: TodayPerson?) : TodayPartial

    /** The person did not load; once Today is shown the Reducer makes it the refresh notice instead (MVI-02). */
    data class Failed(val error: ScreenError) : TodayPartial

    data object NoticeCleared : TodayPartial
}
