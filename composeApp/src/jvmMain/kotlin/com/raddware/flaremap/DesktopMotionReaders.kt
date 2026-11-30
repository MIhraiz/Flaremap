package com.raddware.flaremap

import java.lang.foreign.Arena
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.Linker
import java.lang.foreign.MemorySegment
import java.lang.foreign.SymbolLookup
import java.lang.foreign.ValueLayout.ADDRESS
import java.lang.foreign.ValueLayout.JAVA_BYTE
import java.lang.foreign.ValueLayout.JAVA_INT
import java.lang.invoke.MethodHandle
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths

/**
 * One operating system's reduced-motion setting. [asksForReducedMotion] reads it again on each call and may throw what
 * the foreign function API or a file read throws; the caller turns that into no preference. Libraries are loaded on the
 * first read, not before.
 */
internal interface DesktopMotionReader {
    fun asksForReducedMotion(): Boolean

    /** A settings file whose change is worth an immediate read, if this system has one. */
    fun watchedFile(): Path? = null
}

/** The reader for the system named [osName] (the `os.name` property); none for a system without one. */
internal fun desktopMotionReader(osName: String): DesktopMotionReader? = when {
    osName.startsWith("Windows", ignoreCase = true) -> WindowsMotionReader
    osName.startsWith("Mac", ignoreCase = true) -> MacMotionReader
    osName.startsWith("Linux", ignoreCase = true) -> LinuxMotionReader(kdeGlobalsFile())
    else -> null
}

/** `SPI_GETCLIENTAREAANIMATION` from `WinUser.h`. */
private const val SPI_GETCLIENTAREAANIMATION = 0x1042

/**
 * Windows: client-area animations, the setting behind "Animation effects" (Settings, Accessibility, Visual effects) and
 * "Show animations in Windows". `BOOL SystemParametersInfoW(UINT, UINT, PVOID, UINT)` writes a `BOOL` that is FALSE
 * when animations are off. A failed call is no preference.
 */
internal object WindowsMotionReader : DesktopMotionReader {
    private val systemParametersInfo: MethodHandle by lazy {
        downcall(
            SymbolLookup.libraryLookup("user32", Arena.global()),
            "SystemParametersInfoW",
            FunctionDescriptor.of(JAVA_INT, JAVA_INT, JAVA_INT, ADDRESS, JAVA_INT),
        )
    }

    override fun asksForReducedMotion(): Boolean = Arena.ofConfined().use { arena ->
        val animations = arena.allocate(JAVA_INT)
        val succeeded = systemParametersInfo.invokeWithArguments(SPI_GETCLIENTAREAANIMATION, 0, animations, 0) as Int
        succeeded != 0 && animations.get(JAVA_INT, 0) == 0
    }
}

private const val OBJC_LIBRARY = "/usr/lib/libobjc.A.dylib"
private const val APPKIT_LIBRARY = "/System/Library/Frameworks/AppKit.framework/AppKit"

/**
 * macOS: `NSWorkspace.sharedWorkspace.accessibilityDisplayShouldReduceMotion`, Reduce Motion in the accessibility
 * display settings, through the Objective-C runtime: `objc_getClass`, `sel_registerName` and `objc_msgSend` called with
 * the exact types of each message (an object, then a `BOOL`, one byte). AppKit is loaded first so the class exists.
 */
internal object MacMotionReader : DesktopMotionReader {
    private class Runtime(
        val getClass: MethodHandle,
        val registerName: MethodHandle,
        val sendForObject: MethodHandle,
        val sendForBool: MethodHandle,
    )

    private val runtime: Runtime by lazy {
        SymbolLookup.libraryLookup(APPKIT_LIBRARY, Arena.global())
        val objc = SymbolLookup.libraryLookup(OBJC_LIBRARY, Arena.global())
        val send = symbol(objc, "objc_msgSend")
        val linker = Linker.nativeLinker()
        Runtime(
            getClass = downcall(objc, "objc_getClass", FunctionDescriptor.of(ADDRESS, ADDRESS)),
            registerName = downcall(objc, "sel_registerName", FunctionDescriptor.of(ADDRESS, ADDRESS)),
            sendForObject = linker.downcallHandle(send, FunctionDescriptor.of(ADDRESS, ADDRESS, ADDRESS)),
            sendForBool = linker.downcallHandle(send, FunctionDescriptor.of(JAVA_BYTE, ADDRESS, ADDRESS)),
        )
    }

