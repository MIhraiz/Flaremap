package com.raddware.flaremap.architecturetests

import kotlin.test.Test

/** Imports and qualified names; `androidx` and `Foo::class.java` are something else. */
private val PLATFORM_PACKAGE = Regex("""(?<![\w.`])(?:java|javax|android)\s*\.\s*[\w*]+""")
private val EXPECT = Regex("""\bexpect\s+(?:\w+\s+)*?(?:class|interface|object|fun|val|var|typealias)\b""")
private val KOIN_DEFINITIONS = listOf("Single", "Factory", "Scoped", "KoinViewModel")

class MultiplatformRulesTest {
    @Test
    fun `KMP-01 common source sets use no platform package`() {
        val common = Sources.files.filter { it.isCommon }.expectFound("common files")

        assertNone(matches(common.code(), PLATFORM_PACKAGE).map { "KMP-01: $it" })
    }

    @Test
    fun `KMP-02 expect declarations are allowlisted`() {
        val files = Sources.files.filterNot { it.path in ALLOWED_EXPECTS }

        assertNone(matches(files.code(), EXPECT).map { "KMP-02: $it" })
    }

    @Test
    fun `KMP-02 a platform class that implements a common interface is a Koin definition in composeApp`() {
        val platform = Sources.production.filterNot { it.isCommon }.expectFound("platform files")
        val interfaces = commonInterfaces().expectFound("common interfaces").toSet()

        assertNone(
            platform.flatMap { file ->
                // An enum is not a platform implementation: SEC-01 requires one for log events.
                val enums = file.ko.classes().filter { it.hasEnumModifier }.mapNotNull { it.fullyQualifiedName }
                file.ko.classesAndObjects()
                    .filterNot { it.fullyQualifiedName in enums }
                    .filter { type -> type.parents().any { implementsCommon(file, it.text, interfaces) } }
                    .filterNot { type ->
                        file.module == "composeApp" && KOIN_DEFINITIONS.any { file.isAnnotated(type, it) }
                    }
                    .map { "KMP-02: ${file.path}: ${it.name} is not a Koin definition in composeApp" }
            },
        )
    }

    /** Fully qualified names. */
    private fun commonInterfaces(): List<String> = Sources.production
        .filter { it.isCommon }
        .flatMap { file -> file.ko.interfaces().mapNotNull { it.fullyQualifiedName } }

    private fun implementsCommon(file: SourceFile, parent: String, interfaces: Set<String>): Boolean {
        val name = parent.split('<', '(', ' ', '\n').first()
        val outer = name.substringBefore('.')
        val imported = file.ko.imports.map { import ->
            if (import.isWildcard) {
                "${import.name.removeSuffix("*").removeSuffix(".")}.$name"
            } else {
                val alias = import.alias?.name ?: import.name.substringAfterLast('.')
                if (alias == outer) import.name + name.removePrefix(outer) else ""
            }
        }
        return (imported + name + "${file.packageName}.$name").any { it in interfaces }
    }
}
