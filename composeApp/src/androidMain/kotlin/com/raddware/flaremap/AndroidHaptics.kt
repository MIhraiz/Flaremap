package com.raddware.flaremap

import android.app.Activity
import android.content.Context
import android.os.Vibrator
import android.view.HapticFeedbackConstants
import android.view.View
import com.raddware.flaremap.core.platform.HapticEffect
import com.raddware.flaremap.core.platform.HapticResult
import com.raddware.flaremap.core.platform.Haptics
import org.koin.core.annotation.Single

/**
 * Found by the common scan and made when Koin starts, so it follows activities from the first one. Plays through the
 * resumed activity's view, which needs no permission and follows the system's touch-feedback setting (S5 in
 * `docs/DECISIONS-TO-REVIEW.md`). With no activity resumed, nothing can play and [play] answers
 * [HapticResult.NotAvailable].
 */
@Single(createdAtStart = true)
internal class AndroidHaptics(context: Context) : Haptics {
    private val view = Resumed<View>()

    private val following = context.followActivities(
        object : ActivityLifecycleAdapter() {
            override fun onActivityResumed(activity: Activity) {
                view.onResumed(activity.window.decorView)
            }

            override fun onActivityPaused(activity: Activity) {
                view.onPaused(activity.window.decorView)
            }
        },
    )

    override val isAvailable: Boolean = context.getSystemService(Vibrator::class.java)?.hasVibrator() == true

    override fun play(effect: HapticEffect): HapticResult {
        val target = view.current
        if (!isAvailable || !following || target == null) return HapticResult.NotAvailable
        target.post { target.performHapticFeedback(effect.feedbackConstant()) }
        return HapticResult.Played
    }
}

/** The platform effect for each moment (S6 in `docs/DECISIONS-TO-REVIEW.md`). */
internal fun HapticEffect.feedbackConstant(): Int = when (this) {
    HapticEffect.Tick -> HapticFeedbackConstants.CLOCK_TICK
    HapticEffect.Confirm -> HapticFeedbackConstants.CONFIRM
}
