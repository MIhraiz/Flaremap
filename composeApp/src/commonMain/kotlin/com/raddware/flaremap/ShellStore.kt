package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.mvi.StateStore
import com.raddware.flaremap.core.mvi.Store
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreLogic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.koin.core.annotation.Single

/**
 * The shell's one Store for the life of the process, on a main-dispatcher scope created here (KT-05), so it survives
 * an Android activity being recreated. It is a plain Store, not a ViewModel, because there is no navigation entry at
 * the root (ADR 0010). It starts by observing the destination and the held change (MVI-13).
 *
 * It is a class of its own that implements [StateStore] by delegation, so Koin keys it by this type and no other Store
 * replaces it (DI-03).
 */
// The written `binds = []` must stay: without it Koin also binds the shared StateStore (DI-03).
@Single(binds = [])
internal class ShellStore(navigator: AppNavigator, config: StoreConfig, dispatchers: AppDispatchers) :
    StateStore<ShellState, ShellIntent, Nothing> by Store(
        initialState = ShellState(),
        logic = StoreLogic(ShellProcessor(navigator), ShellReducer, ::shellPolicy),
        config = config,
        scope = CoroutineScope(SupervisorJob() + dispatchers.main),
        startIntents = listOf(ShellIntent.ObserveDestination, ShellIntent.ObserveHeldChange),
    )
