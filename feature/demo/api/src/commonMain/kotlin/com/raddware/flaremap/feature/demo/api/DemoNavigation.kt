package com.raddware.flaremap.feature.demo.api

/** Where the demo can go; only `:composeApp` implements it (NAV-02). */
public interface DemoNavigation {
    public fun openDetail(itemId: String)

    public fun back()
}
