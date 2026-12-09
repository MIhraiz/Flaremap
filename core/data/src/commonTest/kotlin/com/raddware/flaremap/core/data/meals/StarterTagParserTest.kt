package com.raddware.flaremap.core.data.meals

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StarterTagParserTest {
    private fun file(vararg tags: String, version: Int = 1) =
        """{ "version": $version, "tags": [ ${tags.joinToString()} ] }"""

    private val invalid = Outcome.Failure(AppError.Invalid)

    @Test
    fun aFileIsReadInOrder() {
        val result = StarterTagParser.parse(
            file("""{ "key": "dairy", "name": "Dairy" }""", """{ "key": "tree_nuts", "name": "Tree nuts" }"""),
        )

        assertEquals(
            Outcome.Success(listOf(StarterTag("dairy", "Dairy"), StarterTag("tree_nuts", "Tree nuts"))),
            result,
        )
    }

    @Test
    fun aFileThatDoesNotFitIsInvalid() {
        listOf(
            "not json",
            file(version = 2),
            file("""{ "key": "a", "name": "A", "extra": 1 }"""),
            file("""{ "key": "A", "name": "A" }"""),
            file("""{ "key": "a", "name": " A " }"""),
            file("""{ "key": "a", "name": "" }"""),
            file("""{ "key": "a", "name": "${"x".repeat(TagRules.MAX_NAME + 1)}" }"""),
            file("""{ "key": "a", "name": "A" }""", """{ "key": "a", "name": "B" }"""),
            file("""{ "key": "a", "name": "Dairy" }""", """{ "key": "b", "name": "dairy" }"""),
        ).forEach { assertEquals(invalid, StarterTagParser.parse(it), it) }
    }

    @Test
    fun theShippedFileHasAboutFortyTagsWithUniqueNames() = runTest {
        val tags = (JsonStarterTagRepository(BuiltInStarterTags.JSON).starterTags() as Outcome.Success).value

        assertEquals(40, tags.size)
        assertTrue(tags.any { it.key == "dairy" })
    }

    @Test
    fun aBrokenShippedFileIsUnexpected() = runTest {
        assertEquals(Outcome.Failure(AppError.Unexpected), JsonStarterTagRepository("{").starterTags())
    }
}
