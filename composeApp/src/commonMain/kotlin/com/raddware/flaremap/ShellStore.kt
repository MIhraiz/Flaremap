package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.mvi.Store
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreLogic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.koin.core.annotation.Single

/**
 * The shell's one Store for the life of the process, on a main-dispatcher scope created here (KT-05), so it survives
 * an Android activity being recreated. It is a plain Store, not a ViewModel, because there is no navigation entry at
 * the root (ADR 0010). It starts by observing the destination (MVI-13).
 *
 * It is a class of its own, not a typealias of `Store`: Koin keys a definition by the erased class, so a second
 * `Store<...>` definition (the crash banner's) would replace this one and a lookup would fail with a
 * ClassCastException.
 */
@Single
internal class ShellStore(navigator: AppNavigator, config: StoreConfig, dispatchers: AppDispatchers) {
    val store: Store<ShellState, ShellIntent, ShellPartial, Nothing> = Store(
        initialState = ShellState(),
        logic = StoreLogic(ShellProcessor(navigator), ShellReducer, ::shellPolicy),
        config = config,
        scope = CoroutineScope(SupervisorJob() + dispatchers.main),
        startIntents = listOf(ShellIntent.ObserveDestination),
    )
}
