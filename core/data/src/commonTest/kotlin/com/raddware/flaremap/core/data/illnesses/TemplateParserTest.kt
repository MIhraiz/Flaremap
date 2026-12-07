package com.raddware.flaremap.core.data.illnesses

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import kotlin.test.Test
import kotlin.test.assertEquals

class TemplateParserTest {
    @Test
    fun aValidFileIsReadInOrderWithEveryMetricAsStored() {
        val parsed = TemplateParser.parse(
            file(
                template("a", metrics = "$ITCH, $PUFFS"),
                template("b", name = "Other", draft = false, metrics = ""),
            ),
        )

        val expected = listOf(
            IllnessTemplate(
                "a",
                "Eczema",
                true,
                listOf(
                    MetricDetails(MetricType.Scale, "Itch", true, MetricDirection.Lower, null),
                    MetricDetails(MetricType.Count, "Puffs", false, MetricDirection.Higher, "puffs"),
                ),
            ),
            IllnessTemplate("b", "Other", false, emptyList()),
        )
        assertEquals(Outcome.Success(expected), parsed)
    }

    @Test
    fun aTemplateWithNoMetricsAndAFileWithNoTemplatesAreAllowed() {
        assertEquals(
            Outcome.Success(listOf(IllnessTemplate("a", "Eczema", true, emptyList()))),
            TemplateParser.parse(file(template("a", metrics = ""))),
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
    fun anUnknownFieldIsInvalid() {
        assertInvalid("""{ "version": 1, "templates": [], "extra": 1 }""")
        assertInvalid(file(template("a", extra = """, "colour": "red"""")))
        assertInvalid(file(template("a", metrics = ITCH.replace(" }", """, "range": 10 }"""))))
    }

    @Test
    fun aBlankOrPaddedKeyOrNameIsInvalid() {
        assertInvalid(file(template(" ")))
        assertInvalid(file(template(" a ")))
        assertInvalid(file(template("a", name = "  ")))
        assertInvalid(file(template("a", name = " Eczema ")))
    }

    @Test
    fun aRepeatedKeyIsInvalid() {
        assertInvalid(file(template("a"), template("b"), template("a", name = "Again")))
    }

    @Test
    fun aMetricThatIsNotValidAsStoredIsInvalid() {
        listOf(
            metric("hologram", "Itch", true, "lower"),
            metric("scale", "Itch", true, "sideways"),
            metric("scale", "", true, "lower"),
            metric("scale", " Itch", true, "lower"),
            metric("scale", "Itch", true, "none"),
            metric("yes_no", "Flare", true, "higher"),
            metric("scale", "Itch", true, "lower", unit = "points"),
            metric("count", "Puffs", true, "lower", unit = " puffs"),
            metric("count", "Puffs", true, "lower", unit = ""),
        ).forEach { assertInvalid(file(template("a", metrics = it)), it) }
    }

    @Test
    fun aRepeatedMetricNameWithinATemplateIsInvalidButTheSameNameInAnotherIsFine() {
        assertInvalid(file(template("a", metrics = "$ITCH, $ITCH")))
        val parsed = TemplateParser.parse(file(template("a", metrics = ITCH), template("b", metrics = ITCH)))
        assertEquals(2, (parsed as Outcome.Success).value.size)
    }

    private fun assertInvalid(text: String, message: String? = null) =
        assertEquals(Outcome.Failure(AppError.Invalid), TemplateParser.parse(text), message)

    private fun file(vararg templates: String) = """{ "version": 1, "templates": [${templates.joinToString(",")}] }"""

    private fun template(
        key: String,
        name: String = "Eczema",
        draft: Boolean = true,
        metrics: String = "",
        extra: String = "",
    ) = """{ "key": "$key", "name": "$name", "draft": $draft, "metrics": [$metrics]$extra }"""

    private fun metric(type: String, name: String, required: Boolean, direction: String, unit: String? = null) =
        """{ "type": "$type", "name": "$name", "required": $required, "direction": "$direction"""" +
            unit?.let { """, "unit": "$it"""" }.orEmpty() +
            " }"

    private companion object {
        const val ITCH = """{ "type": "scale", "name": "Itch", "required": true, "direction": "lower" }"""
        const val PUFFS = """{ "type": "count", "name": "Puffs", "direction": "higher", "unit": "puffs" }"""
    }
}
