package com.raddware.flaremap.buildlogic

import dev.detekt.gradle.Detekt
import dev.detekt.gradle.extensions.DetektExtension
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.tasks.TaskProvider
import org.jetbrains.kotlin.gradle.dsl.KotlinSingleTargetExtension
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType
import org.jetbrains.kotlin.gradle.plugin.KotlinTarget
import org.jetbrains.kotlin.gradle.plugin.KotlinTargetsContainer

/** Gradle properties that make the detekt plugin skip its Android or multiplatform tasks, or every analysis. */
internal val DETEKT_OFF_SWITCHES = listOf("detekt.android.disabled", "detekt.multiplatform.disabled", "detekt-dry-run")

private val TYPE_RESOLVED_PLATFORMS = setOf(KotlinPlatformType.jvm, KotlinPlatformType.androidJvm)

/**
 * detekt with compose-rules (ADR 0009). Each JVM and Android compilation is analysed with type resolution; it
 * includes `commonMain`. A source set that no such compilation reaches (the iOS ones) is analysed without it.
 */
internal fun Project.registerDetekt(): TaskProvider<Task> {
    pluginManager.apply("dev.detekt")
    dependencies.add("detektPlugins", catalog.findLibrary("composeRules-detekt").orElseThrow())
    extensions.configure(DetektExtension::class.java) { detekt ->
        // Only the project's settings, on top of detekt's defaults; this also replaces the root
        // `config/detekt/detekt.yml` that the plugin would otherwise pick up by itself.
        detekt.config.setFrom(isolated.rootProject.projectDirectory.file("build-logic/detekt.yml"))
        detekt.config.disallowChanges()
        detekt.buildUponDefaultConfig.set(true)
        detekt.buildUponDefaultConfig.disallowChanges()
        // A `detekt-baseline.xml` in the module would otherwise be read by itself (KT-02).
        detekt.baseline.unsetConvention()
        detekt.baseline.disallowChanges()
        detekt.ignoreFailures.set(false)
        detekt.ignoreFailures.disallowChanges()
    }
    val buildDirectory = layout.buildDirectory
    tasks.withType(Detekt::class.java).configureEach { task ->
        // Generated code (Compose resources) is compiled, so it stays on the classpath; only its text is skipped.
        val generated = buildDirectory.get().asFile
        task.exclude { it.file.startsWith(generated) }
    }
    return tasks.register("detektAll") { all ->
        all.group = "verification"
        all.description = "Runs detekt on every source set of this module"
        all.dependsOn(provider { detektTasks() })
    }
}

private fun Project.detektTasks(): List<Detekt> {
    val typeResolved = typeResolvedSourceSets()
    return tasks.withType(Detekt::class.java).filter { task ->
        when {
            task.name == "detekt" -> false
            task.name.endsWith("SourceSet") -> task.sourceSetName() !in typeResolved
            else -> true
        }
    }
}

private fun Detekt.sourceSetName(): String =
    name.removePrefix("detekt").removeSuffix("SourceSet").replaceFirstChar { it.lowercase() }

private fun Project.typeResolvedSourceSets(): Set<String> {
    val targets: List<KotlinTarget> = when (val kotlin = extensions.findByName("kotlin")) {
        is KotlinTargetsContainer -> kotlin.targets.toList()
        is KotlinSingleTargetExtension<*> -> listOf(kotlin.target)
        else -> emptyList()
    }
    return targets
        .filter { it.platformType in TYPE_RESOLVED_PLATFORMS }
        .flatMap { it.compilations }
        .flatMap { it.allKotlinSourceSets }
        .map { it.name }
        .toSet()
}
