package com.raddware.flaremap.architecturetests

import com.lemonappdev.konsist.api.provider.KoNameProvider
import com.lemonappdev.konsist.api.provider.modifier.KoVisibilityModifierProvider
import kotlin.test.Test

private val IMPL_MODULE = Regex("feature/[^/]+/impl")

private const val CORE_MODEL = "core/model"
private const val CORE_UI = "core/ui"

/** A name in one of the project's packages, in any spacing; group 1 is what follows the root. */
private val PROJECT_NAME = Regex("""\bcom\s*\.\s*raddware\s*\.\s*flaremap\s*\.\s*(\w+(?:\s*\.\s*\w+)*)""")

private fun normalized(name: String): String = name.replace(Regex("""\s+"""), "")

class ModuleRulesTest {
    @Test
    fun `MOD-03 public declarations of an impl module are allowlisted`() {
        val files = Sources.production
            .filter { IMPL_MODULE.matches(it.module) }
            .expectFoundIf(Sources.modules.any(IMPL_MODULE::matches), "impl files")

        assertNone(
            files.filterNot { it.path in ALLOWED_PUBLIC_IN_IMPL }.flatMap { file ->
                file.ko.declarations(includeNested = false, includeLocal = false)
                    .filter { it is KoVisibilityModifierProvider && it.hasPublicOrDefaultModifier }
                    .map { "MOD-03: ${file.path}: ${(it as? KoNameProvider)?.name} is public" }
            },
        )
    }

    /** ADR 0001, `core:model` amendment: plain Kotlin, so nothing but the standard library and its own package. */
    @Test
    fun `MOD-01 core model uses only the standard library and its own package`() {
        val files = Sources.files
            .filter { it.module == CORE_MODEL }
            .expectFoundIf(Sources.hasModule(CORE_MODEL), "core:model files")

        assertNone(
            files.flatMap { file ->
                val imports = file.ko.imports
                    .map { it.name }
                    .filterNot { it.startsWith("kotlin.") || it.startsWith("com.raddware.flaremap.core.model.") }
                    .map { "MOD-01: ${file.path} imports $it" }
                val names = PROJECT_NAME.findAll(file.code)
                    .map { normalized(it.groupValues[1]) }
                    .filterNot { it == "core.model" || it.startsWith("core.model.") }
                    .map { "MOD-01: ${file.path} names com.raddware.flaremap.$it" }
                imports + names
            },
        )
    }

    /**
     * ADR 0001, `core:model` amendment: the UI layer reads models from `core:model`, never from `core:data`, even
     * through a dependency that brings `core:data` along.
     */
    @Test
    fun `MOD-01 core ui does not use core data`() {
        val files = Sources.files
            .filter { it.module == CORE_UI }
            .expectFoundIf(Sources.hasModule(CORE_UI), "core:ui files")

        assertNone(
            files.flatMap { file ->
                PROJECT_NAME.findAll(file.code)
                    .map { normalized(it.groupValues[1]) }
                    .filter { it == "core.data" || it.startsWith("core.data.") }
                    .map { "MOD-01: ${file.path} uses com.raddware.flaremap.$it" }
                    .toList()
            },
        )
    }
}
