package com.raddware.flaremap.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

class ComposeAppPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.pluginManager.apply(KmpComposePlugin::class.java)

        target.extensions.configure(KotlinMultiplatformExtension::class.java) { kotlin ->
            kotlin.targets.withType(KotlinNativeTarget::class.java).configureEach { native ->
                native.binaries.framework {
                    baseName = "ComposeApp"
                    isStatic = true
                }
            }
        }
    }
}
