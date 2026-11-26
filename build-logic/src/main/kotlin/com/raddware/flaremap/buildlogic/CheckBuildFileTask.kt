package com.raddware.flaremap.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

private class ForbiddenText(val rule: String, val what: String, pattern: String) {
    val regex = Regex(pattern)
}

private val FORBIDDEN_TEXT = listOf(
    ForbiddenText("BUILD-01", "version literal", """\bversion\s*[=({"]"""),
    ForbiddenText("BUILD-01", "version literal", """"[^":\s]+:[^":\s]+:[^"\s]+""""),
    ForbiddenText("BUILD-01", "version literal", """\b(compileSdk|minSdk|targetSdk)\s*=\s*\d"""),
    ForbiddenText("BUILD-01", "allprojects", """\ballprojects\b"""),
    ForbiddenText("BUILD-01", "subprojects", """\bsubprojects\b"""),
    ForbiddenText("BUILD-01", "afterEvaluate", """\bafterEvaluate\b"""),
    ForbiddenText("BUILD-01", "apply from", """\bapply\s*(\([^)]*|\{\s*)\bfrom\b"""),
    ForbiddenText("MOD-03", "explicit API mode", """\bexplicitApi"""),
    ForbiddenText("BUILD-04", "changed task dependencies", """\bsetDependsOn\b|\bdependsOn\s*\."""),
    ForbiddenText("KMP-03", "dependsOn(", """\bdependsOn\s*\("""),
    ForbiddenText("KMP-03", "androidLibrary", """\bandroidLibrary\b"""),
    ForbiddenText("KT-02", "compiler argument", """\b(freeCompilerArgs|optIn|suppressWarnings)\b"""),
    ForbiddenText("KT-02", "baseline", """(?i)\bbaseline\b"""),
    ForbiddenText("BUILD-04", "check configuration", """\b(checkModuleRules|checkBuildFile|checkCatalog)\b"""),
    ForbiddenText("BUILD-04", "check configuration", """\bCheck(ModuleRules|BuildFile|Catalog)Task\b"""),
    ForbiddenText("DI-01", "Koin compiler setting", """(?<!plugins\.)\bkoinCompiler\b|\bKoinGradleExtension\b"""),
    ForbiddenText("BUILD-04", "disabled task", """\b(isEnabled|enabled)\s*(=|\.set\()\s*false"""),
    ForbiddenText("BUILD-04", "check configuration", """(?i)ktlint"""),
    ForbiddenText("BUILD-04", "disabled task", """\b(setEnabled|onlyIf)\b"""),
    ForbiddenText("BUILD-04", "ignored check failure", """(?i)ignoreExitValue"""),
    ForbiddenText("BUILD-04", "ignored check failure", """(?i)ignoreFailures"""),
    ForbiddenText("BUILD-04", "excluded tests", """(?i)excludeTestsMatching"""),
    ForbiddenText("BUILD-04", "check configuration", """\bJavaExec\b"""),
    ForbiddenText("BUILD-04", "changed task actions", """\b(actions|[gs]etActions)\b"""),
    ForbiddenText("BUILD-04", "moved sources", """\b(srcDirs?|setSrcDirs)\b"""),
)

/**
 * BUILD-01, BUILD-04, DI-01, KMP-03, KT-02 and MOD-03, from the text of the module's build file and any
 * `.editorconfig` below the root.
 */
@DisableCachingByDefault(because = "Reads a few small files; nothing to cache")
abstract class CheckBuildFileTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val buildFile: RegularFileProperty

    /** Where an `.editorconfig` would relax ktlint for this module; most of these files do not exist. */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val nestedEditorConfigs: ConfigurableFileCollection

    @TaskAction
    fun check() {
        val file = buildFile.get().asFile
        val violations = file.readLines().flatMapIndexed { index, line ->
            FORBIDDEN_TEXT
                .filter { it.regex.containsMatchIn(line) }
                .map { "${it.rule}: ${it.what} at $file:${index + 1}" }
        }
        val editorConfigs = nestedEditorConfigs.files
            .filter { it.exists() }
            .map { "BUILD-04: nested .editorconfig at $it" }
        failOn((violations + editorConfigs).distinct())
    }
}
