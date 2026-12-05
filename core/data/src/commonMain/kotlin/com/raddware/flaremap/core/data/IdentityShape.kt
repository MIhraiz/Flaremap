package com.raddware.flaremap.core.data

/**
 * The identity shapes of a person or an illness, separate from the severity shapes (`DESIGN_SYSTEM.md` section 5.3).
 * The fourth shape is still to be drawn and is added when it is named. [storedName] never changes.
 */
public enum class IdentityShape(internal val storedName: String) {
    Square("square"),
    Arch("arch"),
    Pill("pill"),
}
