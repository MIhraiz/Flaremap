package com.raddware.flaremap.architecturetests

import com.lemonappdev.konsist.api.declaration.KoInterfaceDeclaration
import com.lemonappdev.konsist.api.provider.KoParentProvider
import java.io.File
import kotlin.test.Test

/**
 * The string-resource API of Compose resources by its qualified name, so an import (aliased or not), a wildcard import
 * and a qualified call are all found, and another `getString` (`MemorySegment.getString`) is not; and the generated
 * string and plural accessors (L10N-01).
 */
private val STRING_RESOURCE = Regex(
    """\borg\s*\.\s*jetbrains\s*\.\s*compose\s*\.\s*resources\s*\.\s*""" +
        """(?:stringResource|pluralStringResource|getString|getPluralString|StringResource|PluralStringResource|\*)""" +
        """(?![\w])|\bRes\s*\.\s*(?:string|plurals)\b""",
)

private const val STRINGS = "Strings"
private const val LOCALIZED_TEXT = "LocalizedText"
private const val APP_LANGUAGE = "AppLanguage"
private const val APP_STRINGS = "AppStrings"
private const val INDEX_MODULE = "composeApp"
private val LANGUAGES = listOf("English", "Arabic")

/**
 * The text parameters of the app's components (L10N-03, widening UI-03): a component of `core:designsystem` or
 * `core:ui` that has a `String` parameter of one of these names takes no literal with a letter for it.
 */
private val TEXT_PARAMETERS = setOf(
    "text",
    "title",
    "label",
    "message",
    "line",
    "helper",
    "tooltip",
    "closeLabel",
    "contentDescription",
    "errorMessage",
    "spokenKind",
    "name",
    "copy",
    "copied",
    "failed",
)
private val COMPONENT_MODULES = setOf("core/designsystem", "core/ui")
private val STRING_TYPE = Regex("""^(?:kotlin\.)?String\??$""")

/** A strings type or a module's selector, which a Reducer or a State has no use for (L10N-05). */
private val MVI_SUFFIXES = listOf("State", "Intent", "Partial", "Effect", "Reducer")

private val STRINGS_USE = Regex("""\b[A-Z]\w*$STRINGS\b|\b[a-z]\w*$STRINGS\s*\(""")

class LocalizationRulesTest {
    @Test
    fun `L10N-01 the not-yet-moved list names modules that still hold string resources`() {
        val violations = NOT_YET_LOCALIZED.mapNotNull { module ->
            when {
                !Sources.hasModule(module) -> "$module is not a module"
                !hasStringResources(Sources.file(module)) -> "$module holds no string resource: take it off the list"
                else -> null
            }
        }

        assertNone(violations.map { "L10N-01: NOT_YET_LOCALIZED: $it" })
    }

    @Test
    fun `L10N-01 no string resource is read outside the not-yet-moved modules, tests included`() {
        val files = Sources.files.filterNot { it.module in NOT_YET_LOCALIZED }

        assertNone(matches(files.code(), STRING_RESOURCE).map { "L10N-01: $it" })
    }

    @Test
    fun `L10N-02 the members of a strings interface and of its parts have no body and no default`() {
        val violations = stringsInterfaces().flatMap { (file, strings) ->
            (listOf(strings) + strings.interfaces(includeNested = true)).flatMap { type ->
                val members = type.properties(includeNested = false).map { it.name to it.text } +
                    type.functions(includeNested = false, includeLocal = false).map { it.name to it.text }
                members.filter { (_, text) -> BODY_OR_DEFAULT.containsMatchIn(codeOf(text)) }
                    .map { (name, _) -> "${file.path}: ${type.name}.$name has a body or a default" }
            }
        }

        assertNone(violations.map { "L10N-02: $it" })
    }

    @Test
    fun `L10N-02 each strings interface has exactly one English and one Arabic object and no other implementation`() {
        val violations = stringsInterfaces().flatMap { (file, strings) ->
            val module = Sources.production.filter { it.module == file.module }
            val objects = module.flatMap { it.ko.objects(includeNested = true) }.filter { implements(it, strings.name) }
            val classes = module.flatMap { it.ko.classes(includeNested = true) }.filter { implements(it, strings.name) }
            val implementations = objects.map { it.name to true } + classes.map { it.name to false }
            val expected = LANGUAGES.map { "$it${strings.name}" }
            val missing = expected.filter { name -> implementations.count { it == name to true } != 1 }
                .map { "${file.path}: ${strings.name} needs exactly one object $it implementing it" }
            val others = implementations.filterNot { (name, isObject) -> isObject && name in expected }
                .map { (name, _) -> "${file.path}: ${strings.name} is implemented by $name, not a language object" }
            missing + others
        }

        assertNone(violations.map { "L10N-02: $it" })
    }

