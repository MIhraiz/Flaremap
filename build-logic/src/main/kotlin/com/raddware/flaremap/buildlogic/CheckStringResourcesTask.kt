package com.raddware.flaremap.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

/** The architecture tests' allowlists, which hold the list of modules not yet moved (ADR 0012). */
internal const val ALLOWLISTS =
    "architecture-tests/src/test/kotlin/com/raddware/flaremap/architecturetests/Allowlists.kt"

private val NOT_YET_LOCALIZED = Regex(
    """internal\s+val\s+NOT_YET_LOCALIZED\s*=\s*listOf(?:<String>)?\((.*?)^\)""",
    setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.MULTILINE),
)
private val LINE_COMMENT = Regex("""//[^\n]*""")
private val ENTRY = Regex(""""([^"]+)"""")

/**
 * L10N-01 for every file under `src/<source set>/composeResources/values*`: texts are Kotlin strings objects
 * (ADR 0012), so a module holds no string or plural resource unless it is still on the architecture tests'
 * `NOT_YET_LOCALIZED` list, which only shrinks and is deleted by the migration's last step.
 */
@DisableCachingByDefault(because = "Reads one small file and lists a few paths; nothing to cache")
abstract class CheckStringResourcesTask : DefaultTask() {
    /** The module's directory from the root, as the list writes it: `core/ui`. */
    @get:Input
    abstract val moduleDirectory: Property<String>

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val allowlists: RegularFileProperty

    /** The module's `src` directory, for the paths in the messages. */
    @get:Internal
    abstract val sourceRoot: DirectoryProperty

    /** Everything under `src/<source set>/composeResources/values*`. */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val stringResources: ConfigurableFileCollection

    @TaskAction
    fun check() {
        val module = moduleDirectory.get()
        val listed = notYetLocalized(allowlists.get().asFile.readText())
        if (listed == null) {
            failOn(listOf("L10N-01: $ALLOWLISTS has no readable NOT_YET_LOCALIZED list"))
            return
        }
        if (module in listed) return
        val root = sourceRoot.get().asFile
        failOn(
            stringResources.files.sortedBy { it.path }.map { file ->
                "L10N-01: $module/src/${file.relativeTo(root).invariantSeparatorsPath} is a string resource; " +
                    "texts live in the module's Kotlin strings objects (ADR 0012)"
            },
        )
    }
}

/** The module directories of the `NOT_YET_LOCALIZED` list in [allowlists], or null when the list is not there. */
internal fun notYetLocalized(allowlists: String): Set<String>? {
    val block = NOT_YET_LOCALIZED.find(allowlists.replace("\r\n", "\n"))?.groupValues?.get(1) ?: return null
    return ENTRY.findAll(block.replace(LINE_COMMENT, "")).map { it.groupValues[1] }.toSet()
}
