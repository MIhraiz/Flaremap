package com.raddware.flaremap.feature.demo.api

import kotlinx.coroutines.flow.Flow

/** Where the demo can go; only `:composeApp` implements it (NAV-02). */
public interface DemoNavigation {
    /**
     * The id of the item whose detail is open above the list, or `null`, derived from the back stack (ADR 0010,
     * decision 1). It gives the current value at once and each change after.
     */
    public val openItemId: Flow<String?>

    /** Opens the proof slice's detail of one sample item (plan, C34). */
    public fun openDetail(itemId: String)

    public fun back()
}
