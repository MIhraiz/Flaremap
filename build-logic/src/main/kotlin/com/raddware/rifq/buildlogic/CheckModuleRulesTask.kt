package com.raddware.rifq.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

private val COMPOSE_PLUGINS = listOf("org.jetbrains.compose", "org.jetbrains.kotlin.plugin.compose")
private val KOIN_PLUGINS = listOf("io.insert-koin.compiler.plugin")
private val KAPT_PLUGINS = listOf("org.jetbrains.kotlin.kapt", "com.android.legacy-kapt")

internal val WATCHED_PLUGINS: List<String> = COMPOSE_PLUGINS + KOIN_PLUGINS + KAPT_PLUGINS

private const val SWING_DISPATCHER = "org.jetbrains.kotlinx:kotlinx-coroutines-swing"
private val FEATURE_API = Regex(":feature:[^:]+:api")
private val FEATURE_IMPL = Regex(":feature:[^:]+:impl")

/** MOD-01, MOD-02, BUILD-03 and KMP-04, from declared project dependencies and applied plugins. */
@DisableCachingByDefault(because = "Compares a few strings; nothing to cache")
abstract class CheckModuleRulesTask : DefaultTask() {
    @get:Input
    abstract val modulePath: Property<String>

    @get:Input
    abstract val projectDependencies: ListProperty<String>

    /** The plugins of [WATCHED_PLUGINS] that the module applies. */
    @get:Input
    abstract val watchedPlugins: ListProperty<String>

    @get:Input
    abstract val jvmRuntimeModules: MapProperty<String, List<String>>

    @TaskAction
    fun check() {
        val module = modulePath.get()
        val plugins = watchedPlugins.get()
        val violations = buildList {
            projectDependencies.get()
                .filterNot { mayDependOn(module, it) }
                .forEach { add("MOD-01: $module must not depend on $it") }
            if (FEATURE_API.matches(module)) {
                plugins.filter { it in COMPOSE_PLUGINS || it in KOIN_PLUGINS }
                    .forEach { add("MOD-02: $module is an api module and must not apply $it") }
            }
            plugins.filter { it in KAPT_PLUGINS }
                .forEach { add("BUILD-03: $module must not apply $it") }
            if (plugins.any { it in COMPOSE_PLUGINS }) {
                jvmRuntimeModules.get()
                    .filterValues { SWING_DISPATCHER !in it }
                    .keys.forEach { add("KMP-04: $module needs $SWING_DISPATCHER on $it") }
            }
        }
        failOn(violations)
    }

    private fun mayDependOn(module: String, dependency: String): Boolean = when {
        module == ":composeApp" -> true

        module.startsWith(":core:") -> dependency.startsWith(":core:")

        FEATURE_API.matches(module) -> dependency == ":core:navigation"

        FEATURE_IMPL.matches(module) ->
            dependency.startsWith(":core:") || dependency == module.removeSuffix("impl") + "api"

        // A feature module is an api or an impl; any other shape would escape the rules above.
        module.startsWith(":feature:") -> false

        else -> !FEATURE_IMPL.matches(dependency)
    }
}
