package com.raddware.flaremap.core.data.trackers

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.UnitKey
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
                """{ "key": "water", "style": "counter", "unit": "glasses" }""",
            ),
        )

        assertEquals(
            Outcome.Success(
                listOf(
                    TrackerDefinition(TrackerKey.Stress, InputStyle.ShapeScale, null),
                    TrackerDefinition(TrackerKey.Exercise, InputStyle.Duration, UnitKey.Minutes),
                    TrackerDefinition(TrackerKey.Water, InputStyle.Counter, UnitKey.Glasses),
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
            file("""{ "key": "stress", "style": "shape_scale", "name": "Stress" }"""),
            file("""{ "key": "stress", "style": "dial" }"""),
            file("""{ "key": "cycle", "style": "toggle" }"""),
            file("""{ "key": "Stress", "style": "shape_scale" }"""),
            file("""{ "key": "", "style": "shape_scale" }"""),
            file("""{ "key": "water", "style": "counter" }"""),
            file("""{ "key": "exercise", "style": "duration", "unit": "" }"""),
            file("""{ "key": "water", "style": "counter", "unit": "cups" }"""),
            file("""{ "key": "water", "style": "counter", "unit": "Glasses" }"""),
            file("""{ "key": "stress", "style": "toggle", "unit": "drinks" }"""),
            file("""{ "key": "stress", "style": "shape_scale", "unit": "glasses" }"""),
            file(
                """{ "key": "stress", "style": "shape_scale" }""",
                """{ "key": "stress", "style": "toggle" }""",
            ),
        ).forEach { assertEquals(invalid, parse(it), it) }
    }

    @Test
    fun theShippedFileHasTheCoreSetAsKeysOnly() = runTest {
        val result = JsonTrackerDefinitionRepository(BuiltInTrackers.JSON).definitions()

        assertEquals(
            listOf(
                TrackerDefinition(TrackerKey.Stress, InputStyle.ShapeScale, null),
                TrackerDefinition(TrackerKey.Exercise, InputStyle.Duration, UnitKey.Minutes),
                TrackerDefinition(TrackerKey.Caffeine, InputStyle.Counter, UnitKey.Drinks),
                TrackerDefinition(TrackerKey.Alcohol, InputStyle.Counter, UnitKey.Drinks),
                TrackerDefinition(TrackerKey.Water, InputStyle.Counter, UnitKey.Glasses),
            ),
            (result as Outcome.Success).value,
        )
    }

    @Test
    fun aBrokenShippedFileIsUnexpected() = runTest {
        assertEquals(Outcome.Failure(AppError.Unexpected), JsonTrackerDefinitionRepository("{").definitions())
    }
}
