package com.raddware.flaremap.architecturetests

import kotlin.test.Test

private val FLOW = Regex("""^(?:kotlinx\.coroutines\.flow\.)?Flow\s*<""")

class DataRulesTest {
    @Test
    fun `DATA-01 Room declarations are in commonMain`() {
        assertNone(
            listOf("Entity", "Dao", "Database")
                .flatMap { annotated(it) }
                .filterNot { (file) -> file.sourceSet == "commonMain" }
                .map { (file, type) -> "DATA-01: ${file.path}: ${type.name}" },
        )
    }

    @Test
    fun `DATA-02 DAO functions are suspend or return a Flow`() {
        assertNone(
            annotated("Dao").flatMap { (file, dao) ->
                dao.functions(includeNested = false, includeLocal = false)
                    .filterNot { it.hasSuspendModifier || FLOW.containsMatchIn(it.returnType?.text.orEmpty()) }
                    .map { "DATA-02: ${file.path}: ${dao.name}.${it.name}" }
            },
        )
    }

    @Test
    fun `DATA-03 no destructive migration fallback`() {
        assertNone(matches(Sources.code, Regex("""\bfallbackToDestructiveMigration\w*""")).map { "DATA-03: $it" })
    }

    @Test
    fun `DATA-04 entities have a person id`() {
        assertNone(
            annotated("Entity")
                .filterNot { (file) -> file.path in ALLOWED_WITHOUT_PERSON }
                .filterNot { (_, type) -> type.properties(includeNested = false).any { it.name == "personId" } }
                .map { (file, type) -> "DATA-04: ${file.path}: ${type.name} has no personId" },
        )
    }

    private fun annotated(annotation: String) = Sources.files
        .flatMap { file ->
            file.ko.classesAndInterfaces().filter { file.isAnnotated(it, annotation) }.map { file to it }
        }
        .expectFoundIf(Sources.hasModule("core/data"), "@$annotation declarations")
}
