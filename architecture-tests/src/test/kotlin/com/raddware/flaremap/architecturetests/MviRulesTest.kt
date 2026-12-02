package com.raddware.flaremap.architecturetests

import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.declaration.KoFunctionDeclaration
import com.lemonappdev.konsist.api.provider.KoAnnotationProvider
import com.lemonappdev.konsist.api.provider.KoParentProvider
import com.lemonappdev.konsist.api.provider.KoTextProvider
import kotlin.test.Test

private val VAR = Regex("""\bvar\b""")
private val STATE_FLOW = Regex("""^(?:kotlinx\.coroutines\.flow\.)?StateFlow\s*<""")
private val SUSPEND = Regex("""\bsuspend\b""")

/** What a Reducer may not reach: coroutines, a repository, the clock or a dispatcher (MVI-05). */
private val REDUCER_REACH = Regex(
    """\bkotlinx\s*\.\s*coroutines\b|\b\w*Repository\b|\bClock\b|\bAppDispatchers\b|\bDispatchers\b""",
)

/** The suffix of an entry wrapper, which owns the ViewModel (`GapDemoEntry`, MVI-14, DI-02). */
private const val ENTRY_SUFFIX = "Entry"

/** A parameter type through which a composable would hold the machinery below its entry wrapper (MVI-14). */
private val MACHINERY = Regex("""\b\w*(?:ViewModel|Store|Processor|Navigator|Navigation)\b""")
private val INTENT_CALLBACK = Regex("""^\(\s*[\w.<>?]+\s*\)\s*->\s*Unit$""")
private val SCREEN_PARAMETERS = listOf("state", "onIntent", "modifier")
private val CONTRACT_SUFFIXES = listOf("Intent", "Partial", "Effect")

class MviRulesTest {
    @Test
    fun `MVI-01 each State is a data class of vals with a phase that starts as Loading`() {
        val violations = states().flatMap { state ->
            val name = "${state.file.path}: ${state.name}"
            val phase = (state.ko as? KoClassDeclaration)?.primaryConstructor?.parameters?.find { it.name == "phase" }
            listOfNotNull(
                "$name is not a data class".takeUnless { state.isData },
                "$name has a var".takeIf { VAR.containsMatchIn(state.code) },
                "$name holds a mutable type".takeIf { MUTABLE_TYPE.containsMatchIn(state.code) },
                "$name has no phase that starts as ScreenPhase.Loading".takeUnless {
                    phase != null && phase.type.text == "ScreenPhase" && phase.defaultValue?.trim() == LOADING
                },
            )
        }

        assertNone(violations.map { "MVI-01: $it" })
    }

    @Test
    fun `MVI-01 each ViewModel exposes one StateFlow`() {
        val violations = viewModels().mapNotNull { (file, viewModel) ->
            val exposed = viewModel.properties(includeNested = false)
                .filterNot { it.hasPrivateModifier }
                .count { STATE_FLOW.containsMatchIn(it.type?.text.orEmpty()) }
            "${file.path}: ${viewModel.name} exposes $exposed StateFlow properties".takeIf { exposed != 1 }
        }

        assertNone(violations.map { "MVI-01: $it" })
    }

    @Test
    fun `MVI-04 Intent, Partial and Effect are sealed`() {
        val violations = contractTypes()
            .filterNot { it.isSealed }
            .map { "${it.file.path}: ${it.name} is not sealed" }

        assertNone(violations.map { "MVI-04: $it" })
    }

    @Test
    fun `MVI-04 State, Intent, Partial, Effect and model types are immutable`() {
        val modelFiles = Sources.production.filter { ".model." in ".${it.packageName}." }
        val types = states() + contractTypes() + modelFiles.flatMap { declared(it) }
        val violations = types.flatMap { type ->
            listOfNotNull(
                "var".takeIf { VAR.containsMatchIn(type.code) },
                "a mutable collection or type".takeIf { MUTABLE_TYPE.containsMatchIn(type.code) },
            ).map { "${type.file.path}: ${type.name} has $it" }
        }

        assertNone(violations.map { "MVI-04: $it" })
    }

    @Test
    fun `MVI-05 a Reducer has no suspend function and reaches no coroutine, repository, clock or dispatcher`() {
        val violations = reducers().flatMap { reducer ->
            val file = reducer.file
            val code = codeOf(reducer.text)
            val reach = REDUCER_REACH.findAll(file.code).map { it.value }.distinct().toList()
            listOfNotNull(
                "${file.path}: ${reducer.name} has a suspend function".takeIf { SUSPEND.containsMatchIn(code) },
                "${file.path}: ${reducer.name} reaches ${reach.joinToString()}".takeIf { reach.isNotEmpty() },
            )
        }

        assertNone(violations.map { "MVI-05: $it" })
    }

