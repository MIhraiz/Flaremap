package com.raddware.flaremap.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import java.io.File

private val PACKAGE = Regex("""^\s*package\s+([\w.]+)""", RegexOption.MULTILINE)

/** The annotation, its arguments up to the first closing parenthesis that is not inside `[...]`, and the class. */
private val DATABASE = Regex("""@\s*Database\s*\(((?:[^()\[\]]|\[[^\]]*])*)\)[^{]*?\bclass\s+(\w+)""")
private val VERSION = Regex("""\bversion\s*=\s*(\d+)""")
private val EXPORT_OFF = Regex("""\bexportSchema\s*=\s*false\b""")

/**
 * DATA-03: the schema directory that `flaremap.room` gives Room exists and holds the exported JSON of the current
 * version of every `@Database` class in the module, and no database turns the export off.
 */
@DisableCachingByDefault(because = "Reads a few small files; nothing to cache")
abstract class CheckRoomSchemaTask : DefaultTask() {
    /** Tracked through [schemaFiles], so that a missing directory is reported here rather than by Gradle. */
    @get:Internal
    abstract val schemaDirectory: DirectoryProperty

    /** The files under [schemaDirectory]. */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val schemaFiles: ConfigurableFileCollection

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: ConfigurableFileCollection

    @TaskAction
    fun check() {
        val directory = schemaDirectory.get().asFile
        val databases = sources.files.flatMap(::databasesIn)
        val violations = buildList {
            if (!directory.isDirectory) add("DATA-03: the schema directory $directory does not exist")
            if (databases.isEmpty()) add("DATA-03: no @Database class found in the sources of this module")
            databases.forEach { database ->
                when {
                    database.exportsSchema.not() ->
                        add("DATA-03: ${database.name} turns the schema export off in ${database.file}")

                    database.version == null ->
                        add("DATA-03: no version found in the @Database annotation of ${database.name}")

                    else -> {
                        val json = directory.resolve("${database.name}/${database.version}.json")
                        if (!json.isFile) {
                            add(
                                "DATA-03: the schema of ${database.name} version ${database.version} is missing at " +
                                    "$json; compile the module, which exports it, and commit it",
                            )
                        }
                    }
                }
            }
        }
        failOn(violations)
    }

    private fun databasesIn(file: File): List<Database> {
        val text = file.readText()
        val packageName = PACKAGE.find(text)?.groupValues?.get(1)
        return DATABASE.findAll(text).map { match ->
            val arguments = match.groupValues[1]
            val simpleName = match.groupValues[2]
            Database(
                file = file,
                name = packageName?.let { "$it.$simpleName" } ?: simpleName,
                version = VERSION.find(arguments)?.groupValues?.get(1)?.toInt(),
                exportsSchema = !EXPORT_OFF.containsMatchIn(arguments),
            )
        }.toList()
    }

    private class Database(val file: File, val name: String, val version: Int?, val exportsSchema: Boolean)
}
