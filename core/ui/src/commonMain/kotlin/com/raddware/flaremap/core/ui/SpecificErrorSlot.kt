package com.raddware.flaremap.core.ui

import androidx.compose.runtime.Composable
import com.raddware.flaremap.core.mvi.ScreenError

/**
 * The error slot of a screen whose feature declares its own failure type [F] (ADR 0010, decision 2; UI-16). A value
 * of [F] goes to [failure], which words each kind with a `when` without `else`, so a new kind does not compile until
 * it has a message and an action. Every other [ScreenError] goes to the default slot, whose generic message is only
 * the last resort. Use it as `ScreenStateSlots(error = specificErrorSlot<ListFailure> { failure -> ... })`; the
 * composable closes over the screen's `onIntent`.
 */
public inline fun <reified F : ScreenError.Specific> specificErrorSlot(
    noinline failure: @Composable (failure: F) -> Unit,
): @Composable (error: ScreenError, onRetry: () -> Unit) -> Unit = narrowedErrorSlot(narrow = { it as? F }, failure)

/** Holds the composable part of [specificErrorSlot], so nothing composable is inlined into a feature. */
@PublishedApi
internal fun <F : ScreenError.Specific> narrowedErrorSlot(
    narrow: (ScreenError) -> F?,
    failure: @Composable (failure: F) -> Unit,
): @Composable (error: ScreenError, onRetry: () -> Unit) -> Unit = { error, onRetry ->
    val own = narrow(error)
    if (own != null) failure(own) else DefaultError(error, onRetry)
}