    @Test
    fun `L10N-02 a module has at most one strings interface, its parts are not named Strings, and an api has none`() {
        val top = stringsInterfaces()
        val perModule = top.groupBy { it.first.module }.filterValues { it.size > 1 }.map { (module, found) ->
            "$module has ${found.size} strings interfaces: ${found.joinToString { it.second.name }}"
        }
        val inApi = top.filter { it.first.module.startsWith("feature/") && it.first.module.endsWith("/api") }
            .map { "${it.first.path}: ${it.second.name} is in an api module" }
        val namedParts = Sources.production.flatMap { file ->
            val topLevel = file.ko.interfaces(includeNested = false).map { it.text }.toSet()
            file.ko.interfaces(includeNested = true)
                .filter { it.name.endsWith(STRINGS) && it.text !in topLevel }
                .map { "${file.path}: the part ${it.name} is named *$STRINGS" }
        }

        assertNone((perModule + inApi + namedParts).map { "L10N-02: $it" })
    }

    @Test
    fun `L10N-02 a when over the app language has no else`() {
        val violations = appFiles().flatMap { file ->
            val names = file.namesOf(APP_LANGUAGE).joinToString("|") { Regex.escape(it) }
            val language = Regex("""\b(?:$names)\b""")
            whenBlocks(file.code)
                .filter { block ->
                    block.hasElse && (listOfNotNull(block.subject) + block.conditions).any(language::containsMatchIn)
                }
                .map { "${file.path}:${it.line}: a when over $APP_LANGUAGE has an else branch" }
        }

        assertNone(violations.map { "L10N-02: $it" })
    }

    /**
     * The index (ADR 0012, section 1.3): `AppStrings` in the app module is one class whose constructor properties are
     * typed by the strings interfaces, each interface exactly once, and nothing else; each is a `val` with no default.
     */
    @Test
    fun `L10N-02 every strings interface is the type of exactly one AppStrings property`() {
        val index = Sources.production.filter { it.module == INDEX_MODULE }
            .flatMap { it.ko.classes(includeNested = false) }
            .filter { it.name == APP_STRINGS }
            .expectFound("$APP_STRINGS class")
        val parameters = index.flatMap { it.primaryConstructor?.parameters.orEmpty() }
            .expectFound("$APP_STRINGS properties")
        val types = parameters.map { parentName(it.type.text) }
        // A plain parameter is no property, and a default lets a module be left out and still compile (ADR 0012).
        val shapes = parameters.filter { !it.hasValModifier || it.hasDefaultValue() }
            .map { "$APP_STRINGS.${it.name} is not a val without a default" }
        val interfaces = stringsInterfaces().map { it.second.name }
        val classes = listOf("$INDEX_MODULE has ${index.size} $APP_STRINGS classes").filter { index.size != 1 }
        val counted = interfaces.filter { name -> types.count { it == name } != 1 }
            .map { name -> "$name is the type of ${types.count { it == name }} $APP_STRINGS properties, not one" }
        val unknown = types.filterNot { it in interfaces }.distinct()
            .map { "$APP_STRINGS has a property of type $it, which is not a strings interface" }

        assertNone((classes + counted + unknown + shapes).map { "L10N-02: $it" })
    }