    @Test
    fun `MVI-06 each Reducer has a test`() {
        val tests = Sources.files.filter { it.isTest }
            .flatMap { file -> file.ko.classes().map { file.module to it.name } }
            .toSet()
        val violations = reducers()
            .filterNot { (it.file.module to "${it.name}Test") in tests }
            .map { "${it.file.path}: ${it.name} has no ${it.name}Test in its module" }

        assertNone(violations.map { "MVI-06: $it" })
    }

    @Test
    fun `MVI-14 a Screen takes state, onIntent and modifier only`() {
        val screens = composables().filter { (_, function) -> function.name.endsWith("Screen") }
            .expectFoundIf(Sources.hasModule("feature/demo/impl"), "Screen functions")
        val violations = screens.mapNotNull { (file, screen) ->
            val parameters = screen.parameters
            val isRight = parameters.map { it.name } == SCREEN_PARAMETERS &&
                parameters[0].type.text.removeSuffix("?").endsWith("State") &&
                INTENT_CALLBACK.matches(parameters[1].type.text) &&
                parameters[2].type.text == "Modifier"
            "${file.path}: ${screen.name}(${parameters.joinToString { "${it.name}: ${it.type.text}" }})".takeUnless {
                isRight
            }
        }

        assertNone(violations.map { "MVI-14: $it" })
    }

    @Test
    fun `MVI-14 no composable takes a ViewModel, Store, Processor or Navigator`() {
        val violations = composables().filterNot { (_, function) -> function.name.endsWith(ENTRY_SUFFIX) }
            .flatMap { (file, function) ->
                function.parameters.filter { MACHINERY.containsMatchIn(it.type.text) }
                    .map { "${file.path}: ${function.name}(${it.name}: ${it.type.text})" }
            }

        assertNone(violations.map { "MVI-14: $it" })
    }

    /** The types of the features, which are the ones that carry screens. */
    private fun featureFiles(): List<SourceFile> =
        Sources.production.filter { it.module.startsWith("feature/") }.expectFound("feature files")

    private fun declared(file: SourceFile): List<Declared> = file.ko.classes(includeNested = false).map {
        Declared(file, it.name, it, it.hasDataModifier, it.hasSealedModifier)
    } + file.ko.interfaces(includeNested = false).map {
        Declared(file, it.name, it, isData = false, isSealed = it.hasSealedModifier)
    }

    private fun topLevelTypes(): List<Declared> = featureFiles().flatMap(::declared)

    private fun states() = topLevelTypes().filter { it.file.module.endsWith("/impl") && it.name.endsWith("State") }
        .expectFound("State types")

    private fun contractTypes() = topLevelTypes()
        .filter { type -> CONTRACT_SUFFIXES.any { type.name.endsWith(it) } }
        .expectFound("Intent, Partial and Effect types")

    private fun viewModels() = featureFiles().filter { it.module.endsWith("/impl") }.flatMap { file ->
        file.ko.classes(includeNested = false)
            .filter { hasParent(it, "ViewModel") }
            .map { file to it }
    }.expectFound("ViewModels")

    /** Classes and objects that implement `Reducer` or are called `...Reducer`. */
    private fun reducers() = Sources.production.flatMap { file ->
        file.ko.classes(includeNested = false).map { Reducing(file, it.name, it.text, hasParent(it, "Reducer")) } +
            file.ko.objects(includeNested = false).map { Reducing(file, it.name, it.text, hasParent(it, "Reducer")) }
    }.filter { it.implements || it.name.endsWith("Reducer") }.expectFound("Reducers")

    private fun composables(): List<Pair<SourceFile, KoFunctionDeclaration>> = featureFiles().flatMap { file ->
        file.ko.functions().filter { isComposable(file, it) }.map { file to it }
    }

    private fun isComposable(file: SourceFile, function: KoAnnotationProvider) =
        file.isAnnotated(function, "Composable")

    private fun hasParent(type: KoParentProvider, simpleName: String): Boolean = type.parents().any {
        it.text.substringBefore('<').substringBefore('(').trim().substringAfterLast('.') == simpleName
    }
}

/** A top-level class or interface, with what the rules ask of it. */
private class Declared(
    val file: SourceFile,
    val name: String,
    val ko: KoTextProvider,
    val isData: Boolean,
    val isSealed: Boolean,
) {
    val code: String = codeOf(ko.text)
}

/** A class or object that is a Reducer. */
private class Reducing(val file: SourceFile, val name: String, val text: String, val implements: Boolean)

private const val LOADING = "ScreenPhase.Loading"
