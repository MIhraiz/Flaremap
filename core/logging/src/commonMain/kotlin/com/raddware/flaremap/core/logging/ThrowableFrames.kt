package com.raddware.flaremap.core.logging

/**
 * The stack frames of one throwable, without its message or causes. Common Kotlin has no frames API, so each
 * platform source set of `:composeApp` implements this (KMP-02).
 */
public interface ThrowableFrames {
    public fun of(throwable: Throwable): List<String>
}
