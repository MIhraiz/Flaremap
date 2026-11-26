package com.raddware.flaremap.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/** A feature's screens and presentation, with its own `api`; other `core:*` modules are declared by the module. */
class FeatureImplPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.pluginManager.apply(KmpComposePlugin::class.java)
        target.pluginManager.apply(KoinPlugin::class.java)

        val api = target.path.removeSuffix(":impl") + ":api"
        target.extensions.configure(KotlinMultiplatformExtension::class.java) { kotlin ->
            kotlin.sourceSets.named("commonMain") { sourceSet ->
                sourceSet.dependencies { implementation(project(api)) }
            }
        }
    }
}
