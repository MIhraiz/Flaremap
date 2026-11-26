package com.raddware.flaremap.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.koin.compiler.plugin.KoinGradleExtension

class KoinPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.pluginManager.apply("org.jetbrains.kotlin.multiplatform")
        target.pluginManager.apply("io.insert-koin.compiler.plugin")

        val catalog = target.catalog
        target.extensions.configure(KoinGradleExtension::class.java) { koin ->
            // On by default; fixed here, so that no module can turn it off (DI-01).
            koin.compileSafety.set(true)
            koin.compileSafety.disallowChanges()
        }
        target.extensions.configure(KotlinMultiplatformExtension::class.java) { kotlin ->
            kotlin.sourceSets.named("commonMain") { sourceSet ->
                sourceSet.dependencies {
                    implementation(catalog.findLibrary("koin-core").orElseThrow())
                    implementation(catalog.findLibrary("koin-annotations").orElseThrow())
                }
            }
        }
    }
}
