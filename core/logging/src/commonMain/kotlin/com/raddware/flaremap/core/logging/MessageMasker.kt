package com.raddware.flaremap.core.logging

/**
 * Masks an exception message before it is written (ADR 0008, owner 2026-11-28). Applied to messages only, never to
 * frames, ids or times. Two passes, in this order, each one linear in the length of the text:
 *
 * 1. Emails: each `@` with at least one token character directly before and after it, where a token character is
 *    anything but whitespace, `@`, `<` and `>`; the whole run of token characters on both sides, with the `@`,
 *    becomes [EMAIL]. Deliberately broad: `name@host` without a dot and `Type@1f2e` are masked too. A scan from each
 *    `@`, not a regular expression, which backtracked badly on one long token.
 * 2. Numbers: each run of characters in a Unicode number category (decimal digits of any script in the Basic
 *    Multilingual Plane, such as ASCII and Arabic-Indic, letter numbers, and other numbers such as superscripts and
 *    fractions) becomes [NUMBER]. Read character by character, not with `\d`, which differs between platforms.
 *    Digits outside that plane are surrogate pairs and are not masked: common Kotlin has no code-point categories.
 *
 * Neither replacement contains a character either pass matches, so masking twice gives the same text. Names and
 * other words have no reliable pattern and are kept. Messages are cut with [cut] before they are masked.
 */
internal object MessageMasker {
    const val EMAIL: String = "<email>"
    const val NUMBER: String = "<number>"

    /** The longest message kept, before masking. */
    const val MAX_MESSAGE_LENGTH: Int = 2000
    const val TRUNCATED_MESSAGE_NOTE: String = " [message truncated]"

    private val numberCategories = setOf(
        CharCategory.DECIMAL_DIGIT_NUMBER,
        CharCategory.LETTER_NUMBER,
        CharCategory.OTHER_NUMBER,
    )

    fun mask(message: String): String = maskNumbers(maskEmails(message))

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
}
