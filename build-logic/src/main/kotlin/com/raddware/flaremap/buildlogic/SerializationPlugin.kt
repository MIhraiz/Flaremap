package com.raddware.flaremap.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * The compiler plugin and the libraries always come together, and only from here (BUILD-05): the core library, which
 * feature `api` modules expose, and the JSON format that a module uses to read its own files (ARCH-04).
 */
class SerializationPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.pluginManager.apply("org.jetbrains.kotlin.multiplatform")
        target.pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")

        val catalog = target.catalog
        target.extensions.configure(KotlinMultiplatformExtension::class.java) { kotlin ->
            kotlin.sourceSets.named("commonMain") { sourceSet ->
                // `api`: feature `api` modules expose its types in their route registration function.
                sourceSet.dependencies {
                    api(catalog.findLibrary("kotlinx-serializationCore").orElseThrow())
                    implementation(catalog.findLibrary("kotlinx-serializationJson").orElseThrow())
                }
            }
        }
    }
}
