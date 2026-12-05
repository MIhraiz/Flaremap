package com.raddware.flaremap.core.data

/**
 * The seven accents a person or an illness is drawn in (`DESIGN_SYSTEM.md` section 3.6, SPEC A1). [storedName] is
 * the text stored in the database and never changes, so an entry can be renamed without losing data.
 */
public enum class Accent(internal val storedName: String) {
    Terracotta("terracotta"),
    Olive("olive"),
    Violet("violet"),
    Blue("blue"),
    Rose("rose"),
    Mustard("mustard"),
    SeaGreen("sea_green"),
}
