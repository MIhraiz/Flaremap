package com.raddware.flaremap

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import com.raddware.flaremap.core.platform.MaskingCoverage
import com.raddware.flaremap.core.platform.MaskingResult
import com.raddware.flaremap.core.platform.ScreenMasking
import org.koin.core.annotation.Single

/**
 * Found by the common scan and made when Koin starts, so it knows every activity from the first one. Masking sets
 * `FLAG_SECURE` on each activity's window, which blanks the app switcher's preview and blocks screenshots and screen
 * recordings (owner, 16-b6). It is off until [setMasked] turns it on (S9 in `docs/DECISIONS-TO-REVIEW.md`).
 */
@Single(createdAtStart = true)
internal class AndroidScreenMasking(context: Context) : ScreenMasking {
    private val main = Handler(Looper.getMainLooper())
    private val windows = MaskedWindows<Activity> { activity, masked -> activity.setSecure(masked) }

    private val following = context.followActivities(
        object : ActivityLifecycleAdapter() {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
                windows.opened(activity)
            }

            override fun onActivityDestroyed(activity: Activity) {
                windows.closed(activity)
            }
        },
    )

    override val coverage: MaskingCoverage =
        if (following) MaskingCoverage.AppSwitcherAndScreenshots else MaskingCoverage.NotAvailable

    /** Applied on the main thread, where windows are changed, whichever thread calls. */
    override fun setMasked(masked: Boolean): MaskingResult {
        if (!following) return MaskingResult.NotAvailable
        main.post { windows.setMasked(masked) }
        return MaskingResult.Applied
    }
}

private fun Activity.setSecure(masked: Boolean) {
    if (masked) {
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    } else {
        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
}
