package com.raddware.flaremap.architecturetests

import com.lemonappdev.konsist.api.declaration.KoParentDeclaration
import kotlin.test.Test

private val KERMIT = Regex("""\bco\s*\.\s*touchlab\b""")
private val PLATFORM_LOG = Regex(
    """(?<![\w.])print(?:ln)?\s*\(|(?:::|\bkotlin\.io\.)print(?:ln)?\b|\bSystem\s*\.\s*(?:out|err|getLogger)\b""" +
        """|\bprintStackTrace\b|\bandroid\.util\.(?:Log\b|\*)|(?<![\w.])Log\s*\.\s*(?:[vdiwe]|wtf)\s*\(""" +
        """|\bNSLogv?\b|\b_?os_log\w*|\bjava\.util\.logging\b""",
)
private val LOG_EVENT_EXPRESSION = Regex("""\bobject\s*:[^{]*\bLogEvent\b""")

class PrivacyRulesTest {
    /** ADR 0008, amended 2026-12-22: the report's provider is private and lends out its one file only. */
    @Test
    fun `SEC-01 the report provider is not exported and grants its report alone`() {
        val manifest = "androidApp/src/main/AndroidManifest.xml"
        val provider = Sources.text(manifest).split("<provider").drop(1)
            .map { block -> block.substringBefore("</provider>") }
            .firstOrNull { block -> "ReportProvider" in block }
        val grants = provider?.let { block ->
            Regex("""<grant-uri-permission\b[^>]*>""").findAll(block).map { match -> match.value }.toList()
        }
        val problems = if (provider == null) {
            listOf("$manifest: no ReportProvider")
        } else {
            listOfNotNull(
                "exported is not false".takeUnless { """android:exported="false"""" in provider },
                "grantUriPermissions is not false".takeUnless { """android:grantUriPermissions="false"""" in provider },
                "it grants more than the report".takeUnless {
                    grants == listOf("""<grant-uri-permission android:path="/flaremap-report.txt"/>""")
                },
            ).map { problem -> "$manifest: ReportProvider $problem" }
        }
        assertNone(problems.map { "SEC-01: $it" })
    }

    @Test
    fun `SEC-01 Kermit is used in the logging module only`() {
        assertNone(matches(outsideLogging(), KERMIT).map { "SEC-01: $it" })
    }

    @Test
    fun `SEC-01 no print or platform log call outside the logging module`() {
        assertNone(matches(outsideLogging(), PLATFORM_LOG).map { "SEC-01: $it" })
    }

    @Test
    fun `SEC-01 every log event is an enum`() {
        Sources.production
            .flatMap { it.ko.interfaces() }
            .filter { it.name == "LogEvent" }
            .expectFoundIf(Sources.hasModule("core/logging"), "LogEvent interface")
        val declared = Sources.files.flatMap { file ->
            val names = file.namesOf("LogEvent")
            val enums = file.ko.classes().filter { it.hasEnumModifier }.mapNotNull { it.fullyQualifiedName }.toSet()
            file.ko.classesAndInterfacesAndObjects()
                .filter { type -> type.parents().any { it.simpleName() in names } }
                .filterNot { it.fullyQualifiedName in enums }
                .map { "${file.path}: ${it.name} is not an enum" }
        }
        val expressions = matches(Sources.files.code(), LOG_EVENT_EXPRESSION)

        assertNone((declared + expressions).map { "SEC-01: $it" })
    }

    private fun KoParentDeclaration.simpleName(): String = text.split('(', ' ').first().substringAfterLast('.')

    private fun outsideLogging(): Map<String, String> = Sources.files.filterNot { it.module == "core/logging" }.code()
}
