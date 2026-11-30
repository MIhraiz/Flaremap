package com.raddware.flaremap

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import org.koin.core.annotation.Single
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
import platform.UIKit.UIAccessibilityReduceMotionStatusDidChangeNotification

/**
 * Found by the common scan. The device asks for reduced motion when Reduce Motion is on in the accessibility
 * settings; the system's notification for it is followed while the value is collected.
 */
@Single
internal class IosSystemReducedMotion : SystemReducedMotion {
    override fun observe(): Flow<Boolean> = callbackFlow {
        val center = NSNotificationCenter.defaultCenter
        val token = center.addObserverForName(
            name = UIAccessibilityReduceMotionStatusDidChangeNotification,
            `object` = null,
            queue = NSOperationQueue.mainQueue,
        ) { _ -> trySend(UIAccessibilityIsReduceMotionEnabled()) }
        trySend(UIAccessibilityIsReduceMotionEnabled())
        awaitClose { center.removeObserver(token) }
    }.distinctUntilChanged()
}
