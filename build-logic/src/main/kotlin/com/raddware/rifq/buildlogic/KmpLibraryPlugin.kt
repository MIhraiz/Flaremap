package com.raddware.rifq.buildlogic

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

class KmpLibraryPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.pluginManager.apply("org.jetbrains.kotlin.multiplatform")
        target.pluginManager.apply("com.android.kotlin.multiplatform.library")
        target.pluginManager.apply(ChecksPlugin::class.java)

        val catalog = target.catalog
        target.extensions.configure(KotlinMultiplatformExtension::class.java) { kotlin ->
            kotlin.explicitApi()
            kotlin.iosArm64()
            kotlin.iosSimulatorArm64()
            kotlin.jvm { compilerOptions.jvmTarget.set(JvmTarget.JVM_11) }
            kotlin.targets.withType(KotlinMultiplatformAndroidLibraryTarget::class.java).configureEach { android ->
                android.namespace = "com.raddware.rifq" + target.path.replace(':', '.')
                android.compileSdk = catalog.intVersion("android-compileSdk")
                android.minSdk = catalog.intVersion("android-minSdk")
                android.compilerOptions.jvmTarget.set(JvmTarget.JVM_11)
                // AGP warns when commonTest exists without host tests (D12).
                android.withHostTest {}
            }
            kotlin.sourceSets.named("commonTest") { sourceSet ->
                sourceSet.dependencies { implementation(catalog.findLibrary("kotlin-test").orElseThrow()) }
            }
        }
    }
}
