package com.raddware.flaremap.core.common

import kotlinx.coroutines.CoroutineDispatcher

public interface AppDispatchers {
    public val main: CoroutineDispatcher
    public val default: CoroutineDispatcher
    public val io: CoroutineDispatcher
}
