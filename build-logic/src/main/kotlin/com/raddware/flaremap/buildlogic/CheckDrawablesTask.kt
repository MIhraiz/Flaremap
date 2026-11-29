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
import org.w3c.dom.Element
import org.xml.sax.ErrorHandler
import org.xml.sax.SAXException
import org.xml.sax.SAXParseException
import java.io.File
import java.io.IOException
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

/** A single-colour icon, tinted in code: `ic_back.xml`. An `ic_` name is never a themed pair. */
private val ICON = Regex("""ic_[a-z0-9]+(_[a-z0-9]+)*\.xml""")

/** One half of a themed image (ADR 0007, D13): `logo_mark_light.xml` with `logo_mark_dark.xml`. */
private val THEMED = Regex("""(?!ic_)([a-z][a-z0-9]*(?:_[a-z0-9]+)*)_(light|dark)\.xml""")

private const val ANDROID_NAMESPACE = "http://schemas.android.com/apk/res/android"

/** Attributes the app replaces in code: mirroring (`AppIcon`) and tint (the theme). */
private val FORBIDDEN_ATTRIBUTES = setOf("autoMirrored", "tint")

/**
 * UI-04 for every drawable under `src/<source set>/composeResources/`: vector XML only, in a directory named
 * `drawable` (no `-light`, `-dark` or other qualifier, ADR 0007), named `ic_<name>` or as a themed pair
 * `<name>_light` and `<name>_dark` with both halves present, holding literal values only (no attribute value
 * that starts with `@` or `?`), and without `android:autoMirrored` or `android:tint`.
 */
@DisableCachingByDefault(because = "Reads a few small files; nothing to cache")
abstract class CheckDrawablesTask : DefaultTask() {
    /** The module's `src` directory, for the paths in the messages. */
    @get:Internal
    abstract val sourceRoot: DirectoryProperty

    /** Everything under `src/<source set>/composeResources/drawable*`. */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val drawables: ConfigurableFileCollection

    @TaskAction
    fun check() {
        val root = sourceRoot.get().asFile
        val files = drawables.files.sortedBy { it.path }
        val violations = files.flatMap { file -> violationsOf(file, file.relativeTo(root).invariantSeparatorsPath) } +
            unpairedThemedImages(files, root)
        failOn(violations)
    }

    private fun violationsOf(file: File, path: String): List<String> = buildList {
        val directory = file.parentFile.name
        if (directory != "drawable") {
            add("UI-04: $path is in `$directory`; drawables live in `drawable` only, without qualifiers (ADR 0007)")
        }
        val name = file.name
        if (!ICON.matches(name) && !THEMED.matches(name)) {
            add("UI-04: $path is not named `ic_<name>.xml` or `<name>_light.xml` / `<name>_dark.xml` in snake case")
        }
        if (file.extension != "xml") {
            add("UI-04: $path is not a vector drawable; only vector XML is allowed")
            return@buildList
        }
        val root = try {
            parse(file)
        } catch (error: SAXException) {
            add("UI-04: $path is not well-formed XML: ${error.message}")
            return@buildList
        } catch (error: IOException) {
            add("UI-04: $path cannot be read: ${error.message}")
            return@buildList
        }
        if (root.localName != "vector") add("UI-04: $path has `<${root.tagName}>` as its root element, not `<vector>`")
        elementsOf(root).forEach { element -> addAll(attributeViolations(element, path)) }
    }

    private fun attributeViolations(element: Element, path: String): List<String> = buildList {
        val attributes = element.attributes
        for (index in 0 until attributes.length) {
            val attribute = attributes.item(index)
            val shown = "`${attribute.nodeName}` of `<${element.tagName}>`"
            val value = attribute.nodeValue.trimStart()
            if (value.startsWith("@") || value.startsWith("?")) {
                add("UI-04: $path: $shown refers to a resource or theme attribute; use literal values only")
            }
            if (attribute.namespaceURI == ANDROID_NAMESPACE && attribute.localName in FORBIDDEN_ATTRIBUTES) {
                add("UI-04: $path: $shown is not allowed; the app mirrors and tints icons in code")
            }
        }
    }

    private fun parse(file: File): Element {
        val factory = DocumentBuilderFactory.newInstance()
        factory.isNamespaceAware = true
        // Drawables never need a DTD or an external entity; refusing them keeps the parse local.
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
        val builder = factory.newDocumentBuilder()
        // Every problem, warnings included, arrives as the exception, not also on the console.
        builder.setErrorHandler(RethrowingErrorHandler)
        return builder.parse(file).documentElement
    }

    private object RethrowingErrorHandler : ErrorHandler {
        override fun warning(exception: SAXParseException): Unit = throw exception

        override fun error(exception: SAXParseException): Unit = throw exception

        override fun fatalError(exception: SAXParseException): Unit = throw exception
    }

    private fun elementsOf(root: Element): Sequence<Element> = sequence {
        yield(root)
        val children = root.childNodes
        for (index in 0 until children.length) {
            val child = children.item(index)
            if (child is Element) yieldAll(elementsOf(child))
        }
    }

    private fun unpairedThemedImages(files: List<File>, root: File): List<String> {
        val names = files.map { it.path }.toSet()
        return files.mapNotNull { file ->
            val match = THEMED.matchEntire(file.name) ?: return@mapNotNull null
            val twin = if (match.groupValues[2] == "light") "dark" else "light"
            val twinFile = file.resolveSibling("${match.groupValues[1]}_$twin.xml")
            if (twinFile.path in names) {
                null
            } else {
                "UI-04: ${file.relativeTo(root).invariantSeparatorsPath} has no `_$twin` twin; a themed image needs both"
            }
        }
    }
}
