package com.raddware.flaremap.architecturetests

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.provider.KoAnnotationProvider
import java.io.File
import kotlin.test.assertTrue
import kotlin.test.fail

internal const val BUILD_LOGIC = "build-logic"
internal const val ARCHITECTURE_TESTS = "architecture-tests"

private val INCLUDE = Regex("""\binclude\(([^)]*)\)""")
private val MODULE_PATH = Regex("\":([^\"]+)\"")

/** Everything the rules read, parsed once. Paths are relative to the root, with `/` on every system. */
internal object Sources {
    private val root = File(Konsist.projectRootPath)

    /** The directories (`core/common`) of the modules in the settings file. */
    val modules: List<String> = INCLUDE.findAll(root.resolve("settings.gradle.kts").readText())
        .flatMap { MODULE_PATH.findAll(it.groupValues[1]) }
        .map { it.groupValues[1].replace(':', '/') }
        .toList()

    private val scanned: List<SourceFile> = Konsist.scopeFromProject(ignoreBuildConfig = false).files
        .map { SourceFile(File(it.path).relativeTo(root).invariantSeparatorsPath, it) }
        .sortedBy { it.path }

    private val scripts: Map<String, String> = (listOf(".", BUILD_LOGIC) + modules)
        .flatMap { listOf("$it/build.gradle.kts", "$it/settings.gradle.kts") }
        .map { it.removePrefix("./") }
        .filter(::exists)
        .associateWith { codeOf(root.resolve(it).readText().replace("\r\n", "\n")) }

    /** Every rule reads through here, so none passes on an empty scan. */
    val files: List<SourceFile> get() = scanned.expectFound("Kotlin files")

    val production: List<SourceFile> get() = files.filter { it.isProduction }.expectFound("production files")

    /** The code of every file and of the build scripts, which Konsist does not read, by path. */
    val code: Map<String, String> get() = files.code() + scripts

    fun exists(path: String): Boolean = root.resolve(path).isFile

    /** A file or directory by its path from the root, for what Konsist does not read (resource folders). */
    fun file(path: String): File = root.resolve(path)

    /** The text of a file that is not Kotlin, such as the detekt settings. */
    fun text(path: String): String = root.resolve(path).readText().replace("\r\n", "\n")

    fun hasModule(directory: String): Boolean = directory in modules
}

internal class SourceFile(val path: String, val ko: KoFileDeclaration) {
    val module: String = path.substringBefore("/src/", missingDelimiterValue = "")
    val sourceSet: String = path.substringAfter("/src/", missingDelimiterValue = "").substringBefore('/')
    val code: String = codeOf(ko.text)
    val packageName: String = ko.packagee?.name.orEmpty()
    val isCommon: Boolean = sourceSet.startsWith("common")
    val isTest: Boolean = sourceSet.contains("test", ignoreCase = true)

    /** Code of the app: no test, and no build tooling. */
    val isProduction: Boolean = !isTest && module != BUILD_LOGIC && module != ARCHITECTURE_TESTS

    /** The names [simpleName] goes by here: itself, and any import alias. */
    fun namesOf(simpleName: String): Set<String> = namesIn(code, simpleName)

    fun isAnnotated(declaration: KoAnnotationProvider, simpleName: String): Boolean {
        val names = namesOf(simpleName)
        return declaration.annotations.any { annotation ->
            annotation.text.removePrefix("@").substringBefore('(').substringAfterLast('.').trim() in names
        }
    }
}

internal fun List<SourceFile>.code(): Map<String, String> = associate { it.path to it.code }

/**
 * The names [simpleName] goes by in [code]: itself, and any import alias. A qualified name finds the aliases of that
 * import only.
 */
internal fun namesIn(code: String, simpleName: String): Set<String> {
    val alias = Regex("""\bimport\s+[\w.]*\b${Regex.escape(simpleName)}\s+as\s+(\w+)""")
    return alias.findAll(code).map { it.groupValues[1] }.toSet() + simpleName
}

/** Every match as `path:line: text`. */
internal fun matches(code: Map<String, String>, pattern: Regex): List<String> = code.flatMap { (path, text) ->
    pattern.findAll(text).map { match ->
        val line = text.take(match.range.first).count { it == '\n' } + 1
        "$path:$line: ${match.value.trim()}"
    }
}

/** For subjects that exist: a scan that finds none of them looked in the wrong place. */
internal fun <T> List<T>.expectFound(what: String): List<T> {
    assertTrue(isNotEmpty(), "found no $what: wrong scan path")
    return this
}

/** For subjects that arrive together with a module. */
internal fun <T> List<T>.expectFoundIf(moduleExists: Boolean, what: String): List<T> =
    if (moduleExists) expectFound(what) else this

internal fun assertNone(violations: List<String>) {
    if (violations.isNotEmpty()) fail(violations.distinct().joinToString(prefix = "\n", separator = "\n"))
}
