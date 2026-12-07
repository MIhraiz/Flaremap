package com.raddware.flaremap.core.data.trackers

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class TrackerParserTest {
    private fun file(vararg trackers: String, version: Int = 1) =
        """{ "version": $version, "trackers": [ ${trackers.joinToString()} ] }"""

    private fun parse(text: String) = TrackerParser.parse(text)

    private val invalid = Outcome.Failure(AppError.Invalid)

    @Test
    fun aFileIsReadInOrderWithStyleAndUnit() {
        val result = parse(
            file(
                """{ "key": "stress", "style": "shape_scale" }""",
                """{ "key": "exercise", "style": "duration", "unit": "minutes" }""",
                """{ "key": "cycle", "style": "toggle" }""",
            ),
        )

        assertEquals(
            Outcome.Success(
                listOf(
                    TrackerDefinition("stress", InputStyle.ShapeScale, null),
                    TrackerDefinition("exercise", InputStyle.Duration, "minutes"),
                    TrackerDefinition("cycle", InputStyle.Toggle, null),
                ),
            ),
            result,
        )
    }

    @Test
    fun anEmptyListIsAllowed() = assertEquals(Outcome.Success(emptyList()), parse(file()))

    @Test
    fun aFileThatDoesNotFitIsInvalid() {
        listOf(
            "not json",
            file(version = 2),
            file("""{ "key": "a", "style": "shape_scale", "name": "A" }"""),
            file("""{ "key": "a", "style": "dial" }"""),
            file("""{ "key": "A", "style": "shape_scale" }"""),
            file("""{ "key": "", "style": "shape_scale" }"""),
            file("""{ "key": "a b", "style": "shape_scale" }"""),
            file("""{ "key": "a", "style": "counter" }"""),
            file("""{ "key": "a", "style": "duration", "unit": "" }"""),
            file("""{ "key": "a", "style": "counter", "unit": "Cups" }"""),
            file("""{ "key": "a", "style": "toggle", "unit": "times" }"""),
            file("""{ "key": "a", "style": "shape_scale", "unit": "x" }"""),
            file(
                """{ "key": "a", "style": "shape_scale" }""",
                """{ "key": "a", "style": "toggle" }""",
            ),
        ).forEach { assertEquals(invalid, parse(it), it) }
    }

    @Test
    fun theShippedFileHasTheCoreSetAndNoDisplayNames() = runTest {
        val result = JsonTrackerDefinitionRepository(BuiltInTrackers.JSON).definitions()

        assertEquals(
            listOf(
                TrackerDefinition("stress", InputStyle.ShapeScale, null),
                TrackerDefinition("exercise", InputStyle.Duration, "minutes"),
                TrackerDefinition("caffeine", InputStyle.Counter, "drinks"),
                TrackerDefinition("alcohol", InputStyle.Counter, "drinks"),
                TrackerDefinition("water", InputStyle.Counter, "glasses"),
            ),
            (result as Outcome.Success).value,
        )
    }

    @Test
    fun aBrokenShippedFileIsUnexpected() = runTest {
        assertEquals(Outcome.Failure(AppError.Unexpected), JsonTrackerDefinitionRepository("{").definitions())
    }
}
