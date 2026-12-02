package com.raddware.flaremap.architecturetests

private val WHEN = Regex("""\bwhen\b""")
private val ELSE_BRANCH = Regex("""\belse\s*->""")

/**
 * One `when` of a file's code (comments and strings already blanked, see [codeOf]).
 *
 * @property subject the text in the parentheses, or null for a `when` without a subject.
 * @property conditions the text of each branch before its arrow, on the line that holds the arrow.
 * @property hasElse whether the `when` itself, not one nested in a branch, has an `else` branch.
 */
internal class WhenBlock(val line: Int, val subject: String?, val conditions: List<String>, val hasElse: Boolean)

/** Every `when` of [code], nested ones included. */
internal fun whenBlocks(code: String): List<WhenBlock> = WHEN.findAll(code).mapNotNull { match ->
    var at = match.range.last + 1
    while (at < code.length && code[at].isWhitespace()) at++
    var subject: String? = null
    if (code.getOrNull(at) == '(') {
        val close = closing(code, at) ?: return@mapNotNull null
        subject = code.substring(at + 1, close)
        at = close + 1
        while (at < code.length && code[at].isWhitespace()) at++
    }
    if (code.getOrNull(at) != '{') return@mapNotNull null
    val end = closing(code, at) ?: return@mapNotNull null
    val top = topLevel(code.substring(at + 1, end))
    val conditions = Regex("->").findAll(top).map { arrow ->
        top.substring(top.lastIndexOf('\n', arrow.range.first) + 1, arrow.range.first)
    }.toList()
    WhenBlock(
        code.take(match.range.first).count { it == '\n' } + 1,
        subject,
        conditions,
        ELSE_BRANCH.containsMatchIn(top),
    )
}.toList()

/** The index of the bracket that closes the one at [open]. */
private fun closing(code: String, open: Int): Int? {
    var depth = 0
    for (index in open until code.length) {
        when (code[index]) {
            '(', '{', '[' -> depth++
            ')', '}', ']' -> if (--depth == 0) return index
        }
    }
    return null
}

/** [body] with everything inside a bracket replaced by spaces, so only the branches themselves are left. */
private fun topLevel(body: String): String {
    var depth = 0
    return buildString {
        for (char in body) {
            val isClosing = char == ')' || char == '}' || char == ']'
            if (isClosing) depth--
            append(if (depth > 0 && char != '\n') ' ' else char)
            if (char == '(' || char == '{' || char == '[') depth++
        }
    }
}
