package com.raddware.flaremap.architecturetests

/**
 * What a rule lets through, and the ADR that justifies it. An entry is added in the commit that adds
 * the file: `ScanTest` fails on an entry without its file.
 */
internal class Allowed(val path: String, val adr: String)

/** A file allowed one `@Suppress`, and the one diagnostic [id] that it may name (KT-02). */
internal class AllowedSuppression(path: String, adr: String, val id: String) {
    val file = Allowed(path, adr)
}

/** A file allowed [count] catch-alls, because it is a report-anything boundary (KT-08). */
internal class AllowedCatchAll(path: String, adr: String, val count: Int) {
    val file = Allowed(path, adr)
}
