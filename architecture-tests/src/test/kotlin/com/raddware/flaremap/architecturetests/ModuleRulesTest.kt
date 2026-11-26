package com.raddware.flaremap.architecturetests

import com.lemonappdev.konsist.api.provider.KoNameProvider
import com.lemonappdev.konsist.api.provider.modifier.KoVisibilityModifierProvider
import kotlin.test.Test

private val IMPL_MODULE = Regex("feature/[^/]+/impl")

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
}
