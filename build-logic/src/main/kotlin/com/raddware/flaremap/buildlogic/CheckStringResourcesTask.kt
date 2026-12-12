package com.raddware.flaremap.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

/**
 * L10N-01 for every file under `src/<source set>/composeResources/values*`: texts are Kotlin strings objects
 * (ADR 0012), so no module holds a string or plural resource.
 */
@DisableCachingByDefault(because = "Reads one small file and lists a few paths; nothing to cache")
abstract class CheckStringResourcesTask : DefaultTask() {
    /** The module's directory from the root, as the messages write it: `core/ui`. */
    @get:Input
    abstract val moduleDirectory: Property<String>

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
        val root = sourceRoot.get().asFile
        failOn(
            stringResources.files.sortedBy { it.path }.map { file ->
                "L10N-01: $module/src/${file.relativeTo(root).invariantSeparatorsPath} is a string resource; " +
                    "texts live in the module's Kotlin strings objects (ADR 0012)"
            },
        )
    }
}
