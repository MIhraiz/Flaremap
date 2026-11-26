package com.raddware.flaremap.buildlogic

import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.IgnoreEmptyDirectories
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.JavaExec
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.SkipWhenEmpty
import org.gradle.api.tasks.UntrackedTask
import org.gradle.process.CommandLineArgumentProvider
import org.gradle.work.DisableCachingByDefault
import java.io.ByteArrayOutputStream

@DisableCachingByDefault(because = "Base of the ktlint tasks")
abstract class KtlintTask : JavaExec() {
    @get:InputFiles
    @get:SkipWhenEmpty
    @get:IgnoreEmptyDirectories
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: ConfigurableFileCollection

    /** ktlint finds it by itself; declared so that a change reruns the task. */
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val editorConfig: RegularFileProperty

    override fun exec() {
        // NUL between paths: with the default newline delimiter ktlint matched no file on Windows.
        val paths = sources.files.map { it.invariantSeparatorsPath }.sorted()
        val messages = ByteArrayOutputStream()
        standardInput = paths.joinToString(separator = "\u0000").byteInputStream()
        standardOutput = messages
        errorOutput = messages
        try {
            super.exec()
        } finally {
            if (messages.size() > 0) logger.lifecycle(messages.toString(Charsets.UTF_8).trimEnd())
        }
        // ktlint only warns about this and exits with 0.
        if ("No files matched" in messages.toString(Charsets.UTF_8)) {
            throw GradleException("ktlint matched none of the ${paths.size} files it was given")
        }
    }
}

@DisableCachingByDefault(because = "Takes a second or two; not worth caching")
abstract class KtlintCheckTask : KtlintTask() {
    @get:OutputFile
    abstract val report: RegularFileProperty

    override fun exec() {
        // Added here, so that the absolute path is not an input.
        argumentProviders.add(CommandLineArgumentProvider { listOf("--reporter=plain,output=${report.get().asFile}") })
        super.exec()
    }
}

@UntrackedTask(because = "Rewrites its own inputs")
abstract class KtlintFormatTask : KtlintTask()
