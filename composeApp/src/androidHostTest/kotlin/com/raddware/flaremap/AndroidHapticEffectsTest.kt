package com.raddware.flaremap

import android.view.HapticFeedbackConstants
import com.raddware.flaremap.core.platform.HapticEffect
import kotlin.test.Test
import kotlin.test.assertEquals

/** The effect each moment plays (S6 in `docs/DECISIONS-TO-REVIEW.md`). */
class AndroidHapticEffectsTest {
    @Test
    fun aTickIsTheClockTick() {
        assertEquals(HapticFeedbackConstants.CLOCK_TICK, HapticEffect.Tick.feedbackConstant())
    }

    @Test
    fun aConfirmIsTheConfirmEffect() {
        assertEquals(HapticFeedbackConstants.CONFIRM, HapticEffect.Confirm.feedbackConstant())
    }
}