    override fun asksForReducedMotion(): Boolean = Arena.ofConfined().use { arena ->
        val objc = runtime
        val workspaceClass = objc.getClass.invokeWithArguments(arena.allocateFrom("NSWorkspace")) as MemorySegment
        if (workspaceClass.isNull()) return false
        val workspace = objc.sendForObject.invokeWithArguments(workspaceClass, objc.selector(arena, "sharedWorkspace"))
            as MemorySegment
        if (workspace.isNull()) return false
        val reduce = objc.sendForBool.invokeWithArguments(
            workspace,
            objc.selector(arena, "accessibilityDisplayShouldReduceMotion"),
        ) as Byte
        reduce.toInt() != 0
    }

    private fun Runtime.selector(arena: Arena, name: String): MemorySegment =
        registerName.invokeWithArguments(arena.allocateFrom(name)) as MemorySegment
}

private const val GIO_LIBRARY = "libgio-2.0.so.0"
private const val GOBJECT_LIBRARY = "libgobject-2.0.so.0"
private const val A11Y_SCHEMA = "org.gnome.desktop.a11y.interface"
private const val REDUCED_MOTION_KEY = "reduced-motion"
private const val INTERFACE_SCHEMA = "org.gnome.desktop.interface"
private const val ENABLE_ANIMATIONS_KEY = "enable-animations"

/** GVariant type strings; a `GVariantType` pointer is its type string. */
private const val BOOLEAN_TYPE = "b"
private const val STRING_TYPE = "s"

/** The text value of an enumerated `reduced-motion` key that asks for reduced motion, as in CSS. */
private const val REDUCE_VALUE = "reduce"

/**
 * Linux: reduced motion is asked for when KDE's `kdeglobals` has `AnimationDurationFactor=0` in its `[KDE]` group,
 * or when GNOME's settings say so: `reduced-motion` of `org.gnome.desktop.a11y.interface` where that key exists (true,
 * or the text `reduce`), otherwise `enable-animations` of `org.gnome.desktop.interface` being false. With
 * neither, there is no preference. GLib ends the process for an unknown schema or key or a getter of the wrong
 * type, so the schema and the key are looked up first and the value's type is checked before it is read.
 */
internal class LinuxMotionReader(private val kdeGlobals: Path?) : DesktopMotionReader {
    override fun watchedFile(): Path? = kdeGlobals

    override fun asksForReducedMotion(): Boolean =
        kdeAsksForReducedMotion() == true || gnomeAsksForReducedMotion() == true

    private fun kdeAsksForReducedMotion(): Boolean? =
        kdeGlobals?.takeIf { file -> Files.isRegularFile(file) }?.let { file ->
            kdeAnimationsOff(Files.readString(file))
        }

    private fun gnomeAsksForReducedMotion(): Boolean? {
        val gio = Gio.loaded ?: return null
        return Arena.ofConfined().use { arena ->
            gio.withValue(arena, A11Y_SCHEMA, REDUCED_MOTION_KEY) { value ->
                when {
                    gio.isOfType(arena, value, BOOLEAN_TYPE) -> gio.boolean(value)
                    gio.isOfType(arena, value, STRING_TYPE) -> gio.string(value) == REDUCE_VALUE
                    else -> null
                }
            } ?: gio.withValue(arena, INTERFACE_SCHEMA, ENABLE_ANIMATIONS_KEY) { value ->
                if (gio.isOfType(arena, value, BOOLEAN_TYPE)) !gio.boolean(value) else null
            }
        }
    }
}

/** `AnimationDurationFactor` of the `[KDE]` group in [kdeGlobals]: 0 is true, another number false, none null. */
internal fun kdeAnimationsOff(kdeGlobals: String): Boolean? {
    var inKdeGroup = false
    kdeGlobals.lineSequence().map(String::trim).forEach { line ->
        when {
            line.startsWith("[") -> inKdeGroup = line == "[KDE]"

            inKdeGroup && line.substringBefore('=').trim() == "AnimationDurationFactor" ->
                return line.substringAfter('=').trim().toDoubleOrNull()?.let { factor -> factor == 0.0 }
        }
    }
    return null
}

/** `$XDG_CONFIG_HOME/kdeglobals`, or `~/.config/kdeglobals` when that is not set. */
private fun kdeGlobalsFile(): Path? {
    val configHome = System.getenv("XDG_CONFIG_HOME")?.takeIf(String::isNotBlank)
        ?: System.getProperty("user.home")?.let { home -> Paths.get(home, ".config").toString() }
        ?: return null
    return Paths.get(configHome, "kdeglobals")
}

