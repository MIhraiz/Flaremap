package com.raddware.flaremap.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/** Routes, the navigation interface and contract types; no Compose and no Koin (MOD-02). */
class FeatureApiPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.pluginManager.apply(KmpLibraryPlugin::class.java)
        target.pluginManager.apply(SerializationPlugin::class.java)

        target.extensions.configure(KotlinMultiplatformExtension::class.java) { kotlin ->
            kotlin.sourceSets.named("commonMain") { sourceSet ->
                // Routes implement `NavKey` from here.
                sourceSet.dependencies { api(project(":core:navigation")) }
            }
        }
    }
}
