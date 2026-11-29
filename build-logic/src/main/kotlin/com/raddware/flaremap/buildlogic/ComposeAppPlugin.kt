package com.raddware.flaremap.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import org.koin.compiler.plugin.KoinGradleExtension

class ComposeAppPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.pluginManager.apply(KmpComposePlugin::class.java)
        target.pluginManager.apply(KoinPlugin::class.java)

        target.extensions.configure(KoinGradleExtension::class.java) { koin ->
            // Only this module starts the full graph. Its compilations are then never up to date and never
            // taken from the cache, so a missing definition in another module cannot slip through (ADR 0005).
            koin.strictSafety.set(true)
            koin.strictSafety.disallowChanges()
        }
        target.extensions.configure(KotlinMultiplatformExtension::class.java) { kotlin ->
            kotlin.targets.withType(KotlinNativeTarget::class.java).configureEach { native ->
                native.binaries.framework {
                    baseName = "ComposeApp"
                    isStatic = true
                }
            }
            // `Throwable.getStackTrace()` for the iOS crash frames; iOS source sets of this module only (owner,
            // 2026-11-28; ADR 0008, KT-02). The source sets, not the targets, so the shared iOS metadata compiles too.
            kotlin.sourceSets.matching { it.name.startsWith("ios") }.configureEach {
                it.languageSettings.optIn("kotlin.experimental.ExperimentalNativeApi")
            }
        }
    }
}
