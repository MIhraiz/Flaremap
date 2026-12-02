package com.raddware.flaremap.architecturetests

import com.lemonappdev.konsist.api.declaration.KoFunctionDeclaration
import com.lemonappdev.konsist.api.provider.KoContainingDeclarationProvider
import com.lemonappdev.konsist.api.provider.modifier.KoVisibilityModifierProvider
import kotlin.test.Test
import kotlin.test.assertEquals

private const val DETEKT_SETTINGS = "$BUILD_LOGIC/detekt.yml"
private val SUPPRESSION = Regex("""\bSuppress(?:Warnings|Lint)?\b""")

/** The one form an allowlisted suppression may take: a single plain name, directly on an `expect object`. */
private val ALLOWED_SUPPRESSION_FORM =
    Regex("""@Suppress\(\s*"(\w+)"\s*\)\s+(?:(?:internal|public)\s+)?expect\s+object\b""")
private val DISPATCHER_OR_CLOCK =
    Regex("""\bDispatchers\b|\bClock\s*\.\s*(?:System\b|\*)|\bkotlin\.time\.Clock\s+as\b""")
private val DATETIME_DUPLICATE = Regex("""\bkotlinx\s*\.\s*datetime\s*\.\s*(?:(?:Instant|Clock)\b|\*)""")
private val ANY = Regex("""\bAny\b""")
internal val MUTABLE_TYPE = Regex("""\b(?:Mutable\w+|ArrayList|ArrayDeque|(?:Linked)?Hash(?:Map|Set))\b""")

/** A property that starts with a mutable value, read from its `val` or `var` on. */
private val MUTABLE_PROPERTY = Regex(
    """^va[lr]\s[^={]*=\s*(?:\w+\s*\.\s*)*""" +
        """(?:Mutable\w+|mutable\w+Of|ArrayList|ArrayDeque|(?:array|hash|linked)\w*(?:List|Map|Set)Of)\s*[<(]""",
)
private val PROPERTY_KEYWORD = Regex("""\bva[lr]\b""")
private val FLOW = Regex("""^(?:kotlinx\.coroutines\.flow\.)?(?:State|Shared)?Flow\s*<""")

class KotlinRulesTest {
    @Test
    fun `KT-01 no not-null assertion`() {
        assertNone(matches(Sources.code, Regex("!!")).map { "KT-01: $it" })
    }

    @Test
    fun `KT-02 no suppression outside the allowlist`() {
        val allowed = ALLOWED_SUPPRESSIONS.map { it.file }
        val code = Sources.code.filterKeys { it !in allowed }

        // Any mention, so that an import alias or a typealias is found as well.
        assertNone(matches(code, SUPPRESSION).map { "KT-02: $it" })
    }

    @Test
    fun `KT-02 an allowlisted file has exactly one suppression`() {
        val counts = ALLOWED_SUPPRESSIONS.map { allowed ->
            allowed.file.path to matches(Sources.code.filterKeys { it == allowed.file.path }, SUPPRESSION).size
        }

        assertNone(counts.filter { (_, count) -> count != 1 }.map { (path, count) -> "KT-02: $path has $count" })
    }

    /**
     * detekt's `ForbiddenSuppress` matches exact rule names only, so `all` or a rule-set name would pass it. The one
     * allowed suppression must name exactly its recorded diagnostic, on the `expect` object it exists for.
     */
    @Test
    fun `KT-02 an allowlisted suppression names only its recorded diagnostic on the expect object`() {
        val violations = ALLOWED_SUPPRESSIONS.flatMap { allowed ->
            // The raw text, because the code view blanks the argument; both views have the same positions.
            val text = Sources.files.single { it.path == allowed.file.path }.ko.text
            SUPPRESSION.findAll(codeOf(text)).mapNotNull { match ->
                val annotation = ALLOWED_SUPPRESSION_FORM.matchAt(text, (match.range.first - 1).coerceAtLeast(0))
                val line = text.take(match.range.first).count { it == '\n' } + 1
                when {
                    annotation == null ->
                        "${allowed.file.path}:$line: not @Suppress(\"<id>\") on an expect object"

                    annotation.groupValues[1] != allowed.id ->
                        "${allowed.file.path}:$line: suppresses \"${annotation.groupValues[1]}\", not \"${allowed.id}\""

                    else -> null
                }
            }.toList()
        }

        assertNone(violations.map { "KT-02: $it" })
    }

    @Test
    fun `KT-02 opt-in annotations are in the design system and in tests only`() {
        val allowed = Sources.files.filter { it.module == "core/designsystem" || it.isTest }.map { it.path }.toSet()

        assertNone(matches(Sources.code.filterKeys { it !in allowed }, Regex("""\bOptIn\b""")).map { "KT-02: $it" })
    }

    @Test
    fun `KT-03 no declared type contains Any`() {
        val files = Sources.files.filterNot { it.path in ALLOWED_ANY }
        val aliases = matches(files.code(), Regex("""\bkotlin\.Any\s+as\b"""))
        val declared = files.flatMap { file ->
            declaredTypes(file)
                .filter { (_, type) -> ANY.containsMatchIn(codeOf(type)) }
                .map { (name, type) -> "${file.path}: $name is declared as $type" }
        }

        assertNone((aliases + declared).map { "KT-03: $it" })
    }

