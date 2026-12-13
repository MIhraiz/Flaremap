package com.raddware.flaremap.feature.settings.impl.about

import com.raddware.flaremap.core.mvi.ScreenPhase
import kotlin.test.Test
import kotlin.test.assertEquals

/** The one partial About has, in each phase it uses (MVI-06). */
class AboutReducerTest {
    @Test
    fun theVersionMakesTheScreenContentFromEveryPhase() {
        val phases = listOf(ScreenPhase.Loading, ScreenPhase.Content())
        for (phase in phases) {
            assertEquals(
                AboutState(ScreenPhase.Content(), "1.2.3"),
                AboutReducer.reduce(AboutState(phase, "0.0.1"), AboutPartial.Loaded("1.2.3")),
            )
        }
    }

    /** A build with no version is still content: the screen leaves the version line out. */
    @Test
    fun anEmptyVersionIsStillContent() {
        assertEquals(AboutState(ScreenPhase.Content(), ""), AboutReducer.reduce(AboutState(), AboutPartial.Loaded("")))
    }
}
