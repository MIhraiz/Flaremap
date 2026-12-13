package com.raddware.flaremap.core.data

import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape

/**
 * The text stored in the database for this accent. It never changes, so an entry can be renamed without losing
 * data.
 */
internal val Accent.storedName: String
    get() = when (this) {
        Accent.Terracotta -> "terracotta"
        Accent.Olive -> "olive"
        Accent.Violet -> "violet"
        Accent.Blue -> "blue"
        Accent.Rose -> "rose"
        Accent.Mustard -> "mustard"
        Accent.SeaGreen -> "sea_green"
    }

/** The text stored in the database for this shape. It never changes. */
internal val IdentityShape.storedName: String
    get() = when (this) {
        IdentityShape.Square -> "square"
        IdentityShape.Arch -> "arch"
        IdentityShape.Pill -> "pill"
        IdentityShape.Diamond -> "diamond"
    }
