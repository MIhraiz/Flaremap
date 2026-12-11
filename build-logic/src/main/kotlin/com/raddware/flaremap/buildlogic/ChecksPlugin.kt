package com.raddware.flaremap.buildlogic

import org.gradle.api.Named
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.ProjectDependency
import org.gradle.api.attributes.Bundling
import org.gradle.api.attributes.Category
import org.gradle.api.attributes.LibraryElements
import org.gradle.api.attributes.Usage
import org.gradle.api.attributes.java.TargetJvmEnvironment
import org.gradle.api.file.FileCollection
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.TaskProvider
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask

private val JVM_RUNTIME_CLASSPATHS = listOf("jvmRuntimeClasspath", "runtimeClasspath")

private const val ANDROID_APPLICATION = "com.android.application"

/** Every APK and bundle of the release build type is made by one of these; the first two are their entry points. */
private val ANDROID_RELEASE_PACKAGING = setOf(
    "assembleRelease",
    "bundleRelease",
    "packageRelease",
    "packageReleaseBundle",
    "packageReleaseUniversalApk",
    "signReleaseBundle",
)

class ChecksPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        val tasks = target.tasks
        val moduleRules = tasks.register("checkModuleRules", CheckModuleRulesTask::class.java) { task ->
            task.modulePath.set(target.path)
            // Providers, because dependencies are declared after this plugin is applied.
            task.projectDependencies.set(target.provider { target.declaredProjectPaths() })
            task.watchedPlugins.set(target.provider { WATCHED_PLUGINS.filter(target.pluginManager::hasPlugin) })
            task.jvmRuntimeModules.set(target.provider { target.jvmRuntimeModules() })
            task.sources.from(target.fileTree("src").include("**/*.kt"))
        }
        val buildFile = tasks.register("checkBuildFile", CheckBuildFileTask::class.java) { task ->
            task.modulePath.set(target.path)
            task.buildFile.set(target.buildFile)
            task.nestedEditorConfigs.from(target.nestedEditorConfigs())
            task.detektBaselines.from(target.fileTree(target.projectDir).include("detekt-baseline*.xml"))
            task.detektOffSwitches.set(target.detektOffSwitches())
        }
        val catalog = tasks.register("checkCatalog", CheckCatalogTask::class.java) { task ->
            task.artifacts.set(target.provider { target.catalogArtifacts() })
        }
        val drawables = tasks.register("checkDrawables", CheckDrawablesTask::class.java) { task ->
            task.sourceRoot.set(target.layout.projectDirectory.dir("src"))
            task.drawables.from(target.fileTree("src").include("*/composeResources/drawable*/**"))
        }
        val stringResources = tasks.register("checkStringResources", CheckStringResourcesTask::class.java) { task ->
            task.moduleDirectory.set(target.path.removePrefix(":").replace(':', '/'))
            task.allowlists.set(target.isolated.rootProject.projectDirectory.file(ALLOWLISTS))
            task.sourceRoot.set(target.layout.projectDirectory.dir("src"))
            task.stringResources.from(target.fileTree("src").include("*/composeResources/values*/**"))
        }
        val ktlintCheck = target.registerKtlint()
        val detekt = target.registerDetekt()
        // The root has nothing to compile, so the modules run the check of its build file.
        val checks = listOf(moduleRules, buildFile, catalog, drawables, stringResources, ":checkBuildFile")
        // Without compilation in its graph, detekt would otherwise run before the checks that guard it.
        detekt.configure { it.dependsOn(checks) }

        // The Android app's release APK and bundle; the release compilation, lint and detekt stay open (ADR 0010).
        target.pluginManager.withPlugin(ANDROID_APPLICATION) {
            DebugTools.guard(target) { it in ANDROID_RELEASE_PACKAGING }
        }

        // A broken rule fails the build before compilation (ADR 0001).
        tasks.withType(KotlinCompilationTask::class.java).configureEach { it.dependsOn(checks) }
        // Formatting and detekt stop `check`, not compilation; detekt needs the compiled classes.
        // The root's own ktlint task covers its scripts and build-logic.
        tasks.matching { it.name == "check" }.configureEach {
            it.dependsOn(checks + ktlintCheck + detekt + ":ktlintCheck")
        }
    }

    private fun Project.registerKtlint(): TaskProvider<KtlintCheckTask> {
        val ktlint = configurations.register("ktlint") { configuration ->
            configuration.isCanBeConsumed = false
            // Some of ktlint's dependencies publish several variants; these choose the plain JVM jars.
            configuration.attributes {
                it.attribute(Usage.USAGE_ATTRIBUTE, named<Usage>(Usage.JAVA_RUNTIME))
                it.attribute(Category.CATEGORY_ATTRIBUTE, named<Category>(Category.LIBRARY))
                it.attribute(Bundling.BUNDLING_ATTRIBUTE, named<Bundling>(Bundling.EXTERNAL))
                it.attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, named<LibraryElements>(LibraryElements.JAR))
                it.attribute(
                    TargetJvmEnvironment.TARGET_JVM_ENVIRONMENT_ATTRIBUTE,
                    named<TargetJvmEnvironment>(TargetJvmEnvironment.STANDARD_JVM),
                )
            }
        }
        dependencies.add(ktlint.name, catalog.findLibrary("ktlint-cli").orElseThrow())
        val root = isolated.rootProject.projectDirectory
        val kotlinFiles = kotlinFiles()
        tasks.withType(KtlintTask::class.java).configureEach { task ->
            task.classpath(ktlint)
            task.mainClass.set("io.github.ktlint.core.Main")
            task.args("--relative", "--patterns-from-stdin=", "--reporter=plain")
            // Findings are printed relative to the root, whichever module they are in.
            task.workingDir(root)
            task.sources.from(kotlinFiles)
            task.editorConfig.set(root.file(".editorconfig"))
        }
        val format = tasks.register("ktlintFormat", KtlintFormatTask::class.java) { it.args("--format") }
        return tasks.register("ktlintCheck", KtlintCheckTask::class.java) { task ->
            task.report.set(layout.buildDirectory.file("reports/ktlint/ktlint.txt"))
            task.mustRunAfter(format)
        }
    }

    private fun Project.detektOffSwitches(): Provider<List<String>> = DETEKT_OFF_SWITCHES
        .map { name -> providers.gradleProperty(name).map { listOf("$name=$it") }.orElse(emptyList()) }
        .reduce { all, next -> all.zip(next) { a, b -> a + b } }

    private inline fun <reified T : Named> Project.named(value: String): T = objects.named(T::class.java, value)

    /** Every place ktlint would look in, between the root's own `.editorconfig` and a source file. */
    private fun Project.nestedEditorConfigs(): FileCollection {
        val below = generateSequence(projectDir) { it.parentFile }.takeWhile { it != rootDir }.toList()
        val directories = if (path == ":") listOf(file("build-logic")) else below
        val trees = if (path == ":") listOf("src", "build-logic/src") else listOf("src")
        return files(
            directories.map { it.resolve(".editorconfig") },
            trees.map { fileTree(it).include("**/.editorconfig") },
        )
    }

    /** Named directories only, so no build directory is ever read. */
    private fun Project.kotlinFiles(): FileCollection {
        val scripts = mutableListOf(buildFile.path)
        val directories = mutableListOf("src")
        if (path == ":") {
            scripts += listOf("settings.gradle.kts", "build-logic/build.gradle.kts", "build-logic/settings.gradle.kts")
            directories += "build-logic/src"
        }
        return files(scripts, directories.map { fileTree(it).include("**/*.kt", "**/*.kts") })
    }

    private fun Project.declaredProjectPaths(): List<String> = configurations
        .flatMap { it.dependencies.withType(ProjectDependency::class.java) }
        .map { it.path }
        .filter { it != path }
        .distinct()
        .sorted()

    /** For each JVM runtime classpath, the modules declared for it. */
    private fun Project.jvmRuntimeModules(): Map<String, List<String>> = JVM_RUNTIME_CLASSPATHS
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
