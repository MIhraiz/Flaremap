package com.raddware.flaremap

import org.koin.core.annotation.Single
import platform.Foundation.NSLocale
import platform.Foundation.preferredLanguages

/** Found by the common scan. The first of the user's preferred languages, such as `ar-JO`. */
@Single
internal class IosDeviceLanguage : DeviceLanguage {
    override fun tag(): String = NSLocale.preferredLanguages.firstOrNull() as? String ?: ""
}
