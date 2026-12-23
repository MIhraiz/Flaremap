package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey

/**
 * Numbers each new editor of one kind so it is never equal to one still kept, still leaving or waiting to leave: an
 * equal route would be the old entry, with its ViewModel and its saved text (ADR 0004, amendments of 2026-12-20 and
 * 2026-12-22; S1040, S1045). [numberOf] is the number of a route of this kind, `null` for any other route.
 */
internal class EditorOpenings(private val navigator: AppNavigator, private val numberOf: (NavKey) -> Int?) {
    /**
     * The number the next editor gets: past every editor numbered through here, and past every editor in the stacks
     * when this was made, which is before a restored editor's ViewModel, as the editor needs its feature's navigation.
     */
    private var next = pastKept()

    /** A new editor's number, past every other; called on the main thread, as the navigation's wishes are. */
    fun next(): Int {
        val opening = maxOf(next, pastKept())
        next = opening + 1
        return opening
    }

    private fun pastKept(): Int = navigator.snapshot().stacks.flatten().mapNotNull(numberOf).maxOfOrNull { it + 1 } ?: 0
}
