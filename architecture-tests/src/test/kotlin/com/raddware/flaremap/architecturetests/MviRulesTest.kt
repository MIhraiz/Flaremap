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

/** The `core:mvi` base of a screen's ViewModel, which exposes its Store's State (MVI-01). */
private const val STORE_VIEW_MODEL = "StoreViewModel"

/** The suffix of an entry wrapper, which owns the ViewModel (`PeopleListEntry`, MVI-14, DI-02). */
private const val ENTRY_SUFFIX = "Entry"

/** A parameter type through which a composable would hold the machinery below its entry wrapper (MVI-14). */
private val MACHINERY = Regex("""\b\w*(?:ViewModel|Store|Processor|Navigator|Navigation)\b""")
private val INTENT_CALLBACK = Regex("""^\(\s*[\w.<>?]+\s*\)\s*->\s*Unit$""")
private val SCREEN_PARAMETERS = listOf("state", "onIntent", "modifier")
private val CONTRACT_SUFFIXES = listOf("Intent", "Partial", "Effect")

private val MUTABLE_STATE_FLOW = Regex("""\bMutableStateFlow\b""")

/** A type that holds a screen's State, or a flow of it (MVI-09). */
private val STATE_TYPED = Regex("""\b\w*State\b""")
private const val POLICY_TYPE = "IntentPolicy"
private val POLICY_ARGUMENT = Regex("""^policy\s*=\s*""")
private const val POLICY_POSITION = 2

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

    /** A `StoreViewModel` already exposes its Store's one `state`, so a subclass of it declares none of its own. */
    @Test
    fun `MVI-01 each ViewModel exposes one StateFlow`() {
        val violations = viewModels().mapNotNull { (file, viewModel) ->
            val own = viewModel.properties(includeNested = false)
                .filterNot { it.hasPrivateModifier }
                .count { STATE_FLOW.containsMatchIn(it.type?.text.orEmpty()) }
            val exposed = own + if (hasParent(viewModel, STORE_VIEW_MODEL)) 1 else 0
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
            .expectFoundIf(Sources.hasModule("feature/people/impl"), "Screen functions")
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

    @Test
    fun `MVI-07 each Processor has a test and declares no MutableStateFlow`() {
        val tests = testClassesByModule()
        val violations = processors().flatMap { processor ->
            val name = "${processor.file.path}: ${processor.name}"
            listOfNotNull(
                "$name has no ${processor.name}Test in its module".takeUnless {
                    (processor.file.module to "${processor.name}Test") in tests
                },
                "$name declares a MutableStateFlow".takeIf { MUTABLE_STATE_FLOW.containsMatchIn(processor.code) },
            )
        }

        assertNone(violations.map { "MVI-07: $it" })
    }

    @Test
    fun `MVI-09 a Processor has no var and takes no State in its constructor`() {
        val violations = processors().flatMap { processor ->
            val name = "${processor.file.path}: ${processor.name}"
            listOfNotNull("$name has a var".takeIf { VAR.containsMatchIn(processor.code) }) +
                processor.constructorTypes.filter { STATE_TYPED.containsMatchIn(it) }.map { "$name takes $it" }
        }

        assertNone(violations.map { "MVI-09: $it" })
    }

    @Test
    fun `MVI-12 a policy function is an exhaustive when over the intent`() {
        assertNone(policyFunctions().mapNotNull { it.violation }.map { "MVI-12: $it" })
    }

    /**
     * Passes on an empty set until the first feature builds a `StoreLogic` (C34); the plants of ADR 0009 show it
     * reads one.
     */
    @Test
    fun `MVI-12 a StoreLogic is given a checked policy function by reference`() {
        val checked = policyFunctions().filter { it.violation == null }.map { it.file.module to it.name }.toSet()
        val violations = featureFiles().flatMap { file ->
            storeLogicCalls(file.code).mapNotNull { open ->
                val arguments = callArguments(file.code, open)
                val policy = arguments.firstOrNull { POLICY_ARGUMENT.containsMatchIn(it) }
                    ?.replace(POLICY_ARGUMENT, "")
                    ?: arguments.getOrNull(POLICY_POSITION)?.takeUnless { it.contains('=') }
                val line = file.code.take(open).count { it == '\n' } + 1
                val where = "${file.path}:$line: StoreLogic policy"
                when {
                    policy == null -> "$where missing"

                    !policy.contains("::") -> "$where $policy is not a function reference"

                    (file.module to policy.substringAfterLast("::").trim()) !in checked ->
                        "$where $policy is not a policy function of its module that returns $POLICY_TYPE " +
                            "as a when without else"

                    else -> null
                }
            }
        }

        assertNone(violations.map { "MVI-12: $it" })
    }

    /** Every feature function declared to return `IntentPolicy`, with what is wrong with it, if anything. */
    private fun policyFunctions(): List<PolicyFunction> = featureFiles().flatMap { file ->
        file.ko.functions(includeNested = true, includeLocal = true)
            .filter { it.returnType?.text?.trim() == POLICY_TYPE }
            .map { function ->
                val first = whenBlocks(codeOf(function.text)).firstOrNull()
                val name = "${file.path}: ${function.name}"
                val violation = when {
                    first == null -> "$name returns a policy without a when"
                    first.subject.isNullOrBlank() -> "$name has a when without the intent as subject"
                    first.hasElse -> "$name has an else branch"
                    else -> null
                }
                PolicyFunction(file, function.name, violation)
            }
    }

    private fun testClassesByModule(): Set<Pair<String, String>> = Sources.files.filter { it.isTest }
        .flatMap { file -> file.ko.classes().map { file.module to it.name } }
        .toSet()

    /** Classes and objects of the app that implement a `Processor` or are called `...Processor`. */
    private fun processors(): List<Processing> = Sources.production.flatMap { file ->
        file.ko.classes(includeNested = false).map { type ->
            val types = type.primaryConstructor?.parameters.orEmpty().map { it.type.text }
            Processing(file, type.name, codeOf(type.text), types, hasParent(type, "Processor"))
        } + file.ko.objects(includeNested = false).map { type ->
            Processing(file, type.name, codeOf(type.text), emptyList(), hasParent(type, "Processor"))
        }
    }.filter { it.implements || it.name.endsWith("Processor") }.expectFound("Processors")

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
            .filter { hasParent(it, "ViewModel") || hasParent(it, STORE_VIEW_MODEL) }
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

/** A class or object that is a Processor, with the types its constructor takes. */
private class Processing(
    val file: SourceFile,
    val name: String,
    val code: String,
    val constructorTypes: List<String>,
    val implements: Boolean,
)

/** A feature function declared to return `IntentPolicy`; [violation] is null when it is a `when` without `else`. */
private class PolicyFunction(val file: SourceFile, val name: String, val violation: String?)

/** A class or object that is a Reducer. */
private class Reducing(val file: SourceFile, val name: String, val text: String, val implements: Boolean)

private const val LOADING = "ScreenPhase.Loading"
