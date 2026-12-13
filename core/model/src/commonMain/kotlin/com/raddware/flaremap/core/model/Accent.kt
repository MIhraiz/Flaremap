package com.raddware.flaremap.core.model

/**
 * The seven accents a person or an illness is drawn in (`DESIGN_SYSTEM.md` section 3.6, SPEC A1). The data layer keeps
 * the text it stores for each, so an entry can be renamed without losing data.
 */
public enum class Accent {
    Terracotta,
    Olive,
    Violet,
    Blue,
    Rose,
    Mustard,
    SeaGreen,
}
