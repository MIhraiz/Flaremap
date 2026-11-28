package com.raddware.flaremap.core.logging

/** The longest address built, below the roughly 8 KB at which GitHub refuses a request line. */
internal const val MAX_ISSUE_URL_LENGTH: Int = 6000

/** Appended, encoded, when the report had to be cut to fit. */
internal const val TRUNCATED_NOTE: String = "\n\n[report truncated]"

private val REPOSITORY = Regex("""[A-Za-z0-9][A-Za-z0-9-]*/[A-Za-z0-9._-]+""")
private const val UNRESERVED = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_.~"
private const val HEX_DIGITS = "0123456789ABCDEF"
private const val BYTE_MASK = 0xFF
private const val NIBBLE_BITS = 4
private const val NIBBLE_MASK = 0x0F

/**
 * Builds a prefilled "new issue" address on GitHub for [repository] (`owner/name`) from a [CrashReport]'s text. Nothing
 * is sent: the user sees the text first and submits it in the browser (ADR 0008). Not a Koin definition until the
 * repository is decided (D10).
 */
public class CrashIssueLink(private val repository: String) {
    init {
        require(REPOSITORY.matches(repository)) { "The repository must be written as owner/name." }
    }

    /** At most [MAX_ISSUE_URL_LENGTH] characters; the body is cut between characters, never inside an escape. */
    public fun issueUrl(report: CrashReport): String {
        val type = report.exceptions.firstOrNull()?.type?.substringAfterLast('.').orEmpty()
        val start = "https://github.com/$repository/issues/new?title=${encode("Crash: $type")}&body="
        return start + encodeWithin(report.text(), MAX_ISSUE_URL_LENGTH - start.length)
    }

    /** [text] encoded, or as much of it as fits in [budget] with the encoded [TRUNCATED_NOTE] after it. */
    private fun encodeWithin(text: String, budget: Int): String {
        val whole = encode(text)
        if (whole.length <= budget) return whole
        val note = encode(TRUNCATED_NOTE)
        val result = StringBuilder()
        for (unit in characters(text)) {
            val encoded = encode(unit)
            if (result.length + encoded.length + note.length > budget) break
            result.append(encoded)
        }
        return result.append(note).toString()
    }

    /** One string per character, a surrogate pair kept together, so no cut splits one. */
    private fun characters(text: String): List<String> {
        val units = mutableListOf<String>()
        var index = 0
        while (index < text.length) {
            val pair = text[index].isHighSurrogate() && text.getOrNull(index + 1)?.isLowSurrogate() == true
            val end = if (pair) index + 2 else index + 1
            units += text.substring(index, end)
            index = end
        }
        return units
    }

    /** Percent-encoding of the UTF-8 bytes of everything but the unreserved characters (RFC 3986). */
    private fun encode(text: String): String = buildString {
        text.encodeToByteArray().forEach { byte ->
            val value = byte.toInt() and BYTE_MASK
            val char = value.toChar()
            if (value < UNRESERVED_LIMIT && char in UNRESERVED) {
                append(char)
            } else {
                append('%').append(HEX_DIGITS[value shr NIBBLE_BITS]).append(HEX_DIGITS[value and NIBBLE_MASK])
            }
        }
    }

    private companion object {
        /** Unreserved characters are ASCII. */
        const val UNRESERVED_LIMIT = 0x80
    }
}
