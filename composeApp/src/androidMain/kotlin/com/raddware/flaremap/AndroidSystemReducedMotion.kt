package com.raddware.flaremap

import android.content.ContentResolver
import android.content.Context
import android.database.ContentObserver
import android.provider.Settings
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import org.koin.core.annotation.Single

/**
 * Found by the common scan; the `Context` comes from `androidContext()` (ADR 0005). The device asks for reduced motion
 * when its animator duration scale is 0, which "Remove animations" in the accessibility settings also sets. The value
 * is followed through a content observer while it is collected.
 */
@Single
internal class AndroidSystemReducedMotion(context: Context) : SystemReducedMotion {
    private val resolver: ContentResolver = context.contentResolver

    override fun observe(): Flow<Boolean> = callbackFlow {
        val observer = object : ContentObserver(null) {
            override fun onChange(selfChange: Boolean) {
                trySend(animationsOff())
            }
        }
        val scale = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        resolver.registerContentObserver(scale, false, observer)
        trySend(animationsOff())
        awaitClose { resolver.unregisterContentObserver(observer) }
    }.distinctUntilChanged()

    /** Not set is the normal scale, 1. */
    private fun animationsOff(): Boolean =
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
}
