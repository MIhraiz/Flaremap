package com.raddware.flaremap.feature.settings.impl.about

import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.ScreenPhase

/** About's only State writer (MVI-05): the version arrives and the screen is content. */
internal object AboutReducer : Reducer<AboutState, AboutPartial> {
    override fun reduce(state: AboutState, partial: AboutPartial): AboutState = when (partial) {
        is AboutPartial.Loaded -> state.copy(phase = ScreenPhase.Content(), version = partial.version)
    }
}
