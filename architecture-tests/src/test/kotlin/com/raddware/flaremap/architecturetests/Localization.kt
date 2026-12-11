package com.raddware.flaremap.architecturetests

/**
 * The Unicode blocks of the Arabic script (L10N-03): Arabic, its Supplement, Extended-A and Extended-B, the two
 * Presentation Forms blocks, Rumi Numeral Symbols, Arabic Extended-C, the two Siyaq number blocks and the Arabic
 * Mathematical Alphabetic Symbols. `scripts/check-staged.sh` lists the same ranges.
 */
internal val ARABIC_SCRIPT = Regex(
    """[\x{0600}-\x{06FF}\x{0750}-\x{077F}\x{0870}-\x{089F}\x{08A0}-\x{08FF}\x{FB50}-\x{FDFF}\x{FE70}-\x{FEFF}""" +
        """\x{10E60}-\x{10E7F}\x{10EC0}-\x{10EFF}\x{1EC70}-\x{1ECBF}\x{1ED00}-\x{1ED4F}\x{1EE00}-\x{1EEFF}]""",
)

private const val LANGUAGE_NAMES_MODULE = "core/localization"
private val ARABIC_STRINGS_FILE = Regex("""Arabic\w*Strings\.kt""")

/** A module's Arabic strings object, the one place Arabic text belongs (L10N-02, L10N-03). */
internal fun isArabicStringsFile(path: String): Boolean = ARABIC_STRINGS_FILE.matches(path.substringAfterLast('/'))

/** `AppLanguage.kt` of `core:localization`: each language's own name in its own script (owner, 2026-12-10). */
internal fun isLanguageNamesFile(path: String): Boolean =
    path.startsWith("$LANGUAGE_NAMES_MODULE/src/") && path.substringAfterLast('/') == "AppLanguage.kt"

/** Each line of [text] that holds an Arabic-script character, as `line: U+XXXX` with the first such character. */
internal fun arabicCharacters(text: String): List<String> = ARABIC_SCRIPT.findAll(text)
    .map { match -> text.take(match.range.first).count { it == '\n' } + 1 to match.value.codePointAt(0) }
    .distinctBy { it.first }
    .map { (line, character) -> "$line: U+${character.toString(HEX).uppercase().padStart(HEX_DIGITS, '0')}" }
    .toList()

/**
 * Whether the string literal whose opening quote is at [quote] holds a letter of its own, read from the raw [text] at
 * the positions that its code view [code] blanks (see [codeOf]): template code and escapes are not its letters, so
 * `""`, `"$count"` and `"\n"` hold none.
 */
internal fun literalHasLetter(text: String, code: String, quote: Int): Boolean {
    val delimiter = if (code.startsWith("\"\"\"", quote)) "\"\"\"" else "\""
    val end = code.indexOf(delimiter, quote + delimiter.length).let { if (it < 0) code.length else it }
    return ownText(text, code, quote + delimiter.length, end).any(Char::isLetter)
}

/** A literal's own characters from [start] to [end]: no escape, no template and no template code. */
private fun ownText(text: String, code: String, start: Int, end: Int): String = buildString {
    var at = start
    while (at < end) {
        val char = text[at]
        when {
            char == '\\' -> at += if (text.getOrNull(at + 1) == 'u') UNICODE_ESCAPE_LENGTH else 2

            char == '$' && text.getOrNull(at + 1).startsName() -> {
                at++
                while (at < end && (text[at].isLetterOrDigit() || text[at] == '_')) at++
            }

            code[at] != ' ' -> at++

            else -> append(text[at++])
        }
    }
}

private fun Char?.startsName(): Boolean = this != null && (isLetter() || this == '_')

private const val UNICODE_ESCAPE_LENGTH = 6
private const val HEX = 16
private const val HEX_DIGITS = 4
