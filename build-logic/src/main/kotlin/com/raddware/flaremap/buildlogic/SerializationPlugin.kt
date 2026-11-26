package com.raddware.flaremap.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/** The compiler plugin and the library always come together, and only from here (BUILD-05). */
class SerializationPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.pluginManager.apply("org.jetbrains.kotlin.multiplatform")
        target.pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")

        val catalog = target.catalog
        target.extensions.configure(KotlinMultiplatformExtension::class.java) { kotlin ->
            kotlin.sourceSets.named("commonMain") { sourceSet ->
                // `api`: feature `api` modules expose its types in their route registration function.
                sourceSet.dependencies { api(catalog.findLibrary("kotlinx-serializationCore").orElseThrow()) }
            }
        }
    }
}