    @Test
    fun `KT-05 dispatchers and the system clock are in DI files only`() {
        val code = Sources.code.filterKeys { it !in ALLOWED_DISPATCHERS }

        assertNone(matches(code, DISPATCHER_OR_CLOCK).map { "KT-05: $it" })
    }

    @Test
    fun `KT-05 detekt's InjectDispatcher excludes exactly the dispatcher allowlist`() {
        val settings = Sources.text(DETEKT_SETTINGS).lines()
        val excludes = settings
            .dropWhile { it.trim() != "InjectDispatcher:" }
            .drop(1)
            .takeWhile { it.startsWith("    ") || it.isBlank() }
            .dropWhile { it.trim() != "excludes:" }
            .drop(1)
            .takeWhile { it.trimStart().startsWith("- ") }
            .map { it.trim().removePrefix("- ").trim('\'') }

        val expected = ALLOWED_DISPATCHERS.map { "**/${it.path}" }.sorted()
        assertEquals(expected, excludes.sorted(), "KT-05: InjectDispatcher excludes in $DETEKT_SETTINGS")
    }

    @Test
    fun `KT-05 the global scope is used nowhere`() {
        assertNone(matches(Sources.code, Regex("""\bGlobalScope\b""")).map { "KT-05: $it" })
    }

    @Test
    fun `KT-06 no public member exposes a mutable type`() {
        val exposed = Sources.production.flatMap { file ->
            val functions = file.ko.functions(includeNested = true, includeLocal = false)
                .filter { isPublic(it) && MUTABLE_TYPE.containsMatchIn(it.returnType?.text.orEmpty()) }
                .map { it.name }
            val properties = file.ko.properties()
                .filter { property ->
                    val type = property.type?.text
                    isPublic(property) &&
                        (type?.let(MUTABLE_TYPE::containsMatchIn) ?: startsMutable(property.text))
                }
                .map { it.name }
            (functions + properties).map { "${file.path}: $it" }
        }

        assertNone(exposed.map { "KT-06: $it exposes a mutable type" })
    }

    @Test
    fun `KT-06 data functions are suspend or return a Flow, and not both`() {
        val contracts = Sources.production
            .flatMap { file ->
                file.ko.classesAndInterfaces().filter { isDataContract(file, it.name) }.map { file to it }
            }
            .expectFoundIf(Sources.hasModule("core/data"), "data contracts")

        assertNone(
            contracts.flatMap { (file, contract) ->
                contract.functions(includeNested = false, includeLocal = false)
                    .filter { it.hasPublicOrDefaultModifier }
                    .filter { it.hasSuspendModifier == FLOW.containsMatchIn(it.returnType?.text.orEmpty()) }
                    .map { "KT-06: ${file.path}: ${contract.name}.${it.name}" }
            },
        )
    }

    @Test
    fun `KT-07 time types come from kotlin time`() {
        assertNone(matches(Sources.code, DATETIME_DUPLICATE).map { "KT-07: $it" })
    }

    /** KDoc is blanked and annotations come before the keyword, so neither hides the initializer. */
    private fun startsMutable(property: String): Boolean {
        val code = codeOf(property)
        return PROPERTY_KEYWORD.find(code)?.let { MUTABLE_PROPERTY.containsMatchIn(code.drop(it.range.first)) } ?: false
    }

    /** A repository, or a public interface of `core:data` (`SettingsStore`). */
    private fun isDataContract(file: SourceFile, name: String): Boolean = name.endsWith("Repository") ||
        (
            file.module == "core/data" &&
                file.ko.interfaces(includeNested = false).any { it.name == name && it.hasPublicOrDefaultModifier }
            )

    private fun declaredTypes(file: SourceFile): List<Pair<String, String>> = buildList {
        file.ko.functions().filterNot(::isEquals).forEach { function ->
            function.returnType?.let { add(function.name to it.text) }
            function.receiverType?.let { add(function.name to it.text) }
            function.parameters.forEach { add("${function.name}(${it.name})" to it.type.text) }
        }
        file.ko.properties().forEach { property ->
            property.type?.let { add(property.name to it.text) }
            property.receiverType?.let { add(property.name to it.text) }
        }
        file.ko.classes().forEach { type ->
            type.constructors.flatMap { it.parameters }.forEach { add("${type.name}(${it.name})" to it.type.text) }
        }
        file.ko.typeAliases.forEach { add(it.name to it.type.text) }
    }

    /** The one signature the language itself fixes. */
    private fun isEquals(function: KoFunctionDeclaration): Boolean = function.name == "equals" &&
        function.hasOverrideModifier &&
        function.parameters.singleOrNull()?.type?.text == "Any?"

    /** Public, and inside nothing that is not. */
    private fun isPublic(declaration: KoVisibilityModifierProvider): Boolean {
        val container = (declaration as? KoContainingDeclarationProvider)?.containingDeclaration
        return declaration.hasPublicOrDefaultModifier &&
            (container !is KoVisibilityModifierProvider || isPublic(container))
    }
}
