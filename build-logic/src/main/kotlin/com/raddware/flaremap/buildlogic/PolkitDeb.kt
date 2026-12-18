package com.raddware.flaremap.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import org.jetbrains.compose.desktop.application.tasks.AbstractJPackageTask
import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import java.security.MessageDigest
import javax.inject.Inject

/**
 * The polkit policy of the desktop lock on Linux (ADR 0013, "Installing it"): the `.deb` must install it in
 * [ACTIONS_DIRECTORY], and the Compose plugin offers no way to add a file outside the app's folder. So each `.deb`
 * Compose builds is repacked with `dpkg-deb` on the Linux build host, the policy added, into its own folder.
 */
internal object PolkitDeb {
    /** The policy file in the desktop app's module. */
    const val POLICY_FILE = "packaging/linux/com.raddware.flaremap.policy"

    /** Where polkit reads actions (polkit(8)), relative to the package's root. */
    const val ACTIONS_DIRECTORY = "usr/share/polkit-1/actions"

    /** Compose's `.deb` tasks and the repack task that follows each. */
    private val TASKS = mapOf(
        "packageDeb" to "addPolkitPolicyToDeb",
        "packageReleaseDeb" to "addPolkitPolicyToReleaseDeb",
    )

    /** Registers the repack after each of Compose's `.deb` tasks, which it follows whenever that task runs. */
    fun register(project: Project) {
        TASKS.forEach { (packageTask, repackTask) ->
            val repack = project.tasks.register(repackTask, AddPolkitPolicyTask::class.java) { task ->
                task.description = "Adds the desktop lock's polkit policy to the .deb of $packageTask (ADR 0013)"
                task.dependsOn(packageTask)
                task.packages.set(
                    project.provider { project.tasks.named(packageTask, AbstractJPackageTask::class.java) }
                        .flatMap { jpackage -> jpackage.flatMap { it.destinationDir } },
                )
                task.policy.set(project.layout.projectDirectory.file(POLICY_FILE))
                task.destination.set(project.layout.buildDirectory.dir("compose/binaries/$repackTask"))
            }
            project.tasks.matching { it.name == packageTask }.configureEach { it.finalizedBy(repack) }
        }
    }
}

/**
 * Repacks every `.deb` in [packages] into [destination] with [policy] added at [PolkitDeb.ACTIONS_DIRECTORY]: `dpkg-deb
 * --raw-extract`, the file copied in (mode 0644, its folders 0755), the package's `md5sums` updated when it has one,
 * then `dpkg-deb --root-owner-group --build`, so every file is root's, as polkit requires of its actions. Runs only
 * where `dpkg-deb` is, the Linux build host.
 */
internal abstract class AddPolkitPolicyTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val packages: DirectoryProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val policy: RegularFileProperty

    @get:OutputDirectory
    abstract val destination: DirectoryProperty

    @get:Inject
    abstract val exec: ExecOperations

    @get:Inject
    abstract val files: FileSystemOperations

    init {
        group = "distribution"
    }

    @TaskAction
    fun repack() {
        val debs = packages.get().asFile.listFiles { file -> file.name.endsWith(DEB_SUFFIX) }.orEmpty()
        if (debs.isEmpty()) throw GradleException("No .deb in ${packages.get().asFile} to add the polkit policy to")
        files.delete { it.delete(destination) }
        destination.get().asFile.mkdirs()
        debs.forEach(::repackOne)
    }

    private fun repackOne(deb: File) {
        val root = File(temporaryDir, "root")
        files.delete { it.delete(root) }
        exec.exec { it.commandLine(dpkgExtractCommand(deb, root)) }
        val policyFile = policy.get().asFile
        val installed = root.resolve(ACTIONS_PATH).resolve(policyFile.name)
        installed.parentFile.mkdirs()
        policyFile.copyTo(installed, overwrite = true)
        setMode(installed, FILE_MODE)
        ACTIONS_FOLDERS.forEach { folder -> setMode(root.resolve(folder), FOLDER_MODE) }
        val md5sums = root.resolve(MD5SUMS)
        if (md5sums.isFile) {
            val checksum = md5Hex(installed.readBytes())
            md5sums.writeText(withChecksum(md5sums.readText(), checksum, "$ACTIONS_PATH/${policyFile.name}"))
        }
        exec.exec { it.commandLine(dpkgBuildCommand(root, destination.get().asFile.resolve(deb.name))) }
    }

    private fun setMode(file: File, mode: String) {
        Files.setPosixFilePermissions(file.toPath(), PosixFilePermissions.fromString(mode))
    }

    private companion object {
        const val DEB_SUFFIX = ".deb"
        const val ACTIONS_PATH = PolkitDeb.ACTIONS_DIRECTORY
        const val MD5SUMS = "DEBIAN/md5sums"
        const val FILE_MODE = "rw-r--r--"
        const val FOLDER_MODE = "rwxr-xr-x"

        /** Each folder from `usr` down to the actions folder. */
        val ACTIONS_FOLDERS: List<String> = ACTIONS_PATH.split('/').runningReduce { path, part -> "$path/$part" }
    }
}

/** `dpkg-deb --raw-extract`: the package's files and its `DEBIAN` control folder into [root]. */
internal fun dpkgExtractCommand(deb: File, root: File): List<String> =
    listOf("dpkg-deb", "--raw-extract", deb.path, root.path)

/** `dpkg-deb --build` of [root] into [deb], every file owned by root (`--root-owner-group`, dpkg 1.19.0 and later). */
internal fun dpkgBuildCommand(root: File, deb: File): List<String> =
    listOf("dpkg-deb", "--root-owner-group", "--build", root.path, deb.path)

/**
 * [md5sums] (`md5sum` format: the checksum, two spaces, the path relative to the root) with the line of [path] set to
 * [checksum], replacing any line it had, and ending in a newline.
 */
internal fun withChecksum(md5sums: String, checksum: String, path: String): String {
    val kept = md5sums.lines().filter { line -> line.isNotBlank() && line.substringAfter("  ") != path }
    return (kept + "$checksum  $path").joinToString(separator = "\n", postfix = "\n")
}

/** The MD5 of [bytes] in lowercase hex, as `md5sum` prints it. */
internal fun md5Hex(bytes: ByteArray): String =
    MessageDigest.getInstance("MD5").digest(bytes).joinToString("") { byte -> "%02x".format(byte) }
