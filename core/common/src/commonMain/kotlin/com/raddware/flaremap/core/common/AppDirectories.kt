package com.raddware.flaremap.core.common

/** Absolute paths, implemented per platform in `:composeApp` (ADR 0005). */
public interface AppDirectories {
    /** The database's directory; it exists once read. */
    public val data: String

    /** The log's directory; created by the logger on its first write, so a run that writes nothing creates nothing. */
    public val logs: String
}
