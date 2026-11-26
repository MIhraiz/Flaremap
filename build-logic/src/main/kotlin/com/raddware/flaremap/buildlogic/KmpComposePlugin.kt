package com.raddware.flaremap.buildlogic

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.jetbrains.compose.ComposeExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

private val COMMON_LIBRARIES = listOf(
    "compose-runtime",
    "compose-foundation",
    "compose-ui",
    "compose-components-resources",
    "compose-uiToolingPreview",
)

class KmpComposePlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.pluginManager.apply(KmpLibraryPlugin::class.java)
        target.pluginManager.apply("org.jetbrains.compose")
        target.pluginManager.apply("org.jetbrains.kotlin.plugin.compose")

        val catalog = target.catalog
        val compose = target.extensions.getByType(ComposeExtension::class.java)
        target.extensions.configure(KotlinMultiplatformExtension::class.java) { kotlin ->
            kotlin.targets.withType(KotlinMultiplatformAndroidLibraryTarget::class.java).configureEach { android ->
                // Compose resources reach Android as assets.
                android.androidResources { enable = true }
            }
            kotlin.sourceSets.named("commonMain") { sourceSet ->
                sourceSet.dependencies {
                    COMMON_LIBRARIES.forEach { implementation(catalog.findLibrary(it).orElseThrow()) }
                }
            }
            kotlin.sourceSets.named("jvmMain") { sourceSet ->
                // Dispatchers.Main throws on the desktop without it (KMP-04).
                sourceSet.dependencies { runtimeOnly(catalog.findLibrary("kotlinx-coroutinesSwing").orElseThrow()) }
            }
            kotlin.sourceSets.named("commonTest") { sourceSet ->
                sourceSet.dependencies { implementation(catalog.findLibrary("compose-uiTest").orElseThrow()) }
            }
            kotlin.sourceSets.named("jvmTest") { sourceSet ->
                sourceSet.dependencies { runtimeOnly(compose.dependencies.desktop.currentOs) }
            }
            // Not the Android test source sets: ui-test is not on their classpath (ADR 0009).
            kotlin.sourceSets.matching { it.name.endsWith("Test") && !it.name.startsWith("android") }.configureEach {
                it.languageSettings.optIn("androidx.compose.ui.test.ExperimentalTestApi")
            }
        }
        // Only for rendering previews; not part of the library.
        target.dependencies.add("androidRuntimeClasspath", catalog.findLibrary("compose-uiTooling").orElseThrow())
    }
}
