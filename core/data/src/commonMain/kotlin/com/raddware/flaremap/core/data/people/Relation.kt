package com.raddware.flaremap.core.data.people

/** Who a person is to the user. It changes wording only (SPEC A1); at most one person is [Me]. */
public enum class Relation(internal val storedName: String) {
    Me("me"),
    CaredFor("cared_for"),
}
