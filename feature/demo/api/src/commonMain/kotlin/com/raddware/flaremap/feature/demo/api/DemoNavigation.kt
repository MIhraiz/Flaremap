package com.raddware.flaremap.feature.demo.api

/**
 * Where the demo can go; only `:composeApp` implements it (NAV-02). [back] has no caller from C27 until C34 adds
 * `feature:demodetail` and `openDetail` again (plan, section 14).
 */
public interface DemoNavigation {
    public fun back()
}
