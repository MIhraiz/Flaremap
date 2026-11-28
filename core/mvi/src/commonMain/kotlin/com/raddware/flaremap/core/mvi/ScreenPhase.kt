package com.raddware.flaremap.core.mvi

/**
 * What a screen can show, held in the `phase` field of its State (MVI-01). A screen's State starts as
 * [Loading]; [Error] is only for when there is nothing to show (MVI-02).
 */
public sealed interface ScreenPhase {
    public data object Loading : ScreenPhase

    public data object Empty : ScreenPhase

    public data class Error(public val error: ScreenError) : ScreenPhase

    public data class Content(public val isRefreshing: Boolean = false) : ScreenPhase
}
