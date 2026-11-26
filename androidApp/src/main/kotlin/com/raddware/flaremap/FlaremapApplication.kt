package com.raddware.flaremap

import android.app.Application

/** Starts the app once per process, before any activity. */
class FlaremapApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startFlaremap(this)
    }
}
