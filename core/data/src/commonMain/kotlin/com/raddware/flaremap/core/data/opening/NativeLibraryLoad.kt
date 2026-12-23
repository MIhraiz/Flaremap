package com.raddware.flaremap.core.data.opening

/**
 * Tells whether a native library the app brings can be used here. Each platform names the failure of its own loader,
 * which common code cannot, so it is implemented in `:composeApp` (KMP-02).
 */
public interface NativeLibraryLoad {
    /**
     * Runs [use], the first use of the library, and gives what the platform's loader said if the library did not load,
     * else `null`. Any other failure of [use] is thrown.
     */
    public suspend fun failureOf(use: () -> Unit): FailureDetail?
}
