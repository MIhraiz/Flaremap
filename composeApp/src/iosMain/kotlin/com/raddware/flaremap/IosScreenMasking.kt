package com.raddware.flaremap

import com.raddware.flaremap.core.platform.MaskingCoverage
import com.raddware.flaremap.core.platform.MaskingResult
import com.raddware.flaremap.core.platform.ScreenMasking
import org.koin.core.annotation.Single
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.NSLayoutConstraint
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationWillResignActiveNotification
import platform.UIKit.UIColor
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIView
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/**
 * Found by the common scan. iOS cannot block screenshots, so masking covers only the app switcher's preview (owner,
 * 16-b6): while masking is on, a plain cover in the app's background colour (S8, S14) is laid over every window as the
 * app is about to leave the foreground, and removed when it is active again. Off until [setMasked] turns it on (S9).
 * Its state and the windows are touched on the main thread only.
 */
@Single
internal class IosScreenMasking(private val theme: ThemeSetting) : ScreenMasking {
    private var masked = false
    private val covers = mutableListOf<UIView>()

    init {
        // The notification centre keeps both observers for the life of the process, as long as this single lives.
        val center = NSNotificationCenter.defaultCenter
        center.addObserverForName(UIApplicationWillResignActiveNotification, null, NSOperationQueue.mainQueue) { _ ->
            if (masked) showCovers()
        }
        center.addObserverForName(UIApplicationDidBecomeActiveNotification, null, NSOperationQueue.mainQueue) { _ ->
            removeCovers()
        }
    }

    override val coverage: MaskingCoverage = MaskingCoverage.AppSwitcher

    override fun setMasked(masked: Boolean): MaskingResult {
        dispatch_async(dispatch_get_main_queue()) {
            this.masked = masked
            if (!masked) removeCovers()
        }
        return MaskingResult.Applied
    }

    private fun showCovers() {
        removeCovers()
        windows().forEach { window ->
            val cover = UIView()
            cover.backgroundColor = coverColor(window)
            // Pinned by constraints, which need no C structures and so no opt-in (KT-02).
            cover.translatesAutoresizingMaskIntoConstraints = false
            window.addSubview(cover)
            NSLayoutConstraint.activateConstraints(
                listOf(
                    cover.topAnchor.constraintEqualToAnchor(window.topAnchor),
                    cover.bottomAnchor.constraintEqualToAnchor(window.bottomAnchor),
                    cover.leadingAnchor.constraintEqualToAnchor(window.leadingAnchor),
                    cover.trailingAnchor.constraintEqualToAnchor(window.trailingAnchor),
                ),
            )
            covers += cover
        }
    }

    private fun removeCovers() {
        covers.forEach { it.removeFromSuperview() }
        covers.clear()
    }

    private fun coverColor(window: UIWindow): UIColor {
        val systemIsDark = window.traitCollection.userInterfaceStyle == UIUserInterfaceStyle.UIUserInterfaceStyleDark
        val color = maskingCoverColor(theme.lastMode, systemIsDark)
        return UIColor.colorWithRed(
            red = color.red.toDouble(),
            green = color.green.toDouble(),
            blue = color.blue.toDouble(),
            alpha = color.alpha.toDouble(),
        )
    }
}

/** Every window of every connected scene. */
private fun windows(): List<UIWindow> = UIApplication.sharedApplication.connectedScenes
    .filterIsInstance<UIWindowScene>()
    .flatMap { scene -> scene.windows.filterIsInstance<UIWindow>() }
