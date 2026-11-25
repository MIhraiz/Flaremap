package com.raddware.rifq.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.ProjectDependency
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask

private val JVM_RUNTIME_CLASSPATHS = listOf("jvmRuntimeClasspath", "runtimeClasspath")

class ChecksPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        val tasks = target.tasks
        val moduleRules = tasks.register("checkModuleRules", CheckModuleRulesTask::class.java) { task ->
            task.modulePath.set(target.path)
            // Providers, because dependencies are declared after this plugin is applied.
            task.projectDependencies.set(target.provider { target.declaredProjectPaths() })
            task.watchedPlugins.set(target.provider { WATCHED_PLUGINS.filter(target.pluginManager::hasPlugin) })
            task.jvmRuntimeModules.set(target.provider { target.jvmRuntimeModules() })
        }
        val buildFile = tasks.register("checkBuildFile", CheckBuildFileTask::class.java) { task ->
            task.buildFile.set(target.buildFile)
        }
        val catalog = tasks.register("checkCatalog", CheckCatalogTask::class.java) { task ->
            task.artifacts.set(target.provider { target.catalogArtifacts() })
        }
        // The root has nothing to compile, so the modules run the check of its build file.
        val checks = listOf(moduleRules, buildFile, catalog, ":checkBuildFile")

        // A broken rule fails the build before compilation (ADR 0001).
        tasks.withType(KotlinCompilationTask::class.java).configureEach { it.dependsOn(checks) }
        tasks.matching { it.name == "check" }.configureEach { it.dependsOn(checks) }
    }

    private fun Project.declaredProjectPaths(): List<String> =
        configurations
            .flatMap { it.dependencies.withType(ProjectDependency::class.java) }
            .map { it.path }
            .filter { it != path }
            .distinct()
            .sorted()

    /** For each JVM runtime classpath, the modules declared for it. */
    private fun Project.jvmRuntimeModules(): Map<String, List<String>> =
        JVM_RUNTIME_CLASSPATHS
            .mapNotNull { configurations.findByName(it) }
            .associate { classpath ->
                classpath.name to classpath.allDependencies.map { "${it.group}:${it.name}" }.sorted()
            }

    private fun Project.catalogArtifacts(): List<String> {
        val libraries = catalog.libraryAliases.map { catalog.findLibrary(it).orElseThrow().get().module.toString() }
        val plugins = catalog.pluginAliases.map { catalog.findPlugin(it).orElseThrow().get().pluginId }
        return (libraries + plugins).distinct().sorted()
    }
}