    @Test
    fun `L10N-03 no string literal with a letter is a text parameter of a component`() {
        val components = Sources.production.filter { it.module in COMPONENT_MODULES }
            .flatMap(::componentsWithText)
            .expectFound("components with a text parameter")
            .toSet()
        val call = Regex("""\b(${components.joinToString("|")})\s*\(""")
        val parameter = Regex("""(${TEXT_PARAMETERS.joinToString("|")})\s*=(?!=)\s*"""")
        val violations = Sources.production.flatMap { file ->
            val text = file.ko.text
            call.findAll(file.code).flatMap { match ->
                argumentStarts(file.code, match.range.last)
                    .mapNotNull { start -> parameter.matchAt(file.code, start) }
                    .filter { literalHasLetter(text, file.code, it.range.last) }
                    .map { "${file.path}:${line(text, it.range.first)}: ${match.value}${it.groupValues[1]} = ...)" }
            }.toList()
        }

        assertNone(violations.map { "L10N-03: $it" })
    }

    @Test
    fun `L10N-03 no Arabic-script character outside the Arabic strings files, the language names and tests`() {
        val files = Sources.production.filterNot { it.module in NOT_YET_LOCALIZED }
            .filterNot { isArabicStringsFile(it.path) || isLanguageNamesFile(it.path) }
        val violations = files.flatMap { file -> arabicCharacters(file.ko.text).map { "${file.path}:$it" } }

        assertNone(violations.map { "L10N-03: an Arabic-script character at $it" })
    }

    @Test
    fun `L10N-05 a LocalizedText is an object, an enum entry or a data class`() {
        val texts = localizedTextTypes()
        val declared = Sources.production.flatMap { file ->
            file.ko.classes(includeNested = true)
                .filter { type -> parentNames(type).any { it in texts } }
                .filterNot {
                    it.hasDataModifier || it.hasEnumModifier || it.hasAbstractModifier || it.hasSealedModifier
                }
                .map { "${file.path}: ${it.name} is a plain class" }
        }
        val anonymous = Regex(
            """(?<!\bcompanion\s{1,9})\bobject\s*:\s*(?:[\w.<>]+\s*(?:\([^()]*\))?\s*,\s*)*""" +
                """(?:[\w]+\s*\.\s*)*(${texts.joinToString("|")})\b""",
        )
        val objects = matches(Sources.production.code(), anonymous).map { "$it is an anonymous object" }

        assertNone((declared + objects).map { "L10N-05: $it" })
    }

    /**
     * The MVI types wherever they live (a `*Contract.kt` file, beside a navigator): every class, interface or object,
     * nested ones included, named `*State`, `*Intent`, `*Partial`, `*Effect` or `*Reducer`, or a direct subtype of one.
     */
    @Test
    fun `L10N-05 a State, Intent, Partial, Effect or Reducer holds no strings type and calls no selector`() {
        val violations = Sources.production.flatMap { file ->
            val types = file.ko.classes(includeNested = true).map { Triple(it.name, parentNames(it), it.text) } +
                file.ko.interfaces(includeNested = true).map { Triple(it.name, parentNames(it), it.text) } +
                file.ko.objects(includeNested = true).map { Triple(it.name, parentNames(it), it.text) }
            types.filter { (name, parents) -> isMviName(name) || parents.any(::isMviName) }
                .flatMap { (name, _, text) ->
                    STRINGS_USE.findAll(codeOf(text)).map { "${file.path}: $name holds ${it.value.trim()}" }.toList()
                }
                .distinct()
        }

        assertNone(violations.map { "L10N-05: $it" })
    }

    private fun isMviName(name: String): Boolean = MVI_SUFFIXES.any { name.endsWith(it) }

    /** Every top-level `*Strings` interface of the app's production code, with its file. */
    private fun stringsInterfaces(): List<Pair<SourceFile, KoInterfaceDeclaration>> =
        Sources.production.flatMap { file ->
            file.ko.interfaces(includeNested = false).filter { it.name.endsWith(STRINGS) }.map { file to it }
        }

    /** The names of `LocalizedText` and of every interface or class that extends it, directly or not. */
    private fun localizedTextTypes(): Set<String> {
        val types = Sources.files.flatMap { file ->
            val aliases = file.namesOf(LOCALIZED_TEXT)
            val named = { parents: List<String> -> parents.map { if (it in aliases) LOCALIZED_TEXT else it } }
            file.ko.interfaces(includeNested = true).map { type -> type.name to named(parentNames(type)) } +
                file.ko.classes(includeNested = true).map { type -> type.name to named(parentNames(type)) }
        }
        val found = mutableSetOf(LOCALIZED_TEXT)
        do {
            val more =
                types.filter { (name, parents) -> name !in found && parents.any { it in found } }.map { it.first }
            found += more
        } while (more.isNotEmpty())
        return found
    }

    private fun implements(type: KoParentProvider, name: String): Boolean = name in parentNames(type)

    private fun parentNames(type: KoParentProvider): List<String> = type.parents().map { parentName(it.text) }

    /** The names of the components of [file] that take a text parameter, functions and classes alike. */
    private fun componentsWithText(file: SourceFile): List<String> {
        val functions = file.ko.functions(includeNested = false, includeLocal = false)
            .filter { it.name.first().isUpperCase() }
            .filter { function -> function.parameters.any { it.name in TEXT_PARAMETERS && isString(it.type.text) } }
            .map { it.name }
        val classes = file.ko.classes(includeNested = false)
            .filter { type ->
                type.primaryConstructor?.parameters.orEmpty().any {
                    it.name in TEXT_PARAMETERS && isString(it.type.text)
                }
            }
            .map { it.name }
        return functions + classes
    }

    private fun isString(type: String): Boolean = STRING_TYPE.matches(type.trim())

    /** Every Kotlin file of the app, which is not its build tooling. */
    private fun appFiles(): List<SourceFile> =
        Sources.files.filter { it.module != BUILD_LOGIC && it.module != ARCHITECTURE_TESTS }

    private fun hasStringResources(module: File): Boolean = module.resolve("src").listFiles().orEmpty().any { set ->
        set.resolve("composeResources").listFiles().orEmpty()
            .any { it.isDirectory && it.name.startsWith("values") && it.walk().any(File::isFile) }
    }
}

/** A body, an initializer, a getter or a default value: anything after `=` or inside braces. */
private val BODY_OR_DEFAULT = Regex("""[={]""")

/** The simple name of a parent as written (`com.x.LocalizedText`, `Base<T>()`), without arguments. */
private fun parentName(text: String): String =
    text.substringBefore('<').substringBefore('(').trim().substringAfterLast('.')

private fun line(text: String, at: Int): Int = text.take(at).count { it == '\n' } + 1

/** The index where each argument of the call whose `(` is at [open] starts, past its leading spaces. */
private fun argumentStarts(code: String, open: Int): List<Int> {
    val starts = mutableListOf<Int>()
    var depth = 0
    var expecting = true
    var index = open + 1
    // The call's own closing bracket takes the depth below zero, which ends the scan.
    while (index < code.length && depth >= 0) {
        val char = code[index]
        when {
            char in ")]}" -> depth--

            expecting && !char.isWhitespace() -> {
                starts += index
                expecting = false
                if (char in "([{") depth++
            }

            char in "([{" -> depth++

            char == ',' && depth == 0 -> expecting = true
        }
        index++
    }
    return starts
}
