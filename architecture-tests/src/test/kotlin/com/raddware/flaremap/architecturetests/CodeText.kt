package com.raddware.flaremap.architecturetests

private const val RAW_QUOTE = "\"\"\""

/**
 * The text of a Kotlin file with comments, string contents and character literals blanked out, so a
 * text rule sees only code. Length and line breaks stay, and so does code inside a string template.
 */
internal fun codeOf(text: String): String = CodeText(text).blanked()

private class CodeText(private val text: String) {
    private val out = StringBuilder(text.length)
    private var at = 0

    fun blanked(): String {
        code(untilBrace = false)
        return out.toString()
    }

    private fun code(untilBrace: Boolean) {
        var depth = 0
        while (at < text.length) {
            when {
                next("//") -> blankUntil(text.indexOf('\n', at))

                next("/*") -> blockComment()

                next(RAW_QUOTE) -> string(raw = true)

                next("\"") -> string(raw = false)

                next("'") -> character()

                next("`") -> quotedName()

                untilBrace && depth == 0 && next("}") -> return

                else -> {
                    if (next("{")) depth++
                    if (next("}")) depth--
                    keep(1)
                }
            }
        }
    }

    private fun blockComment() {
        var depth = 0
        do {
            when {
                next("/*") -> {
                    depth++
                    blank(2)
                }

                next("*/") -> {
                    depth--
                    blank(2)
                }

                else -> blank(1)
            }
        } while (depth > 0 && at < text.length)
    }

    private fun string(raw: Boolean) {
        // A string that starts with two dollars is interpolated with two, and so on.
        val dollars = text.substring(0, at).takeLastWhile { it == '$' }.length.coerceAtLeast(1)
        val template = "$".repeat(dollars) + "{"
        val quote = if (raw) RAW_QUOTE else "\""
        keep(quote.length)
        while (at < text.length) {
            when {
                next(template) -> {
                    blank(template.length)
                    code(untilBrace = true)
                    blank(1)
                }

                !raw && next("\\") -> blank(2)

                // Quotes before the closing three belong to the string.
                next(quote) && !(raw && next(quote + "\"")) -> {
                    keep(quote.length)
                    return
                }

                else -> blank(1)
            }
        }
    }

    private fun character() {
        blank(1)
        while (at < text.length && !next("'") && !next("\n")) blank(if (next("\\")) 2 else 1)
        blank(1)
    }

    /** A quoted name of one word is still that name; a sentence (a test name) is not code. */
    private fun quotedName() {
        val end = text.indexOf('`', at + 1).let { if (it < 0) text.length else it + 1 }
        val isOneWord = text.substring(at, end).trim('`').all(Char::isLetterOrDigit)
        if (isOneWord) keep(end - at) else blank(end - at)
    }

    private fun next(token: String): Boolean = text.startsWith(token, at)

    private fun blankUntil(end: Int) = blank((if (end < 0) text.length else end) - at)

    private fun keep(count: Int) = advance(count) { it }

    private fun blank(count: Int) = advance(count) { if (it == '\n') it else ' ' }

    private fun advance(count: Int, transform: (Char) -> Char) {
        repeat(minOf(count, text.length - at)) { out.append(transform(text[at++])) }
    }
}
