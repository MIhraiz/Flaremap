package com.raddware.flaremap.core.data.people

/** Who a person is to the user. It changes wording only (SPEC A1); more than one person may be [Me]. */
public enum class Relation(internal val storedName: String) {
    Me("me"),
    CaredFor("cared_for"),
}
