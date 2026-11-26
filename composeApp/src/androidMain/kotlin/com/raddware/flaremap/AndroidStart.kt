package com.raddware.flaremap

import android.content.Context
import org.koin.android.ext.koin.androidContext

/** Called once, from the `Application`, so that recreating an activity does not start Koin again. */
public fun startFlaremap(context: Context) {
    startAppKoin { androidContext(context) }
}
