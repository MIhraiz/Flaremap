package com.raddware.flaremap.core.model

/**
 * The identity shapes of a person or an illness, separate from the severity shapes (`DESIGN_SYSTEM.md` section 5.3).
 * The fourth shape is still to be drawn and is added when it is named. The data layer keeps the text it stores for
 * each.
 */
public enum class IdentityShape {
    Square,
    Arch,
    Pill,
}
