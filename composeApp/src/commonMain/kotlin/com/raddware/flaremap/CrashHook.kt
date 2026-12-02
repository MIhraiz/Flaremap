package com.raddware.flaremap

/**
 * The platform's hook for an uncaught exception (ADR 0008): one scanned class per platform source set, each an
 * adapter over that platform's own hook, given the `CrashRecorder` in its constructor (KMP-02, DI-02).
 */
internal interface CrashHook {
    /**
     * From now on, an uncaught exception is first recorded, synchronously, and then handed on to the hook that was
     * there before. On Android and iOS that ends the process and shows the crash as it would without this hook; on
     * desktop the process keeps running (owner, 2026-12-02; ADR 0008).
     */
    fun install()
}
