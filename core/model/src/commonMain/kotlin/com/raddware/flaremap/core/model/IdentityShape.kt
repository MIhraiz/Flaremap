package com.raddware.flaremap.core.model

/**
 * The identity shapes of a person or an illness, separate from the severity shapes (`DESIGN_SYSTEM.md` section 5.3).
 * Shapes may be shared between people and illnesses (owner, 2026-12-13, S534). The data layer keeps the text it
 * stores for each.
 */
public enum class IdentityShape {
    Square,
    Arch,
    Pill,
    Diamond,
}
