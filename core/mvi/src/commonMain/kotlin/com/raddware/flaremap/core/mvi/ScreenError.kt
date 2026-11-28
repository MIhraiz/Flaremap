package com.raddware.flaremap.core.mvi

/** Why a screen has nothing to show. It carries no text; `core:ui` maps each case to a string (UI-03, SEC-01). */
public sealed interface ScreenError {
    public data object Offline : ScreenError

    public data object Unexpected : ScreenError
}
