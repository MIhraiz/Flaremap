package com.raddware.flaremap.core.common

/** Makes the text id of a new record (plan P1, decision 6); injected, so tests get predictable ids (KT-05). */
public fun interface IdGenerator {
    /** A new id, never returned before. */
    public fun next(): String
}
