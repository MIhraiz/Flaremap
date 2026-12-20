package com.raddware.flaremap

import android.content.Context
import android.view.View
import android.view.ViewTreeObserver
import org.koin.android.ext.koin.androidContext
import org.koin.mp.KoinPlatform

/** Called once, from the `Application`, so that recreating an activity does not start Koin again. */
public fun startFlaremap(context: Context) {
    startAppKoin { androidContext(context) }
}

/**
 * Holds [content]'s first frame, and with it the system's launch screen, until the stored language, theme and motion
 * have been read, the start is decided (ADR 0014) and the root has composed the app's screens, or the start error, in
 * them (owner, 2026-12-12; ADR 0007), so the frame drawn after the launch screen is never the in-app logo. Each frame
 * before that is cancelled and asked for again; then the listener removes itself. A setting that cannot be
 * read counts as read, and a start that cannot be read shows the start error, so a failing store does not hold it.
 */
public fun holdFirstFrameUntilSettingsRead(content: View) {
    val startup = KoinPlatform.getKoin().get<StartupSettings>()
    val observer = content.viewTreeObserver
    observer.addOnPreDrawListener(
        object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                val ready = startup.isContentComposed.value
                if (ready) content.viewTreeObserver.removeOnPreDrawListener(this)
                return ready
            }
        },
    )
}
