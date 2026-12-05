package com.raddware.flaremap.core.data.people

/**
 * The rules every [PersonRepository] applies, in one place so the Room implementation and the fake agree. Public so
 * a screen can apply the same name rule before it saves.
 */
public object PersonRules {
    /** The name as stored: [name] without surrounding spaces, or `null` when nothing is left. */
    public fun validName(name: String): String? = name.trim().takeIf { it.isNotEmpty() }

    /**
     * The active person among [people] (in position order): the one with [selectedId], or else the first, or `null`
     * when there is nobody. Worked out on each read, so deleting the active person leaves no stale selection.
     */
    public fun activePerson(people: List<Person>, selectedId: String?): Person? =
        people.firstOrNull { it.id == selectedId } ?: people.firstOrNull()

    /** Whether a person may be deleted while there are [peopleCount] people: never the last one (07-b9). */
    public fun canDelete(peopleCount: Int): Boolean = peopleCount > 1
}
