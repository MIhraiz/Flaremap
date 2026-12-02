package com.raddware.flaremap.feature.demo.api

/** Where the demo can go; only `:composeApp` implements it (NAV-02). */
public interface DemoNavigation {
    /** Opens the proof slice's detail of one sample item (plan, C34). */
    public fun openDetail(itemId: String)

    public fun back()
}
