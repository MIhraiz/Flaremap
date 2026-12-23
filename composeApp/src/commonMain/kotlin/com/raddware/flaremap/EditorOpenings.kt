package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute
import com.raddware.flaremap.feature.people.api.PersonEditorRoute
import com.raddware.flaremap.feature.treatments.api.AsNeededRoute
import com.raddware.flaremap.feature.treatments.api.TreatmentEditorRoute

/**
 * Numbers each new editor of one kind so it is never equal to one still kept, still leaving or waiting to leave: an
 * equal route would be the old entry, with its ViewModel and its saved text (ADR 0004, amendments of 2026-12-20 and
 * 2026-12-22; S1040, S1045). After a process end it goes on from the number saved with the stacks, because an editor
 * that waited to leave is not in them while the host's saved state for it stays (S1220). [numberOf] is the number of a
 * route of this kind, `null` for any other route.
 */
internal class EditorOpenings(private val navigator: AppNavigator, private val numberOf: (NavKey) -> Int?) {
    /**
     * The number the next editor gets: past every editor numbered through here, and past every editor in the stacks
     * when this was made, which is before a restored editor's ViewModel, as the editor needs its feature's navigation.
     */
    private var next = pastKept()

    /** A new editor's number, past every other; called on the main thread, as the navigation's wishes are. */
    fun next(): Int {
        val opening = maxOf(next, pastKept(), navigator.restoredOpening)
        next = opening + 1
        return opening
    }

    private fun pastKept(): Int = navigator.snapshot().stacks.flatten().mapNotNull(numberOf).maxOfOrNull { it + 1 } ?: 0
}

/**
 * The number this route is told apart by, `null` for a route without one. [AppNavigator] saves the next number past all
 * of them, so a new route with an `opening` is added here.
 */
internal val NavKey.openingNumber: Int?
    get() = when (this) {
        is CheckInRoute -> opening
        is IllnessEditorRoute -> opening
        is PersonEditorRoute -> opening
        is TreatmentEditorRoute -> opening
        is AsNeededRoute -> opening
        else -> null
    }
