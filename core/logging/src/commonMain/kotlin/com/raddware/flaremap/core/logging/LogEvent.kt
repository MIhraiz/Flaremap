package com.raddware.flaremap.core.logging

/**
 * What happened, as a fixed name. Implemented only by enums declared in the calling module (SEC-01, checked by an
 * architecture test), so an event cannot carry text from the user.
 */
public interface LogEvent {
    public val name: String
}
