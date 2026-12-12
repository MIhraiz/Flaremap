package com.raddware.flaremap

/**
 * The device's language: one scanned class per platform source set, each reading that platform's own setting (KMP-02;
 * ADR 0012, section 2). It is read again each time the language setting is followed, so a device language changed
 * while the app was away is seen when the root is composed again.
 */
internal interface DeviceLanguage {
    /** The device's language as the platform writes it: `ar`, `ar-EG` or `ar_SA`; empty when it cannot be read. */
    fun tag(): String
}

/** The language subtag of [tag], lower case: `ar` for `ar-EG`, `ar_SA` or `AR`. */
internal fun primaryLanguageOf(tag: String): String = tag.substringBefore('-').substringBefore('_').lowercase()
