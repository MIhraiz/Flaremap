package com.raddware.flaremap

import org.koin.core.annotation.Single
import java.util.Locale

/** Found by the common scan. The JVM's default locale, which it takes from the operating system at start. */
@Single
internal class DesktopDeviceLanguage : DeviceLanguage {
    override fun tag(): String = Locale.getDefault().toLanguageTag()
}
