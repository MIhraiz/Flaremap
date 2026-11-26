package com.raddware.flaremap

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.raddware.flaremap.core.common.BuildInfo
import org.koin.core.annotation.Single

/** Found by the common scan; the `Context` comes from `androidContext()` (ADR 0005). */
@Single
internal class AndroidBuildInfo(context: Context) : BuildInfo {
    override val isDebug: Boolean = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    override val appVersion: String = context.packageInfo().versionName.orEmpty()
    override val platform: String = "Android"
}

private fun Context.packageInfo(): PackageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
} else {
    packageManager.getPackageInfo(packageName, 0)
}
