package com.raddware.flaremap

import com.raddware.flaremap.core.mvi.Reducer

/** The shell's only State writer (MVI-05). Each hide reason is kept apart, so one ending does not show the shell. */
internal object ShellReducer : Reducer<ShellState, ShellPartial> {
    override fun reduce(state: ShellState, partial: ShellPartial): ShellState = when (partial) {
        is ShellPartial.DestinationChanged -> state.copy(destination = partial.destination, above = partial.above)

        is ShellPartial.HiddenChanged -> state.copy(
            hiddenFor = if (partial.isHidden) state.hiddenFor + partial.reason else state.hiddenFor - partial.reason,
        )

        is ShellPartial.HeldChanged -> state.copy(isChangeHeld = partial.isHeld)
    }
}
