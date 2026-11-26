package com.raddware.flaremap.buildlogic

import androidx.room3.gradle.RoomExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.testing.Test
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType

/** Where the exported schemas live, relative to the module; committed with the module (DATA-03). */
internal const val ROOM_SCHEMAS = "schemas"

/**
 * Room with KSP, the bundled SQLite driver and the schema export (ADR 0006, DATA-01, DATA-03). KSP and Room are
 * wired only here: a module build file may not name either (`checkBuildFile`), and a module that uses Room
 * applies this plugin (`checkModuleRules`).
 */
class RoomPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.pluginManager.apply("org.jetbrains.kotlin.multiplatform")
        // KSP first: it creates the per-target configurations that the compiler is added to below.
        target.pluginManager.apply("com.google.devtools.ksp")
        target.pluginManager.apply("androidx.room3")

        val catalog = target.catalog
        val schemas = target.layout.projectDirectory.dir(ROOM_SCHEMAS)
        target.extensions.configure(RoomExtension::class.java) { room -> room.schemaDirectory(schemas) }
        target.extensions.configure(KotlinMultiplatformExtension::class.java) { kotlin ->
            kotlin.sourceSets.named("commonMain") { sourceSet ->
                sourceSet.dependencies {
                    implementation(catalog.findLibrary("androidx-room3-runtime").orElseThrow())
                    implementation(catalog.findLibrary("androidx-sqlite-bundled").orElseThrow())
                }
            }
            kotlin.sourceSets.named("commonTest") { sourceSet ->
                sourceSet.dependencies { implementation(catalog.findLibrary("androidx-room3-testing").orElseThrow()) }
            }
            // The compiler runs once per target (`kspAndroid`, `kspJvm`, `kspIosArm64`, ...), not on common metadata.
            val compiler = catalog.findLibrary("androidx-room3-compiler").orElseThrow()
            kotlin.targets.configureEach { kotlinTarget ->
                if (kotlinTarget.platformType != KotlinPlatformType.common) {
                    target.dependencies.add("ksp" + kotlinTarget.name.replaceFirstChar { it.uppercase() }, compiler)
                }
            }
        }
        // The migration tests read the exported schemas; a changed schema must rerun them.
        val schemaFiles = target.fileTree(schemas)
        target.tasks.withType(Test::class.java).configureEach { test ->
            test.inputs.files(schemaFiles).withPropertyName("roomSchemas").withPathSensitivity(PathSensitivity.RELATIVE)
        }
        val checkSchema = target.tasks.register("checkRoomSchema", CheckRoomSchemaTask::class.java) { task ->
            task.schemaDirectory.set(schemas)
            task.schemaFiles.from(schemaFiles)
            task.sources.from(target.fileTree("src").include("**/*.kt"))
        }
        target.tasks.matching { it.name == "check" }.configureEach { it.dependsOn(checkSchema) }
    }
}
