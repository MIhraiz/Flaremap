package com.raddware.flaremap.core.logging

/**
 * Masks an exception message before it is written (ADR 0008, owner 2026-11-28). Applied to messages only, never to
 * frames, ids or times. Three passes, in this order, each one linear in the length of the text:
 *
 * 1. Paths (owner, 2026-12-22): each file path becomes [PATH], because a path can hold the user's name. See [maskPaths].
 * 2. Emails: each `@` with at least one token character directly before and after it, where a token character is
 *    anything but whitespace, `@`, `<` and `>`; the whole run of token characters on both sides, with the `@`,
 *    becomes [EMAIL]. Deliberately broad: `name@host` without a dot and `Type@1f2e` are masked too. A scan from each
 *    `@`, not a regular expression, which backtracked badly on one long token.
 * 3. Numbers: each run of characters in a Unicode number category (decimal digits of any script in the Basic
 *    Multilingual Plane, such as ASCII and Arabic-Indic, letter numbers, and other numbers such as superscripts and
 *    fractions) becomes [NUMBER]. Read character by character, not with `\d`, which differs between platforms.
 *    Digits outside that plane are surrogate pairs and are not masked: common Kotlin has no code-point categories.
 *
 * No replacement contains a character any pass matches, so masking twice gives the same text. Names and
 * other words have no reliable pattern and are kept. Messages are cut with [cut] before they are masked.
 */
internal object MessageMasker {
    const val EMAIL: String = "<email>"
    const val NUMBER: String = "<number>"
    const val PATH: String = "<path>"

    /** The longest message kept, before masking. */
    const val MAX_MESSAGE_LENGTH: Int = 2000
    const val TRUNCATED_MESSAGE_NOTE: String = " [message truncated]"

    private val numberCategories = setOf(
        CharCategory.DECIMAL_DIGIT_NUMBER,
        CharCategory.LETTER_NUMBER,
        CharCategory.OTHER_NUMBER,
    )

    fun mask(message: String): String = maskNumbers(maskEmails(maskPaths(message)))

    /**
     * The path pass alone, for text whose emails and numbers were masked when it was written, such as the log as read
     * (ADR 0008, amended 2026-12-22). A path starts at the start of a token with a drive (`C:\`, `C:/`), `\\`,
     * `file:`, `content:`, `~/`, or a slash before a character that is neither whitespace nor a slash. It ends with the
     * last token on its line that holds its separator, less closing punctuation, so a folder name with spaces is
     * masked with the rest. A name that ends a path with no separator after it is kept.
     */
    fun maskPaths(text: String): String {
        val result = StringBuilder()
        val lines = LineSeparators(text)
        var copied = 0
        var index = 0
        while (index < text.length) {
            val separator = if (text.startsToken(index)) text.pathSeparatorAt(index) else null
            if (separator == null) {
                index++
            } else {
                val end = text.trimPathEnd(index, maxOf(text.tokenEnd(index), lines.lastTokenEnd(index, separator)))
                result.appendRange(text, copied, index).append(PATH)
                copied = end
                index = end
            }
        }
        return result.appendRange(text, copied, text.length).toString()
    }

    /** At most [MAX_MESSAGE_LENGTH] characters of [message], never ending inside a surrogate pair, then a note. */
    fun cut(message: String): String {
        if (message.length <= MAX_MESSAGE_LENGTH) return message
        val end = if (message[MAX_MESSAGE_LENGTH - 1].isHighSurrogate()) MAX_MESSAGE_LENGTH - 1 else MAX_MESSAGE_LENGTH
        return message.substring(0, end) + TRUNCATED_MESSAGE_NOTE
    }

    /**
     * Linear: the left run of an `@` stops at the previous `@` or at the end of the last mask, and its right run at
     * the next `@`, so each character is read at most twice.
     */
    private fun maskEmails(text: String): String {
        val result = StringBuilder()
        var copied = 0
        var index = text.indexOf('@')
        while (index >= 0) {
            var start = index
            while (start > copied && text[start - 1].isToken()) start--
            var end = index + 1
            while (end < text.length && text[end].isToken()) end++
            if (start < index && end > index + 1) {
                result.appendRange(text, copied, start).append(EMAIL)
                copied = end
            }
            index = text.indexOf('@', startIndex = index + 1)
        }
        return result.appendRange(text, copied, text.length).toString()
    }

    private fun String.startsToken(index: Int): Boolean = index == 0 || this[index - 1].let {
        it.isWhitespace() || it in TOKEN_OPENERS
    }

    /** The separator of the path that starts at [index], or `null` when none does. */
    private fun String.pathSeparatorAt(index: Int): Char? {
        val next = getOrNull(index + 1)
        return when {
            this[index].isAsciiLetter() && next == ':' && getOrNull(index + 2).let { it == '\\' || it == '/' } ->
                this[index + 2]

            this[index] == '\\' && next == '\\' -> '\\'

            startsWith("file:", index, ignoreCase = true) || startsWith("content:", index, ignoreCase = true) -> '/'

            this[index] == '~' && next == '/' -> '/'

            this[index] == '/' && next != null && !next.isWhitespace() && next != '/' -> '/'

            else -> null
        }
    }

    private fun Char.isAsciiLetter(): Boolean = this in 'a'..'z' || this in 'A'..'Z'

    private fun String.tokenEnd(index: Int): Int {
        var end = index
        while (end < length && !this[end].isWhitespace()) end++
        return end
    }

    private fun String.trimPathEnd(start: Int, end: Int): Int {
        var trimmed = end
        while (trimmed > start + 1 && this[trimmed - 1] in PATH_CLOSERS) trimmed--
        return trimmed
    }

    /**
     * For each line, the end of its last token that holds a backslash and of its last that holds a slash, read once
     * from the first path on the line, so the pass stays linear however many paths a line has.
     */
    private class LineSeparators(private val text: String) {
        private var lineEnd = -1
        private var lastBackslash = -1
        private var lastSlash = -1

        fun lastTokenEnd(index: Int, separator: Char): Int {
            if (index >= lineEnd) read(index)
            return if (separator == '\\') lastBackslash else lastSlash
        }

        private fun read(from: Int) {
            lastBackslash = -1
            lastSlash = -1
            var index = from
            while (index < text.length && !text[index].isLineBreak()) {
                if (text[index].isWhitespace()) {
                    index++
                    continue
                }
                var hasBackslash = false
                var hasSlash = false
                while (index < text.length && !text[index].isWhitespace()) {
                    hasBackslash = hasBackslash || text[index] == '\\'
                    hasSlash = hasSlash || text[index] == '/'
                    index++
                }
                if (hasBackslash) lastBackslash = index
                if (hasSlash) lastSlash = index
            }
            lineEnd = index
        }

        private fun Char.isLineBreak(): Boolean = this == '\n' || this == '\r'
    }

    private fun Char.isToken(): Boolean = !isWhitespace() && this != '@' && this != '<' && this != '>'

    private fun maskNumbers(text: String): String = buildString {
        var inNumber = false
        text.forEach { char ->
            val isNumber = char.category in numberCategories
            if (!isNumber) {
                append(char)
            } else if (!inNumber) {
                append(NUMBER)
            }
            inNumber = isNumber
        }
    }

    /** Characters after which a token, and so a path, can start. */
    private const val TOKEN_OPENERS: String = "([<'\"=,:"

    /** Characters left after a path when they end it. */
    private const val PATH_CLOSERS: String = ")]}>'\",;:."
}
