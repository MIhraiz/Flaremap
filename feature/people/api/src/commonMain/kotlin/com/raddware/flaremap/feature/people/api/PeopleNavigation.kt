package com.raddware.flaremap.feature.people.api

/** Where this feature can go; only `:composeApp` implements it (NAV-02). */
public interface PeopleNavigation {
    /** Opens the editor of the person with [personId] (A1; `PersonEditorRoute`). */
    public fun openPerson(personId: String)

    /** Opens the editor for a new person (A1, "Add person"). */
    public fun addPerson()

    public fun back()
}
