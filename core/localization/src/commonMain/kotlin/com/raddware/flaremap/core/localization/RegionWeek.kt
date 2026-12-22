package com.raddware.flaremap.core.localization

/**
 * The first day of the week in the device's region (ADR 0012, section 3: the first day of the week comes from the
 * device, the weekday names from the app's strings). One scanned class per platform in `:composeApp` reads it (KMP-02).
 */
public fun interface RegionWeek {
    /**
     * The first day as the platforms number it, 1 for Sunday to 7 for Saturday, read again on each call; a caller
     * treats any other number as Monday.
     */
    public fun firstDay(): Int
}
