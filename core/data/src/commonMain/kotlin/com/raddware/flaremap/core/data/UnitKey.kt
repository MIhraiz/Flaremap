package com.raddware.flaremap.core.data

/**
 * The keys of the built-in data (L10N-06). Each built-in file carries these keys and no names; its parser maps a key to
 * its entry here and refuses one it does not know (ARCH-04), and [DataStrings] gives each entry a text in every
 * language. [storedName] is the key as the file writes it and never changes.
 */
public enum class UnitKey(internal val storedName: String) {
    Movements("movements"),
    Puffs("puffs"),
    Spots("spots"),
    Minutes("minutes"),
    Drinks("drinks"),
    Glasses("glasses"),
}

/** The entry of [UnitKey] whose stored name is [storedName], or `null` for one the app does not know. */
internal fun unitKeyOrNull(storedName: String): UnitKey? = UnitKey.entries.firstOrNull { it.storedName == storedName }
