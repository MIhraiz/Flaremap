package com.raddware.flaremap.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile
import org.koin.compiler.plugin.KoinGradleExtension

/** The desktop target's test task; the Android and iOS tasks keep JVM 11 and the daemon's JDK. */
private const val DESKTOP_TEST_TASK = "jvmTest"

class ComposeAppPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.pluginManager.apply(KmpComposePlugin::class.java)
        target.pluginManager.apply(KoinPlugin::class.java)
        // The root composes every feature's routes into one serializers module to save the back stack (C24, BUILD-05).
        target.pluginManager.apply(SerializationPlugin::class.java)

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
        configureDesktopJdk(target)
    }

    /**
     * The desktop target of this module compiles and tests on the [DesktopJdk] (owner, 2026-11-30; ADR 0002), because
     * its reduced-motion reader uses `java.lang.foreign`, final since JDK 22. Its bytecode target follows, so the
     * library it publishes asks for that JDK and `:desktopApp` runs on it. Android and iOS are unchanged.
     */
    private fun configureDesktopJdk(target: Project) {
        val version = DesktopJdk.version(target)
        val launcher = DesktopJdk.launcher(target)
        target.extensions.configure(KotlinMultiplatformExtension::class.java) { kotlin ->
            kotlin.jvm {
                compilerOptions.jvmTarget.set(JvmTarget.fromTarget(version.toString()))
                compilations.configureEach { compilation ->
                    compilation.compileTaskProvider.configure { task ->
                        (task as KotlinJvmCompile).kotlinJavaToolchain.toolchain.use(launcher)
                    }
                }
            }
        }
        target.tasks.withType(Test::class.java)
            .matching { it.name == DESKTOP_TEST_TASK }
            .configureEach { test ->
                test.javaLauncher.set(launcher)
                test.jvmArgs(DesktopJdk.NATIVE_ACCESS_ARGUMENT)
            }
    }
}
