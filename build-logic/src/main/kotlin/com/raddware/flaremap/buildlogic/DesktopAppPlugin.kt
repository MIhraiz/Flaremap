package com.raddware.flaremap.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.JavaExec
import org.jetbrains.compose.ComposeExtension
import org.jetbrains.compose.desktop.DesktopExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

/** The Compose Hot Reload run tasks (`hotRun`, `hotDev`), which choose their own JetBrains Runtime by default. */
private const val HOT_RUN_PREFIX = "hot"

/** Compose's run task from the sources, as opposed to `runRelease` and the packaged runs. */
private const val RUN_TASK = "run"

/**
 * Set to `true` on the runs from the sources only; `DesktopBuildInfo` in `:composeApp` reads it as `isDebug`, so any
 * other launch, a packaged app included, is a release build (plan section 0, item 8; ADR 0003).
 */
private const val DEBUG_PROPERTY = "flaremap.debug"

/** Compose's installers, jars and distributables (`packageMsi`, `packageReleaseDmg`, ...) and notarization. */
private val PACKAGING_PREFIXES = listOf("package", "notarize")

/** The other tasks that build or run a packaged app; `run` and the hot runs stay open. */
private val PACKAGED_RUNS = setOf(
    "createDistributable",
    "createReleaseDistributable",
    "runDistributable",
    "runRelease",
    "runReleaseDistributable",
    "proguardReleaseJars",
)

/**
 * The desktop shell, `:desktopApp` (plan section 0, item 8; ADR 0001): Kotlin JVM with Compose, compiled, run, hot
 * run and packaged on the [DesktopJdk] with native access (owner, 2026-11-30; ADR 0002), and `flaremap.checks`. The
 * run and hot run tasks set [DEBUG_PROPERTY]. Each `.deb` is repacked with the desktop lock's polkit policy
 * ([PolkitDeb]). The module's build file keeps its dependencies and its application (main
 * class, distributions).
 */
class DesktopAppPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.pluginManager.apply("org.jetbrains.kotlin.jvm")
        target.pluginManager.apply("org.jetbrains.compose")
        target.pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
        target.pluginManager.apply(ChecksPlugin::class.java)

        val launcher = DesktopJdk.launcher(target)
        target.extensions.configure(KotlinJvmProjectExtension::class.java) { kotlin ->
            kotlin.jvmToolchain { spec -> DesktopJdk.configure(spec, target) }
        }
        val compose = target.extensions.getByType(ComposeExtension::class.java)
        compose.extensions.getByType(DesktopExtension::class.java).application { application ->
            // Compose runs and packages on this JDK; it takes a path, so the toolchain is resolved here.
            application.javaHome = launcher.get().metadata.installationPath.asFile.absolutePath
            application.jvmArgs(DesktopJdk.NATIVE_ACCESS_ARGUMENT)
        }
        // Hot Reload sets its launcher only as a convention, so this one wins; the app's classes need this JDK.
        target.tasks.withType(JavaExec::class.java)
            .matching { it.name.startsWith(HOT_RUN_PREFIX) }
            .configureEach { task ->
                task.javaLauncher.set(launcher)
                task.jvmArgs(DesktopJdk.NATIVE_ACCESS_ARGUMENT)
            }
        target.tasks.withType(JavaExec::class.java)
            .matching { it.name == RUN_TASK || it.name.startsWith(HOT_RUN_PREFIX) }
            .configureEach { task -> task.systemProperty(DEBUG_PROPERTY, "true") }
        // Every packaged app is a release build (above), so all packaging is guarded, not only the `Release` tasks.
        DebugTools.guard(target) { name -> PACKAGING_PREFIXES.any(name::startsWith) || name in PACKAGED_RUNS }
        // The desktop lock's polkit policy goes into each `.deb` after Compose builds it (ADR 0013).
        PolkitDeb.register(target)
    }
}
