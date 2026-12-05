package com.raddware.flaremap

/**
 * How the platform's own Back behaves at the app's first screen (KMP-02): each platform source set has a scanned
 * class. Only Android has a Back that leaves the app; iOS has no system Back and desktop's Escape leaves nothing
 * (owner, 2026-12-05).
 */
internal interface SystemBack {
    /** Whether Back at the start destination's root leaves the app. */
    val leavesAppAtRoot: Boolean
}
