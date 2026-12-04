package com.raddware.flaremap.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.TaskAction

/**
 * The debug-tools flag (owner, 2026-12-03, "Build flag, code left out"; ADR 0010, decision 3): a Gradle property,
 * `true` or `false`, on unless set. On, `:composeApp` compiles [ON_DIRECTORY] into `commonMain`; off, it compiles
 * [OFF_DIRECTORY] in its place. Release packaging fails while it is on, so a release is built with
 * `-Pflaremap.debugTools=false`.
 */
internal object DebugTools {
    const val PROPERTY = "flaremap.debugTools"

    /** On by default, so a developer's build has the tools and a release must say it leaves them out. */
    private const val DEFAULT = true

    /** Both start with `common`, and neither has "test" in it, so the architecture tests read them as common code. */
    const val ON_DIRECTORY = "src/commonDebugTools/kotlin"
    const val OFF_DIRECTORY = "src/commonNoDebugTools/kotlin"

    /** The tests of [ON_DIRECTORY], which join `commonTest` while the flag is on (owner, 2026-12-04; TEST-01). */
    const val ON_TEST_DIRECTORY = "src/commonDebugToolsTest/kotlin"

    const val GUARD_TASK = "checkDebugToolsOff"

    fun isOn(project: Project): Boolean {
        val value = project.providers.gradleProperty(PROPERTY).orNull ?: return DEFAULT
        return value.toBooleanStrictOrNull()
            ?: throw GradleException("$PROPERTY is \"$value\"; it must be true or false (ADR 0010)")
    }

    /**
     * Makes every task of [project] whose name [isReleasePackaging] accepts depend on [GUARD_TASK], which fails while
     * the flag is on. A task dependency, not a graph listener, so it holds when the configuration cache is reused,
     * and a run that asks for a debug and a release task together fails too.
     */
    fun guard(project: Project, isReleasePackaging: (String) -> Boolean) {
        val guard = project.tasks.register(GUARD_TASK, CheckDebugToolsOffTask::class.java) { task ->
            task.debugTools.set(isOn(project))
        }
        project.tasks.matching { isReleasePackaging(it.name) }.configureEach { it.dependsOn(guard) }
    }
}

/** Fails while the debug-tools flag is on; it has no outputs, so it runs every time it is asked for. */
internal abstract class CheckDebugToolsOffTask : DefaultTask() {
    @get:Input
    abstract val debugTools: Property<Boolean>

    init {
        group = "verification"
        description = "Fails while ${DebugTools.PROPERTY} is on, so no release carries the debug tools"
    }

    @TaskAction
    fun check() {
        if (debugTools.get()) {
            throw GradleException(
                "Release packaging with the debug tools compiled in. Build it with -P${DebugTools.PROPERTY}=false " +
                    "(ADR 0010).",
            )
        }
    }
}
