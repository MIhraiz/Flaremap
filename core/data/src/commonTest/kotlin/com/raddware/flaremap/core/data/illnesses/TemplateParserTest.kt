package com.raddware.flaremap.core.data.illnesses

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.UnitKey
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The file carries keys only (L10N-06). The checks on names that the file used to hold (blank, padded, repeated
 * within a template, valid as stored) are in `DataStringsTest`, over both languages.
 */
class TemplateParserTest {
    @Test
    fun aValidFileIsReadInOrderWithEveryKeyMapped() {
        val parsed = TemplateParser.parse(
            file(
                template("eczema", metrics = "$ITCH, $PUFFS"),
                template("asthma", draft = false, metrics = ""),
            ),
        )

        val expected = listOf(
            TemplateDefinition(
                TemplateKey.Eczema,
                true,
                listOf(
                    MetricDefinition(MetricKey.Itch, MetricType.Scale, true, MetricDirection.Lower, null),
                    MetricDefinition(
                        MetricKey.RescueInhalerUse,
                        MetricType.Count,
                        false,
                        MetricDirection.Higher,
                        UnitKey.Puffs,
                    ),
                ),
            ),
            TemplateDefinition(TemplateKey.Asthma, false, emptyList()),
        )
        assertEquals(Outcome.Success(expected), parsed)
    }

    @Test
    fun aTemplateWithNoMetricsAndAFileWithNoTemplatesAreAllowed() {
        assertEquals(
            Outcome.Success(listOf(TemplateDefinition(TemplateKey.Eczema, true, emptyList()))),
            TemplateParser.parse(file(template("eczema", metrics = ""))),
        )
        assertEquals(Outcome.Success(emptyList()), TemplateParser.parse(file()))
    }

    @Test
    fun textThatIsNotTheFormatIsInvalid() {
        listOf("", "   ", "not json", "[]", "{}", """{"version": 1}""", """{"version": "one", "templates": []}""")
            .forEach { assertInvalid(it) }
    }

    @Test
    fun anUnknownVersionIsInvalid() {
        assertInvalid("""{ "version": 2, "templates": [] }""")
        assertInvalid("""{ "version": 0, "templates": [] }""")
    }

    @Test
    fun anUnknownFieldIsInvalidAndANameIsNoLongerAField() {
        assertInvalid("""{ "version": 1, "templates": [], "extra": 1 }""")
        assertInvalid(file(template("eczema", extra = """, "colour": "red"""")))
        assertInvalid(file(template("eczema", extra = """, "name": "Eczema"""")))
        assertInvalid(file(template("eczema", metrics = ITCH.replace(" }", """, "range": 10 }"""))))
        assertInvalid(file(template("eczema", metrics = ITCH.replace(" }", """, "name": "Itch" }"""))))
    }

    @Test
    fun anUnknownBlankOrPaddedTemplateKeyIsInvalid() {
        listOf("psoriasis", "", " ", " eczema ", "Eczema").forEach { assertInvalid(file(template(it)), it) }
    }

    @Test
    fun aRepeatedTemplateKeyIsInvalid() {
        assertInvalid(file(template("eczema"), template("ibs"), template("eczema")))
    }

    @Test
    fun aMetricThatDoesNotFitItsTypeOrHasAnUnknownKeyIsInvalid() {
        listOf(
            metric("tingling", "scale", "lower"),
            metric("Itch", "scale", "lower"),
            metric("itch", "hologram", "lower"),
            metric("itch", "scale", "sideways"),
            metric("itch", "scale", "none"),
            metric("urgency", "yes_no", "higher"),
            metric("itch", "scale", "lower", unit = "puffs"),
            metric("rescue_inhaler_use", "count", "lower", unit = "points"),
            metric("rescue_inhaler_use", "count", "lower", unit = " puffs"),
            metric("rescue_inhaler_use", "count", "lower", unit = ""),
        ).forEach { assertInvalid(file(template("eczema", metrics = it)), it) }
    }

    @Test
    fun aRepeatedMetricKeyWithinATemplateIsInvalidButTheSameKeyInAnotherIsFine() {
        assertInvalid(file(template("eczema", metrics = "$ITCH, $ITCH")))
        val parsed = TemplateParser.parse(file(template("eczema", metrics = ITCH), template("acne", metrics = ITCH)))
        assertEquals(2, (parsed as Outcome.Success).value.size)
    }

    private fun assertInvalid(text: String, message: String? = null) =
        assertEquals(Outcome.Failure(AppError.Invalid), TemplateParser.parse(text), message)

    private fun file(vararg templates: String) = """{ "version": 1, "templates": [${templates.joinToString(",")}] }"""

    private fun template(key: String, draft: Boolean = true, metrics: String = "", extra: String = "") =
        """{ "key": "$key", "draft": $draft, "metrics": [$metrics]$extra }"""

    private fun metric(key: String, type: String, direction: String, unit: String? = null) =
        """{ "key": "$key", "type": "$type", "required": true, "direction": "$direction"""" +
            unit?.let { """, "unit": "$it"""" }.orEmpty() +
            " }"

    private companion object {
        const val ITCH = """{ "key": "itch", "type": "scale", "required": true, "direction": "lower" }"""
        const val PUFFS =
            """{ "key": "rescue_inhaler_use", "type": "count", "direction": "higher", "unit": "puffs" }"""
    }
}
