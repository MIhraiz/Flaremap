package com.raddware.flaremap.core.data

import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import kotlin.test.Test
import kotlin.test.assertEquals

/** The stored keys are in existing databases, so each must stay exactly as it was before the types moved. */
class IdentityKeysTest {
    @Test
    fun eachAccentKeepsItsStoredKey() {
        assertEquals(
            listOf("terracotta", "olive", "violet", "blue", "rose", "mustard", "sea_green"),
            Accent.entries.map { it.storedName },
        )
    }

    @Test
    fun eachShapeKeepsItsStoredKey() {
        assertEquals(listOf("square", "arch", "pill", "diamond"), IdentityShape.entries.map { it.storedName })
    }
}
