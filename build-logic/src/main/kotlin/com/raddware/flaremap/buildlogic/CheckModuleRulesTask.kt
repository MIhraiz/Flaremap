package com.raddware.flaremap.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

private val COMPOSE_PLUGINS = listOf("org.jetbrains.compose", "org.jetbrains.kotlin.plugin.compose")
private const val KOIN_COMPILER = "io.insert-koin.compiler.plugin"
private const val KOIN_CONVENTION = "flaremap.koin"
private val KOIN_PLUGINS = listOf(KOIN_COMPILER, KOIN_CONVENTION)
private val KAPT_PLUGINS = listOf("org.jetbrains.kotlin.kapt", "com.android.legacy-kapt")
private const val SERIALIZATION_COMPILER = "org.jetbrains.kotlin.plugin.serialization"
private const val SERIALIZATION_CONVENTION = "flaremap.serialization"
private val SERIALIZATION_PLUGINS = listOf(SERIALIZATION_COMPILER, SERIALIZATION_CONVENTION)

private val ROOM_PLUGINS = listOf("com.google.devtools.ksp", "androidx.room3")
private const val ROOM_CONVENTION = "flaremap.room"

internal val WATCHED_PLUGINS: List<String> =
    COMPOSE_PLUGINS + KOIN_PLUGINS + KAPT_PLUGINS + SERIALIZATION_PLUGINS + ROOM_PLUGINS + ROOM_CONVENTION

private const val SWING_DISPATCHER = "org.jetbrains.kotlinx:kotlinx-coroutines-swing"

/** Plain text, so a mention in a comment counts as well. */
private val KOIN_ANNOTATION = Regex("""\borg\s*\.\s*koin\s*\.\s*(?:core|android)\s*\.\s*annotation\b""")

/** Plain text as well: the annotation, or anything from the library's packages. */
private val SERIALIZATION_USE = Regex("""@\s*Serializable\b|\bkotlinx\s*\.\s*serialization\b""")

/** Plain text as well: anything from Room's packages. */
private val ROOM_USE = Regex("""\bandroidx\s*\.\s*room3?\b""")
private val FEATURE_API = Regex(":feature:[^:]+:api")
private val FEATURE_IMPL = Regex(":feature:[^:]+:impl")
private const val CORE_MODEL = ":core:model"
private const val CORE_UI = ":core:ui"
private const val CORE_DATA = ":core:data"

/**
 * MOD-01, MOD-02, DI-01, BUILD-03, BUILD-05, DATA-03 and KMP-04, from project dependencies, applied plugins, Koin
 * annotations, serialization use and Room use.
 */
@DisableCachingByDefault(because = "Reads small files and compares strings; nothing to cache")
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

    /** Read for Koin annotations, serialization use and Room use. */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: ConfigurableFileCollection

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
            if (KOIN_CONVENTION !in plugins) {
                if (KOIN_COMPILER in plugins) add("DI-01: $module must apply $KOIN_CONVENTION, not $KOIN_COMPILER")
                sources.files
                    .filter { KOIN_ANNOTATION.containsMatchIn(it.readText()) }
                    .forEach { add("DI-01: $module must apply $KOIN_CONVENTION for the Koin annotations in $it") }
            }
            if (SERIALIZATION_CONVENTION !in plugins) {
                if (SERIALIZATION_COMPILER in plugins) {
                    add("BUILD-05: $module must apply $SERIALIZATION_CONVENTION, not $SERIALIZATION_COMPILER")
                }
                sources.files
                    .filter { SERIALIZATION_USE.containsMatchIn(it.readText()) }
                    .forEach { file ->
                        add("BUILD-05: $module must apply $SERIALIZATION_CONVENTION for the serialization use in $file")
                    }
            }
            if (ROOM_CONVENTION !in plugins) {
                plugins.filter { it in ROOM_PLUGINS }
                    .forEach { add("DATA-03: $module must apply $ROOM_CONVENTION, not $it") }
                sources.files
                    .filter { ROOM_USE.containsMatchIn(it.readText()) }
                    .forEach { add("DATA-03: $module must apply $ROOM_CONVENTION for the Room use in $it") }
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

        // Plain model types shared by data and UI; the innermost module (ADR 0001, core:model amendment).
        module == CORE_MODEL -> false

        // The UI layer reads models from core:model, never the data layer (ADR 0001, core:model amendment).
        module == CORE_UI -> dependency.startsWith(":core:") && dependency != CORE_DATA

        module.startsWith(":core:") -> dependency.startsWith(":core:")

        FEATURE_API.matches(module) -> dependency == ":core:navigation"

        FEATURE_IMPL.matches(module) ->
            dependency.startsWith(":core:") || dependency == module.removeSuffix("impl") + "api"

        // A feature module is an api or an impl; any other shape would escape the rules above.
        module.startsWith(":feature:") -> false

        else -> !FEATURE_IMPL.matches(dependency)
    }
}
