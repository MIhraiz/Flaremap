package com.raddware.flaremap

import com.raddware.flaremap.core.platform.HapticEffect
import com.raddware.flaremap.core.platform.HapticResult
import com.raddware.flaremap.core.platform.Haptics
import org.koin.core.annotation.Single
import platform.CoreHaptics.CHHapticEngine
import platform.UIKit.UINotificationFeedbackGenerator
import platform.UIKit.UINotificationFeedbackType
import platform.UIKit.UISelectionFeedbackGenerator
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/**
 * Found by the common scan. Available where the hardware plays haptics (not on iPad). The feedback generators are used
 * on the main thread, whichever thread calls; the effects are S6 in `docs/DECISIONS-TO-REVIEW.md`.
 */
@Single
internal class IosHaptics : Haptics {
    override val isAvailable: Boolean = CHHapticEngine.capabilitiesForHardware().supportsHaptics

    override fun play(effect: HapticEffect): HapticResult {
        if (!isAvailable) return HapticResult.NotAvailable
        dispatch_async(dispatch_get_main_queue()) {
            when (effect) {
                HapticEffect.Tick -> UISelectionFeedbackGenerator().selectionChanged()

                HapticEffect.Confirm ->
                    UINotificationFeedbackGenerator()
                        .notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeSuccess)
            }
        }
        return HapticResult.Played
    }
}
