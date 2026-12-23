package com.raddware.flaremap.feature.people.api

/** Where this feature can go; only `:composeApp` implements it (NAV-02). */
public interface PeopleNavigation {
    /** Opens the editor of the person with [personId] (A1; `PersonEditorRoute`); nothing while an editor is on top. */
    public fun openPerson(personId: String)

    /** Opens the editor for a new person (A1, "Add person"); nothing while an editor is on top. */
    public fun addPerson()

    /**
     * Closes the person editor numbered [opening], its route's number; nothing when it already left (NAV-06). Only the
     * editor calls it, with its own number. Covered by another screen, such as the check-in pane, it leaves once it is
     * on top.
     */
    public fun closeEditor(opening: Int)

    /** Leaves the people list; only the list calls it (NAV-06). */
    public fun back()

    /**
     * "Add person" in the person switcher (C3): the switcher closes and the editor for a new person takes its place,
     * so Back from the editor returns to the screen below (owner, 2026-12-17). Only the switcher calls it.
     */
    public fun addPersonFromSwitcher()

    /** Closes the person switcher on top; nothing when it already left (NAV-06). Only the switcher calls it. */
    public fun closeSwitcher()
}
