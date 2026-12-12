package com.raddware.flaremap.core.data.meals

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The file carries keys only (L10N-06). The checks on names that the file used to hold (valid, unique by
 * [TagRules.key]) are in `DataStringsTest`, in every language and across languages.
 */
class StarterTagParserTest {
    private fun file(vararg tags: String, version: Int = 1) =
        """{ "version": $version, "tags": [ ${tags.joinToString()} ] }"""

    private val invalid = Outcome.Failure(AppError.Invalid)

    @Test
    fun aFileIsReadInOrder() {
        val result = StarterTagParser.parse(file("""{ "key": "dairy" }""", """{ "key": "tree_nuts" }"""))

        assertEquals(Outcome.Success(listOf(StarterTagKey.Dairy, StarterTagKey.TreeNuts)), result)
    }

    @Test
    fun aFileThatDoesNotFitIsInvalid() {
        listOf(
            "not json",
            file(version = 2),
            file("""{ "key": "dairy", "extra": 1 }"""),
            file("""{ "key": "dairy", "name": "Dairy" }"""),
            file("""{ "key": "Dairy" }"""),
            file("""{ "key": "kale" }"""),
            file("""{ "key": "" }"""),
            file("""{ "key": "dairy" }""", """{ "key": "dairy" }"""),
        ).forEach { assertEquals(invalid, StarterTagParser.parse(it), it) }
    }

    @Test
    fun theShippedFileHasEveryStarterTagOnceInTheKeysOrder() = runTest {
        val tags = (JsonStarterTagRepository(BuiltInStarterTags.JSON).starterTags() as Outcome.Success).value

        assertEquals(StarterTagKey.entries, tags)
    }

    @Test
    fun aBrokenShippedFileIsUnexpected() = runTest {
        assertEquals(Outcome.Failure(AppError.Unexpected), JsonStarterTagRepository("{").starterTags())
    }
}
