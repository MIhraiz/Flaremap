package com.raddware.flaremap

import com.raddware.flaremap.core.common.BuildInfo
import org.koin.core.annotation.Single
import platform.Foundation.NSBundle
import platform.UIKit.UIDevice

/**
 * Found by the common scan. Debug is the `FlaremapDebugBuild` key of `Info.plist`, which Xcode fills
 * from the `FLAREMAP_DEBUG_BUILD` setting: YES in Debug, NO in Release (ADR 0003).
 */
@Single
internal class IosBuildInfo : BuildInfo {
    override val isDebug: Boolean = isDebugBuild(infoValue("FlaremapDebugBuild"))
    override val appVersion: String = infoValue("CFBundleShortVersionString").orEmpty()
    override val platform: String = "iOS"
    override val buildNumber: String = infoValue("CFBundleVersion").orEmpty()
    override val systemVersion: String = UIDevice.currentDevice.let { "${it.systemName} ${it.systemVersion}" }
}

/** Only YES is a debug build; a missing key or any other value is not. */
internal fun isDebugBuild(value: String?): Boolean = value == "YES"

private fun infoValue(key: String): String? = NSBundle.mainBundle.objectForInfoDictionaryKey(key) as? String
