package com.raddware.flaremap.feature.people.impl

import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.localization.isolate
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape

/** [PeopleStrings] in English. */
internal object EnglishPeopleStrings : PeopleStrings, PeopleStrings.Samples {
    override val title: String = "People"
    override val back: String = "Back"
    override val addPerson: String = "Add person"
    override val didNotLoad: String = "Couldn't load people"
    override val tryAgain: String = "Try again"
    override val didNotUpdate: String = "People did not update"
    override val loggedToday: String = "Logged today"
    override val notYetToday: String = "Not yet today"
    override val switchFailed: String = "Couldn't switch person"
    override val todayDidNotLoad: String = "Today's entries did not load"
    override val personDidNotLoad: String = "Couldn't load person"
    override val personRemoved: String = "This person was removed"
    override val newPersonTitle: String = "Add person"
    override val editPersonTitle: String = "Edit person"
    override val whoIsThisLabel: String = "Who is this?"

    override fun relationName(relation: Relation): String = when (relation) {
        Relation.Me -> "Me"
        Relation.CaredFor -> "Someone I care for"
    }

    override val dismiss: String = "Dismiss"
    override val close: String = "Close"
    override val nameLabel: String = "Name"
    override val colourLabel: String = "Colour"
    override val shapeLabel: String = "Shape"

    override fun accentName(accent: Accent): String = when (accent) {
        Accent.Terracotta -> "Terracotta"
        Accent.Olive -> "Olive"
        Accent.Violet -> "Violet"
        Accent.Blue -> "Blue"
        Accent.Rose -> "Rose"
        Accent.Mustard -> "Mustard"
        Accent.SeaGreen -> "Sea green"
    }

    override fun shapeName(shape: IdentityShape): String = when (shape) {
        IdentityShape.Square -> "Square"
        IdentityShape.Arch -> "Arch"
        IdentityShape.Pill -> "Pill"
        IdentityShape.Diamond -> "Diamond"
    }

    override val save: String = "Save"
    override val deletePerson: String = "Delete person"
    override val lastPersonReason: String = "Flaremap needs at least one person."
    override val saveFailed: String = "Couldn't save, but your changes are still here."
    override val nameMissing: String = "Enter a name."
    override val hiddenMe: String = "Unhide this person first to make them Me."
    override val deleteFailed: String = "Couldn't delete this person."

    override fun deleteTitle(name: String): String = "Delete ${isolate(name)} and all their data?"

    override fun deleteBody(name: String): String =
        "This removes ${isolate(name)}'s illnesses, entries and photos from this device. It can't be undone."

    override val cancel: String = "Cancel"
    override val delete: String = "Delete"
    override val discardTitle: String = "Discard changes?"
    override val discardBody: String = "Your changes to this person won't be saved."
    override val keepEditing: String = "Keep editing"
    override val discard: String = "Discard"

    override val replaceMeTitle: String = "Change who is Me?"

    override fun replaceMeBody(name: String): String =
        "${isolate(name)} will become Someone I care for, as only one person can be Me."

    override val replaceMe: String = "Change"

    override val samples: PeopleStrings.Samples = this
    override val firstName: String = "Sam"
    override val secondName: String = "Noor"
    override val thirdName: String = "Rami"
}
