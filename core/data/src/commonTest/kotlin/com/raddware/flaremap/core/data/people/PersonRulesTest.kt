package com.raddware.flaremap.core.data.people

import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class PersonRulesTest {
    @Test
    fun aNameIsTrimmedAndABlankOneIsNotValid() {
        assertEquals("Sam", PersonRules.validName("  Sam\t"))
        assertEquals("Sam B", PersonRules.validName("Sam B"))
        assertNull(PersonRules.validName(""))
        assertNull(PersonRules.validName(" \n "))
    }

    @Test
    fun theSelectedPersonIsActiveElseTheFirstElseNobody() {
        val sam = person("a", 0)
        val alex = person("b", 1)

        assertEquals(alex, PersonRules.activePerson(listOf(sam, alex), "b"))
        assertEquals(sam, PersonRules.activePerson(listOf(sam, alex), null))
        assertEquals(sam, PersonRules.activePerson(listOf(sam, alex), "deleted"))
        assertNull(PersonRules.activePerson(emptyList(), "a"))
    }

    @Test
    fun onlyTheLastPersonCannotBeDeleted() {
        assertFalse(PersonRules.canDelete(1))
        assertTrue(PersonRules.canDelete(2))
    }

    private fun person(id: String, position: Int) = Person(
        id,
        "Name $id",
        Accent.Violet,
        IdentityShape.Square,
        Relation.Me,
        hidden = false,
        position = position,
        created = Instant.fromEpochMilliseconds(0),
    )
}
