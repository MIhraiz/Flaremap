package com.raddware.flaremap.architecturetests

private val STORE_LOGIC = Regex("""\bStoreLogic\b""")

/**
 * The index of the `(` of every `StoreLogic` call in [code] (comments and strings already blanked, see [codeOf]),
 * with or without type arguments, nested ones included (`StoreLogic<ListState<Item>, Intent, Partial, Effect>(`).
 */
internal fun storeLogicCalls(code: String): List<Int> = STORE_LOGIC.findAll(code).mapNotNull { match ->
    var at = skipSpace(code, match.range.last + 1)
    if (code.getOrNull(at) == '<') {
        at = closingAngle(code, at)?.let { skipSpace(code, it + 1) } ?: return@mapNotNull null
    }
    at.takeIf { code.getOrNull(it) == '(' }
}.toList()

/**
 * The arguments of the call whose `(` is at [open], each trimmed, split at the commas outside brackets and type
 * arguments. A `<` counts as a type argument only right after a name and before a name, `*` or `(`, so a comparison
 * (`a < b`) does not; the `>` of an arrow (`->`) never closes one.
 */
internal fun callArguments(code: String, open: Int): List<String> {
    val arguments = mutableListOf<String>()
    val current = StringBuilder()
    var depth = 0
    var angles = 0
    for (index in open + 1 until code.length) {
        val char = code[index]
        if (char in ")]}" && depth == 0) break
        when (char) {
            in "([{" -> depth++
            in ")]}" -> depth--
            else -> angles = (angles + angleStep(code, index)).coerceAtLeast(0)
        }
        if (char == ',' && depth == 0 && angles == 0) {
            arguments += current.toString().trim()
            current.clear()
        } else {
            current.append(char)
        }
    }
    current.toString().trim().takeIf { it.isNotEmpty() }?.let { arguments += it }
    return arguments
}

/** +1 for a `<` that opens type arguments, -1 for a `>` that is not an arrow's, else 0. */
private fun angleStep(code: String, index: Int): Int {
    val before = code.getOrNull(index - 1)
    val after = code.getOrNull(index + 1)
    return when (code[index]) {
        '<' -> if (before.isNameChar() && after.opensTypeArgument()) 1 else 0
        '>' -> if (before != '-') -1 else 0
        else -> 0
    }
}

private fun Char?.opensTypeArgument(): Boolean = this != null && (isLetter() || this in "*_(")

private fun Char?.isNameChar(): Boolean = this != null && (isLetterOrDigit() || this == '_')

/** The index of the `>` that closes the `<` at [open], skipping the `>` of an arrow. */
private fun closingAngle(code: String, open: Int): Int? {
    var depth = 0
    for (index in open until code.length) {
        when {
            code[index] == '<' -> depth++
            code[index] == '>' && code.getOrNull(index - 1) != '-' -> if (--depth == 0) return index
        }
    }
    return null
}

private fun skipSpace(code: String, from: Int): Int {
    var at = from
    while (at < code.length && code[at].isWhitespace()) at++
    return at
}
