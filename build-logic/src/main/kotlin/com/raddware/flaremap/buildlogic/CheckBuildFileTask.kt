package com.raddware.flaremap.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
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
    ForbiddenText(
        "BUILD-04",
        "check configuration",
        """\b(checkModuleRules|checkBuildFile|checkCatalog|checkRoomSchema|checkDrawables)\b""",
    ),
    ForbiddenText(
        "BUILD-04",
        "check configuration",
        """\bCheck(ModuleRules|BuildFile|Catalog|RoomSchema|Drawables)Task\b""",
    ),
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
    // A check task reads its files from these; a module could empty them or point them elsewhere.
    ForbiddenText("BUILD-04", "changed task sources", """\b(SourceTask|PatternFilterable|setSource)\b"""),
    // A filter could leave files out of a check task; the test inputs that need one are set in
    // flaremap.architectureTests.
    ForbiddenText("BUILD-04", "excluded files", """\bexclude\s*[({]"""),
    ForbiddenText("BUILD-04", "moved build directory", """\b(buildDir|buildDirectory)\b"""),
)

/**
 * The root build file may only put the serialization compiler plugin on the classpath (`apply false`); the
 * plugin in any spelling and any kotlinx-serialization library fail there otherwise.
 */
private val ROOT_SERIALIZATION = Regex(
    """^(?!.*\bapply\s+false\b).*(\bplugin\.serialization\b|\bkotlinSerialization\b|\bkotlin-serialization\b|""" +
        """\bkotlinx\s*[.-]\s*serialization)""",
)

/** In a module build file, the word in any case and anywhere, comments included. */
private val MODULE_SERIALIZATION = Regex("""(?i)serialization""")

/** The one way a module may name it: applying the convention plugin by id. */
private val SERIALIZATION_CONVENTION_ID = Regex("""\bid\s*\(\s*"flaremap\.serialization"\s*\)""")

/**
 * The root build file may only put the detekt plugin on the classpath (`apply false`); a module build file may not
 * name detekt at all, comments included, so none can configure, relax or turn it off (BUILD-04).
 */
private val ROOT_DETEKT = Regex("""(?i)^(?!.*\bapply\s+false\b).*detekt""")
private val MODULE_DETEKT = Regex("""(?i)detekt""")

/**
 * Room and KSP come only from `flaremap.room`, which sets the schema directory (DATA-03). The root build file may only
 * put their plugins on the classpath (`apply false`); a module build file may name neither, in any case and comments
 * included, other than in `id("flaremap.room")`.
 */
private val ROOT_ROOM = Regex("""(?i)^(?!.*\bapply\s+false\b).*(room|\bksp)""")
private val MODULE_ROOM = Regex("""(?i)room|\bksp""")
private val ROOM_CONVENTION_ID = Regex("""\bid\s*\(\s*"flaremap\.room"\s*\)""")

private fun declaresRoom(module: String, line: String): Boolean = if (module == ":") {
    ROOT_ROOM.containsMatchIn(line)
} else {
    MODULE_ROOM.containsMatchIn(line.replace(ROOM_CONVENTION_ID, ""))
}

private fun configuresDetekt(module: String, line: String): Boolean =
    (if (module == ":") ROOT_DETEKT else MODULE_DETEKT).containsMatchIn(line)

private fun declaresSerialization(module: String, line: String): Boolean = if (module == ":") {
    ROOT_SERIALIZATION.containsMatchIn(line)
} else {
    MODULE_SERIALIZATION.containsMatchIn(line.replace(SERIALIZATION_CONVENTION_ID, ""))
}

/**
 * BUILD-01, BUILD-04, BUILD-05, DATA-03, DI-01, KMP-03, KT-02 and MOD-03, from the text of the module's build file, any
 * `.editorconfig` below the root, any detekt baseline in the module and the Gradle properties that turn detekt off.
 */
@DisableCachingByDefault(because = "Reads a few small files; nothing to cache")
abstract class CheckBuildFileTask : DefaultTask() {
    @get:Input
    abstract val modulePath: Property<String>

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val buildFile: RegularFileProperty

    /** Where an `.editorconfig` would relax ktlint for this module; most of these files do not exist. */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val nestedEditorConfigs: ConfigurableFileCollection

    /** Baselines the detekt plugin would read from the module directory; none may exist (KT-02). */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val detektBaselines: ConfigurableFileCollection

    /** Those of [DETEKT_OFF_SWITCHES] that are set, with their values. */
    @get:Input
    abstract val detektOffSwitches: ListProperty<String>

    @TaskAction
    fun check() {
        val file = buildFile.get().asFile
        val module = modulePath.get()
        val violations = file.readLines().flatMapIndexed { index, line ->
            val forbidden = FORBIDDEN_TEXT
                .filter { it.regex.containsMatchIn(line) }
                .map { "${it.rule}: ${it.what} at $file:${index + 1}" }
            val serialization = if (declaresSerialization(module, line)) {
                listOf(
                    "BUILD-05: $module declares serialization by hand at $file:${index + 1}; " +
                        "apply flaremap.serialization instead",
                )
            } else {
                emptyList()
            }
            val detekt = if (configuresDetekt(module, line)) {
                listOf("BUILD-04: detekt configuration at $file:${index + 1}; detekt is set up by flaremap.checks only")
            } else {
                emptyList()
            }
            val room = if (declaresRoom(module, line)) {
                listOf(
                    "DATA-03: $module declares Room or KSP by hand at $file:${index + 1}; apply flaremap.room instead",
                )
            } else {
                emptyList()
            }
            forbidden + serialization + detekt + room
        }
        val editorConfigs = nestedEditorConfigs.files
            .filter { it.exists() }
            .map { "BUILD-04: nested .editorconfig at $it" }
        val baselines = detektBaselines.files.map { "KT-02: detekt baseline at $it" }
        val offSwitches = detektOffSwitches.get().map { switch ->
            "BUILD-04: Gradle property $switch turns detekt tasks off in $module"
        }
        failOn((violations + editorConfigs + baselines + offSwitches).distinct())
    }
}