/** The GIO and GLib calls [LinuxMotionReader] needs, with their C signatures from `gsettings.h` and `gvariant.h`. */
private class Gio(gio: SymbolLookup, gobject: SymbolLookup) {
    private val defaultSource = downcall(gio, "g_settings_schema_source_get_default", FunctionDescriptor.of(ADDRESS))
    private val lookup =
        downcall(gio, "g_settings_schema_source_lookup", FunctionDescriptor.of(ADDRESS, ADDRESS, ADDRESS, JAVA_INT))
    private val hasKey = downcall(gio, "g_settings_schema_has_key", FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS))
    private val schemaUnref = downcall(gio, "g_settings_schema_unref", FunctionDescriptor.ofVoid(ADDRESS))
    private val settingsNew =
        downcall(gio, "g_settings_new_full", FunctionDescriptor.of(ADDRESS, ADDRESS, ADDRESS, ADDRESS))
    private val getValue = downcall(gio, "g_settings_get_value", FunctionDescriptor.of(ADDRESS, ADDRESS, ADDRESS))
    private val isOfType = downcall(gio, "g_variant_is_of_type", FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS))
    private val getBoolean = downcall(gio, "g_variant_get_boolean", FunctionDescriptor.of(JAVA_INT, ADDRESS))
    private val getString = downcall(gio, "g_variant_get_string", FunctionDescriptor.of(ADDRESS, ADDRESS, ADDRESS))
    private val variantUnref = downcall(gio, "g_variant_unref", FunctionDescriptor.ofVoid(ADDRESS))
    private val objectUnref = downcall(gobject, "g_object_unref", FunctionDescriptor.ofVoid(ADDRESS))

    /**
     * [read] of the value of [key] in [schemaId], with every reference released after; null when the schema or the key
     * is not installed.
     */
    fun <T> withValue(arena: Arena, schemaId: String, key: String, read: (MemorySegment) -> T?): T? {
        val schema = installedSchema(arena, schemaId) ?: return null
        return try {
            val name = arena.allocateFrom(key)
            if (hasKey.invokeWithArguments(schema, name) as Int == 0) {
                null
            } else {
                withSettings(schema) { settings -> withVariant(settings, name, read) }
            }
        } finally {
            schemaUnref.invokeWithArguments(schema)
        }
    }

    /** The schema [schemaId], with a reference the caller releases; null when it is not installed. */
    private fun installedSchema(arena: Arena, schemaId: String): MemorySegment? {
        val source = (defaultSource.invokeWithArguments() as MemorySegment).orNull() ?: return null
        return (lookup.invokeWithArguments(source, arena.allocateFrom(schemaId), 1) as MemorySegment).orNull()
    }

    private fun <T> withSettings(schema: MemorySegment, read: (MemorySegment) -> T?): T? {
        val created = settingsNew.invokeWithArguments(schema, MemorySegment.NULL, MemorySegment.NULL) as MemorySegment
        val settings = created.orNull() ?: return null
        return try {
            read(settings)
        } finally {
            objectUnref.invokeWithArguments(settings)
        }
    }

    private fun <T> withVariant(settings: MemorySegment, name: MemorySegment, read: (MemorySegment) -> T?): T? {
        val value = (getValue.invokeWithArguments(settings, name) as MemorySegment).orNull() ?: return null
        return try {
            read(value)
        } finally {
            variantUnref.invokeWithArguments(value)
        }
    }

    fun isOfType(arena: Arena, value: MemorySegment, type: String): Boolean =
        isOfType.invokeWithArguments(value, arena.allocateFrom(type)) as Int != 0

    fun boolean(value: MemorySegment): Boolean = getBoolean.invokeWithArguments(value) as Int != 0

    /** The value's text, which GLib keeps; read before the value is released. */
    fun string(value: MemorySegment): String {
        val text = getString.invokeWithArguments(value, MemorySegment.NULL) as MemorySegment
        return text.reinterpret(Long.MAX_VALUE).getString(0)
    }

    companion object {
        /**
         * The libraries, loaded on first use; null on a system without them, which is no GNOME setting rather than a
         * failure, so KDE's setting still counts.
         */
        val loaded: Gio? by lazy {
            val gio = installedLibrary(GIO_LIBRARY) ?: return@lazy null
            val gobject = installedLibrary(GOBJECT_LIBRARY) ?: return@lazy null
            Gio(gio, gobject)
        }

        private fun installedLibrary(name: String): SymbolLookup? = try {
            SymbolLookup.libraryLookup(name, Arena.global())
        } catch (_: IllegalArgumentException) {
            // `libraryLookup` throws this when the library is not installed: there are no GNOME settings to read.
            null
        }
    }
}

private fun symbol(library: SymbolLookup, name: String): MemorySegment =
    requireNotNull(library.find(name).orElse(null)) { "No native function $name" }

private fun downcall(library: SymbolLookup, name: String, descriptor: FunctionDescriptor): MethodHandle =
    Linker.nativeLinker().downcallHandle(symbol(library, name), descriptor)

private fun MemorySegment.isNull(): Boolean = address() == 0L

/** This pointer, or null for C's `NULL`. */
private fun MemorySegment.orNull(): MemorySegment? = takeUnless { it.isNull() }
