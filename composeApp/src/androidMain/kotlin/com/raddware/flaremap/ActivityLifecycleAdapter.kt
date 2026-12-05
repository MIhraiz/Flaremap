package com.raddware.flaremap

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle

/**
 * The activity callbacks with nothing done in each, so a platform class overrides only the ones it needs. The
 * callbacks run on the main thread.
 */
internal open class ActivityLifecycleAdapter : Application.ActivityLifecycleCallbacks {
    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        // Nothing by default.
    }

    override fun onActivityStarted(activity: Activity) {
        // Nothing by default.
    }

    override fun onActivityResumed(activity: Activity) {
        // Nothing by default.
    }

    override fun onActivityPaused(activity: Activity) {
        // Nothing by default.
    }

    override fun onActivityStopped(activity: Activity) {
        // Nothing by default.
    }

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {
        // Nothing by default.
    }

    override fun onActivityDestroyed(activity: Activity) {
        // Nothing by default.
    }
}

/**
 * Registers [callbacks] for every activity of the app. Returns false, and registers nothing, if [this] does not lead
 * to the `Application`, which `androidContext()` always does (ADR 0005).
 */
internal fun Context.followActivities(callbacks: Application.ActivityLifecycleCallbacks): Boolean {
    val application = applicationContext as? Application ?: return false
    application.registerActivityLifecycleCallbacks(callbacks)
    return true
}
