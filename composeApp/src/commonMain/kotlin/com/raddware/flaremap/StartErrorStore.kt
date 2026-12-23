package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.mvi.StateStore
import com.raddware.flaremap.core.mvi.Store
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.platform.FileExport
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import org.koin.core.annotation.Single

/**
 * The start error's one Store for the life of the process, as [ShellStore] is the shell's: the error is no entry of
 * the host, and a rotation or a second window keeps its ticked box and what runs (ADR 0015, decision 3). It follows
 * [StartFollower] itself and begins with the cause it already has, so its first State is the one to show. The
 * [confirmation] hears each intent before it is run.
 */
// The written `binds = []` must stay: without it Koin also binds the shared StateStore (DI-03).
@Single(binds = [])
internal class StartErrorStore(
    processor: StartErrorProcessor,
    private val confirmation: StartFreshConfirmation,
    follower: StartFollower,
    files: FileExport,
    config: StoreConfig,
    dispatchers: AppDispatchers,
) : StateStore<StartErrorState, StartErrorIntent, Nothing> {
    private val store = Store<StartErrorState, StartErrorIntent, StartErrorPartial, Nothing>(
        initialState = startErrorState(follower.state.value, files.isAvailable),
        logic = StoreLogic(processor, StartErrorReducer, ::startErrorPolicy),
        config = config,
        scope = CoroutineScope(SupervisorJob() + dispatchers.main),
        startIntents = listOf(StartErrorIntent.ObserveStart),
    )

    override val state: StateFlow<StartErrorState> = store.state

    override val effects: Flow<Nothing> = store.effects

    override fun dispatch(intent: StartErrorIntent) {
        store.dispatch(confirmation.heard(intent, isDeleting = state.value.work == StartErrorWork.Deleting))
    }
}

/** The State the error starts in when the start is at [start] (MVI-13). */
internal fun startErrorState(start: StartState, canSave: Boolean): StartErrorState =
    StartErrorState(cause = (start as? StartState.Failed)?.cause, canSave = canSave)
