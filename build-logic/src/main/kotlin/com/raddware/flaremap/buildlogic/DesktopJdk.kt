package com.raddware.flaremap.buildlogic

import org.gradle.api.Project
import org.gradle.api.provider.Provider
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.jvm.toolchain.JavaLauncher
import org.gradle.jvm.toolchain.JavaToolchainService
import org.gradle.jvm.toolchain.JavaToolchainSpec
import org.gradle.jvm.toolchain.JvmVendorSpec

/**
 * The desktop JDK, defined once for `flaremap.composeApp` (its desktop target) and `flaremap.desktopApp` (owner,
 * 2026-11-30; ADR 0002): the JetBrains Runtime at the catalog's `desktop-jdk` version. The desktop reads the system's
 * reduced-motion setting through the JDK's foreign function API, final since JDK 22, which needs native access.
 */
internal object DesktopJdk {
    /** Lets the foreign function API's restricted methods run without a warning. */
    const val NATIVE_ACCESS_ARGUMENT: String = "--enable-native-access=ALL-UNNAMED"

    /** The catalog's `desktop-jdk`. */
    fun version(project: Project): Int = project.catalog.intVersion("desktop-jdk")

    /** Sets [spec] to the desktop JDK. */
    fun configure(spec: JavaToolchainSpec, project: Project) {
        spec.languageVersion.set(JavaLanguageVersion.of(version(project)))
        spec.vendor.set(JvmVendorSpec.JETBRAINS)
    }

    /** A launcher of the desktop JDK. */
    fun launcher(project: Project): Provider<JavaLauncher> =
        project.extensions.getByType(JavaToolchainService::class.java).launcherFor { spec -> configure(spec, project) }
}
