package com.raddware.flaremap.core.mvi

/** The only writer of a screen's State: pure, total and synchronous (MVI-05). */
public fun interface Reducer<S, in P> {
    public fun reduce(state: S, partial: P): S
}
