package com.raddware.flaremap.feature.checkin.impl.form

import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import com.raddware.flaremap.core.ui.InputSync

/**
 * The syncs of the notes on screen, one for each, because State keeps for each note whether its typing is still on the
 * way ([CheckInState.pendingMetrics]). Read at a tap, it knows typing made in that same event.
 */
@Stable
internal class NoteSyncs {
    private val syncs = mutableStateListOf<InputSync>()

    val areSettled: Boolean get() = syncs.all { it.isSettled }

    fun add(sync: InputSync) {
        syncs += sync
    }

    fun remove(sync: InputSync) {
        syncs -= sync
    }
}
