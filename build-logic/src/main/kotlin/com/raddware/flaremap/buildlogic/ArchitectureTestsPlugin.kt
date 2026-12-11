package com.raddware.flaremap.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.testing.Test

/**
 * The Konsist module: Kotlin JVM, `flaremap.checks`, its test libraries and the files its tests read. The input
 * filter lives here, so no module build file needs `exclude` (BUILD-04).
 */
class ArchitectureTestsPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.pluginManager.apply("org.jetbrains.kotlin.jvm")
        target.pluginManager.apply(ChecksPlugin::class.java)

        val catalog = target.catalog
        listOf("konsist", "kotlin-testJunit").forEach { alias ->
            target.dependencies.add("testImplementation", catalog.findLibrary(alias).orElseThrow())
        }

        val root = target.isolated.rootProject.projectDirectory
        target.tasks.named("test", Test::class.java) { task ->
            // The tests read these instead of depending on the modules: the Kotlin files Konsist scans (everything
            // outside build and hidden directories), the build scripts, the settings files in build-logic and the
            // string resources that the not-yet-moved list of L10N-01 is checked against.
            task.inputs
                .files(
                    target.fileTree(root) { tree ->
                        tree.include(
                            "**/*.kt",
                            "**/*.gradle.kts",
                            "build-logic/*.yml",
                            "**/composeResources/values*/**",
                        )
                        tree.exclude("**/.*/**", "**/node_modules/**", "build", "*/build", "*/*/build", "*/*/*/build")
                    },
                )
                .withPropertyName("scannedSources")
                .withPathSensitivity(PathSensitivity.RELATIVE)
        }
    }
}
