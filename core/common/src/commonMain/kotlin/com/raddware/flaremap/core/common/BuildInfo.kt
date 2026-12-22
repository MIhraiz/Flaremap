package com.raddware.flaremap.core.common

public interface BuildInfo {
    public val isDebug: Boolean
    public val appVersion: String
    public val platform: String

    /** The build number of [appVersion], or empty where the platform has none (the desktop). For reports (ADR 0008). */
    public val buildNumber: String

    /** The operating system's name and version, such as "Android 15" or "iOS 18.2". For reports (ADR 0008). */
    public val systemVersion: String
}
