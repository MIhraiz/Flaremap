package com.raddware.flaremap.buildlogic

import dev.detekt.gradle.Detekt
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

/** `linkReleaseFrameworkIosArm64` and the like; Xcode's embed task and any XCFramework depend on them. */
private const val LINK_TASK_PREFIX = "link"
private const val RELEASE_FRAMEWORK = "ReleaseFramework"

private const val INACTIVE_DEBUG_TOOLS_DETEKT = "detektInactiveDebugTools"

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
        configureDebugTools(target)
    }

    /**
     * One of the two debug-tools directories joins `commonMain` (ADR 0010, decision 3). The desktop tests are told
     * which, so a test can show the right one is compiled. The iOS Release frameworks are this module's release
     * packaging; the Debug ones and every test stay open.
     */
    private fun configureDebugTools(target: Project) {
        val on = DebugTools.isOn(target)
        target.extensions.configure(KotlinMultiplatformExtension::class.java) { kotlin ->
            kotlin.sourceSets.named("commonMain") { common ->
                common.kotlin.srcDir(if (on) DebugTools.ON_DIRECTORY else DebugTools.OFF_DIRECTORY)
            }
            if (on) kotlin.sourceSets.named("commonTest") { it.kotlin.srcDir(DebugTools.ON_TEST_DIRECTORY) }
        }
        target.tasks.withType(Test::class.java)
            .matching { it.name == DESKTOP_TEST_TASK }
            .configureEach { it.systemProperty(DebugTools.PROPERTY, on.toString()) }
        DebugTools.guard(target) { it.startsWith(LINK_TASK_PREFIX) && RELEASE_FRAMEWORK in it }
        // detekt reads only the source sets that compile, so the directory left out gets a plain run, as the iOS
        // source sets do; `detektAll` takes every detekt task that is not a type-resolved source set's.
        target.tasks.register(INACTIVE_DEBUG_TOOLS_DETEKT, Detekt::class.java) { task ->
            task.description = "Runs detekt without type resolution on the debug-tools directory this build leaves out"
            val leftOut = if (on) {
                listOf(DebugTools.OFF_DIRECTORY)
            } else {
                listOf(DebugTools.ON_DIRECTORY, DebugTools.ON_TEST_DIRECTORY)
            }
            task.setSource(leftOut.map(target.layout.projectDirectory::dir))
        }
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
