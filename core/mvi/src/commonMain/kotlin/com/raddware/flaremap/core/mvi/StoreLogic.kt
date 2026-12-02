package com.raddware.flaremap.core.mvi

/**
 * How one screen turns intents into State: its Processor, Reducer and intent policy, grouped so that no Store or
 * ViewModel constructor reaches detekt's `LongParameterList` limit (ADR 0003). Initial state and start intents stay
 * constructor parameters of their own (MVI-13).
 *
 * @property policy how each intent runs, an exhaustive `when` per screen (MVI-12).
 */
public class StoreLogic<S, I, P, E>(
    public val processor: Processor<I, S, P, E>,
    public val reducer: Reducer<S, P>,
    public val policy: (I) -> IntentPolicy,
)
