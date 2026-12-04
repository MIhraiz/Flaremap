package com.raddware.flaremap

/**
 * The debug crash banner at the window root (ADR 0010, decision 3; B2): this run's [records], newest first, whether
 * the banner [isShown], and whether the record [isRecordOpen]. It is not a screen's State, so it has no `ScreenPhase`.
 */
internal data class CrashBannerState(
    val records: List<CrashFeedRecord> = emptyList(),
    val isShown: Boolean = false,
    val isRecordOpen: Boolean = false,
)

internal sealed interface CrashBannerIntent {
    /** The start intent: follows the feed for the Store's life. */
    data object ObserveRecords : CrashBannerIntent

    /** Hides the banner; a different crash shows it again. */
    data object Dismiss : CrashBannerIntent

    data object OpenRecord : CrashBannerIntent

    data object CloseRecord : CrashBannerIntent
}

internal sealed interface CrashBannerPartial {
    /** The feed's records changed: a crash came, or the newest one came again. */
    data class RecordsChanged(val records: List<CrashFeedRecord>) : CrashBannerPartial

    data object Dismissed : CrashBannerPartial

    data object RecordOpened : CrashBannerPartial

    data object RecordClosed : CrashBannerPartial
}
