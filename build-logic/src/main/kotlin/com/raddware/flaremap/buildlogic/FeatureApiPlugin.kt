package com.raddware.flaremap.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/** Routes, the navigation interface and contract types, with coroutines for `Flow`; no Compose and no Koin (MOD-02). */
class FeatureApiPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.pluginManager.apply(KmpLibraryPlugin::class.java)
        target.pluginManager.apply(SerializationPlugin::class.java)

        val catalog = target.catalog
        target.extensions.configure(KotlinMultiplatformExtension::class.java) { kotlin ->
            kotlin.sourceSets.named("commonMain") { sourceSet ->
                // Routes implement `NavKey` from here.
                sourceSet.dependencies {
                    api(project(":core:navigation"))
                    // A `<Feature>Navigation` may expose a `Flow` of ids (ADR 0010; owner, 2026-12-03: "Allow it").
                    api(catalog.findLibrary("kotlinx-coroutinesCore").orElseThrow())
                }
            }
        }
    }
}
