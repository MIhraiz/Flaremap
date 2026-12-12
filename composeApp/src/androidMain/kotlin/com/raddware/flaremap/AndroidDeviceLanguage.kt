package com.raddware.flaremap

import org.koin.core.annotation.Single
import java.util.Locale

/**
 * Found by the common scan. The process's default locale, which Android sets from the device's first language and
 * updates on a configuration change; the activity is recreated then, so the root reads it again.
 */
@Single
internal class AndroidDeviceLanguage : DeviceLanguage {
    override fun tag(): String = Locale.getDefault().toLanguageTag()
}
