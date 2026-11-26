package com.raddware.flaremap.architecturetests

/**
 * What a rule lets through, and the ADR that justifies it. An entry is added in the commit that adds
 * the file: `ScanTest` fails on an entry without its file.
 */
internal class Allowed(val path: String, val adr: String)
