package com.raddware.flaremap.core.mvi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * A screen's ViewModel: a [Store] on the ViewModel scope, so it ends with the navigation entry (NAV-05). A feature
 * subclasses it only to construct it and to give Koin one type per screen (MVI-13); its entry wrapper collects
 * [state] and [effects] (MVI-14). It is open rather than abstract: it has no abstract member, and detekt's
 * `AbstractClassCanBeConcreteClass` rejects an abstract class without one (BUILD-04).
 *
 * @param initialState any State, so restoration and tests can start anywhere (MVI-13).
 * @param main the injected main dispatcher (KT-05), which [dispatch] is called on.
 * @param startIntents dispatched in order when the ViewModel is built (MVI-13).
 */
public open class StoreViewModel<S, I, P, E>(
    initialState: S,
    logic: StoreLogic<S, I, P, E>,
    config: StoreConfig,
    main: CoroutineDispatcher,
    startIntents: List<I> = emptyList(),
) : ViewModel() {
    private val store = Store(
        initialState = initialState,
        logic = logic,
        config = config,
        scope = CoroutineScope(viewModelScope.coroutineContext + main),
        startIntents = startIntents,
    )

    /** The screen's one State (MVI-01). */
    public val state: StateFlow<S> = store.state

    /** Effects for the screen's one collector (MVI-10). */
    public val effects: Flow<E> = store.effects

    /** Runs [intent] by its policy; does nothing once the ViewModel is cleared. */
    public fun dispatch(intent: I) {
        store.dispatch(intent)
    }
}
