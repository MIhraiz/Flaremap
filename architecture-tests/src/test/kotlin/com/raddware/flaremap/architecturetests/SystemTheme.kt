package com.raddware.flaremap.architecturetests

private const val SYSTEM_DARK = "isSystemInDarkTheme"
private const val SYSTEM_THEME_LOCAL = "LocalSystemTheme"

/** The two reads of the system's theme that are allowed, each as the default of one parameter, by the file's path. */
internal val SYSTEM_THEME_READS = mapOf(
    "core/designsystem/src/commonMain/kotlin/com/raddware/flaremap/core/designsystem/AppTheme.kt" to "darkTheme",
    "composeApp/src/commonMain/kotlin/com/raddware/flaremap/ThemeSetting.kt" to "systemIsDark",
)

/** One read of the system's theme: [parameter] is the Boolean parameter it is the default of, null when it is not. */
internal class SystemThemeRead(val parameter: String?, val text: String)

/**
 * Every read of the system's theme in [code]: a call of `isSystemInDarkTheme` or of an import alias of it, a `::`
 * reference to either, and any use of `LocalSystemTheme`. The reads that are the default of a `Boolean` parameter
 * carry its name.
 */
internal fun systemThemeReads(code: String, names: Set<String>): List<SystemThemeRead> {
    val alternatives = names.joinToString("|") { Regex.escape(it) }
    val read = Regex(
        """(?:\b(\w+)\s*:\s*Boolean\s*=\s*)?(?:\b(?:$alternatives)\s*\(|::\s*(?:$alternatives)\b)""" +
            """|\b$SYSTEM_THEME_LOCAL\b""",
    )
    return read.findAll(code).map { SystemThemeRead(it.groups[1]?.value, it.value) }.toList()
}

internal fun SourceFile.systemThemeReads(): List<SystemThemeRead> = systemThemeReads(code, namesOf(SYSTEM_DARK))
